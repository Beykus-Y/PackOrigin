# PackOrigin

PackOrigin answers one question for Minecraft Java server administrators:
**which enabled datapack wins for this recipe file right now?** Use
`/packorigin recipe <namespace:id>` from the server console or with the
vanilla admin command permission (operator level 3 by default). Example:
`/packorigin recipe minecraft:stone_slab_from_stone_stonecutting`.

Install the mod and Fabric API on the server: Minecraft **26.4**, Java 25,
Fabric Loader **0.20.1+**, Fabric API **0.169.3+26.4**. Players do not need a
modded client to run commands. English and Russian documentation and translation
resources are included; even without the client resources, a stock client
advertising `ru_ru` receives Russian fallback text. The console and other
locales receive English.

- **Static winner**: the server's currently visible resource provider for
  exactly the recipe ID, with shadowed visible packs highest to lowest.
  Filters and overlays follow Minecraft's resource manager; hidden,
  disabled and filtered files are not independently inventoried.
- **STATIC_MATCH**: the stonecutting, shaped or shapeless vanilla recipe
  definition decoded from that resource matches the live recipe's encoded
  definition. That is not proof of which mod created an identical runtime recipe.
- **CHANGED_OR_INVALID**: decoded data does not agree with the live definition
  (including direct edits before reload or invalid data).
- **NO_STATIC_RESOURCE / NO_LIVE_RECIPE / UNSUPPORTED_SERIALIZER / UNAVAILABLE**:
  no attribution to a live recipe is made. Synthetic, removed, inaccessible,
  dynamic and otherwise unverifiable effective origins are always **unknown**.

Only the winning resource is read, through Minecraft, with a 256 KiB cap.
No file paths, ZIP scans, external requests, persistent tracking, world
changes, telemetry or arbitrary raw recipe dumps. Output is returned only to
the admin requesting it.

## По-русски

**PackOrigin** показывает, какой из активных датапаков имеет приоритет для
файла конкретного рецепта. Запустите `/packorigin recipe <namespace:id>` из
консоли или с административными правами (по умолчанию уровень оператора 3).
Команда выводит приоритетный файл и видимые датапаки, перекрытые им. Если
описание поддерживаемого ванильного рецепта совпадает с текущим, появится
`STATIC_MATCH`. Это не доказательство происхождения рецепта, созданного или
изменённого модом: фактический источник в таком случае неизвестен. Сторонние
пути, содержимое произвольных архивов и отключённые паки не сканируются.

Minecraft Java 26.4, Java 25, Fabric Loader 0.20.1 и Fabric API 0.169.3+26.4.
Установка только на сервер, клиентский мод не требуется. На обычном клиенте
и в консоли вывод на английском, за исключением клиента с языком `ru_ru`:
он получает русский текст прямо с сервера.

## Build and verification

`./gradlew --no-daemon build` runs the server GameTests. CI also boots the
packaged JAR on a fresh isolated Fabric server and exercises override order,
live edits before reload, and fallback after disabling an override.
This project does not claim support for other versions, serializers or modpacks.

MIT. Not affiliated with Mojang or Microsoft.
