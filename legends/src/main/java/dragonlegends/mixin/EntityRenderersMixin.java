package dragonlegends.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dragonlegends.client.ClientLegends;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

/** New bodies for the dragon of the End, the wither and the warden. */
@Mixin(EntityRenderers.class)
abstract class EntityRenderersMixin {
    @ModifyReturnValue(method = "createEntityRenderers", at = @At("RETURN"))
    private static Map<EntityType<?>, EntityRenderer<?, ?>> renew(Map<EntityType<?>, EntityRenderer<?, ?>> all, @Local(argsOnly = true) EntityRendererProvider.Context context) {
        return ClientLegends.renewed(all, context);
    }
}
