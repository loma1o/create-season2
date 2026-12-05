"""Prepare the pinned Season 2 Test data files from verified upstream downloads."""
from hashlib import sha512
import sys
import json
import tomllib
from pathlib import Path
from zipfile import ZipFile

work = Path(sys.argv[1])  # Modrinth version metadata and matching archives, named by slug.
repo = Path(__file__).resolve().parents[2]
test = repo / "test"
datapacks = test / "config/paxi/datapacks"
pack = datapacks / "season2_dimensions"
guide = repo / "tools/ore-guide"
jjthunder_trial = (datapacks / "jjthunder-to-the-max.pw.toml").is_file()


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    if not isinstance(value, str):
        value = json.dumps(value, ensure_ascii=False, indent=2) + "\n"
    path.write_text(value, encoding="utf-8", newline="\n")


def walk(value, path=""):
    yield path, value
    children = value.items() if isinstance(value, dict) else enumerate(value) if isinstance(value, list) else ()
    for key, child in children:
        yield from walk(child, f"{path}/{key}")


def replace(path, value):
    return {"op": "replace", "path": path, "value": value}


def patch(name, edits):
    # The season's ore bands and guide need an Overworld floor of -192 or lower.
    if jjthunder_trial and "/worldgen/placed_feature/" in name:
        return
    if not edits:
        raise ValueError(f"No edits for {name}")
    write(pack / (name + ".patch"), edits)


def source_file(name, label, directory, ext):
    metadata = json.loads((work / f"{name}.json").read_bytes())
    file = next(f for f in metadata["files"] if f["primary"])
    assert sha512((work / (name + ext)).read_bytes()).hexdigest() == file["hashes"]["sha512"]
    write(directory / (name.removesuffix("-mod") + ".pw.toml"),
          f'name = "{label}"\nfilename = "{file["filename"]}"\nside = "both"\n\n'
          f'[download]\nurl = "{file["url"]}"\nhash-format = "sha512"\nhash = "{file["hashes"]["sha512"]}"\n\n'
          f'[update.modrinth]\nmod-id = "{metadata["project_id"]}"\nversion = "{metadata["id"]}"\n')
    return file["filename"]


order = [source_file(name, label, datapacks, ".zip") for name, label in [
    ("amplified-nether", "Amplified Nether"), ("amplified-nether-height", "Amplified Nether Height"),
    ("northstar-mars-expansion", "Northstar Mars Expansion"), ("northstar-venus-expansion", "Northstar Venus Expansion")]]
source_file("patched", "Patched", test / "mods", ".jar")
source_file("nullscape-mod", "Nullscape", test / "mods", ".jar")
if jjthunder_trial:
    jjthunder_file = tomllib.loads((datapacks / "jjthunder-to-the-max.pw.toml").read_text(encoding="utf-8"))["filename"]
    geophilic_file = tomllib.loads((datapacks / "geophilic.pw.toml").read_text(encoding="utf-8"))["filename"]
    order = [geophilic_file, jjthunder_file, "season2_jjthunder_1211.zip", "season2_plants", *order]
else:
    geophilic_file = tomllib.loads((datapacks / "geophilic.pw.toml").read_text(encoding="utf-8"))["filename"]
    order = [geophilic_file, "season2_plants", *order]
    if (test / "mods/tectonic.pw.toml").is_file():
        order.extend(["season2_mountains", "season2_rivers"])
write(test / "config/paxi/datapack_load_order.json", {"loadOrder": [*order, pack.name]})
description = "Create Friends: Nether, End islands and planetary relief" if jjthunder_trial else "Create Friends: ore bands, End islands and planetary relief"
write(pack / "pack.mcmeta", {"pack": {"pack_format": 48, "description": description},
                            "patched": {"format_version": 1}})

# The height companion only raises the build ceiling. Move terrain, its upper slide and
# the climate gradient together so that the old Nether roof no longer divides new chunks.
nether = ZipFile(work / "amplified-nether.zip")
patch("data/minecraft/dimension_type/the_nether.json", [
    replace("/height", 384), replace("/logical_height", 384)])
