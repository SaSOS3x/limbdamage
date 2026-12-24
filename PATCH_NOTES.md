# limbdamage 0.13.3 — патч-ноут

## Round 9 (R8-4): свои теги боссов/элит

- `MobLimbHealing` переведён на `limbdamage:bosses` / `limbdamage:elites`; в jar добавлены
  `data/limbdamage/tags/entity_type/bosses.json` и `elites.json` (перенесены из sjw_fixes 0.20.0).
  LimbDamage больше не требует sjw_fixes для определения тира лечения.
- Исправлены/перекомпилированы: `BleedingEffect`, `MobLimbHealing`, `MobLimbHealing$HealState`.
  Jar SHA-256 `dcc5020f3eff55ff3ecc208e8e31cbe48d62cdaa45a9168dfc3ea2e172726c78`.
- Патчи: `limbdamage-0.13.3-bleeding-parry.patch`,
  `limbdamage-0.13.3-self-contained-tags.patch`.
- Ветка `dev` (https://github.com/SaSOS3x/limbdamage); `main` — baseline.

## Что изменено

Единственный изменённый класс: `com.mamoru.limbdamage.effect.BleedingEffect` (jar: 1 запись из 137).

- Кровотечение во время **Sengoku-парирования** (`WeaponBlockGoal.isCurrentlyBlocking(mob)`)
  теперь наносит урон напрямую в здоровье: `entity.setHealth(next)`; при `next <= 0` —
  `entity.die(bleeding damage source)`. `LivingEntity.hurt` не вызывается, поэтому:
  - урон проходит, даже если `TakedaSamurai.hurt`/`WeaponBlockGoal` отменяют обычный удар;
  - **стойка (posture) не получает урона**;
  - нет knockback, `hurtTime`/`invulnerableTime` не меняются.
- Ванильный `isBlocking()` сохранён; обычные (не паррирующие) мобы идут прежним путём
  `entity.hurt(...)`.
- `WeaponBlockGoal` ищется рефлексией (лениво, один раз), поэтому limbdamage не получает
  жёсткой зависимости от sengoku и работает без него.

## Чего НЕ делалось

- **Миксинов у limbdamage 0.13.3 нет.** В jar нет mixin-конфига и классов `@Mixin`; мод работает
  исключительно через NeoForge game-bus события (`LimbCombat.onDamagePre`,
  `CombatHealLock.onDamagePre`, `LimbEffects.onEntityTick`, `LimbRegenManager.onEntityTick`,
  `MobLimbHealing.onEntityTick`, `ProjectileLimbTracker.onTick/onImpact`, `LimbCommands`,
  `LimbDeathReset`, experiment-сценарии). Полный аудит — `tools/work/addon-patches/reports/jar-audit.json`.
- Не менялись цели/лечение (`HumanoidTargets`, `HealingUsers`, `MobHealPolicy`,
  `MobLimbHealing`) и формат вложений.

## Артефакты

- `tools/work/addon-patches/dist/limbdamage-0.13.3+mc1.21.1-patched.jar`
  SHA-256 `ab0221fc64dea6722900078827af69f7f787c6db1a94cbee869bc9b82f5ceacd` (203 662 байт)
- Исходник: `tools/work/addon-patches/source/limbdamage/com/mamoru/limbdamage/effect/BleedingEffect.java`
- Diff: `tools/work/addon-patches/diff/limbdamage-BleedingEffect.diff`
- Проверка: `tools/work/addon-patches/reports/raw/patched-bleed-result.txt` (и `original-bleed-result.txt`
  для контроля на непропатченном jar)

## Как проверено

Harness `tools/work/addon-patches/tests/harness/src/main/java/com/mamoru/addonpatchtest/AddonPatchTest.java`
на отдельном сервере (NeoForge 21.1.264): Sarugami с `WeaponBlockGoal`-парированием (iron sword и
trident; `isBlocking()` false/true соответственно), 3 кровоточащие конечности → Bleeding II →
1 HP каждые 20 тиков. За 132 тика здоровье 18 → 12 (6 тиков кровотечения), стойка 14/14 без
изменений, `hurtTime==0`, `invulnerableTime==0`, блок не сбит. Контроль: без блока — обычный
`hurt()` (3 тика → 18→15). Отдельный kill-тест: 0.6 HP → смерть сквозь парри.
