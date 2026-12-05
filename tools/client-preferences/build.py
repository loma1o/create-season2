"""Build the client-only config migration with JDK 21 and Prism's libraries directory."""
import hashlib
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile

source = Path(__file__).resolve().parent
repo = source.parents[1]
libraries = Path(sys.argv[1])
dependencies = [
    "net/neoforged/fancymodloader/loader/4.0.45/loader-4.0.45.jar",
    "net/neoforged/mergetool/2.0.0/mergetool-2.0.0-api.jar",
    "com/google/code/gson/gson/2.10.1/gson-2.10.1.jar",
    "com/electronwill/night-config/core/3.8.3/core-3.8.3.jar",
    "com/electronwill/night-config/toml/3.8.3/toml-3.8.3.jar",
]
classpath = os.pathsep.join(str(libraries / name) for name in dependencies)
version = "1.3.1"
filename = f"friends-client-preferences-{version}.jar"
artifact = repo / "artifacts" / filename
artifact.parent.mkdir(exist_ok=True)
with tempfile.TemporaryDirectory() as classes:
    subprocess.run(["javac", "--release", "21", "-proc:none", "-cp", classpath,
                    "-d", classes, str(source / "ClientPreferences.java")], check=True)
    class_name = "friends.client.preferences.ClientPreferences"
    class_path = class_name.replace(".", "/") + ".class"
    entries = {
        "META-INF/MANIFEST.MF": (
            "Manifest-Version: 1.0\r\nFMLModType: LIBRARY\r\n"
            "Automatic-Module-Name: friends.client.preferences\r\n"
            f"Implementation-Version: {version}\r\n\r\n"
        ).encode(),
        "META-INF/services/net.neoforged.neoforgespi.language.IModLanguageLoader": (class_name + "\n").encode(),
        "META-INF/neoforge.mods.toml": (
            'modLoader="lowcodefml"\nloaderVersion="[1,)"\nlicense="All Rights Reserved"\n'
            f'[[mods]]\nmodId="friends_client_preferences"\nversion="{version}"\n'
            'displayName="Create Friends Client Preferences"\n'
        ).encode(),
        class_path: (Path(classes) / class_path).read_bytes(),
    }
    with zipfile.ZipFile(artifact, "w") as archive:
        for name, data in entries.items():
            archive.writestr(zipfile.ZipInfo(name), data, zipfile.ZIP_DEFLATED)

checksum = hashlib.sha256(artifact.read_bytes()).hexdigest()
meta = repo / "test/mods/friends-client-preferences.pw.toml"
meta.write_bytes((
    f'name = "Create Friends Client Preferences"\nfilename = "{filename}"\nside = "client"\n\n'
    f'[download]\nurl = "https://loma1o.github.io/create-season2/artifacts/{filename}"\n'
    f'hash-format = "sha256"\nhash = "{checksum}"\n'
).encode())
