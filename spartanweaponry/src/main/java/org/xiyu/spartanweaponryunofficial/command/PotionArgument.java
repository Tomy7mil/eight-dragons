package org.xiyu.spartanweaponryunofficial.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class PotionArgument implements SerializableArgument.ContextFree<PotionInput> {
    private static final Collection<String> EXAMPLES = List.of("spartan_weaponry_unofficial:undead");

    public static final PotionArgument INSTANCE = new PotionArgument();
    public static final SerializableArgument.Type<PotionArgument> TYPE = SerializableArgument.singletonType(INSTANCE);

    public static ArgumentType<PotionInput> potion() {
        return INSTANCE.toBrigadier();
    }

    @Override
    public SerializableArgument.Type<PotionArgument> type() {
        return TYPE;
    }

    @Override
    public PotionInput parse(StringReader reader) throws CommandSyntaxException {
        PotionParser parser = new PotionParser(reader).parse();
        return new PotionInput(parser.getEffect());
    }

    public static <S> PotionInput getPotion(CommandContext<S> context, String string) {
        return context.getArgument(string, PotionInput.class);
    }

    @Override
    public CompletableFuture<Suggestions> listSuggestions(CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
        StringReader reader = new StringReader(builder.getInput());
        reader.setCursor(builder.getStart());
        PotionParser parser = new PotionParser(reader);

        try {
            parser.parse();
        } catch (CommandSyntaxException ignored) {
        }

        return parser.fillSuggestions(builder, BuiltInRegistries.POTION);
    }

    @Override
    public Collection<String> getExamples() {
        return EXAMPLES;
    }
}
