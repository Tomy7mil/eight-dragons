package dragonaether.mixin.client;

import dragonaether.block.Works;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Whoever stands in the light of a door to the Aether sees that light, and not the one of the Nether. */
@Mixin(Hud.class)
public class HudMixin {
    /** the last one in which somebody stood: the veil goes on for a moment when they are out of it */
    @Unique
    private static boolean dragonAether$snow;

    @ModifyArg(method = "extractPortalOverlay", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/block/BlockStateModelSet;getParticleMaterial(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/resources/model/sprite/Material$Baked;"))
    private BlockState dragonAether$veil(BlockState nether) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.portalProcess != null) dragonAether$snow = player.portalProcess.isSamePortal(Works.PORTAL.get());
        return dragonAether$snow ? Works.PORTAL.get().defaultBlockState() : nether;
    }
}
