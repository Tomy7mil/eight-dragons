package dragonbeasts.mixin;

import dragonbeasts.Brawl;
import dragonbeasts.Mood;
import dragonbeasts.Voices;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While a creature does one of its tricks, neither its goals nor its brain move it. */
@Mixin(Mob.class)
public abstract class MobMixin implements Mood.Bearer {
    @Unique
    private @Nullable Mood dragonBeasts$mood;

    @Override
    public @Nullable Mood dragonBeasts$mood() {
        return this.dragonBeasts$mood;
    }

    @Override
    public void dragonBeasts$mood(Mood mood) {
        this.dragonBeasts$mood = mood;
    }

    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void dragonBeasts$step(CallbackInfo ci) {
        if (Brawl.step((Mob) (Object) this, this.dragonBeasts$mood)) ci.cancel();
    }

    @Inject(method = "playAmbientSound", at = @At("TAIL"))
    private void dragonBeasts$spoken(CallbackInfo ci) {
        Voices.spoken((Mob) (Object) this);
    }
}
