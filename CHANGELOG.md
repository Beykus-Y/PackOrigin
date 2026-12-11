# Changelog

## 0.1.0-alpha.2

- Send Russian diagnostic fallback text to clients reporting `ru_ru`, even
  without the mod installed on the client. The server console and other
  stock-client locales continue to receive English.
- Русский текст диагностики теперь доступен обычным клиентам с языком
  `ru_ru`, без установки мода на клиент. Для консоли сервера и других
  языков обычного клиента сохраняется английский текст.

## 0.1.0-alpha.1

- Add an admin-only recipe diagnostic for active datapack priority.
- Distinguish visible static resources from the live recipe definition.
- Compare three vanilla serializers conservatively and leave effective origin unknown.
