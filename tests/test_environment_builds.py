"""Real Gradle generation across cached environment changes, without secrets/uploads."""
import os
from pathlib import Path
import subprocess
import plistlib
import xml.etree.ElementTree as ET
import unittest
import tempfile

ROOT = Path(__file__).resolve().parents[1]

@unittest.skipUnless(os.getenv('ENVIRONMENT_BUILD_TESTS') == '1', 'Opt-in Gradle configuration tests')
class EnvironmentBuilds(unittest.TestCase):
    def run_gradle(self, *args):
        return subprocess.run([str(ROOT/'gradlew'), ':composeApp:generateBuildKonfig', *args], cwd=ROOT,
                              capture_output=True, text=True, timeout=180)

    def test_cached_environment_switches_regenerate_both_ios_targets(self):
        for environment, host, realm in [('st','api.staging.graceops.de','hanmaum-dn-st'),
                                          ('prod','api.prod.ldn-hanmaum.de','hanmaum-dn-prod'),
                                          ('st','api.staging.graceops.de','hanmaum-dn-st')]:
            result = self.run_gradle('-PdnEnvironment='+environment)
            self.assertEqual(0, result.returncode, result.stdout[-4000:]+result.stderr[-4000:])
            for target in ['iosArm64Main','iosSimulatorArm64Main']:
                files=list((ROOT/'composeApp/build/buildkonfig'/target).rglob('BuildKonfig.kt'))
                self.assertEqual(1,len(files))
                source=files[0].read_text()
                self.assertIn(host,source);self.assertIn(realm,source)
                self.assertNotIn('localhost',source)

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
