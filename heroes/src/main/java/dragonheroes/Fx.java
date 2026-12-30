package dragonheroes;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/** Effects: those of Wrath of Olympus when it is there, and particles of the game. */
final class Fx {
    static final boolean OLYMPUS = ModList.get().isLoaded("olympus_wrath");

    private Fx() {
    }

    static void level(ServerPlayer player) {
        ring(player.level(), player.position().add(0, 0.1, 0), ParticleTypes.END_ROD, 0.7, 24, 0.09);
        if (OLYMPUS) OlympusLink.fx(player.level(), "PILLAR", "GOLD", player.position(), 1.2F, 24);
    }

    static void birth(ServerPlayer player, Look look) {
        player.level().playSound(null, player, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.5F, 1.2F);
        ring(player.level(), player.position().add(0, 0.1, 0), ParticleTypes.END_ROD, 1.1, 40, 0.1);
        if (OLYMPUS) OlympusLink.fx(player.level(), "SUMMON", "GOLD", player.position(), 2.4F, 34);
    }

    static void critical(ServerLevel level, LivingEntity target) {
        level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 16, 0.3, 0.3, 0.3, 0.4);
        level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.8F, 1.5F);
    }

    /** Rises all around. */
    static void ring(ServerLevel level, Vec3 at, ParticleOptions kind, double r, int n, double speed) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            level.sendParticles(kind, at.x + Math.cos(a) * r, at.y, at.z + Math.sin(a) * r, 0, 0, 1, 0, speed);
        }
    }

    /** Runs away over the floor. */
    static void wave(ServerLevel level, Vec3 at, ParticleOptions kind, int n, double speed) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            level.sendParticles(kind, at.x, at.y + 0.15, at.z, 0, Math.cos(a), 0.05, Math.sin(a), speed);
        }
    }
}