patch("data/minecraft/worldgen/noise_settings/nether.json", [replace("/noise/height", 384)])
nether_density = "data/amplified_nether/worldgen/density_function/final_density.json"
roof_path, = [key for key, value in walk(json.loads(nether.read(nether_density))) if isinstance(value, dict)
             and value.get("from_y") == 200 and value.get("to_y") == 248]
patch(nether_density, [replace(roof_path+"/from_y", 328), replace(roof_path+"/to_y", 376)])
# Stretch the broad terrain profile about the lava sea (Y=32).
patch("data/amplified_nether/worldgen/density_function/climate/depth.json", [
    replace("/argument1/from_y", -112), replace("/argument1/to_y", 464)])
# WorldWeaver also supplies a separate amplified settings key for its BetterX preset.
# Use the same cavern density there; keep the preset's biome source and surface rules.
patch("data/wover/worldgen/noise_settings/amplified_nether.json", [
    replace("/noise/height", 384), replace("/noise_router/final_density", "amplified_nether:final_density")])

# Keep filters, vein sizes and replaceable-stone rules from each source mod.
ore_pages = {}
graph_bands = {}


def band(ore, feature, low, high, attempts, shape="trapezoid", rare=False):
    namespace, name = feature.split(":")
    height = {"type": "minecraft:" + shape, "min_inclusive": {"absolute": low}, "max_inclusive": {"absolute": high}}
    patch(f"data/{namespace}/worldgen/placed_feature/{name}.json", [
        replace("/placement/2/height", height), replace("/placement/0/" + ("chance" if rare else "count"), attempts)])
    ore_pages.setdefault(ore, []).append((low, high))
    # Large copper replaces small copper in its own biomes. The height distribution is identical.
    if feature != "minecraft:ore_copper_large":
        graph_bands.setdefault(ore, []).append((low, high, 1 / attempts if rare else attempts, shape))


band("iron", "minecraft:ore_iron_middle", -16, 80, 10)
# Split the existing 90 upper attempts between the original band and true mountains.
iron_upper = [(8, 80, 384), (1, 350, 650)]
patch("data/minecraft/worldgen/placed_feature/ore_iron_upper.json", [
    replace("/placement/2/height", {"type": "minecraft:weighted_list", "distribution": [
        {"weight": weight, "data": {"type": "minecraft:trapezoid", "min_inclusive": {"absolute": low}, "max_inclusive": {"absolute": high}}}
        for weight, low, high in iron_upper]})])
graph_bands["iron"].extend((low, high, 10 * weight, "trapezoid") for weight, low, high in iron_upper)
graph_bands["iron"].append((-192, 72, 10, "uniform"))
band("copper", "minecraft:ore_copper", -32, 96, 16)
band("copper", "minecraft:ore_copper_large", -32, 96, 16)
band("zinc", "create:zinc_ore", -32, 96, 8)
band("thorium", "create_new_age:thorium_ore", -16, 80, 2)
band("gold", "minecraft:ore_gold", -112, 16, 4)
graph_bands["gold"].append((-64, -48, 0.5, "uniform"))
band("redstone", "minecraft:ore_redstone", -112, 16, 4)
band("redstone", "minecraft:ore_redstone_lower", -191, -57, 4)
for ore, ns in [("diamond", "minecraft"), ("platinum", "createpropulsion")]:
    for suffix, low, high, attempts in [("_medium", -88, -8, 2), ("", -191, -45, 3),
                                         ("_buried", -191, -109, 3), ("_large", -191, -109, 9)]:
        band(ore, f"{ns}:ore_{ore}{suffix}", low, high, attempts, rare=suffix == "_large")

