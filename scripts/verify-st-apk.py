"""Check the Android ST artifact before publishing it to Firebase."""
import os
import re
import subprocess
from pathlib import Path
from zipfile import ZipFile

number = int(os.environ["GITHUB_RUN_NUMBER"])
apk, = Path("composeApp/build/outputs/apk/st/debug").glob("*.apk")
tools = Path(os.environ["ANDROID_HOME"]) / "build-tools"
aapt = max(tools.glob("*/aapt"), key=lambda path: path.parent.name)
package = subprocess.check_output([aapt, "dump", "badging", apk], text=True).splitlines()[0]
if f"versionCode='{number}'" not in package:
    raise SystemExit("APK versionCode differs from the distribution number")

required = {b"https://dn-api.st.hanmaum.de", b"https://auth.hanmaum.de", b"hanmaum-dn-st"}
with ZipFile(apk) as archive:
    for name in archive.namelist():
        if re.fullmatch(r"classes[0-9]*\.dex", name):
            dex = archive.read(name)
            if b"graceops.de" in dex or b"dn-api.prod.hanmaum.de" in dex or b"hanmaum-dn-prod" in dex:
                raise SystemExit("Unexpected legacy or PROD login configuration in ST APK")
            required = {value for value in required if value not in dex}
if required:
    raise SystemExit("Missing ST login configuration in APK")
print(f"Verified ST APK {number} for auth.hanmaum.de/realms/hanmaum-dn-st")
