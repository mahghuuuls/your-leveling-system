# Quick start

This guide tries the mod in a new test world with the built-in example. A real pack writes its own lists instead (see the comments in `config/yourlevelingsystem.cfg`).

## 1. Turn the example on

Do one of these:

- **In the game:** open Mods, select Your Leveling System, click Config, open Debug, set `example_config_enabled` to `true` and click Done. Then create a new world, or start the world again.
- **In the file:** close the game, or stop the server, first. The game reads the file only when it starts. Start the game once if `config/yourlevelingsystem.cfg` does not exist yet. In the `debug` category, set `S:example_config_enabled=true`. Then start the game, or the server, again.

The server log then says `Example config on`.

The example uses vanilla items only:

- Two attributes: Strength and Dexterity.
- Levels 1 to 10, with 1 point for each level after the first (9 points in all). Level 2 needs 100 XP, and each next level needs 50 XP more.
- Every vanilla sword scales with Strength, and a little with Dexterity. The bow scales with Dexterity.
- Each weighted point gives 5% damage. Above 5 weighted points, each gives 2% (the soft cap). So 9 points in Strength give a sword +33%.

The example replaces your attributes (with their icons and short names), mappings, weapon rules, XP curve, max level, points per level, starting points, and weapon bonus and soft cap settings. Everything else stays yours.

Use a new world. In a world where players already spent points, turning the example on or off makes points in attributes that are gone unspent again.

## 2. Give XP

The mod gives no XP by itself. An operator gives it (in single player, with cheats on):

```
/yls grant 100
```

With the default shared progression, the XP goes to the shared pool, so every player gets the level. With shared progression off, name a player: `/yls grant 100 Steve`.

A pack can also give XP from vanilla XP (`progression.vanilla_xp_mirror_enabled`) or from its own rewards with the same command.

## 3. Spend points at the altar

1. Craft the altar: a book on top, gold ingot, obsidian, gold ingot in the middle row, and three obsidian at the bottom.
2. Place it and right-click it.
3. Click + beside Strength. The right side shows each sword or bow in your hotbar, with its damage bonus now and after Apply.
4. Click Apply.

Hover a sword in your inventory to see what it scales with. One point gives only +5%: give more XP and spend more points to see the bonus grow at the altar.

## 4. Turn the example off

Set `example_config_enabled` to `false` before you build a real pack. With the example off, the vanilla XP mirror off (the default) and empty lists, the mod gives no XP and changes no damage.