items = {
    "iron": ("minecraft", ["iron_ore", "deepslate_iron_ore", "raw_iron", "iron_ingot"]),
    "copper": ("minecraft", ["copper_ore", "deepslate_copper_ore", "raw_copper", "copper_ingot"]),
    "zinc": ("create", ["zinc_ore", "deepslate_zinc_ore", "raw_zinc", "zinc_ingot"]),
    "thorium": ("create_new_age", ["thorium_ore", "thorium"]),
    "gold": ("minecraft", ["gold_ore", "deepslate_gold_ore", "raw_gold", "gold_ingot"]),
    "redstone": ("minecraft", ["redstone_ore", "deepslate_redstone_ore", "redstone"]),
    "diamond": ("minecraft", ["diamond_ore", "deepslate_diamond_ore", "diamond"]),
    "platinum": ("createpropulsion", ["platinum_ore", "deepslate_platinum_ore", "raw_platinum", "platinum_ingot"])}
pages = []
for ore, (namespace, ids) in items.items():
    low, high = ore_pages[ore][0]
    center = (low + high) // 2
    lines = [f"РћСЃРЅРѕРІРЅРѕР№ РїРѕРёСЃРєРѕРІС‹Р№ РіРѕСЂРёР·РѕРЅС‚ Y={center}. Р‘Р°Р·РѕРІРѕРµ СЂР°СЃРїСЂРµРґРµР»РµРЅРёРµ {low}вЂ¦{high}, РїРёРє РІ СЃРµСЂРµРґРёРЅРµ."]
    if ore == "iron":
        lines.append("Р•СЃС‚СЊ РѕС‚РґРµР»СЊРЅС‹Рµ РіРѕСЂРЅС‹Рµ РїРѕР»РѕСЃС‹ Y=80вЂ¦384 Рё 350вЂ¦650. РќР° СЃР°РјС‹С… РІС‹СЃРѕРєРёС… РіРѕСЂР°С… РѕСЂРёРµРЅС‚РёСЂ Y=500.")
    if ore == "gold":
        lines.append("Р”РѕРїРѕР»РЅРёС‚РµР»СЊРЅРѕРµ Р·РѕР»РѕС‚Рѕ РІ Р±РµСЃРїР»РѕРґРЅС‹С… Р·РµРјР»СЏС… СЃРѕС…СЂР°РЅСЏРµС‚СЃСЏ.")
    if ore in ("redstone", "diamond", "platinum"):
        lo, hi = ore_pages[ore][-1]
        lines.append(f"Р”РѕРїРѕР»РЅРёС‚РµР»СЊРЅР°СЏ РіР»СѓР±РѕРєР°СЏ РїРѕР»РѕСЃР° Y={lo}вЂ¦{hi}, РјР°РєСЃРёРјСѓРј РїРѕРїС‹С‚РѕРє РѕРєРѕР»Рѕ Y={(lo+hi)//2}.")
    pages.append({"items": [namespace + ":" + i for i in ids], "text": " ".join(lines), "bands": graph_bands[ore]})
write(guide / "resources/ore-guide.json", pages)

big_islands = {"distance": 375.0, "scale": 250.0, "average_height": 0.546875, "height_variation": 0.078125,
               "coverage": 0.5, "contains_central_island": False}
write(test / "config/betterend/generator.json", {"generator": {"layers": {"big_islands": big_islands}}})
patch("data/nullscape/worldgen/density_function/base/continents.json", [replace("/argument/xz_scale", 0.2)])

# The explicit multinoise list in Nullscape's dimension stem otherwise has no BetterEnd entries.
# These outer climate slots have lower priority than the core Nullscape biomes.
z = ZipFile(work / "nullscape-mod.jar")
end_stem = "data/minecraft/dimension/the_end.json"
end_biomes = json.loads(z.read(end_stem))["generator"]["biome_source"]["biomes"]
highlands = next(e["parameters"] for e in end_biomes if e["biome"] == "minecraft:end_highlands")
biome_rows = [
    ["ice_starfield", "crystal_mountains", "painted_mountains", "waterfall_ponds", "megalake"],
    ["dust_wastelands", "shadow_forest", "chorus_forest", "lantern_woods", "megalake_grove"],
    ["dragon_graveyards", "blossoming_spires", "glowing_grasslands", "foggy_mushroomland", "umbrella_jungle"],
    ["dry_shrubland", "amber_land", "sulphur_springs", "flower_islets", "neon_oasis"]]
