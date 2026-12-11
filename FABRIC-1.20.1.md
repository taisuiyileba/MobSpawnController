# Fabric 1.20.1: mob behaviors and scale

Fabric 1.5.0 implements the same 10 general and 6 species-specific settings shown in the Forge behavior editor. Use matching server and administration-client builds. Settings remain server-authoritative and keyed by entity ID; an absent rule leaves vanilla behavior unchanged. Vanilla/Fabric event paths are used, not Forge-only integration points: third-party custom portals, AI, anonymous block edits, and custom loot paths can require dedicated adapters.

On Fabric 1.20.1 the synchronized, persistent attribute is `mobspawncontroller:generic.scale`, neutral at 1 and clamped to 0.0625–16. Example: `/attribute @e[type=minecraft:cow,limit=1,sort=nearest] mobspawncontroller:generic.scale base set 2`. The server and observing clients need the mod for consistent dimensions and rendering. Existing worlds do not need a config migration. Slime splitting, dragon/shulker scale exceptions and ordinary pose/age changes retain their own rules.

Run the isolated development tests with `gradlew :fabric:runBehaviorTest -PfabricGameTests`. The headless `runBehaviorClientSmoke` task under the same property checks transformed client classes and the behavior editor without opening a game window. These test helpers are not included in the released JAR.
