"""Isolate lunar and End terrain from global Overworld density overrides on 1.21.1.

Usage: python tools/worldgen/isolate_terrain.py <vanilla data jar> <Northstar jar> <Nullscape jar>
"""
import argparse
import json
from pathlib import Path
from zipfile import ZipFile


ROOT = Path(__file__).resolve().parents[2] / "test/config/paxi/datapacks/season2_dimensions/data"
PREFIX = "minecraft:overworld/"
DENSITY = "worldgen/density_function"


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes((json.dumps(data, ensure_ascii=False, indent=2) + "\n").encode())


def main(vanilla, northstar, nullscape):
    aliases = {}

    def isolate(value):
        if isinstance(value, dict):
            return {k: isolate(v) for k, v in value.items()}
        if isinstance(value, list):
            return [isolate(v) for v in value]
        if not isinstance(value, str) or not value.startswith(PREFIX):
            return value
        key = value[len(PREFIX):]
        if key not in aliases:
            alias = f"season2:isolated/{key}"
            aliases[key] = alias
            original = json.loads(vanilla.read(f"data/minecraft/{DENSITY}/overworld/{key}.json"))
            write(ROOT / "season2" / DENSITY / f"isolated/{key}.json", isolate(original))
        return aliases[key]

    def patches(value, path=""):
        if isinstance(value, (dict, list)):
            children = value.items() if isinstance(value, dict) else enumerate(value)
            for k, v in children:
                yield from patches(v, f"{path}/{k}")
        elif isinstance(value, str) and value.startswith(PREFIX):
            yield {"op": "replace", "path": path, "value": isolate(value)}

    def patch(archive, file):
        edits = list(patches(json.loads(archive.read("data/" + file))))
        if edits:
            write(ROOT / (file + ".patch"), edits)

    patch(northstar, "northstar/worldgen/noise_settings/moon.json")
    # The preset also replaces the two configured carvers used by Northstar's lunar biomes.
    for name in sorted(northstar.namelist()):
        if not (name.startswith("data/northstar/worldgen/biome/lunar_") and name.endswith(".json")):
            continue
        air = json.loads(northstar.read(name))["carvers"]["air"]
        edits = []
        for i, carver in enumerate(air):
            if carver in ("minecraft:cave", "minecraft:cave_extra_underground"):
                key = carver.split(":")[1]
                kind = "worldgen/configured_carver"
                write(ROOT / "season2" / kind / f"isolated/{key}.json",
                      json.loads(vanilla.read(f"data/minecraft/{kind}/{key}.json")))
                edits.append({"op": "replace", "path": f"/carvers/air/{i}", "value": f"season2:isolated/{key}"})
        if edits:
            write(ROOT / (name.removeprefix("data/") + ".patch"), edits)

    patch(nullscape, "minecraft/worldgen/noise_settings/end.json")
    for name in sorted(nullscape.namelist()):
        if name.startswith(f"data/nullscape/{DENSITY}/") and name.endswith(".json"):
            patch(nullscape, name.removeprefix("data/"))


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    for name in ("vanilla", "northstar", "nullscape"):
        cli.add_argument(name, type=Path)
    args = cli.parse_args()
    with ZipFile(args.vanilla) as vanilla, ZipFile(args.northstar) as northstar, ZipFile(args.nullscape) as nullscape:
        main(vanilla, northstar, nullscape)
