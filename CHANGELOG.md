# Changelog

## 1.0.0

Initial release.

### Added

- Custom XP and levels, granted by `/yls grant` or the Java API, with optional grant keys that count a reward once.
- One shared level for the whole server by default, or one level per player.
- Optional custom XP from vanilla XP points.
- Pack-defined attributes with optional icons and short names.
- The altar: a craftable block with a floating book. Players stage points, see each stat and hotbar weapon before and after, and apply the change.
- Free respecs with a cooldown, and three build slots shown as tabs on the altar. A pack can turn the build slots off.
- Weapon scaling for melee weapons, bows, crossbows and thrown weapons, with weights per attribute, an optional soft cap, grades S to E in the weapon hover, and attribute requirements with a damage penalty.
- Stat mappings for Critworks, Electroblob's Wizardry through WizardryUtils, Wizardry Stat Bridge, Just Another Wizardry Mana System, Just Another Stamina System, Backstabworks, Everfilling Flasks and Stealthworks.
- Stats from any mod's player attributes, declared in the config with no code.
- Java API: register stats, grant XP, and change one weapon's scaling weights.
- Unspent points sign on the HUD, which each player can turn off.
- Debug view in the server log, and a built-in example config for a quick test with vanilla items.
