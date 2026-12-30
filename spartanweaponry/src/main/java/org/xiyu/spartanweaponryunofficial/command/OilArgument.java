package org.xiyu.spartanweaponryunofficial.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import org.xiyu.spartanweaponryunofficial.api.OilEffects;
import org.xiyu.spartanweaponryunofficial.api.oil.OilEffect;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class OilArgument implements SerializableArgument.ContextFree<OilInput> {
    private static final Collection<String> EXAMPLES = List.of("spartan_weaponry_unofficial:undead");

    public static final OilArgument INSTANCE = new OilArgument();
    public static final SerializableArgument.Type<OilArgument> TYPE = SerializableArgument.singletonType(INSTANCE);

    public static ArgumentType<OilInput> oil() {
        return INSTANCE.toBrigadier();
    }

    @Override
    public SerializableArgument.Type<OilArgument> type() {
        return TYPE;
    }

    @Override
    public OilInput parse(StringReader reader) throws CommandSyntaxException {
        OilParser parser = new OilParser(reader).parse();
        return new OilInput(parser.getEffect());
    }

    public static <S> OilInput getOil(CommandContext<S> context, String string) {
        return context.getArgument(string, OilInput.class);
    }

    @Override
    public CompletableFuture<Suggestions> listSuggestions(CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
        StringReader reader = new StringReader(builder.getInput());
        reader.setCursor(builder.getStart());
        OilParser parser = new OilParser(reader);

        try {
            parser.parse();
        } catch (CommandSyntaxException ignored) {
        }

        RegistryAccess registryAccess = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        Registry<OilEffect> registry = registryAccess.lookup(OilEffects.REGISTRY_KEY).orElse(null);
        return parser.fillSuggestions(builder, registry);
    }

    @Override
    public Collection<String> getExamples() {
        return EXAMPLES;
    }
}
