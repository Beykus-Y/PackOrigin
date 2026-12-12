# PackOrigin listing draft (not submitted)

**Summary (EN):** See which enabled datapack supplies a recipe file and whether its definition matches the live recipe.

**Description (EN)**

PackOrigin is a small server-side diagnostic for Minecraft Java administrators. Run
`/packorigin recipe <namespace:id>` from the server console or as an operator
(default operator level 3), for example
`/packorigin recipe minecraft:stone_slab_from_stone_stonecutting`.

It reports the winning visible datapack file and the lower-priority copies
shadowed by it. For vanilla shaped, shapeless, and stonecutting recipes,
`STATIC_MATCH` means the file's decoded definition matches the live recipe's
encoded definition. It does **not** prove which implementation registered
the runtime recipe. Dynamic, missing, unsupported or unverifiable effective
origins remain **unknown**. PackOrigin reads through Minecraft's resource
manager and does not change recipes, send telemetry, or scan external files.

**This alpha:** Minecraft Java **26.4**, Java 25, Fabric Loader 0.20.1+ and
**Fabric API 0.169.3+26.4**. Install PackOrigin and Fabric API in the server's
`mods` folder. No PackOrigin installation is required on a player's client.
English and Russian messages are included; alpha.2 provides Russian fallback
text to clients reporting `ru_ru`. The console uses English.

**Verified console example:** in the hosted test server, `origincheck:shared`
had two enabled fixture datapacks. The server reported:

```text
PackOrigin origincheck:shared | static winner: file/20-high | shadowed (high to low): file/10-low
PackOrigin live evidence: STATIC_MATCH | effective origin: unknown
```

This shows the higher-priority file and the checked definition match,
not the provenance of the runtime registration. Fixture pack names are
examples, not bundled dependencies.

**Кратко (RU):** Показывает, какой активный датапак поставляет файл рецепта и совпадает ли его определение с рецептом в игре.

**Описание (RU)**

PackOrigin — диагностический мод для администраторов серверов Minecraft Java.
В консоли сервера или с правами оператора (по умолчанию уровень 3) выполните
`/packorigin recipe <namespace:id>`, например
`/packorigin recipe minecraft:stone_slab_from_stone_stonecutting`.

Мод покажет приоритетный файл и видимые датапаки, перекрытые этим файлом.
Для ванильных рецептов крафта с формой, без формы и рецептов камнереза
`STATIC_MATCH` означает совпадение определений. Это не доказательство того,
кто зарегистрировал рецепт. Для динамических, отсутствующих, неподдерживаемых
или непроверяемых рецептов фактический источник остаётся неизвестным. Мод
не изменяет рецепты, не отправляет телеметрию и не сканирует внешние файлы.

**Эта альфа:** Minecraft Java **26.4**, Java 25, Fabric Loader 0.20.1+ и
**Fabric API 0.169.3+26.4**. Поместите PackOrigin и Fabric API в папку
`mods` сервера. На клиент игрока PackOrigin ставить не нужно. Консоль
выводит текст на английском, а обычный клиент с языком `ru_ru` получает
русский текст.

**Provenance / Происхождение:** AI-assisted development. PackOrigin source
and its project-owned icon are MIT-licensed. The listing avatar is a
resized presentation of that icon; it contains no external artwork.
В разработке использовался ИИ. Код и оригинальная иконка проекта
распространяются по MIT; аватар сделан из этой иконки без сторонней графики.
