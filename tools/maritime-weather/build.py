"""Build with JDK 21. Pass a file containing the mapped NeoForge + pinned mod classpath."""
import hashlib
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile
from snow_atlas import snow_atlas

src = Path(__file__).resolve().parent
repo = src.parents[1]
jar = repo / "artifacts/friends-maritime-weather-1.1.6.jar"
classpath = Path(sys.argv[1]).read_text().strip().replace("\\", "/")
with tempfile.TemporaryDirectory() as temp:
    classes = Path(temp) / "classes"
    classes.mkdir()
    flags = Path(temp) / "javac.args"
    sources = " ".join(f'"{p.as_posix()}"' for p in sorted(src.glob("*.java")))
    flags.write_text(f'--release 21 -proc:none -encoding UTF-8 -cp "{classpath}" -d "{classes.as_posix()}" {sources}')
    subprocess.run(["javac", "@" + str(flags)], check=True)
    entries = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob("*.class")}
    entries["META-INF/neoforge.mods.toml"] = (src / "neoforge.mods.toml").read_bytes()
    mixins = "friends_maritime_weather.mixins.json"
    entries[mixins] = (src / mixins).read_bytes()
    entries["friends-sea.glsl"] = (src / "friends-sea.glsl").read_bytes()
    entries["assets/advancedweather/sounds.json"] = (src / "wind-sounds.json").read_bytes()
    entries["assets/friends_maritime_weather/textures/misc/glass_snow.png"] = snow_atlas()
    with zipfile.ZipFile(jar, "w") as archive:
        for name, data in sorted(entries.items()):
            archive.writestr(zipfile.ZipInfo(name), data, zipfile.ZIP_DEFLATED)

sha = hashlib.sha256(jar.read_bytes()).hexdigest()
(repo / "test/mods/friends-maritime-weather.pw.toml").write_bytes((
    f'name = "Create Friends Maritime Weather"\nfilename = "{jar.name}"\nside = "both"\n\n'
    f'[download]\nurl = "https://loma1o.github.io/create-season2/artifacts/{jar.name}"\n'
    f'hash-format = "sha256"\nhash = "{sha}"\n'
).encode())
