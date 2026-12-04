"""Build a Patched overlay for the official JJThunder 0.9.0 ZIP and MC 1.21.1 data.

Usage: python jjthunder_1211.py JJThunder.zip client-1.21.1-extra.jar atmospheric.jar autumnity.jar geophilic.zip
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


# Split a parent climate cell at an interior threshold. Both halves keep the
# original height, river and cave constraints; neither competes with the other.
DISTRICTS = {
    "plains": ("humidity", -0.36, "atmospheric:aspen_parkland"),
    "sunflower_plains": ("humidity", -0.43, "autumnity:pumpkin_fields"),
    "old_growth_birch_forest": ("humidity", -0.48, "autumnity:maple_forest"),
    "forest": ("temperature", 0.06, "atmospheric:laurel_forest"),
    "dark_forest": ("humidity", 0.55, "atmospheric:grimwoods"),
    "grove": ("temperature", -0.52, "atmospheric:kousa_jungle"),
    "snowy_plains": ("humidity", 0.18, "atmospheric:snowy_scrubland"),
    "jungle": ("humidity", 0.36, "atmospheric:rainforest"),
    "bamboo_jungle": ("humidity", 0.44, "atmospheric:sparse_rainforest"),
    "mangrove_swamp": ("humidity", 0.55, "atmospheric:rainforest_basin"),
    "swamp": ("temperature", 0.09, "atmospheric:sparse_rainforest_basin"),
    "savanna": ("humidity", -0.40, "atmospheric:scrubland"),
    "savanna_plateau": ("humidity", -0.48, "atmospheric:spiny_thicket"),
    "desert": ("humidity", 0.10, "atmospheric:flourishing_dunes"),
    "badlands": ("humidity", -0.13, "atmospheric:dunes"),
    "eroded_badlands": ("humidity", 0.24, "atmospheric:rocky_dunes"),
    "wooded_badlands": ("humidity", 0.45, "atmospheric:petrified_dunes"),
    "taiga": ("temperature", -0.30, "atmospheric:hot_springs"),
}


def district_edits(jj):
    dimension = ROOT + "dimension/overworld.json"
    entries = load(jj, dimension)["generator"]["biome_source"]["biomes"]
    edits = []
    for i, entry in enumerate(entries):
        name = entry["biome"].removeprefix("minecraft:")
        if name not in DISTRICTS:
            continue
        axis, split, biome = DISTRICTS[name]
        params = entry["parameters"]
        low, high = params[axis]
        assert low < split < high
        path = "/generator/biome_source/biomes"
        edits.append(op("replace", f"{path}/{i}/parameters/{axis}", [low, split]))
        edits.append(op("add", path + "/-", {"biome": biome, "parameters": {**params, axis: [split, high]}}))
    assert len(edits) == 2 * len(DISTRICTS)
    return dimension, edits


def surface_edits(rule, path="/surface_rule"):
    edits = []
    if isinstance(rule, dict):
        for parent, (_, _, biome) in DISTRICTS.items():
            if "minecraft:" + parent in rule.get("biome_is", []):
                edits.append(op("add", path + "/biome_is/-", biome))
        children = rule.items()
    elif isinstance(rule, list):
        children = enumerate(rule)
    else:
        return []
    for key, child in children:
        edits.extend(surface_edits(child, f"{path}/{key}"))
    return edits


def deepen_oceans(jj, result):
    root = ROOT + "worldgen/density_function/"
    path = root + "new_surface/height/processed.json"
    original = load(jj, path)
    height = original["argument"]
    assert original["type"] == "minecraft:flat_cache" and height == "minecraft:new_surface/height/unprocessed/hollowed"
    gradient = load(jj, root + "baseline/overworld/horizontal.json")
    assert (gradient["from_y"], gradient["to_y"], gradient["from_value"], gradient["to_value"]) == (-64, 2032, 1, -1)
    # The zero-density reference surface is Y = 984 + 1048 * height.
    # Identity tangents on the ends preserve the shelf and the old bottom seal.
    def point(x, y, slope):
        return {"location": x, "value": y, "derivative": slope}

    profile = [(-55, -55, 1), (-32, -47, 0.25), (0, -40, 0.4), (25, -20, 1.4), (48, 48, 1)]
    basin = {"coordinate": height, "points": [
        point((x - 984) / 1048, (y - 984) / 1048, slope) for x, y, slope in profile]}
    unchanged = {"coordinate": height, "points": [point(0, 0, 1)]}
    coast = {"type": "minecraft:abs", "argument": "minecraft:determiner/overworld/smart"}
    result[path] = [op("replace", "/argument", {"type": "minecraft:spline", "spline": {
        "coordinate": coast, "points": [point(0.5, unchanged, 0), point(0.6, basin, 0)]}})]


def forest_details(jj, vanilla, geo, result):
    # Geophilic loads before JJThunder as a source of registered forest features.
    # Restore native 1.21.1 biomes where JJThunder supplies no replacement.
    overlays = load(geo, "pack.mcmeta")["overlays"]["entries"]
    roots = [""] + [entry["directory"] + "/" for entry in overlays
                    if entry["formats"][0] <= 48 <= entry["formats"][1]]
    resources = {name[len(root):]: name for root in roots for name in geo.namelist()
                 if name.startswith(root + "data/") and name.endswith(".json")}
    for path, external in resources.items():
        if path.startswith(BIOMES) and path not in jj.namelist():
            native = load(vanilla, path)
            lower = load(geo, external)
            assert native.keys() == lower.keys()
            result[path] = [op("replace", "/" + key, value) for key, value in native.items()
                            if value != lower[key]]
    for biome, features in {"birch_forest": ["forest/birch/logs", "forest/rocks"],
                            "taiga": ["taiga/logs", "taiga/rocks"]}.items():
        path = BIOMES + biome + ".json"
        for feature in features:
            assert "data/geophilic/worldgen/placed_feature/" + feature + ".json" in resources
            result[path].append(op("add", "/features/9/-", "geophilic:" + feature))


def build(jj, vanilla, mod_biomes, geo):
    biome_data = biomes(jj)
    legacy = biomes(vanilla)
    available = {"minecraft:" + n[len(FEATURES):-5] for archive in (jj, vanilla)
                 for n in archive.namelist() if n.startswith(FEATURES) and n.endswith(".json")}
    layers = {path: compatible_layers(b["features"], available) for path, b in biome_data.items()}
    ranks = placement_ranks((b["features"] for b in legacy.values()),
                            [*(b["features"] for b in mod_biomes.values()), *layers.values()])
    defaults = {"pale_garden": "dark_forest", "underground": "dripstone_caves", "underground_deep": "deep_dark",
                "molten_peaks": "stony_peaks", "molten_peaks_mild": "stony_peaks", "molten_peaks_frozen": "frozen_peaks"}
    result = {}
    for path, biome in mod_biomes.items():
        edits = []
        for step, layer in enumerate(biome["features"]):
            edits.extend(list_edits(f"/features/{step}", layer, sorted(layer, key=ranks[step].__getitem__)))
        if edits:
            result[path] = edits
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
    result[noise].extend(surface_edits(load(jj, noise)["surface_rule"]))
    dimension_path, edits = district_edits(jj)
    result[dimension_path] = edits
    deepen_oceans(jj, result)
    forest_details(jj, vanilla, geo, result)
    for name in ("frozen_delta_deepslate", "frozen_delta_tuff"):
        path = ROOT + "worldgen/configured_feature/" + name + ".json"
        assert load(jj, path)["config"]["contents"] == {"Name": "minecraft:ice", "Properties": {"level": "0"}}
        result[path] = [op("remove", "/config/contents/Properties")]
    return result


if __name__ == "__main__":
    source, vanilla_jar, atmospheric, autumnity, geophilic = map(Path, sys.argv[1:])
    if sha512(source.read_bytes()).hexdigest() != SOURCE_HASH:
        raise ValueError("Expected the official JJThunder 1.21.11 v0.9.0 archive")
    metadata = {"pack": {"pack_format": 48, "description": "Create Friends: JJThunder 0.9.0 compatibility for Minecraft 1.21.1"},
                "patched": {"format_version": 1}}
    mod_biomes = {}
    for mod, jar in [("atmospheric", atmospheric), ("autumnity", autumnity)]:
        with ZipFile(jar) as archive:
            for _, _, biome in DISTRICTS.values():
                namespace, name = biome.split(":")
                if namespace == mod:
                    path = f"data/{mod}/worldgen/biome/{name}.json"
                    mod_biomes[path] = load(archive, path)
    with ZipFile(source) as jj, ZipFile(vanilla_jar) as vanilla, ZipFile(geophilic) as geo:
        patches = build(jj, vanilla, mod_biomes, geo)
    entries = {"pack.mcmeta": metadata, **{name + ".patch": edits for name, edits in patches.items()}}
    with ZipFile(OVERLAY, "w") as archive:
        for name, item in sorted(entries.items()):
            archive.writestr(ZipInfo(name), json.dumps(item, ensure_ascii=False, indent=2) + "\n", compress_type=ZIP_DEFLATED)
    print(f"{len(patches)} compatibility patches in {OVERLAY.name}")
