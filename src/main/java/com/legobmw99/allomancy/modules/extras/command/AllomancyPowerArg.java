package com.legobmw99.allomancy.modules.extras.command;

import com.legobmw99.allomancy.api.enums.Metal;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public final class AllomancyPowerArg implements SerializableArgument.ContextFree<String> {

    static final AllomancyPowerArg INSTANCE = new AllomancyPowerArg();

    public static final SerializableArgument.Type<AllomancyPowerArg> TYPE =
            SerializableArgument.singletonType(INSTANCE);

    private static final Set<String> types =
            Arrays.stream(Metal.values()).map(Metal::getName).collect(Collectors.toSet());
    private static final DynamicCommandExceptionType unknown_power =
            new DynamicCommandExceptionType(o -> Component.translatable("commands.allomancy.unrecognized", o));

    static {
        types.add("all");
        types.add("random");
    }

    private AllomancyPowerArg() {
    }

    public static AllomancyPowerArg allomancyPowerType() {
        return INSTANCE;
    }

    @Override
    public String parse(StringReader reader) throws CommandSyntaxException {
        String in = reader.readUnquotedString();
        if (types.contains(in)) {
            return in;
        }
        throw unknown_power.create(in);
    }

    @Override
    public SerializableArgument.Type<AllomancyPowerArg> type() {
        return TYPE;
    }

    @Override
    public CompletableFuture<Suggestions> listSuggestions(CommandContext<? extends SuggestionContext> context,
                                                          SuggestionsBuilder builder) {
        return SuggestionContext.suggest(types, builder).toCompletableFuture();
    }

    @Override
    public Collection<String> getExamples() {
        return types;
    }
}
