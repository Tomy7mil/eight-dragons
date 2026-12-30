package dragonlegends.mixin;

import dragonlegends.client.NetherLife;
import dragonlegends.client.Remade;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After the game has moved a new body, its own joints move: spears of a blaze, arms of a ghast, jaws, coats. */
@Mixin(ModelFeatureRenderer.class)
abstract class NetherLifeMixin {
    private void live(ModelFeatureRenderer.Submit<?> submit, CallbackInfo info) {
        if (submit.model() instanceof EntityModel<?> model && Remade.is(model)) NetherLife.live(model.root(), submit.state());
    }
}
