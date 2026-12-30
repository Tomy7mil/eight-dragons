package dragonrealms.mixin.client;

import dragonrealms.people.client.PeopleClient;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** People are drawn with the state of a player, which the game takes for one; and its villagers may look like people. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Inject(method = "getRenderer(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;)Lnet/minecraft/client/renderer/entity/EntityRenderer;", at = @At("HEAD"), cancellable = true)
    private void dragonRealms$person(EntityRenderState state, CallbackInfoReturnable<EntityRenderer<?, ?>> ci) {
        EntityRenderer<?, ?> renderer = PeopleClient.renderer(state);
        if (renderer != null) ci.setReturnValue(renderer);
    }

    @Inject(method = "getRenderer(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/client/renderer/entity/EntityRenderer;", at = @At("HEAD"), cancellable = true)
    private void dragonRealms$villager(Entity entity, CallbackInfoReturnable<EntityRenderer<?, ?>> ci) {
        EntityRenderer<?, ?> renderer = PeopleClient.renderer(entity);
        if (renderer != null) ci.setReturnValue(renderer);
    }
}
