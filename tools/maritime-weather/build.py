"""Build with JDK 21. Pass a file containing the mapped NeoForge + pinned mod classpath."""
import hashlib
import re
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile
from snow_atlas import snow_atlas

src = Path(__file__).resolve().parent
repo = src.parents[1]
version = re.search(r'^version="([^"]+)"', (src / "neoforge.mods.toml").read_text(encoding="utf8"), re.M).group(1)
jar = repo / f"artifacts/friends-maritime-weather-{version}.jar"
classpath = Path(sys.argv[1]).read_text().strip().replace("\\", "/")
if len(sys.argv) > 2:
    classpath += ";" + ";".join(Path(jar_path).resolve().as_posix() for jar_path in sys.argv[2:])
with tempfile.TemporaryDirectory() as temp:
    # Sodium ships its renderer classes inside the NeoForge distribution JAR.
    for dependency in classpath.split(";"):
        if Path(dependency).name.startswith("sodium-neoforge-"):
            with zipfile.ZipFile(dependency) as outer:
                nested, = (name for name in outer.namelist() if name.startswith("META-INF/jarjar/net.caffeinemc.sodium-") and name.endswith("-mod.jar"))
                renderer = Path(temp) / "sodium-renderer.jar"
                renderer.write_bytes(outer.read(nested))
            classpath += ";" + renderer.as_posix()
            break
    classes = Path(temp) / "classes"
    classes.mkdir()
    flags = Path(temp) / "javac.args"
    sources = " ".join(f'"{p.as_posix()}"' for p in sorted(src.glob("*.java")))
    flags.write_text(f'--release 21 -proc:none -encoding UTF-8 -cp "{classpath}" -d "{classes.as_posix()}" {sources}')
    subprocess.run(["javac", "@" + str(flags)], check=True)
    entries = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob("*.class")}
    entries["META-INF/neoforge.mods.toml"] = (src / "neoforge.mods.toml").read_bytes()
    entries["META-INF/coremods.json"] = b'{"friends_sable_steps":"META-INF/friends-sable-steps.js"}\n'
    entries["META-INF/friends-sable-steps.js"] = (src / "collision-compat.js").read_bytes()
    mixins = "friends_maritime_weather.mixins.json"
    entries[mixins] = (src / mixins).read_bytes()
    entries['assets/carwinch/models/block/coupling.json'] = (src / 'coupling-model.json').read_bytes()
    entries['assets/upgrade_aquatic/models/block/potted_river_sapling.json'] = (src / 'potted-river-sapling-model.json').read_bytes()
    entries["friends-sea.glsl"] = (src / "friends-sea.glsl").read_bytes()
    entries["friends-sea-projected.glsl"] = (src / "friends-sea-projected.glsl").read_bytes()
    entries["friends-makeup-water.glsl"] = (src / "friends-makeup-water.glsl").read_bytes()
    # Same sources as the JEI charts. No scanning loaded blocks for ore.
    entries["friends-depth.json"] = (repo / "tools/ore-guide/resources/ore-guide.json").read_bytes()
    entries["assets/advancedweather/sounds.json"] = (src / "wind-sounds.json").read_bytes()
    entries["assets/advancedweather/pinwheel/shaders/program/blizzard_overlay.fsh"] = (src / "blizzard_overlay.fsh").read_bytes()
    # Keep both Veil injections in sync with the pinned Advanced Weather resources.
    weather = next(Path(p) for p in classpath.split(";") if Path(p).name == "advancedweather-0.1.5.jar")
    with zipfile.ZipFile(weather) as upstream:
        entries["licenses/advancedweather.txt"] = upstream.read("LICENSE.txt")
        for renderer in ("sodium", "vanilla"):
            path = f"assets/advancedweather/pinwheel/shader_injection/frozen_ground_{renderer}_fragment.glsl"
            source = upstream.read(path).decode()
            # float32 hash can be exactly zero. GLSL step(0,0)=1 otherwise creates
            # isolated white grains even when roof/heat/accumulation made coverage zero.
            marker = "float awFrostHash(vec3 p)"
            assert source.count(marker) == 1
            source = source.replace(marker, "float friendsCoverMask(float grain, float amount) {\n"
                "    return amount > 0.0 ? step(grain, amount) : 0.0;\n}\n\n" + marker)
            assert source.count("step(awFrostHash(") == 12
            assert source.count("step(awGrain, awCover)") == 1
            source = source.replace("step(awFrostHash(", "friendsCoverMask(awFrostHash(")
            source = source.replace("step(awGrain, awCover)", "friendsCoverMask(awGrain, awCover)")
            # Restore the original AW upwind drift loop (user-requested glass-gate rollback).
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
            if renderer == "sodium":
                # Reuse AW's accumulation/roof/drift logic in the shader pack's albedo pass.
                ground = source.replace("\r\n", "\n").replace("\r", "\n")
                ground = re.sub(r"\bin (?:vec3|vec4|float) Aw\w+;", "", ground)
                signature = "void friendsApplyGroundCover(inout vec4 color, vec3 AwFrostPos, vec4 AwFrostOpen, float AwFrostWarm, vec2 v_TexCoord)"
                assert ground.count("void tail()") == 1
                ground = ground.replace("void tail()", signature)
                ground = ground.replace("u_BlockTex", "tex")
                ground = ground.replace("max(step(0.99, color.a), step(0.05, _material_alpha_cutoff(v_Material)))", "step(0.1, color.a)")
                ground = ground.replace("max(v_Color.r, max(v_Color.g, v_Color.b))", "1.0")
                ground = ground.replace("AwFrostLight * awShade", "vec3(1.0)")
                ground = ground.replace("fragColor = _linearFog(color, v_FragDistance, u_FogColor, u_FogStart, u_FogEnd);", "")
                # Prefix uniforms so AW's raw GL uploads cannot overwrite Iris-managed sampler units.
                for name in re.findall(r"uniform \w+ (Aw\w+);", ground):
                    ground = re.sub(r"\b" + name + r"\b", "friends" + name, ground)
                assert not any(token in ground for token in ("v_Material", "v_Color", "fragColor", "_linearFog", "AwFrostLight"))
                entries["friends-ground.glsl"] = ("#if defined FRAGMENT_SHADER && defined OVERWORLD && !defined GBUFFERS_COLORWHEEL\n" + ground + "\n#endif\n").encode()
                # The default Sodium shader can draw shader-pack terrain meshes in a CCTV pass.
                # Apply the sprite alpha mask before any weather coloring or depth write.
                mask = """uniform float friendsPanelCutout;
void tail() {
    if (friendsPanelCutout > 0.0 && color.a < friendsPanelCutout) discard;
"""
                entries[path] = source.replace("void tail() {", mask).encode()

    entries["assets/friends_maritime_weather/textures/misc/glass_snow.png"] = snow_atlas()
    for resource in sorted((src / "resources").rglob("*")):
        if resource.is_file():
            entries[resource.relative_to(src / "resources").as_posix()] = resource.read_bytes()
    with zipfile.ZipFile(jar, "w") as archive:
        for name, data in sorted(entries.items()):
            archive.writestr(zipfile.ZipInfo(name), data, zipfile.ZIP_DEFLATED)

sha = hashlib.sha256(jar.read_bytes()).hexdigest()
(repo / "test/mods/friends-maritime-weather.pw.toml").write_bytes((
    f'name = "Create Friends Maritime Weather"\nfilename = "{jar.name}"\nside = "both"\n\n'
    f'[download]\nurl = "https://loma1o.github.io/create-season2/artifacts/{jar.name}"\n'
    f'hash-format = "sha256"\nhash = "{sha}"\n'
).encode())
