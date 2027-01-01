"""iOS distribution contract: right scheme per lane, artifact check before upload."""
import json
import plistlib
import re
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
ST = ('https://dn-api.st.hanmaum.de', 'https://auth.hanmaum.de', 'hanmaum-dn-st')
MANIFEST = (ROOT/'iosApp/iosApp/PrivacyInfo.xcprivacy').read_bytes()
PROD = ('https://dn-api.prod.hanmaum.de', 'https://auth.hanmaum.de', 'hanmaum-dn-prod')


def run_lane(lane, failing_action=''):
    result = subprocess.run(
        ['ruby', str(ROOT/'tests/record_fastlane_lane.rb'), str(ROOT/'iosApp/fastlane/Fastfile'), lane, failing_action],
        capture_output=True, text=True)
    if not result.stdout:
        raise AssertionError(result.stderr)
    return result.returncode, json.loads(result.stdout)


class FastlaneLanes(unittest.TestCase):
    def test_each_lane_archives_its_own_environment(self):
        for lane, environment in [('beta', 'ST'), ('release', 'PROD')]:
            with self.subTest(lane=lane):
                _, calls = run_lane(lane)
                build = dict(calls)['build_app'][0]
                self.assertEqual('iosApp-'+environment, build['scheme'])
                self.assertEqual('Release-'+environment, build['configuration'])

    def test_built_ipa_is_checked_directly_before_upload(self):
        for lane, environment, upload in [('beta', 'st', 'upload_to_testflight'),
                                          ('release', 'prod', 'upload_to_app_store')]:
            with self.subTest(lane=lane):
                _, calls = run_lane(lane)
                self.assertEqual(['build_app', 'sh', upload], [name for name, _ in calls][-3:])
                command = dict(calls)['sh']
                self.assertEqual('python3', command[0])
                self.assertEqual('verify-ios-ipa.py', Path(command[1]).name)
                self.assertEqual([environment, '/recorded/HanmaumDnApp.ipa'], command[2:])

    def test_failed_check_prevents_upload(self):
        for lane in ['beta', 'release']:
            with self.subTest(lane=lane):
                status, calls = run_lane(lane, 'sh')
                self.assertNotEqual(0, status)
                self.assertEqual('sh', calls[-1][0])

    def test_store_release_is_never_submitted_automatically(self):
        _, calls = run_lane('release')
        self.assertIs(False, dict(calls)['upload_to_app_store'][0]['submit_for_review'])


class DistributeWorkflow(unittest.TestCase):
    workflow = (ROOT/'.github/workflows/distribute.yml').read_text()

    def job(self, target):
        jobs = re.split(r'(?m)^  (?=[a-z-]+:\n    name:)', self.workflow)
        matching = [job for job in jobs if f"if: inputs.target == '{target}'" in job]
        self.assertEqual(1, len(matching), target)
        return matching[0]

    def test_ios_targets_start_separately(self):
        self.assertIn('fastlane beta', self.job('ios-testflight'))
        self.assertNotIn('fastlane release', self.job('ios-testflight'))
        self.assertIn('fastlane release', self.job('ios-appstore'))
        self.assertNotIn('fastlane beta', self.job('ios-appstore'))

    def test_only_store_target_needs_the_prod_approval(self):
        self.assertIn('environment: prod', self.job('ios-appstore'))
        self.assertNotIn('environment: prod', self.job('ios-testflight'))

    def test_matrix_is_the_only_source_of_ios_environment_values(self):
        for key in ['IOS_BACKEND_URL', 'IOS_KEYCLOAK_URL', 'IOS_KEYCLOAK_REALM']:
            self.assertNotIn(key, self.workflow)


