package dragonrelics.compat.jei;

import dragonrelics.DragonRelics;
import dragonrelics.ModContent;
import dragonrelics.altar.AltarMenu;
import dragonrelics.compat.jei.RelicsJeiPlugin.AltarRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.core.registries.BuiltInRegistries;

class AltarCategory extends AbstractRecipeCategory<AltarRecipe> {
    AltarCategory(IDrawable icon) {
        super(RelicsJeiPlugin.ALTAR, Component.translatable("block." + DragonRelics.ID + ".relic_altar"), icon, 144, 46);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, AltarRecipe recipe, IFocusGroup focuses) {
        boolean breaks = recipe.level() == 0;
        var relic = builder.addSlot(RecipeIngredientRole.INPUT, 5, 5).addItemStacks(recipe.relics(Math.max(1, recipe.level()))).setStandardSlotBackground();
        if (breaks) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, 119, 5).add(new ItemStack(ModContent.DUST.get(), recipe.tier().salvage(1))).setStandardSlotBackground();
            return;
        }
        int dust = RelicsJeiPlugin.dust(recipe);
        builder.addSlot(RecipeIngredientRole.INPUT, 29, 5).add(new ItemStack(ModContent.DUST.get(), dust)).setStandardSlotBackground();
        builder.addSlot(RecipeIngredientRole.INPUT, 53, 5).add(Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(RelicsJeiPlugin.offering(recipe)))).setStandardSlotBackground();
        // the relic that comes out is the one that went in
        builder.createFocusLink(relic, builder.addSlot(RecipeIngredientRole.OUTPUT, 119, 5).addItemStacks(recipe.relics(recipe.level() + 1)).setStandardSlotBackground());
    }

    @Override
    public void draw(AltarRecipe recipe, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        g.text(font, "➜", 90, 9, 0xFF6A5A8A, false);
        g.text(font, recipe.level() == 0 ? Component.translatable("gui." + DragonRelics.ID + ".break.title") : Component.translatable("jei." + DragonRelics.ID + ".upgrade", recipe.level() + 1, AltarMenu.levels(recipe.level() + 1)), 5, 30, 0xFF4A3C66, false);
    }
}
