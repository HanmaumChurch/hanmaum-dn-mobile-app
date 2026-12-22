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


def contains(binary, value):
    # Kotlin/Native stores string literals as UTF-16, Swift stores them as UTF-8.
    return value.encode() in binary or value.encode('utf-16-le') in binary


def read_app(ipa):
    try:
        with ZipFile(ipa) as archive:
            plist, = [name for name in archive.namelist() if re.fullmatch(r'Payload/[^/]+\.app/Info\.plist', name)]
            info = plistlib.loads(archive.read(plist))
            return info, archive.read(plist.removesuffix('Info.plist')+info['CFBundleExecutable'])
    except (OSError, BadZipFile, KeyError, ValueError, plistlib.InvalidFileException) as error:
        raise SystemExit(f'Cannot read IPA: {error}')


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
    info, binary = read_app(ipa)
    missing = sorted(value for value in required if not contains(binary, value))
    if missing:
        raise SystemExit(f'Missing {environment} configuration in IPA: {", ".join(missing)}')
    unexpected = sorted(value for value in foreign | LEGACY if contains(binary, value))
    if unexpected:
        raise SystemExit(f'Unexpected configuration in {environment} IPA: {", ".join(unexpected)}')

    version = f'{info.get("CFBundleShortVersionString")} ({info.get("CFBundleVersion")})'
    checksum = hashlib.sha256(Path(ipa).read_bytes()).hexdigest()
    print(f'Verified {environment} IPA {version} for {", ".join(sorted(required))}; sha256 {checksum}')


if __name__ == '__main__':
    if len(sys.argv) != 3:
        raise SystemExit(__doc__)
    main(*sys.argv[1:])
