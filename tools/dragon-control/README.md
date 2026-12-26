# Dragon guide copies and player-directed terrain actions

Friends Dragon Control 1.0.1 accompanies Book of Dragons 1.4.2 / FAUNA 1.3.
Original JARs remain unchanged. The native three common capability flags are
true. The adapter limits terrain effects without blocking damage to entities.

The shapeless recipe `friends_dragon_control:book_copy_manual_only` takes
one Book of Dragons and one ordinary book in any two slots. It returns one
fresh non-stackable guide and leaves the original in its slot with all item
components intact. Holding a guide unlocks the recipe. Keep the `_manual_only`
suffix so Create 6.0.10 skips the recipe in machines that only account for
item-level crafting remainders. Install the same build on both sides.

Run `BookCopyCheck.verify()` in a test fixture after registering the pinned
items and serializers. It reads the recipe and advancement from the JAR,
round-trips the recipe through the native stream codec and checks all 84
ordered placements across both grid sizes, rejected ingredients and reuse
of a named original and its copies. The test stays outside the shipped JAR.

The original no-source WorldRules permissions cannot distinguish AI/player
attacks. `coremod.js` redirects only the pinned explosion, slide ignition and
SelfImmolationAbility terrain checks to source-aware helpers, retaining native
attack flags and mobGriefing. Projectile intent is recorded after the native
owner constructor, once, in NeoForge persistent data. It survives NBT saves;
current ownership/rider changes cannot relabel a shot. The other constructor
(loading/network/summon) does not stamp; missing flags fail closed.

For live abilities the native steeredByRider requires the owner to control the
mount. Ordinary grip acquisition already requires rider steering and the key,
except native owner rescue and admin force commands. Those paths are retained;
normal player capture continues to use native PvP/mass/shape checks. Rescue is
not newly advertised as subject to PvP: the upstream saved-owner path bypasses
the ordinary player-capture checks.

Build with Java21 using `python tools/dragon-control/build.py <classpath.txt>
<workdir>`. Classpath must include the exact official pins, NeoForge runtime and
existing libraries. The build outputs the deterministic own MIT artifact.
`CoremodCheck.java` runs the real NeoForge scripting engine and asserts exactly
four transformed classes / five inserted helper calls, with ASM verification.
`PolicyCheck.java` checks permission conjunctions and actual compressed NBT
roundtrips. The combined mixin check runs on the transformed fixtures as well.
No test starts FML or a world. Runtime acceptance remains pending.

The adapter preserves native gamerules, already-started fire propagation,
combat power and wild spawning. See [release notes](../../DRAGONS-045-RU.txt).