ops = []
for row, biomes in enumerate(biome_rows):
    for column, biome in enumerate(biomes):
        temp = round(-0.75 + row * 0.5, 2)
        humid = round(-0.8 + column * 0.4, 2)
        parameters = dict(highlands, temperature=[round(temp-.13, 2), round(temp+.13, 2)],
                          humidity=[round(humid-.10, 2), round(humid+.10, 2)], offset=0.496)
        ops.append({"op":"add","path":"/generator/biome_source/biomes/-",
                    "value":{"biome":"betterend:" + biome,"parameters":parameters}})
patch(end_stem, ops)

def density(name, value):
    write(pack / f"data/season2/worldgen/density_function/{name}.json", value)


def binary(kind, a, b):
    return {"type":"minecraft:"+kind, "argument1":a, "argument2":b}


def unary(kind, arg):
    return {"type":"minecraft:"+kind,"argument":arg}


def noise(kind, xz, y):
    return {"type":"minecraft:noise","noise":kind,"xz_scale":xz,"y_scale":y}


# Absolute Y remains valid for features and structures. Stretch only the surface slope about Y=64,
# and add a broad, low-frequency terrain component to both preliminary and final density.
macro = {"type":"minecraft:shifted_noise","noise":"minecraft:continentalness","xz_scale":0.2,"y_scale":0,
         "shift_x":"minecraft:shift_x","shift_y":0,"shift_z":"minecraft:shift_z"}
density("planet_continents", unary("flat_cache", macro))
stretch = (1 - 1 / 1.18) / 128
gradient = {"type":"minecraft:y_clamped_gradient","from_y":-64,"to_y":320,
            "from_value":round(-128*stretch,9),"to_value":round(256*stretch,9)}
density("planet_depth", binary("add","minecraft:overworld/depth",
        binary("add",gradient,binary("mul",0.17,"season2:planet_continents"))))
jagged = binary("mul","minecraft:overworld/jaggedness",unary("half_negative",noise("minecraft:jagged",1500,0)))
surface = binary("mul","minecraft:overworld/factor",binary("add","season2:planet_depth",jagged))
density("planet_sloped_cheese",unary("cache_once",binary("add","minecraft:overworld/base_3d_noise",
        binary("mul",4,unary("quarter_negative",surface)))))
remap = {"minecraft:overworld/depth":"season2:planet_depth","minecraft:overworld/sloped_cheese":"season2:planet_sloped_cheese",
         "minecraft:overworld/continents":"season2:planet_continents"}
for planet in ("mars","venus"):
    z = ZipFile(work / f"northstar-{planet}-expansion.zip")
    n = f"data/northstar/worldgen/noise_settings/{planet}.json"
    router = json.loads(z.read(n))["noise_router"]
    edits = [replace(key, remap[v]) for key, v in walk(router,"/noise_router") if isinstance(v,str) and v in remap]
    for field in ("temperature","vegetation"):
        if isinstance(router[field],dict) and router[field].get("xz_scale") == 0.25:
            edits.append(replace("/noise_router/"+field+"/xz_scale",0.2))
    patch(n, edits)
    if planet == "mars":
        for field in ("mars_canyon_carve","mars_volcano_spike"):
            n = f"data/northstar/worldgen/density_function/{field}.json"
            edits = [replace(k+"/xz_scale",round(v["xz_scale"]*.8,6)) for k,v in walk(json.loads(z.read(n)))
                     if isinstance(v,dict) and v.get("noise") in ("northstar:mars_canyons","northstar:mars_volcano_spots")]
            patch(n, edits)
    if planet == "venus":
        n = "data/venusislands/worldgen/configured_feature/sky_island.json"
        layers = json.loads(z.read(n))["config"]["layers"]
        patch(n, [replace("/config/layers/"+key, round(value*1.25,3)) for key,value in layers.items()])
