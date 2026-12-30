package dragonrealms.compat;

import dragonrealms.DragonRealms;
import dragonrealms.faith.compat.FaithJei;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.Identifier;

@JeiPlugin
public final class RealmsJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return DragonRealms.id("jei");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        FaithJei.infos(registration);
    }
}
