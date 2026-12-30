package dragonaether.compat;

import dragonaether.DragonAether;
import dragonaether.block.Ground;
import dragonaether.block.Works;
import dragonaether.item.Aetherite;
import dragonaether.item.Carried;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Where the things come from that nobody can make. */
@JeiPlugin
public class AetherJei implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return DragonAether.id("jei");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addIngredientInfo(Carried.ICE_FLINT.get(), text("ice_flint"));
        registration.addIngredientInfo(Carried.ICE_LIGHTER.get(), text("door"));
        registration.addIngredientInfo(Works.ETERNAL_ICE.get(), text("door"));
        registration.addIngredientInfo(Works.ICE_SHARD.get(), text("ice_shard"));
        registration.addIngredientInfo(com.iafenvoy.iceandfire.registry.IafItems.SILVER_INGOT.get(), text("silver"));
        registration.addIngredientInfo(Works.WEEPING_SNOW.get(), text("weeping_snow"));
        registration.addIngredientInfo(Ground.DEBRIS.get(), text("debris"));
        registration.addIngredientInfo(Aetherite.TEMPLATE.get(), text("template"));
        registration.addIngredientInfo(Carried.BLAZE_ROD.get(), text("rod"));
        registration.addIngredientInfo(Carried.TEAR.get(), text("tear"));
        registration.addIngredientInfo(dragonaether.block.Skulls.ITEM.get(), text("skull"), text("figure"));
        registration.addIngredientInfo(Ground.ANIMA_SOIL.get(), text("figure"));
        registration.addIngredientInfo(Carried.HOAR_BONE.get(), text("bone"));
        registration.addIngredientInfo(Carried.FROST_CHARGE.get(), text("charge"));
        registration.addIngredientInfo(Ground.ANIMA_SAND.get(), text("figure"));
        registration.addIngredientInfo(Carried.TABLET.get(), text("figure"));
        registration.addIngredientInfo(Carried.STAR.get(), text("star"));
        registration.addIngredientInfo(Works.DAYSTAR.get(), text("daystar"));
        registration.addIngredientInfo(Works.ANCHOR.get(), text("anchor"));
    }

    private static Component text(String key) {
        return Component.translatable("jei.dragon_aether." + key);
    }
}
