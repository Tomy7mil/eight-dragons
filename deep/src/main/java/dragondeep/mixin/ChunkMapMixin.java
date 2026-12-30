package dragondeep.mixin;

import dragondeep.DragonDeep;
import dragondeep.world.Dusk;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pieces of the Echo from before it was dark are made over while they are read. */
@Mixin(ChunkMap.class)
public class ChunkMapMixin {
    @Shadow
    @Final
    ServerLevel level;

    @Inject(method = "upgradeChunkTag(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;", at = @At("RETURN"))
    private void dragon_deep$dusk(CompoundTag tag, CallbackInfoReturnable<CompoundTag> info) {
        if (this.level.dimension() == DragonDeep.ECHO) Dusk.darken(info.getReturnValue());
    }
}
