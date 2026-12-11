package io.github.beykusy.packorigin;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;

/** Reads only a bounded recipe entry through the server's currently active resource manager. */
final class RecipeProbe {
    private static final FileToIdConverter RECIPES = FileToIdConverter.registry(Registries.RECIPE);
    private static final int MAX_BYTES = 256 * 1024;
    private static final int MAX_SHADOWED = 16;

    enum Evidence { STATIC_MATCH, NO_STATIC_RESOURCE, NO_LIVE_RECIPE, CHANGED_OR_INVALID, UNSUPPORTED_SERIALIZER, UNAVAILABLE }
    record Report(String winner, String shadowed, Evidence evidence) {}

    static boolean acceptedId(Identifier id) {
        if (id.toString().length() > 256) return false;
        for (String part : id.getPath().split("/", -1)) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) return false;
        }
        return !id.getNamespace().equals(".") && !id.getNamespace().equals("..");
    }

    static Report inspect(MinecraftServer server, Identifier id) {
        if (!acceptedId(id)) return new Report("unknown", "unknown", Evidence.UNAVAILABLE);
        ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, id);
        String winner = "unknown";
        String shadowed = "unknown";
        try {
            var manager = server.getResourceManager();
            var path = RECIPES.idToFile(id);
            Resource top = manager.getResource(path).orElse(null);
            if (top == null) return new Report(winner, shadowed, Evidence.NO_STATIC_RESOURCE);
            winner = displayPack(top.sourcePackId());
            shadowed = shadowed(manager.getResourceStack(path), top);
            Recipe<?> live = server.getRecipeManager().byKey(key).map(holder -> holder.value()).orElse(null);
            if (live == null) return new Report(winner, shadowed, Evidence.NO_LIVE_RECIPE);
            // Custom and synthetic serializers may omit runtime state from the codec; do not invoke them here.
            if (!supported(live)) return new Report(winner, shadowed, Evidence.UNSUPPORTED_SERIALIZER);
            var ops = RegistryOps.create(JsonOps.INSTANCE, server.reloadableRegistries().lookup());
            try (var input = top.open()) {
                byte[] raw = input.readNBytes(MAX_BYTES + 1);
                if (raw.length > MAX_BYTES) return new Report(winner, shadowed, Evidence.UNAVAILABLE);
                JsonElement json = JsonParser.parseString(new String(raw, StandardCharsets.UTF_8));
                if (!json.isJsonObject()) return new Report(winner, shadowed, Evidence.CHANGED_OR_INVALID);
                var type = json.getAsJsonObject().get("type");
                // Do not decode a custom codec after observing a safe live vanilla class.
                if (type == null || !type.isJsonPrimitive() || !expectedType(live).equals(type.getAsString())) {
                    return new Report(winner, shadowed, Evidence.CHANGED_OR_INVALID);
                }
                Recipe<?> candidate = Recipe.DIRECT_CODEC.parse(ops, json).result().orElse(null);
                if (candidate == null || candidate.getClass() != live.getClass() || candidate.getSerializer() != live.getSerializer()) {
                    return new Report(winner, shadowed, Evidence.CHANGED_OR_INVALID);
                }
                var candidateJson = Recipe.DIRECT_CODEC.encodeStart(ops, candidate).result();
                var liveJson = Recipe.DIRECT_CODEC.encodeStart(ops, live).result();
                var match = candidateJson.isPresent() && liveJson.isPresent() && candidateJson.get().equals(liveJson.get());
                return new Report(winner, shadowed, match ? Evidence.STATIC_MATCH : Evidence.CHANGED_OR_INVALID);
            }
        } catch (IOException | RuntimeException unreadable) {
            // Diagnostics must not expose paths, recipe bytes or stack traces to operators.
            return new Report(winner, shadowed, Evidence.UNAVAILABLE);
        }
    }

    private static boolean supported(Recipe<?> recipe) {
        return recipe.getClass() == StonecutterRecipe.class || recipe.getClass() == ShapedRecipe.class
            || recipe.getClass() == ShapelessRecipe.class;
    }

    private static String expectedType(Recipe<?> recipe) {
        if (recipe.getClass() == StonecutterRecipe.class) return "minecraft:stonecutting";
        if (recipe.getClass() == ShapedRecipe.class) return "minecraft:crafting_shaped";
        return "minecraft:crafting_shapeless";
    }

    private static String shadowed(List<Resource> stack, Resource winner) {
        // Vanilla FallbackResourceManager returns visible resources from lowest to highest priority.
        if (stack.isEmpty() || stack.getLast().source() != winner.source()) return "unknown";
        if (stack.size() == 1) return "none";
        var packs = new ArrayList<String>(Math.min(MAX_SHADOWED, stack.size() - 1));
        for (int i = stack.size() - 2; i >= 0 && packs.size() < MAX_SHADOWED; i--) {
            packs.add(displayPack(stack.get(i).sourcePackId()));
        }
        return String.join(", ", packs) + (stack.size() - 1 > MAX_SHADOWED ? ", …" : "");
    }

    private static String displayPack(String value) {
        StringBuilder safe = new StringBuilder();
        value.codePoints().limit(120).forEach(code -> safe.appendCodePoint(
            Character.isISOControl(code) || Character.getType(code) == Character.FORMAT ? '?' : code));
        if (value.codePointCount(0, value.length()) > 120) safe.append('…');
        return safe.toString();
    }
}
