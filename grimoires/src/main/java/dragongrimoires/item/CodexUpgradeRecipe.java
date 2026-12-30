package dragongrimoires.item;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragongrimoires.ModContent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

import java.util.List;

/** Makes a better codex out of another one, without losing its pages, its gems and its colour. */
public class CodexUpgradeRecipe extends ShapedRecipe {
    private static final MapCodec<ShapedRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Recipe.CommonInfo.MAP_CODEC.forGetter(r -> ((CodexUpgradeRecipe) r).common), CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(r -> ((CodexUpgradeRecipe) r).book),
            ShapedRecipePattern.MAP_CODEC.forGetter(r -> r.pattern), ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> ((CodexUpgradeRecipe) r).output)).apply(i, CodexUpgradeRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, ShapedRecipe> STREAM_CODEC = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, r -> ((CodexUpgradeRecipe) r).common, CraftingRecipe.CraftingBookInfo.STREAM_CODEC, r -> ((CodexUpgradeRecipe) r).book,
            ShapedRecipePattern.STREAM_CODEC, r -> r.pattern, ItemStackTemplate.STREAM_CODEC, r -> ((CodexUpgradeRecipe) r).output, CodexUpgradeRecipe::new);
    public static final RecipeSerializer<ShapedRecipe> TYPE = new RecipeSerializer<>(CODEC, STREAM_CODEC);
    private final Recipe.CommonInfo common;
    private final CraftingRecipe.CraftingBookInfo book;
    private final ItemStackTemplate output;

    public CodexUpgradeRecipe(Recipe.CommonInfo common, CraftingRecipe.CraftingBookInfo book, ShapedRecipePattern pattern, ItemStackTemplate output) {
        super(common, book, pattern, output);
        this.common = common;
        this.book = book;
        this.output = output;
    }

    @Override
    public RecipeSerializer<ShapedRecipe> getSerializer() {
        return TYPE;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack result = super.assemble(input);
        for (ItemStack stack : input.items()) {
            if (ModContent.CODICES.stream().noneMatch(stack::is)) continue;
            result.copyFrom(stack, ModContent.PAGES.get(), ModContent.GEMS.get(), DataComponents.DYED_COLOR, DataComponents.CUSTOM_NAME);
        }
        // the grimoire that goes into the last one leaves its pages there too, while they fit
        for (ItemStack stack : input.items()) {
            if (!(stack.getItem() instanceof GrimoireItem) || ModContent.CODICES.stream().anyMatch(stack::is) || !(result.getItem() instanceof GrimoireItem codex)) continue;
            List<dragongrimoires.spell.Inscription> pages = new java.util.ArrayList<>(GrimoireItem.written(result));
            for (var page : GrimoireItem.written(stack)) if (pages.size() < codex.stats.pages() && pages.stream().noneMatch(p -> p.id().equals(page.id()))) pages.add(page);
            if (!pages.isEmpty()) result.set(ModContent.PAGES.get(), List.copyOf(pages));
        }
        return result;
    }
}
