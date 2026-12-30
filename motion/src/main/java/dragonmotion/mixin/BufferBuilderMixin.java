package dragonmotion.mixin;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.vertex.BufferBuilder;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;

/**
 * With shaders, Iris takes the corners four by four to work out which way each side faces, and loses count as soon as Sodium
 * has written a whole box in between: what bends or has a figure got black triangles. Here it is told where such a box begins and ends.
 * Nothing happens without the two of them.
 */
@Mixin(value = BufferBuilder.class, priority = 2000)
public abstract class BufferBuilderMixin {
    @Unique
    @Nullable
    private static final VarHandle DRAGON_MOTION$SKIP = dragonMotion$skip();

    @Shadow
    @Final
    private PrimitiveTopology primitiveTopology;

    @Shadow
    private void endLastVertex() {
    }

    @Unique
    @Nullable
    private static VarHandle dragonMotion$skip() {
        try {
            return MethodHandles.lookup().findVarHandle(BufferBuilder.class, "skipEndVertexOnce", boolean.class);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    /** The corner before the box has not been counted yet. */
    @Dynamic("Added by Sodium")
    @Inject(method = "sodium$push", at = @At("HEAD"), remap = false, require = 0)
    private void dragonMotion$before(CallbackInfo info) {
        if (DRAGON_MOTION$SKIP != null && this.primitiveTopology == PrimitiveTopology.QUADS) this.endLastVertex();
    }

    /** The last corner of the box is not one of ours. */
    @Dynamic("Added by Sodium")
    @Inject(method = "sodium$push", at = @At("TAIL"), remap = false, require = 0)
    private void dragonMotion$after(CallbackInfo info) {
        if (DRAGON_MOTION$SKIP != null) DRAGON_MOTION$SKIP.set((BufferBuilder) (Object) this, true);
    }
}
