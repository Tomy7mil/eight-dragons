package dragondungeons.compat.jei;

import dragondungeons.Content;
import dragondungeons.DragonDungeons;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ItemLike;

/** Where the dungeons are, how a floor is won and what the shards are good for. */
@JeiPlugin
public class DungeonsJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return DragonDungeons.id("jei");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        info(registration, Content.SHARD, "shard", "floors");
        info(registration, Content.SEEKER, "seeker", "places");
        info(registration, Content.KEY, "key");
        info(registration, Content.ROPE, "rope");
        Content.MAPS.forEach(map -> info(registration, map, "map"));
        for (String tier : new String[]{"rare", "epic", "legendary"}) info(registration, BuiltInRegistries.ITEM.getValue(DragonDungeons.id(tier + "_casket")), "casket");
    }

    private static void info(IRecipeRegistration registration, ItemLike item, String... keys) {
        Component[] lines = new Component[keys.length];
        for (int i = 0; i < keys.length; i++) lines[i] = Component.translatable("jei." + DragonDungeons.ID + "." + keys[i]);
        registration.addIngredientInfo(item, lines);
    }
}
