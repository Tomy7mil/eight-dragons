package dragondeep.item;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragondeep.Content;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleSmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/** At the smithing table: a tuning fork, whatever one fights with or wears, and a pure note. The thing stays what it is, with one more note in it. */
public class TuneRecipe extends SimpleSmithingRecipe {
    public static final MapCodec<TuneRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.info), Ingredient.CODEC.fieldOf("template").forGetter(r -> r.fork), Ingredient.CODEC.fieldOf("base").forGetter(r -> r.base), Ingredient.CODEC.fieldOf("addition").forGetter(r -> r.note)).apply(i, TuneRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, TuneRecipe> STREAM_CODEC = StreamCodec.composite(Recipe.CommonInfo.STREAM_CODEC, r -> r.info, Ingredient.CONTENTS_STREAM_CODEC, r -> r.fork, Ingredient.CONTENTS_STREAM_CODEC, r -> r.base, Ingredient.CONTENTS_STREAM_CODEC, r -> r.note, TuneRecipe::new);
    public static final RecipeSerializer<TuneRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final Recipe.CommonInfo info;
    private final Ingredient fork, base, note;

    public TuneRecipe(Recipe.CommonInfo info, Ingredient fork, Ingredient base, Ingredient note) {
        super(info);
        this.info = info;
        this.fork = fork;
        this.base = base;
        this.note = note;
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return super.matches(input, level) && Tuning.fits(input.base()) && Tuning.of(input.base()) < Tuning.MOST;
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input) {
        if (!Tuning.fits(input.base()) || Tuning.of(input.base()) >= Tuning.MOST) return ItemStack.EMPTY;
        ItemStack out = input.base().copyWithCount(1);
        out.set(Content.TUNED, Tuning.of(out) + 1);
        return out;
    }

    @Override
    public Optional<Ingredient> templateIngredient() {
        return Optional.of(this.fork);
    }

    @Override
    public Ingredient baseIngredient() {
        return this.base;
    }

    @Override
    public Optional<Ingredient> additionIngredient() {
        return Optional.of(this.note);
    }

    @Override
    public RecipeSerializer<TuneRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    protected PlacementInfo createPlacementInfo() {
        return PlacementInfo.create(List.of(this.fork, this.base, this.note));
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new SmithingRecipeDisplay(this.fork.display(), this.base.display(), this.note.display(), this.base.display(), new SlotDisplay.ItemSlotDisplay(Items.SMITHING_TABLE)));
    }
}
