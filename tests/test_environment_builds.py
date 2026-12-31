"""Real Gradle generation across cached environment changes, without secrets/uploads."""
import os
import re
import shutil
from contextlib import contextmanager
from pathlib import Path
import subprocess
import plistlib
import xml.etree.ElementTree as ET
import unittest
import tempfile

ROOT = Path(__file__).resolve().parents[1]

@unittest.skipUnless(os.getenv('ENVIRONMENT_BUILD_TESTS') == '1', 'Opt-in Gradle configuration tests')
class EnvironmentBuilds(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        # Mutate only a disposable project, never a developer's .env or matrix.
        cls.directory = tempfile.TemporaryDirectory()
        cls.addClassCleanup(cls.directory.cleanup)
        cls.root = Path(cls.directory.name)
        files = subprocess.check_output(['git', 'ls-files', '-z'], cwd=ROOT).decode().split('\0')
        for name in filter(None, files):
            source = ROOT / name
            if source.is_file():
                destination = cls.root / name
                destination.parent.mkdir(parents=True, exist_ok=True)
                shutil.copy2(source, destination)
        if (ROOT / 'local.properties').exists():
            shutil.copy2(ROOT / 'local.properties', cls.root / 'local.properties')

    def run_gradle(self, *args, tasks=(':composeApp:generateBuildKonfig',)):
        return subprocess.run([str(self.root/'gradlew'), *tasks, '--configuration-cache', *args],
                              cwd=self.root, capture_output=True, text=True, timeout=300)

    @contextmanager
    def changed_file(self, name, content):
        path = self.root / name
        previous = path.read_bytes() if path.exists() else None
        path.write_text(content)
        try:
            yield
        finally:
            if previous is None:
                path.unlink()
            else:
                path.write_bytes(previous)

    def assert_ios_values(self, backend, auth, realm, redirect='com.hanmaum.dn.mobile:/oauth2redirect'):
        for target in ['iosArm64Main', 'iosSimulatorArm64Main']:
            files = list((self.root/'composeApp/build/buildkonfig'/target).rglob('BuildKonfig.kt'))
            self.assertEqual(1, len(files))
            source = files[0].read_text()
            for field, value in [('BACKEND_URL', backend), ('KEYCLOAK_URL', auth), ('KEYCLOAK_REALM', realm),
                                 ('KEYCLOAK_REDIRECT_URI', redirect)]:
                self.assertRegex(source, field + r': String = "' + re.escape(value) + '"')

    def test_cached_environment_switches_regenerate_both_ios_targets(self):
        for environment, backend, auth, realm in [
                ('st', 'https://dn-api.st.hanmaum.de', 'https://auth.hanmaum.de', 'hanmaum-dn-st'),
                ('prod', 'https://dn-api.prod.hanmaum.de', 'https://auth.hanmaum.de', 'hanmaum-dn-prod'),
                ('st', 'https://dn-api.st.hanmaum.de', 'https://auth.hanmaum.de', 'hanmaum-dn-st')]:
            result = self.run_gradle('-PdnEnvironment='+environment)
            self.assertEqual(0, result.returncode, result.stdout[-4000:]+result.stderr[-4000:])
            scheme = 'com.hanmaum.dn.mobile.st' if environment == 'st' else 'com.hanmaum.dn.mobile'
            self.assert_ios_values(backend, auth, realm, scheme+':/oauth2redirect')

    def test_dev_lan_overrides_are_preserved_even_without_explicit_environment(self):
        with self.changed_file('.env', 'IOS_BACKEND_URL=http://192.168.0.10:8080\n'
                               'IOS_KEYCLOAK_URL=http://192.168.0.10:8091\nIOS_KEYCLOAK_REALM=local-realm\n'):
            result = self.run_gradle(tasks=(':composeApp:generateBuildKonfig', 'help'))
            self.assertEqual(0, result.returncode, result.stdout[-4000:]+result.stderr[-4000:])
            self.assert_ios_values('http://192.168.0.10:8080', 'http://192.168.0.10:8091', 'local-realm')

    def test_each_conflicting_override_is_rejected_for_st_and_prod(self):
        for environment in ['st', 'prod']:
            for key in ['IOS_BACKEND_URL', 'IOS_KEYCLOAK_URL', 'IOS_KEYCLOAK_REALM']:
                with self.subTest(environment=environment, key=key), self.changed_file('.env', key+'=wrong\n'):
                    result = self.run_gradle('-PdnEnvironment='+environment)
                    self.assertNotEqual(0, result.returncode)
                    self.assertIn('Conflicting legacy iOS environment override: '+key, result.stdout+result.stderr)

    def test_missing_matrix_value_is_rejected(self):
        matrix = (self.root/'config/environments.properties').read_text()
        for key in ['st.backend', 'st.auth', 'st.realm', 'st.iosRedirect',
                    'prod.backend', 'prod.auth', 'prod.realm', 'prod.iosRedirect']:
            missing = '\n'.join(line for line in matrix.splitlines() if not line.startswith(key+'='))
            with self.subTest(key=key), self.changed_file('config/environments.properties', missing):
                result = self.run_gradle('-PdnEnvironment='+key.split('.')[0])
                self.assertNotEqual(0, result.returncode)
                self.assertIn('Missing environment setting', result.stdout+result.stderr)

    def test_android_st_and_prod_generated_flavor_values(self):
        result = self.run_gradle(tasks=(':composeApp:generateStDebugBuildConfig', ':composeApp:generateProdDebugBuildConfig'))
        self.assertEqual(0, result.returncode, result.stdout[-4000:]+result.stderr[-4000:])
        for flavor, backend, auth, realm in [
                ('st', 'https://dn-api.st.hanmaum.de', 'https://auth.hanmaum.de', 'hanmaum-dn-st'),
                ('prod', 'https://dn-api.prod.hanmaum.de', 'https://auth.hanmaum.de', 'hanmaum-dn-prod')]:
            files = list((self.root/f'composeApp/build/generated/source/buildConfig/{flavor}/debug').rglob('BuildConfig.java'))
            self.assertEqual(1, len(files))
            source = files[0].read_text()
            for field, value in [('BACKEND_URL', backend), ('KEYCLOAK_URL', auth), ('KEYCLOAK_REALM', realm)]:
                self.assertIn(field+' = "'+value+'";', source)

    def test_play_version_code_is_independent_of_staging(self):
        for number in (150, 151):
            result = self.run_gradle(f'-PplayVersionCode={number}', '-PstDistributionNumber=123',
                                     tasks=(':composeApp:generateStDebugBuildConfig',
                                            ':composeApp:generateProdReleaseBuildConfig'))
            self.assertEqual(0, result.returncode, result.stderr[-2000:])
            for flavor, expected in [('st/debug', 123), ('prod/release', number)]:
                root = self.root / 'composeApp/build/generated/source/buildConfig' / flavor
                config, = root.rglob('BuildConfig.java')
                self.assertIn(f'VERSION_CODE = {expected};', config.read_text())
        result = self.run_gradle('-PplayVersionCode=0')
        self.assertNotEqual(0, result.returncode)
        self.assertIn('Invalid playVersionCode', result.stdout + result.stderr)

    def test_unknown_environment_is_rejected(self):
        result=self.run_gradle('-PdnEnvironment=production-typo')
        self.assertNotEqual(0,result.returncode)
        self.assertIn('Invalid dnEnvironment',result.stdout+result.stderr)


@unittest.skipUnless(__import__('sys').platform == 'darwin', 'Native Xcode project parser')
class XcodeEnvironmentContract(unittest.TestCase):
    def test_shared_schemes_select_matching_debug_and_release_configurations(self):
        for environment in ['ST', 'PROD']:
            scheme = ET.parse(ROOT / f'iosApp/iosApp.xcodeproj/xcshareddata/xcschemes/iosApp-{environment}.xcscheme')
            self.assertEqual(f'Debug-{environment}', scheme.find('LaunchAction').get('buildConfiguration'))
            self.assertEqual(f'Release-{environment}', scheme.find('ArchiveAction').get('buildConfiguration'))
        output = subprocess.check_output(['plutil', '-convert', 'xml1', '-o', '-',
                                         str(ROOT/'iosApp/iosApp.xcodeproj/project.pbxproj')])
        project = plistlib.loads(output)
        configs = [o for o in project['objects'].values() if o.get('isa') == 'XCBuildConfiguration']
        for environment in ['ST', 'PROD']:
            for mode in ['Debug', 'Release']:
                matching = [c for c in configs if c['name'] == mode+'-'+environment]
                self.assertEqual(2, len(matching))
                for c in matching:
                    self.assertEqual(environment.lower(), c['buildSettings']['DN_ENVIRONMENT'])
                    self.assertEqual(mode.lower(), c['buildSettings']['KOTLIN_FRAMEWORK_BUILD_TYPE'])

    def settings(self, configuration):
        output = subprocess.check_output(
            ['xcodebuild', '-showBuildSettings', '-json', '-project', str(ROOT/'iosApp/iosApp.xcodeproj'),
             '-target', 'iosApp', '-configuration', configuration, '-skipPackageUpdates'],
            text=True, stderr=subprocess.DEVNULL)
        return __import__('json').loads(output)[0]['buildSettings']

    def test_staging_and_production_are_separate_apps(self):
        prod = ('com.hanmaum.dn.mobile.HanmaumDnApp', 'DN', 'com.hanmaum.dn.mobile', 'AppIcon')
        st = ('com.hanmaum.dn.mobile.ios.st', 'DN TEST', 'com.hanmaum.dn.mobile.st', 'AppIcon-ST')
        keys = ['PRODUCT_BUNDLE_IDENTIFIER', 'DN_DISPLAY_NAME', 'DN_LOGIN_SCHEME', 'ASSETCATALOG_COMPILER_APPICON_NAME']
        for configuration, expected in [('Debug', prod), ('Debug-PROD', prod), ('Release-PROD', prod),
                                        ('Debug-ST', st), ('Release-ST', st)]:
            with self.subTest(configuration=configuration):
                settings = self.settings(configuration)
                self.assertEqual(expected, tuple(settings[key] for key in keys))

    def test_firebase_phase_copies_only_the_file_of_the_built_app(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            for environment, bundle in [('st', 'app.st'), ('prod', 'app.prod')]:
                folder = root/'iosApp/Firebase'/environment
                folder.mkdir(parents=True)
                (folder/'GoogleService-Info.plist').write_bytes(plistlib.dumps({'BUNDLE_ID': bundle}))
            (root/'app').mkdir()
            copied = root/'app/GoogleService-Info.plist'
            for environment, bundle, expected in [('st', 'app.st', True), ('prod', 'app.prod', True),
                                                  ('', 'app.prod', True), ('st', 'app.prod', False),
                                                  ('missing', 'app.st', False)]:
                with self.subTest(environment=environment, bundle=bundle):
                    copied.unlink(missing_ok=True)
                    result = subprocess.run(
                        ['sh', str(ROOT/'scripts/copy-ios-firebase-config.sh')], capture_output=True, text=True,
                        env={'PATH': os.environ['PATH'], 'SRCROOT': str(root/'iosApp'), 'DN_ENVIRONMENT': environment,
                             'PRODUCT_BUNDLE_IDENTIFIER': bundle, 'TARGET_BUILD_DIR': str(root),
                             'UNLOCALIZED_RESOURCES_FOLDER_PATH': 'app'})
                    self.assertEqual(expected, result.returncode == 0, result.stdout)
                    self.assertEqual(expected, copied.exists())
                    if expected:
                        self.assertEqual(bundle, plistlib.loads(copied.read_bytes())['BUNDLE_ID'])

    def test_xcode_phase_rejects_ambiguous_or_cross_environment_archives(self):
        project = plistlib.loads(subprocess.check_output(['plutil', '-convert', 'xml1', '-o', '-',
                                 str(ROOT/'iosApp/iosApp.xcodeproj/project.pbxproj')]))
        phase = next(o['shellScript'] for o in project['objects'].values()
                     if o.get('isa') == 'PBXShellScriptBuildPhase' and 'embedAndSignAppleFrameworkForXcode' in o.get('shellScript',''))
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory); (root/'iosApp').mkdir()
            mock = root/'gradlew'
            mock.write_text('#!/bin/sh\necho "$@" > selected-arguments\n')
            mock.chmod(0o700)
            for configuration, environment, expected in [('Release','',False), ('Release-ST','prod',False),
                    ('Release-PROD','st',False), ('Release-ST','st',True), ('Release-PROD','prod',True)]:
                env = dict(os.environ, SRCROOT=str(root/'iosApp'), CONFIGURATION=configuration,
                           DN_ENVIRONMENT=environment, OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED='NO')
                result = subprocess.run(['bash','-c',phase], env=env, capture_output=True, text=True)
                self.assertEqual(expected, result.returncode == 0, configuration)
                if expected:
                    self.assertIn('-PdnEnvironment='+environment, (root/'selected-arguments').read_text())

if __name__ == '__main__': unittest.main()
