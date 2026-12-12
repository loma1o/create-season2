# Book of Dragons integration

Official original JARs are downloaded by packwiz on both sides. `locked.json`
records exact SHA256/SHA512 and release identities. No library upgrades or
modified third-party JARs are distributed.

Since Test0.4.5 `test/config/bookofdragons-common.toml` enables all three native
capabilities together with the required [player-control adapter](../dragon-control/README.md);
omitted settings retain native defaults. The original constructor registers
COMMON with this exact filename. COMMON is not automatically network-synced,
so both sides receive the same authored file through the pack.

`friends_dragons_balance` is last in the explicit Paxi load order. The original
`SpawnSettingsLoader` resolves `bookofdragons:spawn_settings.json` through the
normal resource manager. Only roostless_cap, per_extra_player and density_cap
change. These are wild-spawning budgets, not pet removal or total world limits.

Run the standalone data/pin verification with Python 3.11+:

```text
python tools/dragons-integration/verify.py --jars <official-JAR-directory>
```

`NativeCheck.java` runs against the original pinned JARs plus the project's
NeoForge 1.21.1 development runtime and libraries. Compile with Java 21 and
`-proc:none`; pass the `test` directory as its argument. It uses actual FML
LoadedConfig in memory, native ModConfigSpec, SpawnSettings and Census, without
starting the loader or a world. Initial missing native comments are filled by
the spec while any value correction fails the test.

`verification.json` records the performed offline checks. The direct member
audit excludes development/data classes; combined mixin verification omits
environment plugins and absent optional Pseudo targets. Neither proves in-game
networking, rendering, performance or ship landings. See [release notes](../../DRAGONS-044-RU.txt).
