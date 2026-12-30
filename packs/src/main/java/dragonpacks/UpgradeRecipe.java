package dragonpacks;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

/** A shaped recipe whose result keeps what the pack in the grid had: things, upgrades, name and dye. */
public class UpgradeRecipe extends ShapedRecipe {
    static final MapCodec<UpgradeRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo), CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(r -> r.bookInfo),
            ShapedRecipePattern.MAP_CODEC.forGetter(r -> r.pattern), ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.made)).apply(i, UpgradeRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, UpgradeRecipe> STREAM_CODEC = StreamCodec.composite(Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfo, CraftingRecipe.CraftingBookInfo.STREAM_CODEC, r -> r.bookInfo,
            ShapedRecipePattern.STREAM_CODEC, r -> r.pattern, ItemStackTemplate.STREAM_CODEC, r -> r.made, UpgradeRecipe::new);
    static final RecipeSerializer<UpgradeRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    private final ItemStackTemplate made;

    public UpgradeRecipe(Recipe.CommonInfo common, CraftingRecipe.CraftingBookInfo book, ShapedRecipePattern pattern, ItemStackTemplate made) {
        super(common, book, pattern, made);
        this.made = made;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        for (int i = 0; i < input.size(); i++) {
            ItemStack old = input.getItem(i);
            if (!(old.getItem() instanceof PackItem from)) continue;
            ItemStack stack = this.made.apply(old.getComponentsPatch());
            if (!(stack.getItem() instanceof PackItem to)) return stack;
            if (!to.pack.dyeable()) stack.remove(DataComponents.DYED_COLOR);
            if (to.pack == Pack.TITAN && from.pack.element() != null) stack.set(DataComponents.DYED_COLOR, new DyedItemColor(Pack.GLOWS[Pack.ELEMENTS.indexOf(from.pack.element())]));
            return stack;
        }
        return super.assemble(input);
    }

    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<ShapedRecipe> getSerializer() {
        return (RecipeSerializer<ShapedRecipe>) (RecipeSerializer<?>) SERIALIZER;
    }
}
