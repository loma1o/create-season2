# Nature compatibility

Independent MIT compatibility mod for the exact official pins in `locked.json`. Original third-party JARs remain unchanged.

`build.py WORK CLASSPATH_FILE` compiles with JDK21 and produces a deterministic `artifacts/friends-nature-compat-1.0.0.jar`. The classpath file contains the pinned NeoForge/Minecraft API, Botania, Hybrid Aquatic, maritime helper and enchantment rules. No game is launched.

Eight mixins keep HA biome generation off, preserve RR special catches during native fish replacement, add 51 record categories through the existing true-rod-catch hook, preserve old display selection indices, limit Botania stack multipliers, debit protected enchantments at application and filter renewable Loonium rewards. See `NATURE-060-RU.md` for exact behavior and remaining game checks.

`NatureCheck.java` runs against the transformed test fixture and checks the live item mappings, immutable category catalog, idempotent native NBT markers and command selector SNBT. It does not initialize a world or claim full loader acceptance. The native HA config codec requires bootstrapped entity registries; its runtime initialization is not part of this fixture.

Botania COMMON and Fintastic configs were expanded/validated with the exact native ModConfigSpec classes. Test-only combined mixin fixtures omit environment plugins and absent optional targets; those edits are never shipped. Active Botania integration APIs were checked against the installed Create, Ars, Thaumaturge and Sophisticated pins; REI is absent and excluded.

Sources: [Botania Revived](https://www.curseforge.com/minecraft/mc-mods/botania-revived), [Hybrid Aquatic](https://modrinth.com/mod/hybrid-aquatic), [Fintastic](https://modrinth.com/mod/fintastic), [Fowl Play](https://modrinth.com/mod/fowlplay), [Wilder Flowers](https://modrinth.com/mod/wilder-flowers), [Botanic Magic](https://www.curseforge.com/minecraft/mc-mods/botanic-magic).
