"""Build the client-only Russian add-on from the reviewed UTF-8 data and a mapped Java 21 classpath."""
import argparse
from hashlib import sha256
from pathlib import Path
import subprocess
import tempfile
import tomllib
import zipfile

from validate import HERE, MANIFEST, RESOURCES, check, require, verify_jar


REPO = HERE.parents[1]
HEADER = b"Manifest-Version: 1.0\r\nAutomatic-Module-Name: friends.russian\r\nFMLModType: MOD\r\n\r\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("classpath", type=Path, help="File containing the mapped NeoForge classpath, including Gadgets & Gizmos")
    parser.add_argument("--check", action="store_true", help="Compare against the committed JAR and packwiz metafile")
    parser.add_argument("--source", type=Path, action="append", default=[], help="Optional original assets for markup checks")
    opts = parser.parse_args()
    files = check(sources=opts.source)
    version = tomllib.loads((RESOURCES / MANIFEST).read_text("utf-8"))["mods"][0]["version"]
    name = f"friends-russian-{version}.jar"
    classpath = opts.classpath.read_text("utf-8-sig").strip().replace("\\", "/")
    require(bool(classpath) and not any(c in classpath for c in ('"', "\r", "\n")), "Expected a single classpath")
    with tempfile.TemporaryDirectory() as temp:
        directory = Path(temp)
        classes = directory / "classes"
        args = directory / "compile.args"
        sources = sorted((HERE / "src").rglob("*.java"))
        args.write_text('--release 21 -encoding UTF-8 -proc:none\n'
                        f'-classpath "{classpath}"\n-d "{classes.as_posix()}"\n'
                        + "\n".join(f'"{p.as_posix()}"' for p in sources), encoding="utf-8")
        subprocess.run(["javac", "@" + str(args)], check=True)
        dest = directory / name
        with zipfile.ZipFile(dest, "w") as jar:
            def add(path, contents):
                info = zipfile.ZipInfo(path)
                info.create_system = 0
                info.external_attr = 0x20
                jar.writestr(info, contents, zipfile.ZIP_DEFLATED, compresslevel=9)

            add("META-INF/MANIFEST.MF", HEADER)
            for path in sorted(classes.rglob("*.class")):
                add(path.relative_to(classes).as_posix(), path.read_bytes())
            for path in files:
                add(path.relative_to(RESOURCES).as_posix(), path.read_bytes())
        verify_jar(dest, files)
        data = dest.read_bytes()

    checksum = sha256(data).hexdigest()
    outputs = {
        REPO / "artifacts" / name: data,
        REPO / "test/mods/friends-russian.pw.toml": (
            f'name = "Create Friends Russian"\nfilename = "{name}"\nside = "client"\n\n'
            f'[download]\nurl = "https://loma1o.github.io/create-season2/artifacts/{name}"\n'
            f'hash-format = "sha256"\nhash = "{checksum}"\n').encode("utf-8")
    }
    for path, data in outputs.items():
        if opts.check:
            require(path.read_bytes() == data, f"Out of date: {path}")
        else:
            path.write_bytes(data)
    print(name, checksum)


if __name__ == "__main__":
    main()
