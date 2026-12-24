# limbdamage — ветка mamoru

База: limbdamage 0.13.3+mc1.21.1 (SHA-256 `b30a5886399d44cafd0483d59e1e74ad2bc838d33d77db491bf7d3400ac3c3a5`).
Ветка `mamoru` содержит только патч кровотечения сквозь Sengoku-парирование; оригинальные
исходники находятся в `mai` (заливает пользователь).

## Содержимое

- `patches/limbdamage-0.13.3-bleeding-parry.patch` — unified diff против оригинала.
- `src/main/java/com/mamoru/limbdamage/effect/BleedingEffect.java` — пропатченный класс.
- `dist/limbdamage-0.13.3+mc1.21.1-patched.jar` — готовый jar (SHA-256
  `ab0221fc64dea6722900078827af69f7f787c6db1a94cbee869bc9b82f5ceacd`).
- `DIFFERENCES.md` / `PATCH_NOTES.md` — различия и заметки.

Если в `mai` уже лежит оригинальный исходник — примените патч к нему (или скопируйте
`BleedingEffect.java`) и закоммитьте на `mamoru`.

