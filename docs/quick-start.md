# Quick start

This guide tries the mod in a test world with the built-in example. A real pack writes its own lists instead (see the comments in `config/yourlevelingsystem.cfg`).

## 1. Turn the example on

1. Start the game or server once, so that it writes `config/yourlevelingsystem.cfg`.
2. In the `debug` category, set `S:example_config_enabled=true`.
3. Start the world again. The server log says `Example config on`.

The example uses vanilla items only:

- Two attributes: Strength and Dexterity.
- 10 levels, 1 point each. Level 2 needs 100 XP, and each next level needs 50 XP more.
- Every vanilla sword scales with Strength, and a little with Dexterity. The bow scales with Dexterity.
- Each weighted point gives 5% damage, and 2% above 10 weighted points (the soft cap).

The example replaces only the attribute, mapping and weapon lists, the icons, the short names, the XP curve and the weapon bonus settings. Your other settings stay as they are.

## 2. Give XP

The mod gives no XP by itself. An operator gives it:

```
/yls grant 100
```

With the default shared progression, the XP goes to the shared pool, so every player gets the level. With shared progression off, name a player: `/yls grant 100 Steve`.

A pack can also give XP from vanilla XP (`progression.vanilla_xp_mirror_enabled`) or from its own rewards with the same command.

## 3. Spend points at the altar

1. Craft the altar: a book on top, gold ingot, obsidian, gold ingot in the middle row, and three obsidian at the bottom.
2. Place it and right-click it.
3. Click + beside Strength. The right side shows each sword in your hotbar, with its damage now and after Apply.
4. Click Apply.

Hit a mob with an iron sword: it now deals more damage. Hover a sword in your inventory to see what it scales with.

## 4. Turn the example off

Set `S:example_config_enabled=false` before you build a real pack. With the example off and empty lists, the mod gives no XP and changes no damage.
