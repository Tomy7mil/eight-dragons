package dragongrimoires.compat.jei;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.ModContent;
import dragongrimoires.item.ScrollItem;
import dragongrimoires.spell.Inscription;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** One entry for the scroll of every spell, and how scrolls, books, gems and the table work. */
@JeiPlugin
public class GrimoiresJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return DragonGrimoires.id("jei");
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ModContent.SPELL_SCROLL.get(), (stack, context) -> {
            Inscription inscription = ScrollItem.read(stack);
            return inscription == null ? null : inscription.id();
        });
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (ItemStack scroll : ModContent.scrolls()) registration.addIngredientInfo(scroll, VanillaTypes.ITEM_STACK, text("scroll"), text("scroll.found"), text("scroll.runes"));
        info(registration, "table", ModContent.SORCERY_TABLE.get());
        info(registration, "blank", ModContent.BLANK_SCROLL.get());
        info(registration, "ink", ModContent.ARCANE_INK.get());
        ModContent.GEM_ITEMS.values().forEach(gem -> info(registration, "gem", gem.get()));
        ModContent.CODICES.forEach(codex -> info(registration, "codex", codex.get()));
    }

    private static void info(IRecipeRegistration registration, String key, ItemLike item) {
        registration.addIngredientInfo(item, text(key));
    }

    private static Component text(String key) {
        return Component.translatable("jei." + DragonGrimoires.ID + "." + key);
    }
}
