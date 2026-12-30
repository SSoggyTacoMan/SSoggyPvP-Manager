package org.SSoggy.SSoggyPvP.mod;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Predicate;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

import org.SSoggy.SSoggyPvP.platform.CommandSource;

/**
 * Since 26.4 Minecraft only accepts its own argument and suggestion types in the command tree, and asks them
 * about a "context" instead of a command source. The mod is built against 26.1, so those are looked up by name.
 */
public final class CommandTypes {

    private static final String COMMANDS = "net.minecraft.commands.";
    private static final boolean WRAPPED = exists(COMMANDS + "arguments.SerializableArgument");

    private CommandTypes() {}

    /** A command requirement the mod owns. CommandBoxMixin lets it through where 26.4 would refuse it. */
    public record Requirement<T>(Predicate<CommandSource> check, boolean everyone) implements Predicate<T> {
        @Override
        public boolean test(T source) {
            return check.test(sourceOf(source));
        }
    }

    /** The check gets null when 26.4 does not say who is asking. The command itself then has to check again. */
    static Predicate<CommandSourceStack> requirement(Predicate<CommandSource> check, boolean everyone) {
        return new Requirement<>(check, everyone);
    }

    @SuppressWarnings("unchecked")
    static ArgumentType<String> greedyString() {
        if (!WRAPPED) return StringArgumentType.greedyString();
        try {
            return (ArgumentType<String>) Class.forName(COMMANDS + "arguments.StringArgument")
                    .getMethod("greedyString").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("This Minecraft version is not supported yet", e);
        }
    }

    @SuppressWarnings("unchecked")
    static SuggestionProvider<CommandSourceStack> suggestions(
            BiFunction<CommandSource, SuggestionsBuilder, CompletableFuture<Suggestions>> suggest) {
        if (!WRAPPED) return (context, builder) -> suggest.apply(ModCommands.source(context.getSource()), builder);
        InvocationHandler handler = (proxy, method, args) -> {
            if (method.isDefault()) return InvocationHandler.invokeDefault(proxy, method, args);
            if (Modifier.isAbstract(method.getModifiers()) && method.getName().equals("generate")) {
                return suggest.apply(sourceOf(((CommandContext<?>) args[1]).getSource()), (SuggestionsBuilder) args[2]);
            }
            return switch (method.getName()) {
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                default -> "SSoggyPvP suggestions";
            };
        };
        try {
            Class<?> type = Class.forName(COMMANDS + "suggestions.ServerOnlyCustomSuggestion");
            Object suggestion = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler);
            return (SuggestionProvider<CommandSourceStack>) Class.forName(COMMANDS + "suggestions.SuggestionProviders")
                    .getMethod("serverOnly", type).invoke(null, suggestion);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("This Minecraft version is not supported yet", e);
        }
    }

    private static CommandSource sourceOf(Object source) {
        if (source instanceof CommandSourceStack stack) return ModCommands.source(stack);
        try {
            Class<?> context = Class.forName(COMMANDS + "suggestions.SuggestionContext");
            if (!context.isInstance(source)) return null;
            Method entity = context.getMethod("entity");
            ModPlatform platform = PvPMod.platform();
            return platform != null && entity.invoke(source) instanceof ServerPlayer player ? platform.player(player) : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static boolean exists(String name) {
        try {
            Class.forName(name, false, CommandTypes.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
