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
jar = repo / "artifacts/friends-maritime-weather-1.1.11.jar"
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
    entries["assets/advancedweather/pinwheel/shaders/program/blizzard_overlay.fsh"] = (src / "blizzard_overlay.fsh").read_bytes()
    # Keep both Veil injections in sync with the pinned Advanced Weather resources.
    weather = next(Path(p) for p in classpath.split(";") if Path(p).name == "advancedweather-0.1.4.jar")
    with zipfile.ZipFile(weather) as upstream:
        entries["licenses/advancedweather.txt"] = upstream.read("LICENSE.txt")
        for renderer in ("sodium", "vanilla"):
            path = f"assets/advancedweather/pinwheel/shader_injection/frozen_ground_{renderer}_fragment.glsl"
            source = upstream.read(path).decode()
            # At the middle of a vertical slab, a half-block probe lands exactly
            # on a column boundary. Keep the outside and owner probes inside their columns.
            for sign, distance, count in (("+", "0.508", 2), ("-", "0.492", 1)):
                marker = f"awGrid.xz {sign} awNormal.xz * 0.5"
                if source.count(marker) != count:
                    raise ValueError(f"Unexpected roof probes in {path}")
                source = source.replace(marker, f"awGrid.xz {sign} awNormal.xz * {distance}")
            insertions = {
                "float awDrift =": "bool friendsUnderRoof = false;\n        ",
                "awSky = step(awRoof.r,": "friendsUnderRoof = awRoof.r > awHeight + 0.6;\n                ",
                # Preserve AW's wind drift only when its upwind roof/gap trace found
                # an outdoor opening. Direct snowfall remains blocked by awSky.
                # Particle shelter and the ship-local cabin overlay are independent.
                "float awWarmth =": ("if (friendsUnderRoof && awDrift <= 0.0 && AwSnowMost.y > 0.0) {\n"
                                     "            awDrift = 0.0;\n"
                                     "            awLying = 0.0;\n"
                                     "            awTopOpen = 0.0;\n"
                                     "        }\n        "),
            }
            for marker, prefix in insertions.items():
                if source.count(marker) != 1:
                    raise ValueError(f"Unexpected shader contents in {path}: {marker}")
                source = source.replace(marker, prefix + marker)
            entries[path] = source.encode()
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
