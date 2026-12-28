# Nature compatibility

## Test 0.8.6

HammerLib 21.1.45 discards the source pattern in `RecipeShape.build`. Preserve the dictionary and rows for the shaped recipe codec while leaving the grid, output and item replacers alone. On a HammerLib upgrade, check the single `Optional.empty()` call in that method and remove the mixin if the upstream builder already retains its data.

Check CloudWorks after a reload for the wrench, six HammerLib gears and eight Thaumic Additions recipes. Compare a 1×2 torch recipe, a 3×1 plate recipe and a 3×3 gear with empty corners. Each must still craft in the same slots and serialize without `Cannot encode unpacked recipe`. The overall Thaumaturge fingerprint warning also includes unrelated recipe types.

## Test 0.8.1

Mimicry 1.0.0 asks for both heightmaps while searching for the pair of structures. KeepHeights shares a native column traversal and bounds its thread-local cache to one candidate chunk and generator. Only the exact Create Friends 1024 noise profile can skip the empty upper part of the column. Run `python tests/check_keep_router.py <client-mods-directory>` here when updating ReTerraForged or Terralith. If the signature changes, keep the full-height fallback until the density bound has been checked against the new router.

To compare placement, start one fresh creative world with `-Dfriends.nativeKeepHeights=true` and another without it. Use the same seed, pack, weather and view distance. On seed `-6744942534026538779`, load the starting area around X -7428, Z 3928 before flying east. Compare the structure starts and piece bounds of both Wayside Forge and Sunken Keep in chunk (-438, 242). A previously generated route measures loading from disk.

For Boatload, verify each JEI chest ingredient against the active crafting manager. The two disabled azalea variants from Quark and Caverns & Chasms have no ordinary chest recipe. Ecologics azalea uses the regular chest. Keep Quark's shaped iron minecart recipe. A missing chest-boat supplier does not invalidate the furnace boat.

For the special Ender Chest recipe, test both slot orders and a diagonal layout. An oak boat, a Nether boat, a bamboo raft and a minecart should retain the chest. Dirt, two Ender Chests and the unsupported archwood boat must give no result. Boatload's generic type lookup falls back to oak, so it cannot validate an ingredient on its own.

When testing Steam ’n’ Rails, reload resources while a world is open and verify the five phantom rail sprites refer to the current block atlas.

## Inventory and land in Test 0.7.19

On the player inventory only, collect native buttons after Architectury and AppleSeed have added theirs. Leave the vanilla recipe toggle beside the crafting grid. FTB still supplies visibility, Shift actions, icons and badge renderers. Use scaled GUI coordinates, keep the text at native size and scale each icon together with its badges. Reflow before rendering to clear invisible controls and the JEI exclusion even when the recipe book skips the inventory widget pass. Preserve the native inventory boundary for drag release over the panel. Keep other container screens unchanged.

The personal settings row opens the same `PreferencesScreen` as the gameplay shortcut and passes the inventory as its parent. Esc returns there. Opening directly from gameplay keeps the parent empty. Use the actual key mapping in the hint, hide long shortcuts from the row and keep the button available when unbound. FTB settings still use their own callback.

The shared `LandAccess.PAUSED` switch gates both the Xaero map option and the Open Parties and Claims listener. Rebuild and ship both sides together to change it. Normal new player claims are paused. Server land, existing ownership, unclaiming, protection, parties and vehicle controls are separate. Avoid resetting quotas or modifying player data.

Run `tests/InventoryLayoutTest.java` with `src/friends/nature/InventoryLayout.java` under JDK 21 with assertions enabled. Check a normal player and operator with the book open and closed, JEI bookmarks, recipe search, quest badges and moving an item over the menu. Check a new OPAC claim and release of an existing test claim on a disposable world.

## Building

Independent MIT compatibility mod for the exact official pins in `locked.json`. Original third-party JARs remain unchanged.

`build.py WORK CLASSPATH_FILE` compiles with JDK21 and produces a deterministic `artifacts/friends-nature-compat-1.7.10.jar`. Use the pinned NeoForge/Minecraft libraries and the Test mod classpath, including FTB Library, AppleSeed, Open Parties and Claims and Xaero’s World Map. No game is launched.

Eight mixins keep HA biome generation off, preserve RR special catches during native fish replacement, add 51 record categories through the existing true-rod-catch hook, preserve old display selection indices, limit Botania stack multipliers, debit protected enchantments at application and filter renewable Loonium rewards. See `NATURE-060-RU.md` for exact behavior and remaining game checks.

`NatureCheck.java` runs against the transformed test fixture and checks the live item mappings, immutable category catalog, idempotent native NBT markers and command selector SNBT. It does not initialize a world or claim full loader acceptance. The native HA config codec requires bootstrapped entity registries; its runtime initialization is not part of this fixture.

Botania COMMON and Fintastic configs were expanded/validated with the exact native ModConfigSpec classes. Test-only combined mixin fixtures omit environment plugins and absent optional targets; those edits are never shipped. Active Botania integration APIs were checked against the installed Create, Ars, Thaumaturge and Sophisticated pins; REI is absent and excluded.

Sources: [Botania Revived](https://www.curseforge.com/minecraft/mc-mods/botania-revived), [Hybrid Aquatic](https://modrinth.com/mod/hybrid-aquatic), [Fintastic](https://modrinth.com/mod/fintastic), [Fowl Play](https://modrinth.com/mod/fowlplay), [Wilder Flowers](https://modrinth.com/mod/wilder-flowers), [Botanic Magic](https://www.curseforge.com/minecraft/mc-mods/botanic-magic).
