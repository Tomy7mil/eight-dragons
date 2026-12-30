package dragonlegends.mixin;

import dragonlegends.client.Remade;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/** Whoever asks for the body of a creature that has been sculpted anew gets the new one. */
@Mixin(EntityModelSet.class)
abstract class BodiesMixin {
    @Shadow
    @Final
    private Map<ModelLayerLocation, LayerDefinition> roots;

    @Inject(method = "bakeLayer", at = @At("HEAD"), cancellable = true)
    private void remade(ModelLayerLocation id, CallbackInfoReturnable<ModelPart> back) {
        ModelPart body = Remade.bake(id);
        if (body == null) return;
        // some bodies of the game are the common one, only larger or smaller: villagers, witches, horses, cats, wither skeletons
        LayerDefinition old = this.roots.get(Remade.like(id));
        if (old != null) {
            PartPose pose = old.bakeRoot().getInitialPose();
            body.setInitialPose(pose);
            body.loadPose(pose);
        }
        back.setReturnValue(body);
    }
}
