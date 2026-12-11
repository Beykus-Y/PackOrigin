package io.github.beykusy.packorigin;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/** Fallback text for clients that do not have PackOrigin's translation resources. */
final class CommandMessages {
    private static final String PREFIX = "commands.packorigin.";
    private static final Map<String, String> ENGLISH = load("/assets/packorigin/lang/en_us.json");
    private static final Map<String, String> RUSSIAN = load("/assets/packorigin/lang/ru_ru.json");

    private CommandMessages() {}

    static String languageOf(CommandSourceStack source) {
        var player = source.getPlayer();
        return player == null ? null : player.clientInformation().language();
    }

    static Component message(String language, String suffix, Object... args) {
        String key = PREFIX + suffix;
        var bundle = "ru_ru".equals(language) ? RUSSIAN : ENGLISH;
        return Component.translatableWithFallback(key, bundle.getOrDefault(key, ENGLISH.getOrDefault(key, key)), args);
    }

    private static Map<String, String> load(String bundledPath) {
        // Called only for the two fixed JAR resources; never use a player's locale as a path.
        try (var input = CommandMessages.class.getResourceAsStream(bundledPath)) {
            if (input == null) return Map.of();
            var messages = new HashMap<String, String>();
            Language.loadFromJson(input, messages::put);
            return Map.copyOf(messages);
        } catch (IOException | RuntimeException unavailable) {
            return Map.of();
        }
    }
}
