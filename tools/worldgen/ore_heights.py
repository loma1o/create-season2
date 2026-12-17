"""Generate the ore placements and matching JEI data for the Create Friends 1024 preset."""
import json
from pathlib import Path


REPO = Path(__file__).resolve().parents[2]
DATA = REPO / "test/config/paxi/datapacks/season2_dimensions/data"
GUIDE = REPO / "tools/ore-guide/resources/ore-guide.json"


def write(file, value):
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_bytes((json.dumps(value, ensure_ascii=False, indent=2) + "\n").encode())


def height(kind, lo, hi):
    return {"type": "minecraft:" + kind, "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}


def place(identifier, edits):
    ns, name = identifier.split(":")
    write(DATA / ns / "worldgen/placed_feature" / (name + ".json.patch"),
          [{"op": "replace", "path": key, "value": val} for key, val in edits])


def span(identifier, index, distribution):
    place(identifier, [(f"/placement/{index}/height", distribution)])


def generate():
    bands = {}

    def band(ore, identifier, lo, hi, count, kind="trapezoid", weight=1, rare=False, record=True):
        place(identifier, [("/placement/2/height", height(kind, lo, hi)),
                           ("/placement/0/" + ("chance" if rare else "count"), count)])
        if record:
            bands.setdefault(ore, []).append([lo, hi, weight / count if rare else weight * count, kind])

    # Halfway between 0.6.46 and 0.6.49 at every Y.
    place("minecraft:ore_iron_small", [
        ("/placement/0/count", 15),
        ("/placement/2/height", {"type": "minecraft:weighted_list", "distribution": [
            {"weight": 20, "data": height("uniform", -256, 160)},
            {"weight": 3, "data": height("uniform", -256, 255)},
            {"weight": 7, "data": height("uniform", -256, 64)}]})])
    bands["iron"] = [[-256, 160, 10, "uniform"], [-256, 255, 1.5, "uniform"], [-256, 64, 3.5, "uniform"]]
    place("minecraft:ore_iron_middle", [
        ("/placement/2/height", height("trapezoid", 16, 176)),
        ("/placement/0/count", {"type": "minecraft:uniform", "min_inclusive": 10, "max_inclusive": 11})])
    bands["iron"].append([16, 176, 10.5, "trapezoid"])
    iron_upper = [(8, 128, 520), (1, 480, 928)]
    span("minecraft:ore_iron_upper", 2, {"type": "minecraft:weighted_list", "distribution": [
        {"weight": w, "data": height("trapezoid", lo, hi)} for w, lo, hi in iron_upper]})
    bands["iron"].extend([lo, hi, 10*w, "trapezoid"] for w, lo, hi in iron_upper)
    band("copper", "minecraft:ore_copper", 0, 208, 16)
    band("copper", "minecraft:ore_copper_large", 0, 208, 16, record=False)
    band("zinc", "create:zinc_ore", 0, 208, 8)
    band("thorium", "create_new_age:thorium_ore", 16, 176, 2)
    band("coal", "minecraft:ore_coal_lower", 48, 288, 20)
    band("coal", "minecraft:ore_coal_upper", 192, 800, 30, "uniform")
    band("emerald", "minecraft:ore_emerald", 112, 528, 100)
    band("lapis", "minecraft:ore_lapis", -112, 16, 2)
    band("lapis", "minecraft:ore_lapis_buried", -248, 80, 4, "uniform")
    band("gold", "minecraft:ore_gold", -152, 48, 4)
    span("minecraft:ore_gold_lower", 2, height("uniform", -248, -153))
    # Caverns & Chasms removes both vanilla base placements. Change the
    # replacement selectors, preserving their warm/cold silver ratios.
    cc = "caverns_and_chasms:ore_"
    for selector in ("gold_buried_with_silver", "silver_buried_with_gold"):
        span(cc + selector, 2, height("trapezoid", -152, 48))
    span(cc + "gold_and_silver_lower", 2, height("uniform", -248, -153))
    bands["gold"] = [[-152, 48, 3.2, "trapezoid"], [-248, -153, 0.25, "uniform"]]
    # Keep seven rolls. Each chooses a band independently.
    span("irons_spellbooks:ore_mithril_placement", 2, {
        "type": "minecraft:weighted_list", "distribution": [
            {"weight": 4, "data": height("uniform", -63, -38)},
            {"weight": 3, "data": height("uniform", -232, -128)}]})
    bands["mithril"] = [[-63, -38, 4, "uniform"], [-232, -128, 3, "uniform"]]
    band("redstone", "minecraft:ore_redstone", -152, 32, 4)
    band("redstone", "minecraft:ore_redstone_lower", -248, -64, 4)
    for ore, ns in [("diamond", "minecraft"), ("platinum", "createpropulsion")]:
        for suffix, lo, hi, count in [("_medium", -128, -16, 2), ("", -256, -64, 3),
                                       ("_buried", -256, -129, 3), ("_large", -256, -129, 9)]:
            band(ore, f"{ns}:ore_{ore}{suffix}", lo, hi, count,
                 kind="uniform", rare=suffix == "_large")

    # Biome-specific placements retain their original attempt counts.
    span("minecraft:ore_gold_extra", 2, height("uniform", 112, 416))
    span("quark:ore_lapis_extra", 2, height("uniform", -128, 0))
    span("create:striated_ores_overworld", 2, height("uniform", -48, 152))
    span("upgrade_aquatic:ore_ammonite", 2, height("uniform", -96, 154))
    span("supplementaries:shore_barnacles", 1, height("uniform", 141, 144))

    span("arts_and_crafts:chalk_patch", 2, height("uniform", 64, 336))
    span("arts_and_crafts:shore_chalk_patch", 2, height("uniform", -80, 264))

    # Keep the original Nether layer common and add a smaller band in the new caverns.
    for feature, index, lower, upper in [
        ("create:striated_ores_nether", 2, (40, 90), (128, 304)),
        ("ecologics:ore_vein_nether_gold", 0, (4, 96), (112, 320)),
    ]:
        span(feature, index, {"type": "minecraft:weighted_list", "distribution": [
            {"weight": 3, "data": height("uniform", *lower)},
            {"weight": 1, "data": height("uniform", *upper)},
        ]})

    # Northstar uses a separate rock registry and a floor of -64 on all four surfaces.
    # Round the original mean number of in-bounds attempts after clipping each triangle.
    # This avoids multiplying the yield of tungsten by moving failed rolls into rock.
    for name, old_count, upper in [
        ("mars_ore_diamond", 4, 80), ("venus_ore_diamond", 7, 80), ("mercury_ore_diamond", 6, 80),
        ("mercury_ore_tungsten", 50, 60), ("mercury_ore_tungsten_buried", 50, 50),
        ("mercury_ore_tungsten_small", 10, 110),
    ]:
        half = (upper + 80) // 2
        total = (half + 1) * (upper + 80 - half + 1)
        valid = sum(1 + min(y + 80, upper - y) for y in range(upper + 1))
        count = {"mars_ore_diamond": 4, "venus_ore_diamond": 6, "mercury_ore_diamond": 5}.get(name, round(old_count * valid / total))
        place("northstar:" + name, [("/placement/2/height/min_inclusive", {"above_bottom": 0}),
                                    ("/placement/0/count", count)])
    place("northstar:mars_ore_iron_small", [("/placement/2/height/max_inclusive", {"absolute": 319}), ("/placement/0/count", 24)])
    place("northstar:moon_ore_titanium", [("/placement/0/count", 8)])
    place("northstar:moon_ore_diamond", [("/placement/0/count", 5)])
    place("northstar:mars_ore_titanium", [("/placement/0/count", 7)])
    place("northstar:mars_ore_copper_large", [("/placement/0/count", 19)])
    place("northstar:mars_ore_copper", [("/placement/0/count", 22)])
    place("northstar:mars_ore_iron_large", [("/placement/0/count", 12)])
    place("northstar:mars_ore_iron", [("/placement/0/count", 22)])
    place("northstar:mercury_ore_titanium", [("/placement/0/count", 5)])
    place("northstar:mercury_ore_gold", [("/placement/0/count", 10)])
    place("venusislands:venus_ancient_debris", [("/placement/0/count", 3)])

    bands["sky"] = [[-232, -184, 1/4, "uniform"]]
    items = {
        "sky": ("overworld_netherite_ore", ["deepslate_ancient_debris_ore", "ancientdebrispiece", "large_ancient_shard"]),
        "iron": ("minecraft", ["iron_ore", "deepslate_iron_ore", "raw_iron", "iron_ingot"]),
        "copper": ("minecraft", ["copper_ore", "deepslate_copper_ore", "raw_copper", "copper_ingot"]),
        "coal": ("minecraft", ["coal_ore", "deepslate_coal_ore", "coal"]),
        "emerald": ("minecraft", ["emerald_ore", "deepslate_emerald_ore", "emerald"]),
        "lapis": ("minecraft", ["lapis_ore", "deepslate_lapis_ore", "lapis_lazuli"]),
        "zinc": ("create", ["zinc_ore", "deepslate_zinc_ore", "raw_zinc"]),
        "thorium": ("create_new_age", ["thorium_ore"]),
        "gold": ("minecraft", ["gold_ore", "deepslate_gold_ore", "raw_gold", "gold_ingot"]),
        "redstone": ("minecraft", ["redstone_ore", "deepslate_redstone_ore", "redstone"]),
        "diamond": ("minecraft", ["diamond_ore", "deepslate_diamond_ore", "diamond"]),
        "mithril": ("irons_spellbooks", ["mithril_ore", "deepslate_mithril_ore", "raw_mithril", "mithril_scrap", "mithril_ingot"]),
        "platinum": ("createpropulsion", ["platinum_ore", "deepslate_platinum_ore", "raw_platinum", "platinum_ingot"])}
    pages = []
    for ore, (ns, names) in items.items():
        rows = bands[ore]
        lo = min(b[0] for b in rows)
        hi = max(b[1] for b in rows)
        chances = [0.0] * (hi-lo+1)
        for low, high, attempts, shape in rows:
            half = (high-low)//2
            pairs = (half+1)*(high-low-half+1)
            for y in range(low, high+1):
                prob = 1/(high-low+1) if shape == "uniform" else (1+min(y-low, high-y))/pairs
                chances[y-lo] += attempts*prob
        peak = lo + chances.index(max(chances))
        text = f"Y {lo}…{hi} · пик {peak}"
        if ore == "sky":
            text = "Y −232…−184 · в среднем 1 проба на 4 чанка"
        elif ore == "gold":
            text = f"Y −248…48 · пик {peak} в обычных биомах\nВ холодных больше серебра. Бесплодные земли · ещё Y 112…416"
        elif ore in ("diamond", "platinum"):
            text = "Y −256…−16 · ровный слой −256…−129\nНа открытых стенах ещё 2 пробы на чанк от −256 до −120"
        elif ore == "mithril":
            text = "Y −63…−38 и −232…−128 · 4:3 в среднем\nСтены −224…−160 · ещё 1 проба на 4 чанка"
        pages.append({"items": [ns+":"+n for n in names], "text": text, "bands": rows})
    write(GUIDE, pages)


if __name__ == "__main__":
    generate()
