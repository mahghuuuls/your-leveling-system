# Your Leveling System

A Minecraft 1.12.2 Forge mod. It adds a custom level that a pack's own rewards fill, shared by the whole server by default. Players spend its points at an altar on attributes the pack author defines. The pack maps those attributes to stats from other mods and to damage bonuses on chosen weapons.

- Player and pack author overview: [MOD-PAGE.md](MOD-PAGE.md)
- Try it with vanilla items: [docs/quick-start.md](docs/quick-start.md)
- Release history: [CHANGELOG.md](CHANGELOG.md)

## Identity and install

- Mod ID: `yourlevelingsystem`
- Install on the server and on every client.
- Made for Cleanroom. Development runs use standard Forge 1.12.2.
- No required dependencies. Critworks, Electroblob's Wizardry with WizardryUtils, Wizardry Stat Bridge, JAWMS, JASS, Backstabworks, Everfilling Flasks, Stealthworks and Spartan Weaponry are optional integrations.

## Configuration

All settings are in `config/yourlevelingsystem.cfg`. Each one has a comment in the file. The categories:

- `progression`: XP curve or explicit XP list, max level, points per level, starting points, shared or per-player level, optional vanilla XP source.
- `attributes`: the attribute list, icons and short names.
- `mappings`: attribute to stat mappings, and `attribute_stats`, which turns any player entity attribute into a stat by name.
- `weapons`: weapon rules (item IDs or `*` patterns, weights, requirements), bonus per weighted point, soft cap, requirement penalty, grade limits.
- `respec`: build slots on or off, respec cooldown.
- `client`: the unspent points sign, weights or grades in weapon hovers. Per player, not sent to the server.
- `debug`: the debug view (server log lines for grants, builds and weapon hits) and the built-in example config.

Server-side lists are read at server or world start.

## Commands

- `/yls grant <amount> [player] [key=<grant key>]` (operator level 2). With shared progression the XP goes to the shared level; without it, name a player. A grant key counts once per level pool; a repeat with the same key is ignored.

## API

Package `com.mahghuuuls.yourlevelingsystem.api`. Call it only when the mod is loaded (`Loader.isModLoaded("yourlevelingsystem")`), from a class that only loads in that case. Declare it as an optional dependency, for example `after:yourlevelingsystem`.

- `YourLevelingSystemApi.registerStat(Stat)`: add a stat that pack authors can map attributes to. Register during `FMLInitializationEvent` or `FMLPostInitializationEvent`. Registration alone changes nothing: the stat gets a value only when the pack maps an attribute to it. The stat receives each player's total contribution and can supply its own preview line for the altar, or be display-only.
- `YourLevelingSystemApi.grant(GrantRequest)`: grant custom XP with the same rules as the command. Call it on the logical server thread from `FMLServerStartedEvent` until the server stops. Returns a `GrantResult`.
- `YourLevelingSystemApi.weaponScalingBus()`: this mod's own event bus (not `MinecraftForge.EVENT_BUS`). It posts `WeaponScalingEvent` when the scaling of a stack that matches a pack weapon rule is read. A listener can change the attribute weights for that stack and player, for example from the stack's NBT. Keys are the pack's attribute IDs. Requirements stay as the pack's rule sets them, and a stack with no rule gets no event. Register the listener on both sides and return the same weights on both: the damage, the weapon hover and the altar preview all use them.

The API cannot read a player's level, XP, points or attributes (a grant returns only the pool's level and XP afterwards), and posts no level-up or apply event.

A stat that is already a player entity attribute needs no code: pack authors declare it in `attribute_stats`.

The Javadoc in the `api` package gives the threading rules and every contract. A working example is the development-only test mod in [src/apicaller](src/apicaller/java/com/mahghuuuls/ylsapicaller/YlsApiCallerMod.java): it registers a stat with its own preview, grants XP, and changes a weapon's weights from NBT. The built-in integrations under `src/main/java/com/mahghuuuls/yourlevelingsystem/integration/` are further `Stat` examples.

To compile against the mod: there is no Maven repository. Use the release jar from CurseForge as a compile-only dependency, for example through CurseMaven with your build's deobfuscation.

## Building

Gradle needs Java 25; the mod is compiled for Java 8.

```
gradlew.bat build
```

The mod jar is written to `build/libs/`.

## License

MIT. See [LICENSE](LICENSE) and [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
