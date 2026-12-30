"""JDK 21. Supply a UTF-8 file with the mapped NeoForge 21.1.268 compile classpath."""
import hashlib
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import tomllib
import zipfile


source = Path(__file__).resolve().parent
repo = source.parents[1]
resources = source / "resources"
version = tomllib.loads((resources / "META-INF/neoforge.mods.toml").read_text("utf-8"))["mods"][0]["version"]
name = f"friends-controls-{version}.jar"
classpath = Path(sys.argv[1]).read_text("utf-8").strip().replace("\\", "/")
files = sorted((source / "src").rglob("*.java"))
with tempfile.TemporaryDirectory() as temp:
    directory = Path(temp)
    classes = directory / "classes"
    args = directory / "compile.args"
    args.write_text('--release 21 -encoding UTF-8 -proc:none\n'
                    f'-classpath "{classpath}"\n-d "{classes.as_posix()}"\n'
                    + "\n".join(f'"{p.as_posix()}"' for p in files), encoding="utf-8")
    subprocess.run(["javac", "@" + str(args)], check=True)
    artifact = directory / name
    with zipfile.ZipFile(artifact, "w") as archive:
        archive.writestr(zipfile.ZipInfo("META-INF/MANIFEST.MF"),
                         b"Manifest-Version: 1.0\r\nAutomatic-Module-Name: friends.controls\r\nFMLModType: MOD\r\n\r\n")
        for root in (classes, resources):
            for path in sorted(root.rglob("*")):
                if path.is_file():
                    data = path.read_bytes()
                    if root == resources and path.suffix in {".tsv", ".toml", ".json"}:
                        data = data.replace(b"\r\n", b"\n")
                    archive.writestr(zipfile.ZipInfo(path.relative_to(root).as_posix()),
                                     data, zipfile.ZIP_DEFLATED)
    test_classes = directory / "tests"
    subprocess.run(["javac", "--release", "21", "-encoding", "UTF-8", "-proc:none",
                    "-cp", str(artifact), "-d", str(test_classes), str(source / "tests/ProfileTest.java")],
                   check=True)
    subprocess.run(["java", "-ea", "--class-path", str(artifact) + os.pathsep + str(test_classes),
                    "friends.controls.ProfileTest", str(directory / "game")], check=True)
    native_test_args = directory / "native-test-compile.args"
    native_test_args.write_text('--release 21 -encoding UTF-8 -proc:none\n'
                                f'-cp "{artifact.as_posix()}{os.pathsep}{classpath}"\n'
                                f'-d "{test_classes.as_posix()}"\n'
                                f'"{(source / "tests/NativeResetCheck.java").as_posix()}"\n'
                                f'"{(source / "tests/LayoutCheck.java").as_posix()}"', encoding="utf-8")
    subprocess.run(["javac", "@" + str(native_test_args)], check=True)
    native_run_args = directory / "native-test-run.args"
    native_run_args.write_text(f'-ea -cp "{artifact.as_posix()}{os.pathsep}{test_classes.as_posix()}{os.pathsep}{classpath}"\n'
                               f'friends.controls.NativeResetCheck "{(directory / "native-game").as_posix()}"', encoding="utf-8")
    subprocess.run(["java", "@" + str(native_run_args)], cwd=directory, check=True)
    native_run_args.write_text(f'-ea -cp "{artifact.as_posix()}{os.pathsep}{test_classes.as_posix()}{os.pathsep}{classpath}"\n'
                               f'friends.controls.LayoutCheck "{(directory / "layout-game").as_posix()}" '
                               f'"{(source / "tests/native-0.8.28.tsv").as_posix()}"', encoding="utf-8")
    subprocess.run(["java", "@" + str(native_run_args)], cwd=directory, check=True)
    data = artifact.read_bytes()

(repo / "artifacts" / name).write_bytes(data)
checksum = hashlib.sha256(data).hexdigest()
(repo / "test/mods/friends-controls.pw.toml").write_text(
    f'name = "Create Friends Controls"\nfilename = "{name}"\nside = "client"\n\n'
    f'[download]\nurl = "https://loma1o.github.io/create-season2/artifacts/{name}"\n'
    f'hash-format = "sha256"\nhash = "{checksum}"\n', encoding="utf-8", newline="\n")
print(name, checksum)
