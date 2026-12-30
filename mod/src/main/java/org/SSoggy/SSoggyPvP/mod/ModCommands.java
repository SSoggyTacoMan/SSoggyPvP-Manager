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
                                PvPMod.guard(() -> complete.apply(source, splitForCompletion(typed)).forEach(word::suggest));
                            }
                            return word.buildFuture();
                        }))
                        .executes(context -> run(context, permission,
                                splitArgs(StringArgumentType.getString(context, "args")), run))));
    }

    private static String[] splitArgs(String raw) {
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? new String[0] : trimmed.split("\\s+");
    }

    private static String[] splitForCompletion(String typed) {
        String normalized = typed.replaceFirst("^\\s+", "").replaceAll("\\s+", " ");
        return normalized.split(" ", -1);
    }

    private static int run(CommandContext<CommandSourceStack> context, String permission, String[] args,
                           BiConsumer<CommandSource, String[]> run) {
        if (PvPMod.core() == null || PvPMod.platform() == null) return 0;
        CommandSource source = source(context.getSource());
        if (source == null) return 0;
        if (!source.hasPermission(permission)) {
            PvPMod.core().message(source, "no-permission");
            return 0;
        }
        PvPMod.guard(() -> run.accept(source, args));
        return 1;
    }

    static CommandSource source(CommandSourceStack stack) {
        ServerPlayer player = stack.getPlayer();
        if (player != null) {
            ModPlatform platform = PvPMod.platform();
            return platform == null ? null : platform.player(player);
        }
        return new CommandSource() {
            @Override
            public String name() {
                return stack.getTextName();
            }

            @Override
            public boolean hasPermission(String permission) {
                return ModPermissions.byDefault(stack.permissions(), permission);
            }

            @Override
            public void send(String text) {
                stack.sendSystemMessage(Component.literal(Text.stripColor(text)));
            }
        };
    }
}
