package olympus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import olympus.Olympus;
import olympus.Sounds;
import olympus.boss.Boss;
import olympus.boss.BossKind;
import org.jspecify.annotations.Nullable;

import java.util.Random;

/**
 * Music for the fights, played with lyres, drums, flutes and low strings on the notes of the old Greek modes. Every boss has its own
 * tempo, mode and tune; each phase adds an instrument. The gods of the North have a bowed lyre that hums on two strings, a drum of skin and a horn.
 */
@EventBusSubscriber(modid = Olympus.ID, value = Dist.CLIENT)
final class BossMusic {
    /** dorian, phrygian, phrygian with a high third, and minor with a high seventh */
    private static final int[][] MODES = {{0, 2, 3, 5, 7, 9, 10}, {0, 1, 3, 5, 7, 8, 10}, {0, 1, 4, 5, 7, 8, 10}, {0, 2, 3, 5, 7, 8, 11}};
    /** plain minor, and minor with a high sixth */
    private static final int[][] NORTH = {{0, 2, 3, 5, 7, 8, 10}, {0, 2, 3, 5, 7, 9, 10}};
    private static final int STEPS = 64;

    private static final class Tune {
        final BossKind kind;
        final int[] mode, bass = new int[STEPS], lyre = new int[STEPS], high = new int[STEPS];
        final int root;
        final float speed;

        Tune(BossKind kind) {
            this.kind = kind;
            Random random = new Random(kind.id().hashCode() * 31L);
            if (kind.north()) {
                this.mode = NORTH[random.nextInt(2)];
                this.root = random.nextInt(5) - 4;
                this.speed = switch (kind) {
                    case GARM -> 0.34F;
                    case LOKI -> 0.46F;
                    case THOR -> 0.42F;
                    default -> 0.37F;
                };
                this.north(random);
                return;
            }
            this.mode = MODES[random.nextInt(MODES.length)];
            this.root = random.nextInt(6) - 3;
            this.speed = kind.tier == 1 ? 0.5F : kind.tier == 2 ? 0.44F : 0.38F;
            int[] chords = {0, random.nextBoolean() ? 5 : 3, random.nextBoolean() ? 1 : 6, 4};
            boolean[] figure = new boolean[8];
            for (int i = 0; i < 8; i++) figure[i] = i == 0 || i == 3 || random.nextFloat() < 0.4F;
            int note = 7;
            for (int i = 0; i < STEPS; i++) {
                int chord = chords[i / 8 % 4];
                this.bass[i] = figure[i % 8] ? chord + (i % 8 == 6 ? 4 : 0) : -1;
                this.lyre[i] = i % 2 == 0 || random.nextFloat() < 0.35F ? chord + new int[]{0, 2, 4, 7, 4, 2, 6, 4}[i % 8] : -1;
                // a melody that walks, rests on the chord and comes back in its second half
                if (i >= STEPS / 2 && i < STEPS - 8) this.high[i] = this.high[i - STEPS / 2];
                else if (i % 8 == 0 || i % 2 == 0 && random.nextFloat() < 0.62F) {
                    note = i % 8 == 0 ? chord + 7 : Math.clamp(note + random.nextInt(5) - 2, 5, 14);
                    this.high[i] = note;
                } else this.high[i] = -1;
            }
        }

        /** Short phrases of a handful of notes over a string that never changes: a call, its answer, the call again and an end that comes home. */
        private void north(Random random) {
            int[] call = new int[16], answer = new int[16];
            for (int[] part : new int[][]{call, answer}) {
                int note = part == call ? 7 : 4 + random.nextInt(3);
                for (int i = 0; i < 16; i++) {
                    boolean strong = i % 8 == 0 || i % 8 == 3 || i % 8 == 6;
                    if (!strong && random.nextFloat() > 0.3F || i > 13) {
                        part[i] = -1;
                        continue;
                    }
                    if (i > 0) note = Math.clamp(note + new int[]{-2, -1, -1, 1, 1, 2, 4}[random.nextInt(7)], 3, 11);
                    part[i] = note;
                }
            }
            answer[12] = 7;
            answer[13] = -1;
            for (int i = 0; i < STEPS; i++) {
                this.high[i] = (i / 16 % 2 == 0 ? call : answer)[i % 16];
                this.bass[i] = i % 8 == 0 ? i / 16 % 4 == 2 ? 6 - 7 : 0 : -1;
                this.lyre[i] = random.nextFloat() < 0.6F ? new int[]{0, 4, 7, 4, 2, 4, 7, 9}[i % 8] : -1;
            }
        }

        float pitch(int degree) {
            int note = this.root + this.mode[Math.floorMod(degree, 7)] + 12 * Math.floorDiv(degree, 7) - 12;
            while (note > 12) note -= 12;
            while (note < -12) note += 12;
            return (float) Math.pow(2, note / 12.0);
        }

