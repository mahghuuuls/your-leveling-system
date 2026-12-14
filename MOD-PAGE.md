Adds a custom level that your pack's rewards fill. By default the whole server shares one level. Each player spends their own points at a craftable altar on attributes the pack author defines. An attribute can raise player values such as max health, raise stats from supported mods, and add a damage bonus to chosen weapons. Weapon scaling grades and weapon requirements are inspired by Souls-like games.
<br>

<span style="color:#d6a100">**AI usage disclaimer:** This mod was developed with AI-agent assistance using [this agent workflow](https://github.com/mahghuuuls/minecraft-1.12.2-mod-agent-workflow). The project owner reviewed the work during development.</span>

***

**The mod ships with no attributes, no weapon rules and no XP source.** Until the pack author fills in the config, the altar has nothing to spend points on and no damage changes. To try it with vanilla items, follow the [quick start guide](https://github.com/mahghuuuls/your-leveling-system/blob/main/docs/quick-start.md).

## For players

- **Your level.** The pack gives custom XP, for example as a quest reward. Your level shows at the altar; hover it to see your XP. Vanilla XP, enchanting and anvils are unchanged, and you keep your level and build when you die.
- **One level for the server.** A player who missed a session rejoins at the group's level. Each player has their own points to spend. A pack can use one level per player instead.
- **The altar.** Right-click it. Click + and - to stage a change. The right side shows each stat and each weapon in your hotbar, with its value now and after Apply. Nothing changes until you click Apply. Closing the altar drops the staged change.
- **Free respecs with a cooldown.** Reset takes all your points back so you can spend them again. After a respec, a cooldown (30 minutes by default) blocks the next one. It counts while the server runs, also while you are offline. Spending new points is always allowed.
- **Three build slots.** Tabs 1, 2 and 3 on the left of the altar each keep a build. Click a tab to stage that build, then click Apply. Applying a build that takes points back counts as a respec.
- **Weapon scaling.** A weapon the pack configures deals more damage for each point in the attributes it scales with. Its hover shows those attributes with a grade from S (most) to E (least), for example `Scaling: Str B, Dex D`.
- **Weapon requirements.** A weapon can need points in an attribute. The hover shows the requirement in red while you miss it. You can still use the weapon, but its hits deal half damage by default and get no bonus.
- **Unspent points sign.** While you have unspent points, a small sign at the top left shows them. Turn it off in the mod's config screen, under `client`.

The altar (`yourlevelingsystem:altar`) is crafted from a book, two gold ingots and four obsidian:

![Altar recipe: a book in the top middle, gold ingot, obsidian and gold ingot in the middle row, three obsidian at the bottom](https://raw.githubusercontent.com/mahghuuuls/your-leveling-system/main/docs/images/altar-recipe.png)

A pack can remove or change this recipe with a recipe mod such as [CraftTweaker](https://www.curseforge.com/minecraft/mc-mods/crafttweaker).

## For pack authors

Everything is set in `config/yourlevelingsystem.cfg`. Each setting has a comment that explains it. Server settings apply at the next world or server start. A short example:

```
attributes {
    S:attributes <
        strength | Strength | Raises melee damage
        dexterity | Dexterity | Raises bow damage
        intellect | Intellect | Raises crit chance
     >
}
mappings {
    S:mappings <
        intellect = critworks:additional_chance : 1
     >
}
weapons {
    S:weapon_rules <
        minecraft:iron_sword = strength:1.0, dexterity:0.5
        spartanweaponry:longbow_* = dexterity:1.0 | requires dexterity:5
     >
}
```

With these lines, each point in Intellect adds 1 to the [Critworks](https://www.curseforge.com/minecraft/mc-mods/critworks) additional crit chance (the line is skipped when Critworks is not installed). Each point in Strength makes the iron sword deal 2% more damage.

- **Giving XP.** `/yls grant <amount> [player] [key=<grant key>]`, from a quest or reward command, the server console, or an operator. With one level per player, name the player. A grant key counts a reward once, even when your reward system sends it twice. Other mods can grant XP through the Java API.
- **Progression.** Defaults: max level 50, 1 point per level, 100 XP to reach level 2 and 50 more for each level after. Set your own curve or an explicit XP list. Switch to one level per player with `shared_progression=false`. Vanilla XP points can also grant custom XP (`vanilla_xp_mirror_enabled`).
- **Attributes** have an ID, a display name and an optional description. Each can have an icon (`attribute_icons`: any item, or a texture) and a short name for weapon hovers (`attribute_short_names`). Without a short name, the hover shows the full name.
- **Weapon rules** name an item ID or a `*` pattern, the attributes it scales with and their weights, and optional requirements. Each weighted point adds 2% damage by default, with an optional soft cap. A missed requirement multiplies the damage by `weapon_requirement_penalty` (0.5). A weapon with no rule deals its normal damage. Melee weapons work. Bows, crossbows and thrown weapons work when they fire arrow-type projectiles, as vanilla bows and [Spartan Weaponry](https://www.curseforge.com/minecraft/mc-mods/spartan-weaponry) weapons do. Other projectiles get no bonus.
- **Stats from entity attributes** need no code. Add a line such as `max_health = generic.maxHealth, Max Health` to `attribute_stats`, then map points to `attribute:max_health`, for example `vitality = attribute:max_health : 2`. This works with any mod's player attribute. It needs a game restart.
- **Respecs and builds.** Set the cooldown in minutes with `respec_cooldown`. Set `build_slots_enabled=false` to remove the build tabs.
- **Debug view.** Turn on `debug_view_enabled` to see each grant, build and weapon hit in the server log.

To try the mod with vanilla items, turn on `example_config_enabled` and use a new test world. The [quick start guide](https://github.com/mahghuuuls/your-leveling-system/blob/main/docs/quick-start.md) shows the steps.

## Supported mods

None of these is required. Each one adds stats you can map points to, or weapons you can scale. Each is tested with the version shown; newer versions are allowed.

- **[Critworks](https://www.curseforge.com/minecraft/mc-mods/critworks) 1.1.0:** crit chance and crit damage.
- **[Electroblob's Wizardry](https://www.curseforge.com/minecraft/mc-mods/electroblobs-wizardry) 4.3.19 with [WizardryUtils](https://www.curseforge.com/minecraft/mc-mods/wizardryutils) 1.3.1:** spell potency, duration, range and blast area, for all spells or one element.
- **[Wizardry Stat Bridge](https://www.curseforge.com/minecraft/mc-mods/wizardry-stat-bridge) 1.0.0:** spell haste, for all spells or one element.
- **[Just Another Wizardry Mana System](https://www.curseforge.com/minecraft/mc-mods/just-another-wizardry-mana-system) 1.5.0:** max mana, mana regeneration and spell efficiency.
- **[Just Another Stamina System](https://www.curseforge.com/minecraft/mc-mods/just-another-stamina-system) 1.3.0:** max stamina and stamina regeneration.
- **[Backstabworks](https://www.curseforge.com/minecraft/mc-mods/backstabworks) 1.0.0:** backstab damage.
- **[Everfilling Flasks](https://www.curseforge.com/minecraft/mc-mods/everfilling-flasks) 1.4.0:** flask healing, drink speed, recharge speed, max charges, and how hard a hit must be to stop a drink.
- **[Stealthworks](https://www.curseforge.com/minecraft/mc-mods/stealthworks) 1.0.0:** stealth points.
- **[Spartan Weaponry](https://www.curseforge.com/minecraft/mc-mods/spartan-weaponry) 1.6.1:** its melee weapons, bows, crossbows and thrown weapons all take weapon rules. Use patterns such as `spartanweaponry:longsword_*`.

## For mod developers

Through the Java API, other mods can add stats that pack authors map points to, grant custom XP, and change the scaling weights of a weapon the pack has a rule for, for example from data on the item stack. If your stat is already a player entity attribute, pack authors can use it with no code through `attribute_stats`. The [API section of the README](https://github.com/mahghuuuls/your-leveling-system#api) lists what the API can and cannot do, how to compile against it, and a working example.

## Install

Install on the server and on every client.
