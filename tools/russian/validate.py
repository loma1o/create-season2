"""Sanity checks for the packaged resources. With --source, compare to extracted English assets."""
from __future__ import annotations

import argparse
import json
from pathlib import Path
import re
import sys
import tomllib
import zipfile


HERE = Path(__file__).resolve().parent
RESOURCES = HERE / "resources"
MANIFEST = "META-INF/neoforge.mods.toml"
MIXINS = "friends_russian.mixins.json"
PACK = "resourcepacks/russian/"
NATIVE = re.compile(r"assets/([a-z0-9._-]+)/lang/ru_ru\.json")
PATCHOULI = re.compile(r"assets/([a-z0-9._-]+)/patchouli_books/[^/]+/ru_ru/(?:entries|categories)/.+\.json")
DIGEST = re.compile(r"[a-f0-9]{64}")
LOOKUPS = {"captions", "equipment", "advancements", "almanac", "notices", "notice-markers", "screens", "events"}
# This compares sequence as well as count. A change to an argument index or a manual line break is significant.
PROTECTED = re.compile(
    r"%%|%[A-Za-z_]{2,}%|%(?:\d+\$)?[-#+0,(<]*\d*(?:\.\d+)?[dsiufxX]|%\d+\$[a-zA-Z]"
    r"|\$\([^)\n]*\)|\$\{[^}\n]+\}|§[a-zA-Z0-9#]|\{\d+\}|\{key\.[\w.]+\}|<BR>|<PAGE>"
    r"|\x60[^\x60\n]+\x60|\\[ntr]|(?<![\w./])#?[a-z][a-z0-9_]{1,}:[a-z0-9_/.-]+"
    r"|(?<!\w)#[a-fA-F0-9]{6,8}\b|(?<!\w)@[aspre]\b|\bF\d{1,2}\b"
    r"|\]\((?:item|book|entry|recipe|tag|category)://[^)]+\)|\n"
    # Icons embedded in labels (including Create: Deepfried) live in Unicode private use ranges.
    r"|[\ue000-\uf8ff\U000f0000-\U000ffffd\U00100000-\U0010fffd]"
)


def require(ok, message):
    if not ok:
        raise ValueError(message)


def strict_pairs(pairs):
    result = {}
    for key, value in pairs:
        require(key not in result, f"Duplicate JSON key {key!r}")
        result[key] = value
    return result


def signature(text):
    # Book of Dragons annotations contain localizable prose after the colon.
    text = re.sub(r"\{(warn|good|faint):", r"{\1 ", text)
    return PROTECTED.findall(text)


CLAIM_HINT = "gui.xaero_pac_player_config_tooltip_playerConfig."
CLAIM_GROUP = CLAIM_HINT + "claims.protection.exceptions.groups."
# Create Deep Dark adds both entries to the list. Its English second line is a
# spacer, but the upstream Russian file repeats the title in English there.
ECHO_SPACER = "item.create_deep_dark.echo_upgrade_smithing_template.description_1"


def source_signature(key, text):
    # OPAC 0.34.1 resolves the sentinel "default" to spec.getComment(), outside en_us.
    # PlayerConfigExceptionDynamicOptionsLoader passes the group's contents as its only argument.
    if text == "default" and key.startswith(CLAIM_GROUP):
        return ["%1$s"]
    return signature(text)


def read_json(path):
    try:
        return json.loads(path.read_text("utf-8"), object_pairs_hook=strict_pairs)
    except ValueError as exc:
        raise ValueError(f"{path}: {exc}") from exc


def check_table(path, data):
    require(isinstance(data, dict) and data, f"Empty table {path}")
    for key, value in data.items():
        require(isinstance(value, str), f"Invalid value in {path} / {key}")
        require(not re.search(r"[\x00-\x08\x0b\x0c\x0e-\x1f\ufffd]", value), f"Bad character in {path} / {key}")
        require(not re.search(r"<think>|</think>|^\s*\d{3}\s*\|", value), f"Unexpected text in {path} / {key}")


