package io.github.beykusy.packorigin;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionSet;

public final class PackOriginTests {
    @GameTest public void nonOperatorCannotInvoke(GameTestHelper test) {
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        PackOrigin.register(dispatcher);
        var source = test.getLevel().getServer().createCommandSourceStack().withPermission(PermissionSet.NO_PERMISSIONS);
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
}
