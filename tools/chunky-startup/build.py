"""Build with JDK 21: python build.py <NeoForge compile classpath file> <DH 3.3.3 jar>."""
import hashlib
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile


source = Path(__file__).resolve().parent
repo = source.parents[1]
classpath = Path(sys.argv[1]).read_text().strip() + os.pathsep + sys.argv[2]
filename = "friends-chunky-startup-1.0.0.jar"
artifact = repo / "artifacts" / filename
with tempfile.TemporaryDirectory() as output:
    subprocess.run(["javac", "--release", "21", "-proc:none", "-cp", classpath,
                    "-d", output, *map(str, sorted(source.glob("*.java")))], check=True)
    classes = Path(output)
    entries = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob("*.class")}
    entries["META-INF/neoforge.mods.toml"] = (source / "neoforge.mods.toml").read_bytes()
    entries["friends_chunky_startup.mixins.json"] = (source / "friends_chunky_startup.mixins.json").read_bytes()
    with zipfile.ZipFile(artifact, "w") as archive:
        for name, data in sorted(entries.items()):
            archive.writestr(zipfile.ZipInfo(name), data, zipfile.ZIP_DEFLATED)

checksum = hashlib.sha256(artifact.read_bytes()).hexdigest()
(repo / "test/mods/friends-chunky-startup.pw.toml").write_bytes((
    f'name = "Create Friends Chunky Startup"\nfilename = "{filename}"\nside = "client"\n\n'
    f'[download]\nurl = "https://loma1o.github.io/create-season2/artifacts/{filename}"\n'
    f'hash-format = "sha256"\nhash = "{checksum}"\n'
).encode())
