package dragonmotion.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.LayerRenderState.class)
public interface ItemLayerAccessor {
    @Accessor("quads")
    ItemQuads dragonMotion$quads();

    @Accessor("itemTransform")
    ItemTransform dragonMotion$transform();

    @Accessor("localTransform")
    Matrix4f dragonMotion$local();
}
