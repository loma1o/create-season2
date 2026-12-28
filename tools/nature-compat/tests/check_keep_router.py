"""Verify the worldgen resources that enable the Mimicry fast path."""
from hashlib import sha256
import json
from pathlib import Path
import re
import sys
import tomllib
from zipfile import ZipFile

root = Path(__file__).resolve().parents[3]
code = (root / "tools/nature-compat/src/friends/nature/KeepSky.java").read_text("utf8")
pin = tomllib.loads((root / "test/mods/terralith.pw.toml").read_text("utf8"))
terrain = Path(sys.argv[1]) / pin["filename"]
export = root / "tools/server-kit/template/Create-Friends-1024.zip"
paths = re.findall(r'"((?:noise_settings|density_function)/overworld[^"]*)"', code)
assert len(paths) == 7, paths
signature = sha256()
with ZipFile(export) as preset, ZipFile(terrain) as other:
    for path in paths:
        name = f"data/minecraft/worldgen/{path}.json"
        stream = preset if name in preset.namelist() else other
        signature.update(stream.read(name))
    data = json.loads(preset.read("data/minecraft/worldgen/noise_settings/overworld.json"))
    assert data["noise"] == {"height":1280, "min_y":-256, "size_horizontal":1, "size_vertical":2}
    assert data["sea_level"] == 144
    assert data["noise_router"]["final_density"]["type"] == "minecraft:min"
    assert json.loads(preset.read("data/minecraft/worldgen/density_function/overworld/base_3d_noise.json")) == 0
    jagged = json.loads(preset.read("data/minecraft/worldgen/density_function/overworld/jaggedness.json"))
    assert jagged["type"] == "minecraft:add" and jagged["argument1"] == jagged["argument2"] == 0
assert f'PROFILE = "{signature.hexdigest()}"' in code, (
    "The router changed. Keep the full-height fallback until the sky bound has been revalidated.")
print("Mimicry router profile verified", signature.hexdigest())
