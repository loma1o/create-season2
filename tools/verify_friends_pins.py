"""Check local mod dependencies against the actual Test JARs and pack.toml.

Run with Python 3.11+ from any directory. Only numeric versions and single ranges
used by this project's mods are supported. Third-party mods still need a launch test.
"""
import hashlib
import re
import tomllib
import zipfile
from pathlib import Path


def parts(text):
    if not re.fullmatch(r"[0-9]+(?:\.[0-9]+){0,2}", text):
        raise ValueError(f"Unsupported numeric version {text!r}")
    numbers = tuple(map(int, text.split(".")))
    # The NeoForge upper bound 21.2 compares equal to 21.2.0.
    return numbers + (0,) * (3 - len(numbers))


def accepts(version, bounds):
    value = parts(version)
    if bounds.startswith("[") and bounds.endswith("]") and "," not in bounds:
        return value == parts(bounds[1:-1].strip())
    if bounds.count(",") != 1 or bounds[0] not in "[(" or bounds[-1] not in "])":
        raise ValueError(f"Unsupported numeric range {bounds!r}")
    lo, hi = (parts(x.strip()) if x.strip() else None for x in bounds[1:-1].split(","))
    if lo is not None and hi is not None:
        if lo > hi or (lo == hi and (bounds[0], bounds[-1]) != ("[", "]")):
            raise ValueError(f"Reversed or empty version range {bounds!r}")
    return ((lo is None or lo < value or (bounds[0] == "[" and lo == value))
            and (hi is None or value < hi or (bounds[-1] == "]" and value == hi)))


def verify(root):
    test = root / "test"
    index = tomllib.loads((test / "index.toml").read_text("utf-8"))
    platform = tomllib.loads((test / "pack.toml").read_text("utf-8"))["versions"]
    versions = {name: platform[name] for name in ("minecraft", "neoforge")}
    required = []
    for row in index["files"]:
        if not (row.get("metafile") and row["file"].startswith("mods/friends-")):
            continue
        data = (test / row["file"]).read_bytes()
        if hashlib.new(row.get("hash-format", index["hash-format"]), data).hexdigest() != row["hash"]:
            raise ValueError(f"Stale index for {row['file']}")
        pin = tomllib.loads(data.decode("utf-8"))
        if not pin["filename"].startswith("friends-"):  # friends-and-foes is a third-party mod.
            continue
        path = root / "artifacts" / pin["filename"]
        download = pin["download"]
        if hashlib.new(download["hash-format"], path.read_bytes()).hexdigest() != download["hash"]:
            raise ValueError(f"Stale artifact hash for {path.name}")
        with zipfile.ZipFile(path) as jar:
            meta = tomllib.loads(jar.read("META-INF/neoforge.mods.toml").decode("utf-8"))
        for mod in meta["mods"]:
            name = mod["modId"]
            if name in versions:
                raise ValueError(f"Duplicate mod {name}")
            versions[name] = mod["version"]
            for dep in meta.get("dependencies", {}).get(name, []):
                target = dep["modId"]
                if target.startswith("friends_") or target in ("minecraft", "neoforge"):
                    if dep.get("type", "required").lower() == "required":
                        required.append((name, target, dep["versionRange"]))
    if not any((a, b) == ("friends_nature_compat", "friends_maritime_weather") for a, b, _ in required):
        raise ValueError("Missing Nature Compat dependency on Maritime Weather")
    for owner, target, bounds in required:
        try:
            compatible = target in versions and accepts(versions[target], bounds)
        except ValueError as exc:
            raise ValueError(f"{owner} declares invalid {target} dependency: {exc}") from exc
        if not compatible:
            raise ValueError(f"{owner} requires {target} {bounds}, found {versions.get(target)}")
        print(f"{owner} accepts {target} {versions[target]} in {bounds}")


if __name__ == "__main__":
    verify(Path(__file__).resolve().parents[1])
