package dragonlegends.mixin;

import dragonlegends.client.Remade;
import net.minecraft.client.model.monster.guardian.GuardianParticleModel;
import net.minecraft.client.particle.ElderGuardianParticle;
import net.minecraft.client.renderer.entity.ElderGuardianRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The face that an elder guardian sends before the eyes of those who are cursed is its new one. */
@Mixin(ElderGuardianParticle.class)
abstract class NetherGuardianFaceMixin {
    @Shadow
    @Final
    protected GuardianParticleModel model;
    @Mutable
    @Shadow
    @Final
    protected RenderType renderType;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void remade(CallbackInfo info) {
        Identifier old = ElderGuardianRenderer.GUARDIAN_ELDER_LOCATION, skin = Remade.skin(this.model.root(), old);
        if (skin != old) this.renderType = RenderTypes.entityTranslucent(skin);
    }
}
