# limbdamage 0.13.3 — различия с оригиналом

Оригинал: `limbdamage-0.13.3+mc1.21.1.jar` (SHA-256 `b30a5886399d44cafd0483d59e1e74ad2bc838d33d77db491bf7d3400ac3c3a5`).
Репозиторий: https://github.com/SaSOS3x/limbdamage — `main` (default) + `dev` (разработка;
ветки `mamoru` здесь нет).

## Отличие

**Кровотечение больше не отменяется Sengoku-парированием.**

- В оригинале `BleedingEffect.applyEffectTick` обходил `hurt()` только при ванильном
  `entity.isBlocking()`. Мобы Sengoku парируют через `WeaponBlockGoal.isCurrentlyBlocking`, а их
  `hurt()` при этом возвращает `false`, поэтому тик кровотечения фактически терялся.
- В патче к условию добавлен `isSengokuParrying(entity)` (рефлексия на
  `com.shioh.sengoku.entity.ai.WeaponBlockGoal.isCurrentlyBlocking(Mob)`); при парировании урон
  идёт напрямую в здоровье, без `hurt()`, значит **без урона в стойку** и без побочных эффектов
  удара. Смерть обрабатывается так же, как в оригинальном bypass-пути.
- Для не-парирующих сущностей и ванильного `isBlocking()` поведение не изменилось.

## Round 9 (R8-4): LimbDamage больше не зависит от тегов sjw_fixes

- `MobLimbHealing.tierOf` раньше читал `sjw_fixes:bosses` / `sjw_fixes:elites`; после удаления
  sjw_fixes тиры лечения потерялись бы. Теперь он читает **`limbdamage:bosses`** и
  **`limbdamage:elites`**.
- В jar добавлены собственные теги `data/limbdamage/tags/entity_type/bosses.json` и
  `elites.json` (значения перенесены из sjw_fixes 0.20.0: warlord, shinobi_lord, akugyo,
  umi_bozu, warden, elder_guardian, #c:bosses; hitotsume_nyudo, yuki_onna, umi_nyobo, ikuchi,
  omukade, ravager).
- `sengoku:bosses|elites` по-прежнему проверяются (их в 2.1.5 нет, но поддержка сохранена).
- Изменённые классы: `BleedingEffect`, `MobLimbHealing` (+ `MobLimbHealing$HealState`),
  новые ресурсы-теги. Jar SHA-256 `dcc5020f3eff55ff3ecc208e8e31cbe48d62cdaa45a9168dfc3ea2e172726c78`.
- Ветка `dev` (коммит после R8-4); `main` — исходный baseline.
- Проверка: `mob-sweep` на новой сборке — `RESULT PASS`, 28 humanoid / 37 excluded / 0 failures;
  summary байт-в-байт совпадает с Round 7 (`SHA-256 3729340F…`) — тиры и лечение сохранены.

## Чего нет в оригинале/патче

- Миксинов в limbdamage 0.13.3 нет вообще (только NeoForge events); патч не добавляет ни одного
  миксина и не меняет `neoforge.mods.toml`.
- Лечение, цели, конфиг и сетевые пакеты не изменялись.

## Кто получает увечья и кто лечится (из кода 0.13.3, без изменений)

- **Humanoid-цели (получают урон по конечностям):** явный список Sengoku —
  `takeda_samurai`, `satomi_samurai`, `kobayakawa_samurai`, `takeda_ashigaru`,
  `satomi_ashigaru`, `kobayakawa_ashigaru`, `takeda_sohei`, `satomi_sohei`,
  `kobayakawa_sohei`, `ronin`, `bandit`, `umi_nyobo`, `warlord`, `shinobi_lord`, `ningyo`,
  `oni_brute`, `gaki`, `hitotsume_nyudo`, `sarugami`, `onikuma`. Плюс эвристика для прочих
  `Mob`: не `Animal`/`AmbientCreature`/`WaterAnimal`/`AbstractSkeleton`, высота ≥ 1.2 и
  высота/ширина ≥ 2.2 (исключения: giant, blaze, breeze, drowned, enderman, zombie_villager,
  warden, wither). Игроки — да (кроме spectator). Точный список — в `MobSweepScenario` summary.
- **Лечатся (HealingUsers):** Sengoku — `takeda_samurai`, `satomi_samurai`, `kobayakawa_samurai`,
  `takeda_ashigaru`, `satomi_ashigaru`, `kobayakawa_ashigaru`, `takeda_sohei`, `satomi_sohei`,
  `kobayakawa_sohei`, `ronin`, `bandit`, `warlord`, `shinobi_lord`, `umi_nyobo`; ваниль —
  `villager`, `wandering_trader`, `witch`, `vindicator`, `pillager`, `evoker`, `illusioner`.
  `canHealInCombat` запрещён для `AbstractVillager` (villager, wandering_trader), остальные
  хилеры могут лечиться в бою. `healsBody` отключён только для `witch`.
- **Сколько лечений за бой:** `NORMAL` — 1 использование, кулдаун 200 тиков; `ELITE` — 2,
  кулдаун 150; `BOSS` — 4, кулдаун 100. Среди **humanoid-хилеров**: BOSS — `warlord`,
  `shinobi_lord`; ELITE — `umi_nyobo`; остальные — NORMAL. Теги `sjw_fixes:bosses` /
  `sjw_fixes:elites` содержат также `akugyo`, `umi_bozu`, `warden`, `elder_guardian`,
  `hitotsume_nyudo`, `yuki_onna`, `ikuchi`, `omukade`, `ravager`, но они не входят в
  `HealingUsers` (не лечатся) или не humanoid; тегов `sengoku:bosses|elites` в 2.1.5 нет.
- **Память боя:** 100 тиков; проверка каждые 10 тиков; `allowsSplint` — всем тирам. В бою —
  не более 1/2/4 лечений за тир, счётчик сбрасывается после 100 тиков вне боя.
  `CombatHealLock` блокирует лечение на 160 тиков, если живой атакующий ударил моба без живой
  цели. Вне боя лечатся все повреждённые конечности сразу (bandage 15 с / 12 HP, splint 10 с /
  50%); игроки — в 2 раза медленнее. `villager`/`wandering_trader` не лечатся в бою; `witch`
  не лечит тело. В бою выбирается только кровоточащее тело (torso), вне боя — любое повреждённое.
- Полный разбор правил и результатов — `tools/work/limb-sweep-report-round7.md`.
