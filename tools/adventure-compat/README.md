# Adventure compatibility

This module accompanies the exact official pins in `locked.json`. It does not
redistribute modified third-party mods or obsolete Fragmentum classes.

`build.py` needs Python 3.11+, JDK 21, the existing pack's Java classpath, the
original Elixirum 0.2.2 JAR, and the original Fragmentum 0.0.13 JAR as a
**compile-only reference**. Pass those four paths as positional arguments;
`--jdk` can override the compiler directory. Neither original JAR is packaged.
The generated artifact contains only independently authored classes, metadata,
the generated coremod, and the MIT license. It does not start FML or Minecraft.

The coremod redirects the pinned Elixirum API references into our namespace.
Its other narrow hooks enforce the ingredient progression and shared native
Swords/More chest budget, retain native weapon cooldowns, route Occultism's
three weather jobs to AW, and skip Simply Tooltips UI initialization on a
dedicated server. AW ritual expiry is saved with the world; server game time
is used instead of the season/day clock.

`CoremodCheck.java` runs the actual NeoForge scripting engine and verifies
transformed instructions and stack flow. `RulesCheck.java` tests real pure
helpers (the old easing interface is a reference available only to this test).
`ConstraintsCheck.java` uses actual Maven/FML version semantics without
booting the loader. The combined Mixin and direct-link audit additionally use
test-only transformed fixtures; those fixtures are not published in the pack.

`verification.json` records the release checks and their limits. Config and
recipe data live in `test/defaultconfigs`, `test/config`, and the ordered
`friends_adventure_balance` Paxi pack. New-mod server defaults apply on first
load; they do not overwrite an existing world's already-created server config.
The player-facing release notes are [ADVENTURE-042-RU.txt](../../ADVENTURE-042-RU.txt).

Full FML startup, dedicated/client networking, UI, world generation and gameplay
remain owner acceptance tests. No Minecraft/server was launched during this work.
