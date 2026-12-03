"""Build a Patched overlay for the official JJThunder 0.9.0 ZIP and MC 1.21.1 data.

Usage: python jjthunder_1211.py JJThunder_To_The_Max_1.21.11_v0.9.0.zip client-1.21.1-extra.jar
The Test channel downloads the author's archive separately from Modrinth.
"""
import sys
import json
from collections import defaultdict
from difflib import SequenceMatcher
from graphlib import TopologicalSorter
from hashlib import sha512
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

SOURCE_HASH = "1a9824d513100e9d28879c550c244cbf909086ac78579c36b616268a6b3b585d24d6ac2168dbc293aaf9ad6a0a0801bdf1f18dc679037fa670b3c8be482769c9"
ROOT = "data/minecraft/"
BIOMES = ROOT + "worldgen/biome/"
FEATURES = ROOT + "worldgen/placed_feature/"
OVERLAY = Path(__file__).resolve().parents[2] / "test/config/paxi/datapacks/season2_jjthunder_1211.zip"


def load(archive, path):
    return json.loads(archive.read(path))


def biomes(archive):
    return {path: load(archive, path) for path in sorted(archive.namelist())
            if path.startswith(BIOMES) and path.endswith(".json")}


# Features with no equivalent in 1.21.1 are omitted. Retain the pale garden's
# climate and colours, using the available dark forest canopy in its place.
SUBSTITUTIONS = {
    "pale_garden_vegetation": "dark_forest_vegetation", "pale_moss_patch": None,
    "pale_garden_flowers": None, "flower_pale_garden": None,
    "patch_bush": None, "patch_dry_grass_badlands": None, "patch_dry_grass_desert": None,
    "patch_firefly_bush_near_water": None, "patch_firefly_bush_near_water_swamp": None,
    "patch_firefly_bush_swamp": None, "patch_grass_meadow": "patch_grass_plain",
    "patch_leaf_litter": None, "trees_birch_and_oak_leaf_litter": "trees_birch_and_oak",
    "wildflowers_birch_forest": None, "wildflowers_meadow": None,
}


def compatible_layers(layers, available):
    result = []
    for layer in layers:
        converted = []
        for feature in layer:
            if feature not in available:
                replacement = SUBSTITUTIONS[feature.removeprefix("minecraft:")]
                if replacement is None:
                    continue
                feature = "minecraft:" + replacement
                assert feature in available, feature
            if feature not in converted:
                converted.append(feature)
        result.append(converted)
    return result


def has_ancestor(parents, node, ancestor):
    pending = [node]
    visited = set()
    while pending:
        node = pending.pop()
        if node == ancestor:
            return True
        if node not in visited:
            visited.add(node)
            pending.extend(parents[node])
    return False


def placement_ranks(vanilla, converted):
    # Minecraft combines all biome sequences into a graph. 1.21.11 reversed
    # some common decorations (e.g. pumpkins and cane). Enforce vanilla 1.21.1
    # ordering first, then include every compatible edge from the new biomes.
    graphs = defaultdict(lambda: defaultdict(set))
    for strict, source in [(True, vanilla), (False, converted)]:
        for layers in source:
            for step, layer in enumerate(layers):
                graph = graphs[step]
                for feature in layer:
                    graph[feature]
                for a, b in zip(layer, layer[1:]):
                    if strict or not has_ancestor(graph, a, b):
                        graph[b].add(a)
    return {step: {v: i for i, v in enumerate(TopologicalSorter({k: sorted(v) for k, v in graph.items()}).static_order())}
            for step, graph in graphs.items()}


def op(kind, path, value=None):
    result = {"op": kind, "path": path}
    if kind != "remove":
        result["value"] = value
    return result


def list_edits(path, before, after):
    edits = []
    # Back to front so indices still refer to the unmodified lower range.
    for kind, a, b, x, y in reversed(SequenceMatcher(None, before, after, autojunk=False).get_opcodes()):
        if kind != "equal":
            edits.extend(op("remove", f"{path}/{i}") for i in reversed(range(a, b)))
            edits.extend(op("add", f"{path}/{a}", value) for value in reversed(after[x:y]))
    return edits


