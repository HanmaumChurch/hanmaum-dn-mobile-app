"""Validate the signed PROD bundle before making it available for download."""
import hashlib
import os
from pathlib import Path
import re
import subprocess
import ssl
import sys
import xml.etree.ElementTree as ET
from zipfile import ZipFile


def verify(bundle, tool, version, number, privacy, fingerprint):
    subprocess.run(["jarsigner", "-verify", bundle], check=True, stdout=subprocess.DEVNULL)
    certificate = subprocess.check_output(["keytool", "-printcert", "-jarfile", bundle, "-rfc"])
    pem, = re.findall(r"-----BEGIN CERTIFICATE-----.*?-----END CERTIFICATE-----",
                      certificate.decode(), re.DOTALL)
    der = ssl.PEM_cert_to_DER_cert(pem)
    if hashlib.sha256(der).hexdigest() != fingerprint:
        raise SystemExit("Unexpected upload certificate")

    xml = subprocess.check_output(["java", "-jar", tool, "dump", "manifest", f"--bundle={bundle}"])
    manifest = ET.fromstring(xml)
    android = "{http://schemas.android.com/apk/res/android}"
    if any(node.get(android + "name") == "android.permission.ACCESS_BACKGROUND_LOCATION"
           for node in manifest.iter()):
        raise SystemExit("Unexpected background location permission in Play bundle")
    expected = {"package": "com.hanmaum.dn.mobile", android + "versionCode": number,
                android + "versionName": version}
    for key, value in expected.items():
        if manifest.get(key) != value:
            raise SystemExit(f"Unexpected manifest {key}")

    required = {b"https://dn-api.prod.hanmaum.de", b"https://auth.hanmaum.de",
                b"hanmaum-dn-prod", privacy.encode()}
    with ZipFile(bundle) as archive:
        for name in archive.namelist():
            if re.fullmatch(r"base/dex/classes[0-9]*\.dex", name):
                dex = archive.read(name)
                if any(value in dex for value in (b"dn-api.st.hanmaum.de", b"hanmaum-dn-st", b"graceops.de")):
                    raise SystemExit("Staging configuration in PROD bundle")
                required = {value for value in required if value not in dex}
    if required:
        raise SystemExit("Missing PROD configuration in bundle")
    print(f"Verified signed Play bundle {version} ({number})")


if __name__ == "__main__":
    bundle, = Path("composeApp/build/outputs/bundle/prodRelease").glob("*.aab")
    verify(bundle, sys.argv[1], sys.argv[2], os.environ["GITHUB_RUN_NUMBER"],
           os.environ["PRIVACY_POLICY_URL"],
           "560f45ead45231cb78dc1f0c4df4635269923047af15af502982cd9599be97e6")
