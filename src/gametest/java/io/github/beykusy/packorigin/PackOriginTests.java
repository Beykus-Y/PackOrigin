package io.github.beykusy.packorigin;

import com.mojang.brigadier.CommandDispatcher;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.List;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.permissions.PermissionSet;

public final class PackOriginTests {
    @GameTest public void nonOperatorCannotInvoke(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var dispatcher = server.getCommands().getDispatcher();
        var source = server.createCommandSourceStack().withPermission(PermissionSet.NO_PERMISSIONS);
        var registered = dispatcher.getRoot().getChild("packorigin");
        test.assertTrue(registered != null, "Fabric must register the command in the live server dispatcher");
        test.assertTrue(!registered.canUse(source), "the live command tree must hide the command from non-admin sources");
        boolean denied = false;
        try {
            dispatcher.execute("packorigin recipe minecraft:stone_slab_from_stone_stonecutting", source);
        } catch (CommandSyntaxException rejected) {
            denied = true;
        }
        test.assertTrue(denied, "command must be unavailable to a source without operator permissions");
        try {
            test.assertTrue(dispatcher.execute("packorigin recipe minecraft:stone_slab_from_stone_stonecutting",
                source.withPermission(PermissionSet.ALL_PERMISSIONS)) == 1, "admin fixture must actually execute");
        } catch (CommandSyntaxException rejected) {
            throw new IllegalStateException("admin fixture was unexpectedly denied", rejected);
        }
        test.succeed();
    }

    @GameTest public void knownAndMissingRecipeEvidence(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var vanilla = RecipeProbe.inspect(server, Identifier.parse("minecraft:stone_slab_from_stone_stonecutting"));
        test.assertTrue(vanilla.evidence() == RecipeProbe.Evidence.STATIC_MATCH, "vanilla stonecutting must match its live definition");
        test.assertTrue(!vanilla.winner().equals("unknown"), "active Minecraft resource manager must prove a static winner");
        for (String id : new String[]{"minecraft:crafting_table", "minecraft:oak_planks"}) {
            var crafting = RecipeProbe.inspect(server, Identifier.parse(id));
            test.assertTrue(crafting.evidence() == RecipeProbe.Evidence.STATIC_MATCH,
                "vanilla shaped and shapeless recipe match required for " + id);
        }
        var unsupported = RecipeProbe.inspect(server, Identifier.parse("minecraft:stone"));
        test.assertTrue(unsupported.evidence() == RecipeProbe.Evidence.UNSUPPORTED_SERIALIZER,
            "non-allowlisted recipe serializer must stay unknown");
        var missing = RecipeProbe.inspect(server, Identifier.parse("packorigin:does_not_exist"));
        test.assertTrue(missing.evidence() == RecipeProbe.Evidence.NO_STATIC_RESOURCE && missing.winner().equals("unknown"),
            "missing static pack must not be attributed");
        test.assertTrue(!RecipeProbe.acceptedId(Identifier.parse("packorigin:../other")), "path-shaped IDs must be rejected");
        test.succeed();
    }

    @GameTest public void vanillaLanguageFallbackUsesClientLocale(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        PackOrigin.register(dispatcher);
        var console = test.getLevel().getServer().createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS);
        var source = console.withEntity(player);
        var defaults = ClientInformation.createDefault();

        player.updateOptions(clientInfo("ru_ru", defaults));
        var russian = runLocaleFixture(dispatcher, source);
        test.assertTrue(russian.get(0).contains("приоритетный ресурс:")
            && russian.get(0).contains("minecraft:stone_slab_from_stone_stonecutting")
            && russian.get(1).contains("фактическое происхождение: неизвестно"),
            "stock client's Russian fallback must preserve formatter arguments and explicit unknown attribution");
        player.updateOptions(clientInfo("en_us", defaults));
        var english = runLocaleFixture(dispatcher, source);
        test.assertTrue(english.get(0).contains("static winner:") && english.get(1).contains("effective origin: unknown"),
            "English client must receive original English fallback");
        player.updateOptions(clientInfo("../ru_ru", defaults));
        test.assertTrue(runLocaleFixture(dispatcher, source).equals(english),
            "unsupported or path-shaped locale chooses English, not a resource lookup");
        test.assertTrue(runLocaleFixture(dispatcher, console).equals(english),
            "dedicated console keeps the same English fallback");
        test.succeed();
    }

    private static ClientInformation clientInfo(String language, ClientInformation defaults) {
        return new ClientInformation(language, defaults.viewDistance(), defaults.chatVisibility(), defaults.chatColors(),
            defaults.modelCustomisation(), defaults.mainHand(), defaults.textFilteringEnabled(),
            defaults.allowsListing(), defaults.particleStatus());
    }

    private static List<String> runLocaleFixture(CommandDispatcher<CommandSourceStack> dispatcher, CommandSourceStack source) {
        var text = new ArrayList<String>();
        var recipient = new CommandSource() {
            @Override public void sendSystemMessage(Component message) {
                // Fabric can augment the server's language table. Check the actual packet fallback instead of
                // rendering through that table; stock clients with no PackOrigin key choose this fallback.
                var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), source.getServer().registryAccess());
                try {
                    ClientboundSystemChatPacket.STREAM_CODEC.encode(buffer, new ClientboundSystemChatPacket(message, false));
                    var decoded = ClientboundSystemChatPacket.STREAM_CODEC.decode(buffer);
                    if (!(decoded.content().getContents() instanceof TranslatableContents contents)
                        || !contents.getKey().startsWith("commands.packorigin.") || contents.getFallback() == null) {
                        throw new AssertionError("wire component must carry a PackOrigin translation key and fallback");
                    }
                    var values = Arrays.stream(contents.getArgs())
                        .map(value -> value instanceof Component component ? component.getString() : value).toArray();
                    text.add(String.format(Locale.ROOT, contents.getFallback(), values));
                } finally {
                    buffer.release();
                }
            }
            @Override public boolean acceptsSuccess() { return true; }
            @Override public boolean acceptsFailure() { return true; }
            @Override public boolean shouldInformAdmins() { return false; }
        };
        try {
            if (dispatcher.execute("packorigin recipe minecraft:stone_slab_from_stone_stonecutting", source.withSource(recipient)) != 1
                || text.size() != 2) throw new AssertionError("command must return two success components");
        } catch (CommandSyntaxException rejected) {
            throw new IllegalStateException("administrative locale fixture unexpectedly blocked", rejected);
        }
        return text;
    }
}
