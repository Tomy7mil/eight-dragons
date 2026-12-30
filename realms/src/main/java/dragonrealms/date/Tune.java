package dragonrealms.date;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Small tunes in three-four time that both sides know by their number: soft ones for a table, and those of a dance. */
public final class Tune {
    public interface Out {
        void note(Holder<SoundEvent> sound, float volume, float pitch);
    }

    /** the chords of each tune, as steps of the scale, one for each bar */
    private static final int[][] CHORDS = {{0, 5, 3, 4, 0, 5, 1, 4}, {0, 4, 5, 3, 0, 3, 4, 0}, {5, 3, 0, 4, 5, 3, 4, 5}};
    private static final int[] SCALE = {0, 2, 4, 5, 7, 9, 11};
    /** what the melody does over a chord in each of its three beats: how many steps over it, or a rest */
    private static final int[][] SONG = {{4, 2, 4}, {7, -9, 4}, {4, 5, 4}, {2, -9, 1}, {4, 7, 9}, {7, -9, 5}, {4, 2, 1}, {2, -9, -9}};

    private Tune() {
    }

    private static float pitch(int step, int base) {
        int note = Math.floorDiv(step, 7) * 12 + SCALE[Math.floorMod(step, 7)] + base;
        return (float) Math.pow(2, Math.clamp(note, -12, 12) / 12.0);
    }

    /** @param beat which beat since it began; soft for a table */
    public static void beat(int tune, int beat, boolean soft, Out out) {
        int[] chords = CHORDS[Math.floorMod(tune, CHORDS.length)];
        int bar = beat / 3, in = beat % 3, root = chords[bar % chords.length];
        float loud = soft ? 0.16F : 0.5F;
        if (in == 0) out.note(SoundEvents.NOTE_BLOCK_BASS, loud * 1.1F, pitch(root, -5));
        else for (int i = 0; i < 2; i++) out.note(SoundEvents.NOTE_BLOCK_GUITAR, loud * 0.7F, pitch(root + 2 + i * 2, -10));
        int[] song = SONG[(bar + tune * 3) % SONG.length];
        if (song[in] != -9 && (!soft || bar % 4 != 3)) out.note(soft ? SoundEvents.NOTE_BLOCK_HARP : SoundEvents.NOTE_BLOCK_FLUTE, loud, pitch(root + song[in] - 4, -4));
        if (!soft && in == 0 && bar % 2 == 0) out.note(SoundEvents.NOTE_BLOCK_CHIME, loud * 0.35F, pitch(root + 4, 0));
    }
}