class IpaCheck(unittest.TestCase):
    def check(self, environment, values, encoding='utf-16-le', extra=(), manifest=MANIFEST):
        with tempfile.TemporaryDirectory() as directory:
            ipa = Path(directory)/'App.ipa'
            with ZipFile(ipa, 'w') as archive:
                app = 'Payload/HanmaumDnApp.app/'
                archive.writestr(app+'Info.plist', plistlib.dumps({'CFBundleExecutable': 'HanmaumDnApp'}))
                if manifest is not None:
                    archive.writestr(app+'PrivacyInfo.xcprivacy', manifest)
                archive.writestr(app+'HanmaumDnApp', b'\0\0\0\0'.join(v.encode(encoding) for v in (*values, *extra)))
            return self.run_check(environment, ipa)

    def run_check(self, environment, ipa):
        return subprocess.run([sys.executable, str(ROOT/'scripts/verify-ios-ipa.py'), environment, str(ipa)],
                              capture_output=True, text=True)

    def assert_rejected(self, result, message):
        self.assertNotEqual(0, result.returncode)
        self.assertIn(message, result.stderr)

    def test_accepts_matching_binary_in_both_string_encodings(self):
        for environment, values in [('st', ST), ('prod', PROD)]:
            for encoding in ['utf-16-le', 'utf-8']:
                with self.subTest(environment=environment, encoding=encoding):
                    result = self.check(environment, values, encoding)
                    self.assertEqual(0, result.returncode, result.stderr)

    def test_rejects_swapped_channel(self):
        self.assert_rejected(self.check('st', PROD), 'Missing st')
        self.assert_rejected(self.check('prod', ST), 'Missing prod')

    def test_rejects_each_missing_value(self):
        for index in range(3):
            with self.subTest(index=index):
                self.assert_rejected(self.check('st', ST[:index]+ST[index+1:]), 'Missing st')

    def test_rejects_foreign_or_legacy_values_beside_the_right_ones(self):
        for value in [PROD[0], PROD[2], 'https://auth.graceops.de', 'https://auth.ldn-hanmaum.de']:
            with self.subTest(value=value):
                self.assert_rejected(self.check('st', ST, extra=(value,)), 'Unexpected')

    def test_rejects_missing_or_incomplete_privacy_manifest(self):
        self.assert_rejected(self.check('prod', PROD, manifest=None), 'Missing privacy manifest reasons')
        for index, name in enumerate(['UserDefaults', 'FileTimestamp', 'SystemBootTime']):
            with self.subTest(name=name):
                manifest = plistlib.loads(MANIFEST)
                del manifest['NSPrivacyAccessedAPITypes'][index]
                result = self.check('prod', PROD, manifest=plistlib.dumps(manifest))
                self.assert_rejected(result, 'Missing privacy manifest reasons in IPA: '+name)

    def test_rejects_reasons_apple_does_not_accept_for_the_category(self):
        for reasons in [[''], ['35F9.1'], 'CA92.1', [], ['CA92.1', '35F9.1'], ['CA92.1', 7]]:
            with self.subTest(reasons=reasons):
                manifest = plistlib.loads(MANIFEST)
                manifest['NSPrivacyAccessedAPITypes'][0]['NSPrivacyAccessedAPITypeReasons'] = reasons
                result = self.check('prod', PROD, manifest=plistlib.dumps(manifest))
                self.assert_rejected(result, 'Invalid privacy manifest reasons in IPA: '
                                             'NSPrivacyAccessedAPICategoryUserDefaults')

    def test_rejects_unknown_or_shortened_api_category(self):
        for category in ['UserDefaults', 'NSPrivacyAccessedAPICategoryUserDefault']:
            with self.subTest(category=category):
                manifest = plistlib.loads(MANIFEST)
                manifest['NSPrivacyAccessedAPITypes'][0]['NSPrivacyAccessedAPIType'] = category
                result = self.check('prod', PROD, manifest=plistlib.dumps(manifest))
                self.assert_rejected(result, 'Invalid privacy manifest reasons in IPA: '+category)

    def test_rejects_missing_ipa_and_unknown_environment(self):
        self.assert_rejected(self.run_check('st', Path('/nonexistent.ipa')), 'Cannot read IPA')
        self.assert_rejected(self.check('dev', ST), 'Unknown environment')


if __name__ == '__main__':
    unittest.main()
