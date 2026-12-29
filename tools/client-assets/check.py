"""Check the Paxi overlay against the installed mods and Minecraft 1.21.1 client assets."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import struct
import tomllib
import zipfile

from build import assets, PACK, PIN


def check(mods, vanilla):
    files = assets()
    pin = tomllib.loads(PIN.read_text("utf-8"))
    assert pin["side"] == "client" and pin["filename"] == PACK.name
    assert pin["download"]["hash"] == hashlib.sha256(PACK.read_bytes()).hexdigest()
    with zipfile.ZipFile(PACK) as archive:
        assert archive.namelist() == sorted(files)
        assert all(json.loads(archive.read(k)) == v for k, v in files.items())

    source = {}
    for jar in [vanilla, *sorted(mods.glob("*.jar"))]:
        with zipfile.ZipFile(jar) as archive:
            for name in archive.namelist():
                if name.startswith("assets/") and name.count("/") >= 2 and not name.endswith("/"):
                    source[name] = jar

    def read(name):
        assert name in source, name
        with zipfile.ZipFile(source[name]) as archive:
            return archive.read(name)

    def exists(value, texture=False):
        mod, name = value.split(":")
        entry = f"assets/{mod}/" + (f"textures/{name}.png" if texture else f"models/{name}.json")
        assert entry in source, entry

    excluded = set()
    for rule in files["pack.mcmeta"]["filter"]["block"]:
        prefix = re.compile(rule["namespace"])
        pattern = re.compile(rule["path"])
        for entry in source:
            _, mod, path = entry.split("/", 2)
            if prefix.fullmatch(mod) and pattern.fullmatch(path):
                excluded.add(entry)
    excluded.remove("assets/mimicry/items/mimic_chest.json")
    assert len(excluded) == 15
    assert all(n.endswith(".invisible") and not read(n) for n in excluded)
    assert json.loads(read("assets/mimicry/models/item/mimic_chest.json"))["parent"] == "minecraft:item/chest"
    exists("minecraft:item/chest")
    for bird in ("crow", "hummingbird"):
        assert read(f"assets/ftblibrary/textures/faces/alexsmobs/{bird}.png")

    for name, value in files.items():
        if name.endswith(".patch"):
            original = json.loads(read(name.removesuffix(".patch")))
            assert len(value) % 2 == 0
            for test, action in zip(value[::2], value[1::2]):
                assert test["op"] == "test" and test["path"] == action["path"]
                actual = original
                for field in test["path"].split("/")[1:]:
                    actual = actual[int(field)] if isinstance(actual, list) else actual[field]
                assert actual == test["value"], name
                if action["op"] == "replace":
                    assert action["path"].startswith("/textures/")
                    exists(action["value"], texture=True)
                else:
                    assert action["op"] == "remove" and ("/model/cases/" in test["path"] or original.get("elements"))
        elif "/models/" in name:
            assert name not in source, f"Native model added upstream: {name}"
            exists(value["parent"])
            for texture in value.get("textures", {}).values():
                exists(texture, texture=True)
        elif "/blockstates/" in name:
            for variant in value["variants"].values():
                exists(variant["model"])
            if name in source:
                old = json.loads(read(name))
                assert old["variants"].items() <= value["variants"].items()
        elif name.endswith(".png.mcmeta") and "animation" in value:
            width, height = struct.unpack(">II", read(name.removesuffix(".mcmeta"))[16:24])
            assert height % width == 0
            count = height // width
            frames = value["animation"].get("frames", range(count))
            assert count > 1 and set(frames) == set(range(count)), name
        elif name.endswith("/sounds.json"):
            for alias, event in value.items():
                target = event["sounds"][0]
                mod, key = target["name"].split(":")
                assert target["type"] == "event" and key != alias
                if mod != "minecraft":
                    assert key in json.loads(read(f"assets/{mod}/sounds.json")), key
    print(f"Checked {len(files)} entries including {sum(n.endswith('.patch') for n in files)} guarded patches")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mods", type=Path)
    parser.add_argument("vanilla", type=Path, help="Vanilla client JAR or its -extra.jar with assets")
    options = parser.parse_args()
    check(options.mods, options.vanilla)