def check(resources=RESOURCES, sources=()):
    language, languages, guides, shader_maps, books, lookups = {}, set(), {}, {}, [], {}
    files = sorted(path for path in resources.rglob("*") if path.is_file())
    metadata = tomllib.loads((resources / MANIFEST).read_text("utf-8"))
    require(metadata["mods"][0]["modId"] == "friends_russian", "Unexpected mod")
    for path in files:
        name = path.relative_to(resources).as_posix()
        if name == MANIFEST:
            continue
        data = read_json(path)
        if name == MIXINS:
            require(data.get("client") and not data.get("mixins") and not data.get("server"), "Client mixins only")
        elif name == PACK + "pack.mcmeta":
            require(data["pack"]["pack_format"] == 34, "Wrong client pack version")
            rules = data["filter"]["block"]
            require(len(rules) == 1 and rules[0] == {
                "namespace": "^(?:cmpackagecouriers|fintastic|mowziesmobs)$",
                "path": "^lang/ru_ru[.]json$",
            }, "Check the malformed upstream resources before changing filters")
        elif name.startswith(PACK):
            asset = name.removeprefix(PACK)
            if match := NATIVE.fullmatch(asset):
                check_table(path, data)
                languages.add(match[1])
                for key, text in data.items():
                    require(key not in language, f"Ambiguous language key {key}")
                    require(text or key == ECHO_SPACER, f"Empty translation {key}")
                    language[key] = text
            else:
                require(PATCHOULI.fullmatch(asset) and isinstance(data.get("name"), str),
                        f"Unexpected pack file {asset}")
                books.append(asset)
        elif name.startswith("friends/russian/") and path.suffix == ".json":
            check_table(path, data)
            parent = path.parent.name
            if parent == "guides":
                require(DIGEST.fullmatch(path.stem) and all(k.isdecimal() for k in data), name)
                guides[path.stem] = data
            elif parent == "shaders":
                require(DIGEST.fullmatch(path.stem), name)
                shader_maps[path.stem] = data
            else:
                require(parent == "russian" and path.stem in LOOKUPS, name)
                require(all(DIGEST.fullmatch(k) for k in data), f"Unknown literal in {name}")
                lookups[path.stem] = data
        else:
            raise ValueError(f"Unexpected resource {path}")
    require(lookups.keys() == LOOKUPS, "Missing literal tables")
    require(len(lookups["screens"]) >= 200 and all(v in language for v in lookups["screens"].values()),
            "Missing translations for screen labels")
    require("friends_russian.active" in language, "Missing RU activation marker")
    require(language.get(ECHO_SPACER) == "", "Echo template spacer must suppress the duplicate title")
    hints = {k: v for k, v in language.items() if k.startswith(CLAIM_HINT)}
    require(len(hints) == 98 and sum(k.startswith(CLAIM_GROUP) for k in hints) == 20,
            "Check OPAC option comments and argument lists")
    for key, hint in hints.items():
        require(len(hint) >= 20 and signature(hint) == source_signature(key, "default"),
                f"Check OPAC option tooltip: {key}")
    require(len(language) >= 52000 and len(languages) >= 340, "Catalog incomplete")
    require(len(books) == 20 and len(guides) == 7 and len(shader_maps) == 5,
            "Check Patchouli, Markdown and Iris input sets")
    require(all(any(k.startswith(prefix) for k in language)
                for prefix in ("block.chipped.", "ars_n_spells.book.", "botania.ponder.", "create.ponder.")),
            "Missing pack sections")
    require(language["block.create.copycat_step.tooltip.behaviour1"].count("_") == 14, "Create emphasis")
    require("minecraft:diamond" in language["book.modonomicon.demo.formatting.advanced.page1.text"], "Book link")
    require("/ans school show" in language["commands.ans.school.choose_entry"], "Command spelling")
    print(f"RU {len(language)} keys, {len(languages)} namespaces, {len(books)} book files, "
          f"{len(guides)} Markdown guides, {len(shader_maps)} Iris packs")
    if sources:
        upstream = {}
        for folder in sources:
            for path in sorted(folder.glob("assets/*/lang/en_us.json")):
                try:
                    upstream.update(json.loads(path.read_text("utf-8-sig")))
                except (TypeError, ValueError):
                    print(f"Unreadable source {path}", file=sys.stderr)
        shared = sorted(set(upstream) & language.keys())
        require(shared, "No overlapping English assets")
        errors = []
        for key in shared:
            orig, out = upstream[key], language[key]
            if not isinstance(orig, str):
                continue
            if source_signature(key, orig) != signature(out):
                errors.append(key)
            elif ".tooltip." in key and orig.count("_") != out.count("_"):
                errors.append(key)
        print(f"Compared {len(shared)} original keys, {len(errors)} mismatches")
        require(not errors, f"Review placeholders and markup: {errors[:30]}")
    return files


def verify_jar(artifact, files):
    with zipfile.ZipFile(artifact) as jar:
        require(not jar.testzip(), f"Broken ZIP {artifact}")
        require(len(jar.namelist()) == len(set(jar.namelist())), "Duplicate jar entry")
        for path in files:
            name = path.relative_to(RESOURCES).as_posix()
            require(jar.read(name) == path.read_bytes(), f"Resource out of date: {name}")
        require("friends/russian/Russian.class" in jar.namelist(), "No entry point")
        for name in read_json(RESOURCES / MIXINS)["client"]:
            require("friends/russian/mixin/" + name + ".class" in jar.namelist(), name)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, action="append", default=[], help="Extracted root containing assets/")
    parser.add_argument("--jar", type=Path)
    opt = parser.parse_args()
    outputs = check(sources=opt.source)
    if opt.jar:
        verify_jar(opt.jar, outputs)
