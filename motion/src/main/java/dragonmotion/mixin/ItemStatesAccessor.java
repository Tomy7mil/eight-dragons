package dragonmotion.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface ItemStatesAccessor {
    @Accessor("layers")
    ItemStackRenderState.LayerRenderState[] dragonMotion$layers();

    @Accessor("activeLayerCount")
    int dragonMotion$count();
}
