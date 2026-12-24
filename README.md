# Limb Damage

A limb-health system for **Minecraft 1.21.1 / NeoForge 21.1.x**, created for
**Sengoku Jidai** and usable alongside other mods.

Russian version: [README.ru.md](README.ru.md).

## What it does

- Gives players and humanoid mobs **six hitboxes**: torso, head, left/right arm and left/right leg.
  Torso is the normal vanilla health bar; arms, legs and head have their own pools.
- Broken head → Blindness, broken arms → Weakness and dropping the main-hand weapon, broken legs →
  Slowness (both legs → stronger Slowness).
- Hits cause **bleeding** (tiers I–III) and **limb damage**; bandages and splints stop bleeding and
  heal limbs over time. Players and mobs have different healing speeds.
- Mob healing: normal mobs get 1 healing use per fight, elites 2, bosses 4 (cooldowns 200/150/100
  ticks; bosses are read from `limbdamage:bosses`, elites from `limbdamage:elites`). Villagers and
  wandering traders only heal out of combat; a witch cannot heal its torso. Healers pick a
  bleeding limb first, then a broken limb for a splint, then other damaged limbs.
- HUD overlay/panel, keybinds and config; `/limbs reload` resets a player's limb state.
- Optional **Better Combat** integration.
- Works with **Sengoku Jidai**: applies to samurai, ronin, bandits, yokai humanoids and vanilla
  re-skins; during a Sengoku weapon parry, bleeding bypasses `hurt()` and damages health directly
  (so it still hurts while parrying, without adding posture damage).

## Branches

| Branch | Purpose |
|---|---|
| `main` | Baseline/release snapshot. |
| `dev` | Active development (patches, tags, new features). |

There is no `mamoru` branch in this repository.

## Requirements

- Minecraft 1.21.1, NeoForge 21.1.0+ (tested on 21.1.264 / 21.1.268)
- Java 21
- Optional: **Better Combat** 2.0+, **Sengoku Jidai** 2.1.5 (for sengoku mob targets and parry
  compatibility)

## Notes

- Boss/elite tags are shipped by this mod itself: `data/limbdamage/tags/entity_type/bosses.json`
  and `elites.json`.
- Built-in experiment/diagnostic scenarios can be enabled with
  `-Dlimbdamage.experiment=mob-sweep` (or `limb-check`, `projectile-check`, `perf`); they write
  `limbcheck/summary.txt` in the world/server directory.
- Made by Mamoru; originally built for the Sengoku Jidai mod.
