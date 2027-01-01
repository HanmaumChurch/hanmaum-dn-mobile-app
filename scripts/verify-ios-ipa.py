"""Check the iOS artifact against the environment matrix before uploading it.

Usage: verify-ios-ipa.py <st|prod> <path to .ipa>
"""
import hashlib
import plistlib
import re
import sys
from pathlib import Path
from zipfile import BadZipFile, ZipFile

MATRIX = Path(__file__).resolve().parents[1]/'config/environments.properties'
LEGACY = {'graceops.de', 'ldn-hanmaum.de'}
# APIs found in the linked binary (HDT-291). Apple rejects uploads that use them without a reason.
REASONED_APIS = {'UserDefaults', 'FileTimestamp', 'SystemBootTime'}
# Every category and the reasons Apple accepts for it:
# https://developer.apple.com/documentation/bundleresources/app-privacy-configuration/nsprivacyaccessedapitypes/nsprivacyaccessedapitypereasons
API_CATEGORY = 'NSPrivacyAccessedAPICategory'
ALLOWED_REASONS = {
    'FileTimestamp': {'DDA9.1', 'C617.1', '3B52.1', '0A2A.1'},
    'SystemBootTime': {'35F9.1', '8FFB.1', '3D61.1'},
    'DiskSpace': {'85F4.1', 'E174.1', '7D9E.1', 'B728.1'},
    'ActiveKeyboards': {'3EC4.1', '54BD.1'},
    'UserDefaults': {'CA92.1', '1C8F.1', 'C56D.1', 'AC6B.1'},
}
# ST and PROD are separate apps on the phone: bundle ID and home screen name.
APPS = {'st': ('com.hanmaum.dn.mobile.ios.st', 'DN TEST'), 'prod': ('com.hanmaum.dn.mobile.HanmaumDnApp', 'DN')}


def contains(binary, value):
    # Kotlin/Native stores string literals as UTF-16, Swift stores them as UTF-8.
    return value.encode() in binary or value.encode('utf-16-le') in binary


def read_app(ipa):
    try:
        with ZipFile(ipa) as archive:
            plist, = [name for name in archive.namelist() if re.fullmatch(r'Payload/[^/]+\.app/Info\.plist', name)]
            info = plistlib.loads(archive.read(plist))
            app = plist.removesuffix('Info.plist')
            manifest = app+'PrivacyInfo.xcprivacy'
            privacy = plistlib.loads(archive.read(manifest)) if manifest in archive.namelist() else {}
            firebase = plistlib.loads(archive.read(app+'GoogleService-Info.plist'))
            return info, archive.read(app+info['CFBundleExecutable']), privacy, firebase
    except (OSError, BadZipFile, KeyError, ValueError, plistlib.InvalidFileException) as error:
        raise SystemExit(f'Cannot read IPA: {error}')


def declared_apis(privacy):
    declared = set()
    for entry in privacy.get('NSPrivacyAccessedAPITypes', []):
        category = entry.get('NSPrivacyAccessedAPIType')
        reasons = entry.get('NSPrivacyAccessedAPITypeReasons')
        name = str(category).removeprefix(API_CATEGORY)
        allowed = ALLOWED_REASONS.get(name, set()) if category == API_CATEGORY+name else set()
        if not isinstance(reasons, list) or not reasons or any(reason not in allowed for reason in reasons):
            raise SystemExit(f'Invalid privacy manifest reasons in IPA: {category} {reasons!r}')
        declared.add(name)
    return declared


def main(environment, ipa):
    matrix = {}
    for line in MATRIX.read_text().splitlines():
        if line.strip() and not line.startswith('#'):
            key, value = line.split('=', 1)
            name, field = key.split('.')
            matrix.setdefault(name, {})[field] = value
    if environment not in matrix:
        raise SystemExit(f'Unknown environment: {environment}')

    required = set(matrix[environment].values())
    foreign = {value for values in matrix.values() for value in values.values()} - required
    info, binary, privacy, firebase = read_app(ipa)
    missing = sorted(value for value in required if not contains(binary, value))
    if missing:
        raise SystemExit(f'Missing {environment} configuration in IPA: {", ".join(missing)}')
    unexpected = sorted(value for value in foreign | LEGACY if contains(binary, value))
    if unexpected:
        raise SystemExit(f'Unexpected configuration in {environment} IPA: {", ".join(unexpected)}')

    undeclared = sorted(REASONED_APIS - declared_apis(privacy))
    if undeclared:
        raise SystemExit(f'Missing privacy manifest reasons in IPA: {", ".join(undeclared)}')

    bundle, name = APPS[environment]
    schemes = [scheme for entry in info.get('CFBundleURLTypes', []) for scheme in entry['CFBundleURLSchemes']]
    for label, expected, actual in [
            ('bundle ID', bundle, info.get('CFBundleIdentifier')),
            ('app name', name, info.get('CFBundleDisplayName')),
            ('login scheme', [matrix[environment]['iosRedirect'].split(':')[0]], schemes),
            ('Firebase bundle ID', bundle, firebase.get('BUNDLE_ID'))]:
        if actual != expected:
            raise SystemExit(f'Wrong {label} in {environment} IPA: {actual}')

    version = f'{info.get("CFBundleShortVersionString")} ({info.get("CFBundleVersion")})'
    checksum = hashlib.sha256(Path(ipa).read_bytes()).hexdigest()
    print(f'Verified {environment} IPA {version} for {", ".join(sorted(required))}; sha256 {checksum}')


if __name__ == '__main__':
    if len(sys.argv) != 3:
        raise SystemExit(__doc__)
    main(*sys.argv[1:])
