"""Rebuild the small coordinate fix using the mapped NeoForge classpath, Corpse and Sable."""
from pathlib import Path
import hashlib
import subprocess
import sys
import tempfile
import tomllib
import zipfile

src = Path(__file__).resolve().parent
repo = src.parents[1]
cp = Path(sys.argv[1]).read_text("utf8").strip().replace("\\", "/")
manifest = (src / "neoforge.mods.toml").read_bytes()
version = tomllib.loads(manifest.decode())["mods"][0]["version"]
out = repo / "artifacts" / f"friends-corpse-coordinates-{version}.jar"
with tempfile.TemporaryDirectory() as temp:
    root = Path(temp)
    args = root / "javac.args"
    args.write_text('-encoding UTF-8 -proc:none --release 21 -classpath "' + cp
                    + '" -d "' + root.as_posix() + '" '
                    + " ".join(f'"{p.as_posix()}"' for p in sorted(src.glob("*.java"))), "utf8")
    subprocess.run(["javac", "@" + str(args)], check=True)
    entries = {p.relative_to(root).as_posix(): p.read_bytes() for p in root.rglob("*.class")}
    entries["META-INF/neoforge.mods.toml"] = manifest
    entries["LICENSE"] = (src.parent / "adventure-compat/LICENSE").read_bytes()
    mixin = "friends_corpse_coordinates.mixins.json"
    entries[mixin] = (src / mixin).read_bytes()
    with zipfile.ZipFile(out, "w") as archive:
        for name, data in sorted(entries.items()):
            info = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0))
            archive.writestr(info, data, compress_type=zipfile.ZIP_DEFLATED)
print(out.name, hashlib.sha256(out.read_bytes()).hexdigest())
