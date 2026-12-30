package dragonlegends.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dragonlegends.client.RemadeWild;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The people of each land have their own face. */
@Mixin(VillagerRenderer.class)
abstract class WildVillagerMixin {
    @ModifyReturnValue(method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;)Lnet/minecraft/resources/Identifier;", at = @At("RETURN"))
    private Identifier remade(Identifier old, VillagerRenderState state) {
        return RemadeWild.villager(((LivingEntityRenderer<?, ?, ?>) (Object) this).getModel(), old, state);
    }
}
