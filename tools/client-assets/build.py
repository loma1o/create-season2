"""Build a client-only Paxi pack of resource references and tested JSON edits, without redistributing mod assets."""
import hashlib
import json
from pathlib import Path
import zipfile

ROOT = Path(__file__).resolve().parents[2]
NAME = "friends-client-assets-1.0.0.zip"
PACK = ROOT / "artifacts" / NAME
PIN = ROOT / "test/config/paxi/resourcepacks/friends-client-assets.pw.toml"


def assets():
    # FTB Library 2101.1.40 reads each obsolete zero-byte .invisible before
    # looking up its regular PNG / JSON or the same built-in fallback.
    block = [
        {"namespace": "^ftblibrary$", "path": "^textures/faces/(?:alexsmobs/(?:blobfish|bone_serpent_part|"
            "centipede_body|centipede_tail|cockroach|crow|fly|hummingbird|leafcutter_ant|lobster)|"
            "caverns_and_chasms/(?:cavefish|rat)|upgrade_aquatic/(?:lionfish|perch|pike))[.]invisible$"},
        # Modefite cannot parse the newer minecraft:special. Keep Mimicry's
        # normal 1.21.1 item model, which delegates to the vanilla chest renderer.
        {"namespace": "^mimicry$", "path": "^items/mimic_chest[.]json$"},
    ]
    files = {"pack.mcmeta": {
        "pack": {"pack_format": 34, "description": "Create Friends • Модели, значки и звуки"},
        "patched": {"format_version": 1},
        "filter": {"block": block},
    }}

    def patch(file, path, old, new=None):
        ops = files.setdefault("assets/" + file + ".json.patch", [])
        ops.append({"op": "test", "path": path, "value": old})
        ops.append({"op": "remove", "path": path} if new is None else
                   {"op": "replace", "path": path, "value": new})

    def texture(model, slot, old, new):
        mod, name = model.split(":")
        patch(f"{mod}/models/{name}", "/textures/" + slot, old, new)

    def model(location, parent, **textures):
        mod, name = location.split(":")
        value = {"parent": parent}
        if textures:
            value["textures"] = textures
        files[f"assets/{mod}/models/{name}.json"] = value

    # These are actual png names in Aces Spell Utils 1.2.7.5.
    for ring in ("affinity_ring_ritual", "affinity_ring_hydro"):
        texture("aces_spell_utils:item/" + ring, "layer0",
                "discerning_the_eldritch:item/" + ring, "aces_spell_utils:item/" + ring)
    texture("aces_spell_utils:item/scroll_ritual", "layer0",
            "aces_spell_utils:item/scroll_ritual", "aces_spell_utils:item/ritual_scroll")
    texture("cmpackagecouriers:item/cardboard_plane", "particle",
            "create:entity/cardboard_entity", "cmpackagecouriers:item/cardboard_placeholder")
    texture("supplementaries:special_models/plants/root", "vines",
            "quark:block/root", "minecraft:block/hanging_roots")
    for state in ("charged", "uncharged"):
        texture("createsprings:item/spring_launcher/spring_" + state, "particle",
                "create:cooper_casing", "create:block/copper_casing")

    # Model 4 uses organ_3 for the base and organ_whistle_4 for the whistle itself.
    for part in ("middle", "side"):
        for size in ("small", "medium", "large"):
            texture(f"createbionics:item/whistle_base_{part}_{size}4", "particle",
                    "createbionics:item/entity/organ/organ_4", "createbionics:item/entity/organ/organ_3")
    texture("createbionics:item/matchbox_preview_torch", "particle",
            "block/preview_torch", "createbionics:item/entity/matchbox/preview_torch")
    for i in (1, 2, 3):
        prefix = "createbionics:item/entity/matchbox/matchbox_glow"
        old = prefix.replace(":", ".") if i == 1 else prefix
        for slot in (["1"] if i == 1 else ["1", "particle"]):
            texture(f"createbionics:item/matchbox_item_glow{i}", slot, old + str(i), prefix + "_" + str(i))
    for part in ("chest", "tail1", "head"):
        base = f"createbionics:item/anole_item_{part}"
        layer = "createbionics:item/entity/anole/anole_7"
        model(base + "_7", base, **{"0": layer, "particle": layer})

    model("createcasing:block/shaft/andesite", "create:block/shaft")
    model("bits_n_bobs:block/chain_pulley/chain_rope_half_magnet",
          "bits_n_bobs:block/chain_pulley/chain_pulley_magnet_chain_half")
    model("irons_spellbooks:item/template_open_spell_book_model",
          "irons_spellbooks:item/template_spell_book_model_open")
    # Requests omit the item/ prefix. Keep vanilla item models and predicates intact.
    for frame in range(32):
        name = "compass" if frame == 16 else f"compass_{frame:02d}"
        model("minecraft:" + name, "minecraft:item/" + name)

    # These models contain their complete geometry and texture variables.
    # An unqualified Blockbench parent wrongly asks for a missing Minecraft model.
    for name in ("lifestealerskull", "rotteninfernalpumpkin", "tombstoned4rkdevilx",
                 "tombstonedarktitan", "tombstonederivas", "tombstonedling", "tombstoneeuthymia",
                 "tombstonefubukibanzai", "tombstonememesus", "tombstoneorion", "tombstonerotborne"):
        patch("born_in_chaos_v1/models/custom/" + name, "/parent", name)
    # This 1.21.4-only trim isn't in the legacy model's ten entries.
    patch("friendsandfoes/items/wildfire_crown", "/model/cases/10", {
        "when": "minecraft:resin", "model": {"type": "minecraft:model",
            "model": "friendsandfoes:item/wildfire_crown_resin_trim"}})

    # Coffee and cassava mature at age 3 but inherit AGE_7. Supply the
    # same mature geometry for the extra legal block states.
    for crop in ("coffee", "cassava"):
        files[f"assets/createcafe/blockstates/{crop}_crop.json"] = {
            "variants": {f"age={i}": {"model": f"createcafe:block/{crop}_stage{min(3,i)}"}
                         for i in range(8)}}
    files["assets/ars_additions/blockstates/warp_nexus.json"] = {
        "variants": {"": {"model": "ars_additions:block/warp_nexus"}}}

    # Keep frame timing and the original intro hold. No new texture pixels.
    for panel in ("ceiling_nostromo", "nostromo"):
        files[f"assets/dashpanels/textures/block/{panel}.png.mcmeta"] = {
            "animation": {"frametime": 6, "interpolate": True}}
    files["assets/simplymore/textures/item/uniques/glimmerstep/shimmer.png.mcmeta"] = {
        "animation": {"frametime": 2, "frames": [0] * 40 + list(range(1, 10))}}
    for name in ("ars_additions/textures/item/undying_charm", "born_in_chaos_v1/textures/particle/dimanim"):
        files["assets/" + name + ".png.mcmeta"] = {}

    def event(name):
        return {"sounds": [{"type": "event", "name": name}]}

    files["assets/cataclysm/sounds.json"] = {"ignisshieldbreak": event("cataclysm:ignis_shield_break")}
    files["assets/galosphere/sounds.json"] = {
        **{"block.lichen_cordyceps_bulb." + key: event("galosphere:block.lichen_cordyceps." + key)
           for key in ("break", "fall", "step", "place", "hit")},
        "entity.spectre.bottle.fill": event("minecraft:item.bottle.fill"),
        "entity.spectre.bottle.empty": event("minecraft:item.bottle.empty"),
    }
    return files


def build():
    files = assets()
    with zipfile.ZipFile(PACK, "w") as archive:
        for name, value in sorted(files.items()):
            info = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0))
            archive.writestr(info, json.dumps(value, ensure_ascii=False, indent=2) + "\n",
                             compress_type=zipfile.ZIP_DEFLATED)
    digest = hashlib.sha256(PACK.read_bytes()).hexdigest()
    PIN.write_text(f"""name = "Create Friends Client Assets"
filename = "{NAME}"
side = "client"

[download]
url = "https://loma1o.github.io/create-season2/artifacts/{NAME}"
hash-format = "sha256"
hash = "{digest}"
""", encoding="utf-8", newline="\n")
    print(NAME, len(files), digest)


if __name__ == "__main__":
    build()
