package org.SSoggy.SSoggyPvP.mod;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Predicate;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.platform.CommandSource;
import org.SSoggy.SSoggyPvP.util.Text;

/** Hands {@code /pvp} and {@code /pvpadmin} to the shared code as plain words, like Bukkit does. */
final class ModCommands {

    private ModCommands() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        register(dispatcher, "pvp", PvPCore.USE_PERMISSION,
                (source, args) -> PvPMod.core().pvpCommand().run(source, args),
                (source, args) -> PvPMod.core().pvpCommand().complete(source, args));
        register(dispatcher, "pvpadmin", PvPCore.ADMIN_PERMISSION,
                (source, args) -> PvPMod.core().adminCommand().run(source, args),
                (source, args) -> PvPMod.core().adminCommand().complete(source, args));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher, String name, String permission,
                                 BiConsumer<CommandSource, String[]> run,
                                 BiFunction<CommandSource, String[], List<String>> complete) {
        Predicate<CommandSourceStack> allowed = CommandTypes.requirement(source -> PvPMod.core() == null
                || source == null || source.hasPermission(permission), permission.equals(PvPCore.USE_PERMISSION));
        dispatcher.register(Commands.literal(name)
                .requires(allowed)
                .executes(context -> run(context, permission, new String[0], run))
                .then(Commands.argument("args", CommandTypes.greedyString())
                        .suggests(CommandTypes.suggestions((source, builder) -> {
                            // replace only the word that is being typed
                            String typed = builder.getRemaining();
                            SuggestionsBuilder word = builder.createOffset(builder.getStart() + typed.lastIndexOf(' ') + 1);
                            if (PvPMod.core() != null && source != null) {
                                complete.apply(source, typed.split(" ", -1)).forEach(word::suggest);
                            }
                            return word.buildFuture();
                        }))
                        .executes(context -> run(context, permission,
                                StringArgumentType.getString(context, "args").trim().split("\\s+"), run))));
    }

    private static int run(CommandContext<CommandSourceStack> context, String permission, String[] args,
                           BiConsumer<CommandSource, String[]> run) {
        if (PvPMod.core() == null) return 0;
        CommandSource source = source(context.getSource());
        if (!source.hasPermission(permission)) {
            PvPMod.core().message(source, "no-permission");
            return 0;
        }
        run.accept(source, args);
        return 1;
    }

    static CommandSource source(CommandSourceStack stack) {
        ServerPlayer player = stack.getPlayer();
        if (player != null) return PvPMod.platform().player(player);
        return new CommandSource() {
            @Override
            public String name() {
                return stack.getTextName();
            }

            @Override
            public boolean hasPermission(String permission) {
                return stack.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
            }

            @Override
            public void send(String text) {
                stack.sendSystemMessage(Component.literal(Text.stripColor(text)));
            }
        };
    }
}