def biome_edits(biome, layers, ranks, defaults):
    attributes = biome["attributes"]
    effects = dict(defaults)
    # 1.21.1 supports integer RGB, one ambient particle and one music entry.
    for key, value in biome["effects"].items():
        if key != "dry_foliage_color":
            effects[key] = value
    for key in ["fog_color", "sky_color", "water_fog_color"]:
        effects[key] = attributes.get("minecraft:visual/" + key, effects[key])
    for key, value in effects.copy().items():
        if isinstance(value, str) and value.startswith("#"):
            effects[key] = int(value[1:], 16)
    music = attributes.get("minecraft:audio/background_music", {}).get("default")
    if music:
        effects["music"] = dict(music, replace_current_music=False)
    elif "minecraft:audio/background_music" in attributes:
        effects.pop("music", None)
    particles = attributes.get("minecraft:visual/ambient_particles")
    if particles:
        effects["particle"] = {"options": particles[0]["particle"], "probability": particles[0]["probability"]}
    edits = [op("replace", "/effects", effects), op("replace", "/carvers", {"air": biome["carvers"]}),
             op("remove", "/attributes")]
    for step, layer in enumerate(layers):
        edits.extend(list_edits(f"/features/{step}", biome["features"][step], sorted(layer, key=ranks[step].__getitem__)))
    for group, spawns in biome["spawners"].items():
        for i in reversed(range(len(spawns))):
            if spawns[i]["type"] == "minecraft:parched":
                edits.append(op("remove", f"/spawners/{group}/{i}"))
    return edits


def build(jj, vanilla):
    biome_data = biomes(jj)
    legacy = biomes(vanilla)
    available = {"minecraft:" + n[len(FEATURES):-5] for archive in (jj, vanilla)
                 for n in archive.namelist() if n.startswith(FEATURES) and n.endswith(".json")}
    layers = {path: compatible_layers(b["features"], available) for path, b in biome_data.items()}
    ranks = placement_ranks((b["features"] for b in legacy.values()), layers.values())
    defaults = {"pale_garden": "dark_forest", "underground": "dripstone_caves", "underground_deep": "deep_dark",
                "molten_peaks": "stony_peaks", "molten_peaks_mild": "stony_peaks", "molten_peaks_frozen": "frozen_peaks"}
    result = {}
    for path, biome in biome_data.items():
        name = Path(path).stem
        baseline = legacy[BIOMES + defaults.get(name, name) + ".json"]["effects"]
        result[path] = biome_edits(biome, layers[path], ranks, baseline)

    dimension = ROOT + "dimension_type/overworld.json"
    original = load(jj, dimension)
    result[dimension] = [op("add", "/" + k, v) for k, v in load(vanilla, dimension).items() if k not in original]
    result[dimension].extend(op("remove", "/" + k) for k in ("attributes", "timelines"))
    noise = ROOT + "worldgen/noise_settings/overworld.json"
    router = load(jj, noise)["noise_router"]
    finder = router["preliminary_surface_level"]["argument"]
    assert finder["type"] == "minecraft:find_top_surface"
    density = finder["density"].copy()
    assert density["type"] == "minecraft:add" and density["argument1"] == -0.15
    # The 1.21.1 NoiseChunk compares initial density against 0.390625.
    # The new surface finder compares against zero and samples every 64 blocks.
    density["argument1"] += 0.390625
    result[noise] = [op("add", "/noise_router/initial_density_without_jaggedness", density),
                     op("remove", "/noise_router/preliminary_surface_level")]
    for name in ("frozen_delta_deepslate", "frozen_delta_tuff"):
        path = ROOT + "worldgen/configured_feature/" + name + ".json"
        assert load(jj, path)["config"]["contents"] == {"Name": "minecraft:ice", "Properties": {"level": "0"}}
        result[path] = [op("remove", "/config/contents/Properties")]
    return result


if __name__ == "__main__":
    source, vanilla_jar = map(Path, sys.argv[1:])
    if sha512(source.read_bytes()).hexdigest() != SOURCE_HASH:
        raise ValueError("Expected the official JJThunder 1.21.11 v0.9.0 archive")
    metadata = {"pack": {"pack_format": 48, "description": "Create Friends: JJThunder 0.9.0 compatibility for Minecraft 1.21.1"},
                "patched": {"format_version": 1}}
    with ZipFile(source) as jj, ZipFile(vanilla_jar) as vanilla:
        patches = build(jj, vanilla)
    entries = {"pack.mcmeta": metadata, **{name + ".patch": edits for name, edits in patches.items()}}
    with ZipFile(OVERLAY, "w") as archive:
        for name, item in sorted(entries.items()):
            archive.writestr(ZipInfo(name), json.dumps(item, ensure_ascii=False, indent=2) + "\n", compress_type=ZIP_DEFLATED)
    print(f"{len(patches)} compatibility patches in {OVERLAY.name}")
