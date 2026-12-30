package dragonrealms.faith.compat;

import dragonrealms.DragonRealms;
import dragonrealms.faith.FaithContent;
import dragonrealms.realm.Faith;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ItemLike;

/** What Just Enough Items tells about the faiths. Call it from registerRecipes of the plugin of the mod. */
public final class FaithJei {
    private FaithJei() {
    }

    public static void infos(IRecipeRegistration registration) {
        for (Faith faith : Faith.values()) info(registration, FaithContent.symbol(faith), "faith_join", "faith_rise");
        for (String altar : new String[]{"holy_altar", "black_altar", "shrine_altar"}) info(registration, block(altar), "faith_rise", "faith_service");
        info(registration, block("confessional"), "faith_confess");
        info(registration, block("pact_stele"), "faith_confess");
        info(registration, FaithContent.CRUSADER_SEAL, "faith_seal");
        info(registration, FaithContent.INFERNAL_SEAL, "faith_seal");
        info(registration, FaithContent.HOLY_WATER, "faith_water");
    }

    private static ItemLike block(String name) {
        return BuiltInRegistries.ITEM.getValue(DragonRealms.id(name));
    }

    private static void info(IRecipeRegistration registration, ItemLike item, String... keys) {
        Component[] lines = new Component[keys.length];
        for (int i = 0; i < keys.length; i++) lines[i] = Component.translatable("jei." + DragonRealms.ID + "." + keys[i]);
        registration.addIngredientInfo(item, lines);
    }
}
