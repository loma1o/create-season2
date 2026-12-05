"""Build with JDK 21. Supply a text file containing the mapped NeoForge + JEI + JER classpath."""
import hashlib
from pathlib import Path
import subprocess
import sys
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo

source = Path(__file__).resolve().parent
repo = source.parents[1]
classpath = Path(sys.argv[1]).read_text(encoding="utf-8").strip().replace("\\", "/")
artifact = repo / "artifacts/friends-ore-guide-1.2.0.jar"
with tempfile.TemporaryDirectory() as temp:
    directory = Path(temp)
    args = directory / "javac.args"
    sources = "\n".join(f'"{p.as_posix()}"' for p in sorted((source / "src").rglob("*.java")))
    args.write_text(f'--release 21 -encoding UTF-8 -proc:none\n-classpath "{classpath}"\n'
                    f'-d "{directory.as_posix()}"\n{sources}\n', encoding="utf-8")
    subprocess.run(["javac", "@" + str(args)], check=True)
    with ZipFile(artifact, "w") as archive:
        archive.writestr(ZipInfo("META-INF/MANIFEST.MF"),
                         b"Manifest-Version: 1.0\r\nAutomatic-Module-Name: friends.ores\r\nFMLModType: MOD\r\n\r\n")
        for root, pattern in [(directory, "*.class"), (source / "resources", "*")]:
            for path in sorted(root.rglob(pattern)):
                if path.is_file():
                    archive.writestr(ZipInfo(path.relative_to(root).as_posix()), path.read_bytes(), ZIP_DEFLATED)

digest = hashlib.sha256(artifact.read_bytes()).hexdigest()
meta = repo / "test/mods/friends-ore-guide.pw.toml"
meta.write_text(f'name = "Create Friends Ore Guide"\nfilename = "{artifact.name}"\nside = "client"\n\n'
                f'[download]\nurl = "https://loma1o.github.io/create-season2/artifacts/{artifact.name}"\n'
                f'hash-format = "sha256"\nhash = "{digest}"\n', encoding="utf-8", newline="\n")