        /** the same note where it is lowest */
        float drone(int degree) {
            return (float) Math.pow(2, Math.floorMod(this.root + this.mode[degree % 7], 12) / 12.0 - 1);
        }
    }

    @Nullable
    private static Tune tune;
    private static float beat;
    private static int step;

    private BossMusic() {
    }

    static void tick(Minecraft mc) {
        Boss near = null;
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof Boss boss && boss.state() != Boss.State.DORMANT && !boss.isDeadOrDying() && boss.distanceTo(mc.player) < boss.kind.arena + 16 && (near == null || boss.distanceTo(mc.player) < near.distanceTo(mc.player))) near = boss;
        if (near == null) {
            tune = null;
            return;
        }
        if (tune == null || tune.kind != near.kind) {
            tune = new Tune(near.kind);
            beat = step = 0;
            mc.getMusicManager().stopPlaying();
        }
        int phase = near.phase();
        beat += tune.speed * (1 + 0.1F * (phase - 1)) * 0.5F;
        if (beat < 1) return;
        beat--;
        int i = step++ % STEPS;
        if (tune.kind.north()) {
            north(mc, i, phase);
            return;
        }
        if (tune.bass[i] >= 0) {
            play(mc, SoundEvents.NOTE_BLOCK_BASS, 0.55F, tune.pitch(tune.bass[i]));
            if (i % 8 == 0) play(mc, SoundEvents.NOTE_BLOCK_DIDGERIDOO, 0.4F, tune.pitch(tune.bass[i]));
        }
        if (i % 8 == 0 || i % 8 == 3 || phase > 1 && i % 8 == 6) play(mc, SoundEvents.NOTE_BLOCK_BASEDRUM, 0.8F, 0.6F);
        if (i % 8 == 4) play(mc, SoundEvents.NOTE_BLOCK_SNARE, 0.3F, 0.7F);
        if (phase > 1 && i % 2 == 1) play(mc, SoundEvents.NOTE_BLOCK_HAT, 0.2F, 0.8F);
        if (step > 16 && tune.lyre[i] >= 0) play(mc, SoundEvents.NOTE_BLOCK_GUITAR, 0.34F, tune.pitch(tune.lyre[i]));
        if (step > 32 && tune.high[i] >= 0) {
            play(mc, SoundEvents.NOTE_BLOCK_HARP, 0.5F, tune.pitch(tune.high[i]));
            if (phase > 1) play(mc, SoundEvents.NOTE_BLOCK_FLUTE, 0.32F, tune.pitch(tune.high[i]));
            if (phase > 2) play(mc, SoundEvents.NOTE_BLOCK_BELL, 0.18F, tune.pitch(tune.high[i] + 4));
        }
    }

    private static void north(Minecraft mc, int i, int phase) {
        // three, three and two
        if (i % 8 == 0 || i % 8 == 3 || i % 8 == 6) play(mc, Sounds.DRUM, i % 8 == 0 ? 0.9F : 0.6F, i % 8 == 0 ? 0.9F : 1.05F);
        if (phase > 1 && i % 8 == 7) play(mc, Sounds.DRUM, 0.4F, 1.4F);
        if (i % 4 == 0) {
            play(mc, Sounds.FIDDLE, 0.26F, tune.drone(0));
            play(mc, Sounds.FIDDLE, 0.2F, tune.drone(4));
        }
        if (tune.bass[i] != -1 && i % 16 == 0) play(mc, Sounds.LUR, phase > 2 ? 0.5F : 0.32F, tune.pitch(tune.bass[i]));
        if (step > 16 && tune.lyre[i] >= 0) play(mc, Sounds.NORTH_LYRE, 0.36F, tune.pitch(tune.lyre[i]));
        if (step > 32 && tune.high[i] >= 0) {
            play(mc, Sounds.FIDDLE, 0.5F, tune.pitch(tune.high[i]));
            if (phase > 1) play(mc, SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.28F, tune.pitch(tune.high[i]));
            if (phase > 2 && i % 8 == 0) play(mc, Sounds.LUR, 0.36F, tune.pitch(tune.high[i]));
        }
    }

    private static void play(Minecraft mc, Holder<SoundEvent> sound, float volume, float pitch) {
        play(mc, sound.value(), volume, pitch);
    }

    private static void play(Minecraft mc, SoundEvent sound, float volume, float pitch) {
        mc.level.playLocalSound(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ(), sound, SoundSource.MUSIC, volume, pitch, false);
    }

    @SubscribeEvent
    public static void onMusic(SelectMusicEvent event) {
        if (tune != null) event.overrideMusic(null);
    }
}
