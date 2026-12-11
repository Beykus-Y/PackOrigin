package io.github.beykusy.packorigin;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;

public final class PackOrigin implements ModInitializer {
    @Override public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> register(dispatcher));
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("packorigin")
            .requires(Commands.<CommandSourceStack>hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_ADMIN)))
            .then(Commands.literal("recipe").then(Commands.argument("id", IdentifierArgument.id())
                .executes(context -> report(context.getSource(), IdentifierArgument.getId(context, "id"))))));
    }

    private static int report(CommandSourceStack source, net.minecraft.resources.Identifier id) {
        // Defense in depth: no registry or resources are touched before checking permission and the bounded ID.
        if (!source.permissions().hasPermission(Permissions.COMMANDS_ADMIN)) return 0;
        if (!RecipeProbe.acceptedId(id)) {
            source.sendFailure(CommandMessages.message(CommandMessages.languageOf(source), "invalid"));
            return 0;
        }
        RecipeProbe.Report report = RecipeProbe.inspect(source.getServer(), id);
        String language = CommandMessages.languageOf(source);
        source.sendSuccess(() -> CommandMessages.message(language, "static",
            id.toString(), report.winner(), report.shadowed()), false);
        source.sendSuccess(() -> CommandMessages.message(language, "evidence", report.evidence().name()), false);
        return 1;
    }
}
