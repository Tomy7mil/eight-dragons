package dragonheroes.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where the window of an inventory is. */
@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
    @Accessor("leftPos")
    int dragon_heroes$left();

    @Accessor("topPos")
    int dragon_heroes$top();

    @Accessor("imageWidth")
    int dragon_heroes$width();

    @Accessor("imageHeight")
    int dragon_heroes$height();
}
