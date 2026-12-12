# Enchantment and taint policy

Build with Python and JDK21: `build.py <classpath.txt> <work-directory>`.
The classpath must contain the exact Test pins (CEI2.4.2, Apothic1.6.4,
Thaumaturge1.1.1 and NeoForge21.1.256). Third-party JARs remain unchanged.
Only our classes, coremod and MIT license are packaged.

`CoremodCheck.java` runs the real NeoForge scripting engine and ASM stack
verification on ten pinned targets. `RulesCheck.java` exercises live pure
conservation/stock helpers and native NBT data; `ConfigCheck.java` attaches
the actual Thaumaturge spec to a native in-memory FML LoadedConfig record.
No loader/game/world is started by these checks. Combined Mixin verification
uses test-only fixtures, never shipped with the pack.

Protected enchantments are treasure-tagged non-curses, plus the current
Apothic maximum of every other multilevel enchantment (including higher legacy
levels). Ordinary singleton utilities stay outside the automatic maximum rule.
Anvil/forge outputs must conserve the count and strength of protected inputs.
Library protected stock is separate from fungible points, persisted/synced
through native library data. Old points migrate once to bounded legacy stock;
their historical source cannot be recovered. Every debit occurs once inside
the actual extraction authorization, after eligibility and before mutation.
Ordinary CEI enchanting candidate lists remain mutable for native selection.

Taint growth checks destination membership in a loaded natural taint biome;
biome expansion is blocked independently, while cleanup stays available.
Two pollution-born outbreak flags are enforced/saved on native config load
and reload, preserving the rest of the user's config. Existing terrain is
not deleted or regenerated. This does not disable all magic hazards.

See [release rules](../../ENCHANTMENT-TAINT-043-RU.txt) and `verification.json`.
Native UI, networking and gameplay still require owner acceptance.
