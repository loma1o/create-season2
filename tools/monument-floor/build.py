"""Build with JDK 21: python build.py <NeoForge compile classpath file>."""
import hashlib
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile


source = Path(__file__).resolve().parent
repo = source.parents[1]
classpath = Path(sys.argv[1]).read_text().strip()
filename = "friends-monument-floor-1.2.0.jar"
artifact = repo / "artifacts" / filename
with tempfile.TemporaryDirectory() as output:
    args = Path(output) / "compile.args"
    args.write_text('-encoding UTF-8 --release 21 -proc:none -cp "' + classpath.replace(chr(92), '/') +
                    '" -d "' + Path(output).as_posix() + '" ' +
                    ' '.join('"' + p.as_posix() + '"' for p in sorted(source.glob("*.java"))), encoding="utf-8")
    subprocess.run(["javac", "@" + str(args)], check=True)
    classes = Path(output)
    entries = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob("*.class")}
    entries["META-INF/neoforge.mods.toml"] = (source / "neoforge.mods.toml").read_bytes()
    entries["friends_monument_floor.mixins.json"] = (source / "friends_monument_floor.mixins.json").read_bytes()
    with zipfile.ZipFile(artifact, "w") as archive:
        for name, data in sorted(entries.items()):
            archive.writestr(zipfile.ZipInfo(name), data, zipfile.ZIP_DEFLATED)

checksum = hashlib.sha256(artifact.read_bytes()).hexdigest()
(repo / "test/mods/friends-monument-floor.pw.toml").write_bytes((
    f'name = "Create Friends Monument Floor"\nfilename = "{filename}"\nside = "both"\n\n'
    f'[download]\nurl = "https://loma1o.github.io/create-season2/artifacts/{filename}"\n'
    f'hash-format = "sha256"\nhash = "{checksum}"\n'
).encode())
