"""Generate dimension-specific End and Northstar terrain for the Season 2 Test pack.

Run after prepare.py with the matching Minecraft data jar, Northstar jar, Nullscape
jar, Terralith jar, ReTerraForged preset zip, Mars expansion zip and Venus expansion zip.
"""
import argparse
from contextlib import ExitStack
import json
from pathlib import Path
from zipfile import ZipFile


ROOT = Path(__file__).resolve().parents[2] / "test/config/paxi/datapacks/season2_dimensions/data"
PREFIX = "minecraft:overworld/"
DENSITY = "density_function"
TUNED = {
    "minecraft:overworld/depth": "season2:planet_depth",
    "minecraft:overworld/sloped_cheese": "season2:planet_sloped_cheese",
    "minecraft:overworld/continents": "season2:planet_continents",
}
MARS_TUNED = {
    **TUNED,
    "minecraft:overworld/depth": "season2:mars_depth",
    "minecraft:overworld/sloped_cheese": "season2:mars_sloped_cheese",
}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes((json.dumps(data, ensure_ascii=False, indent=2) + "\n").encode())


def resource(kind, identifier):
    ns, name = identifier.split(":", 1)
    return f"data/{ns}/worldgen/{kind}/{name}.json"


def leaves(value, path="", parent=None, key=None):
    if isinstance(value, (dict, list)):
        children = value.items() if isinstance(value, dict) else enumerate(value)
        for k, v in children:
            yield from leaves(v, f"{path}/{k}", value, k)
    else:
        yield path, parent, key, value


def main(vanilla, northstar, nullscape, terralith, preset, mars, venus):
    overridden = set(terralith.namelist()) | set(preset.namelist())
    aliases = set()

    def alias(kind, old_id, name):
        new_id = "season2:isolated/" + name
        file = resource(kind, new_id)
        if file not in aliases:
            aliases.add(file)
            original = json.loads(vanilla.read(resource(kind, old_id)))
            list(isolate(original))
            write(ROOT / file.removeprefix("data/"), original)
        return new_id

    def isolate(obj, terrain_map=None, mars_profile=False, nullscape_scale=False, carvers=False):
        for path, parent, key, value in leaves(obj):
            new = value
            if carvers:
                if isinstance(value, str) and path.startswith("/carvers/") and value.startswith("minecraft:"):
                    if resource("configured_carver", value) in overridden:
                        new = alias("configured_carver", value, value.split(":")[1])
            elif isinstance(value, str):
                if terrain_map and path.startswith("/noise_router/") and value in terrain_map:
                    new = terrain_map[value]
                elif mars_profile:
                    # Keep the original climate noises and current ReTerraForged terrain inputs.
                    continue
                elif value.startswith(PREFIX):
                    new = alias(DENSITY, value, value[len(PREFIX):])
                elif key == "noise" and value.startswith("minecraft:") and resource("noise", value) in overridden:
                    new = alias("noise", value, value.split(":")[1])
            elif terrain_map and path in ("/noise_router/temperature/xz_scale", "/noise_router/vegetation/xz_scale") and value == 0.25:
                new = 0.2
            elif mars_profile and key == "xz_scale" and parent.get("noise") in ("northstar:mars_canyons", "northstar:mars_volcano_spots"):
                new = round(value * 0.8, 6)
            elif nullscape_scale and path == "/argument/xz_scale":
                new = 0.2
            if new != value:
                parent[key] = new
                yield {"op": "replace", "path": path, "value": new}

    def patch(file, data, **options):
        edits = list(isolate(data, **options))
        target = ROOT / (file.removeprefix("data/") + ".patch")
        if options.get("carvers") and target.exists():
            # Terrain regeneration must preserve the separate Northstar spawn weights.
            for op in json.loads(target.read_bytes()):
                if op["path"].startswith("/spawners/"):
                    value = data
                    for part in op["path"].split("/")[1:]:
                        value = value[int(part) if isinstance(value, list) else part]
                    edits.append(op)
        if edits:
            write(target, edits)

    profiles = {"venus": TUNED, "mars": MARS_TUNED}
    for planet, expansion in (("moon", northstar), ("mercury", northstar), ("mars", mars), ("venus", venus)):
        def original(file):
            archive = expansion if file in expansion.NameToInfo else northstar
            return json.loads(archive.read(file))

        generator = original(f"data/northstar/dimension/{planet}.json")["generator"]
        settings = resource("noise_settings", generator["settings"])
        pending = [settings]
        seen = set()
        while pending:
            file = pending.pop()
            if file in seen:
                continue
            seen.add(file)
            data = original(file)
            for _, _, _, value in leaves(data):
                if isinstance(value, str) and ":" in value and not value.startswith("minecraft:"):
                    child = resource(DENSITY, value)
                    if child in expansion.NameToInfo or child in northstar.NameToInfo:
                        pending.append(child)
            patch(file, data, terrain_map=profiles.get(planet) if file == settings else None,
                  mars_profile=(planet == "mars"))
        if planet == "mars":
            continue  # Keep the expansion's original biome carvers for the 0.2.42 profile.
        for biome in sorted({b["biome"] for b in generator["biome_source"]["biomes"]}):
            file = resource("biome", biome)
            patch(file, original(file), carvers=True)

    # These are also used by the local relief functions for Venus.
    for name in ("depth", "jaggedness", "factor", "base_3d_noise"):
        alias(DENSITY, PREFIX + name, name)

    end = "data/minecraft/worldgen/noise_settings/end.json"
    patch(end, json.loads(nullscape.read(end)))
    for file in sorted(nullscape.namelist()):
        if file.startswith(f"data/nullscape/worldgen/{DENSITY}/") and file.endswith(".json"):
            patch(file, json.loads(nullscape.read(file)), nullscape_scale=file.endswith("/base/continents.json"))


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    for name in ("vanilla", "northstar", "nullscape", "terralith", "preset", "mars", "venus"):
        cli.add_argument(name, type=Path)
    with ExitStack() as stack:
        main(*(stack.enter_context(ZipFile(p)) for p in vars(cli.parse_args()).values()))
