package dragonrealms.people;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Soft murmurs out of voices that the game has already. */
final class Voices {
    private Voices() {
    }

    /** Everybody has their own. */
    static float pitch(Citizen who) {
        float own = 0.94F + who.guise().dice(41) % 100 / 100F * 0.14F, size = 1 + (1 - who.guise().race().scale) * 0.7F;
        return own * size * (who.woman() ? 1.28F : 0.98F);
    }

    private static void play(Citizen who, SoundEvent sound, float volume, float pitch) {
        who.level().playSound(null, who.getX(), who.getEyeY(), who.getZ(), sound, SoundSource.NEUTRAL, volume, pitch * pitch(who) * (0.96F + who.getRandom().nextFloat() * 0.08F));
    }

    static void murmur(Citizen who) {
        play(who, who.woman() ? SoundEvents.WITCH_AMBIENT : SoundEvents.PILLAGER_AMBIENT, 0.16F, who.woman() ? 0.95F : 1.12F);
    }

    static void shout(Citizen who) {
        play(who, SoundEvents.PILLAGER_HURT, 0.35F, 1.05F);
    }
}
