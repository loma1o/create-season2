"""Check required local NeoForge dependencies in the actual Test JARs before publishing.

Run with Python 3.11+ from any directory. Only numeric internal versions are supported.
External mods and the full NeoForge resolver still need a launch test.
"""
import hashlib
import re
import tomllib
import zipfile
from pathlib import Path


def parts(text):
    if not re.fullmatch(r"\d+\.\d+\.\d+", text):
        raise ValueError(f"Unsupported internal version {text!r}")
    return tuple(map(int, text.split(".")))


def accepts(version, bounds):
    value = parts(version)
    if bounds.startswith("[") and bounds.endswith("]") and "," not in bounds:
        return value == parts(bounds[1:-1])
    if not bounds or bounds[0] not in "[(" or bounds[-1] not in "])":
        raise ValueError(f"Unsupported internal range {bounds!r}")
    lo, hi = bounds[1:-1].split(",")
    return ((not lo or parts(lo) < value or (bounds[0] == "[" and parts(lo) == value))
            and (not hi or value < parts(hi) or (bounds[-1] == "]" and value == parts(hi))))


def verify(root):
    test = root / "test"
    index = tomllib.loads((test / "index.toml").read_text("utf-8"))
    versions, required = {}, []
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
                if dep["modId"].startswith("friends_") and dep.get("type", "required") == "required":
                    required.append((name, dep["modId"], dep["versionRange"]))
    if not any((a, b) == ("friends_nature_compat", "friends_maritime_weather") for a, b, _ in required):
        raise ValueError("Missing Nature Compat dependency on Maritime Weather")
    for owner, target, bounds in required:
        if target not in versions or not accepts(versions[target], bounds):
            raise ValueError(f"{owner} requires {target} {bounds}, found {versions.get(target)}")
        print(f"{owner} accepts {target} {versions[target]} in {bounds}")


if __name__ == "__main__":
    verify(Path(__file__).resolve().parents[1])
