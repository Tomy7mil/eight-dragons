package dragonaether.mixin.client;

import dragonaether.client.FrostView;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Whether somebody burns with frost goes along to whoever draws them. */
@Mixin(EntityRenderer.class)
public abstract class SeenMixin {
    @Inject(method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;", at = @At("RETURN"))
    private void dragonAether$frost(Entity who, float partial, CallbackInfoReturnable<EntityRenderState> back) {
        FrostView.see(who, back.getReturnValue());
    }
}
