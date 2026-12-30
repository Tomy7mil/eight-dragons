package dragondeep.client.fear;

import dragondeep.DragonDeep;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The air of each land, which never stops. A bed is a ring that has been cut open: it comes softly and goes softly, and its next round begins {@link #LAP} ticks before the last one ends,
 * so that nobody hears where it is closed.
 */
final class Beds {
    /** ticks, as LAP in tools/deep_art/fear.py */
    private static final int LAP = 100;
    /** seconds of one round without the lap, as in fear.py */
    private static final Map<String, Integer> ROUND = Map.of("gardens", 58, "ossuary", 61, "sea", 63, "quarter", 59, "desert", 57, "cradle", 55, "dread", 47, "haven", 44);
    private static final Map<String, String> LANDS = Map.of("lamp_gardens", "gardens", "titan_ossuary", "ossuary", "silent_sea", "sea", "hanging_quarter", "quarter", "crystal_desert", "desert");

    private static final String UNDER = "under.";

    /** One bed with its rounds; when it has gone out it is forgotten. */
    private static final class Line {
        final String name;
        float level, to;
        @Nullable
        Round round;
        /** ticks for which the round has not gone on: the device of sound was changed, or there is none */
        int stuck, seen;

        Line(String name) {
            this.name = name;
        }
    }

    private static final class Round extends AbstractTickableSoundInstance {
        private final Line line;
        private int age;

        /** The air of the game itself, that lies under ours, goes round without us. */
        private static boolean loops(String name) {
            return name.startsWith(UNDER);
        }

        Round(Line line) {
            super(SoundEvent.createVariableRangeEvent(DragonDeep.id("fear.bed." + line.name)), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.line = line;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.volume = 0;
            this.looping = loops(line.name);
            this.delay = 0;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            this.age++;
            this.volume = this.line.level * Director.give(true);
            if (this.line.level <= 0 && this.line.to <= 0) this.stop();
        }
    }

    private final List<Line> lines = new ArrayList<>();

    /** Which bed belongs to a biome; lands that nobody has told us about sound like the gardens. */
    static String land(String biome) {
        return LANDS.getOrDefault(biome, "gardens");
    }

    void forget() {
        this.lines.clear();
    }

    private void want(String name, float level) {
        for (Line line : this.lines) if (line.name.equals(name)) {
            line.to = level;
            return;
        }
        if (level <= 0) return;
        Line line = new Line(name);
        line.to = level;
        this.lines.add(line);
    }

    /** land: the bed of the place, or null; how loud it and the dread beneath it shall be */
    void tick(Minecraft mc, @Nullable String land, float level, float dread) {
        this.lines.forEach(l -> l.to = 0);
        if (land != null) {
            this.want(land, level);
            if (!land.equals("haven")) this.want(UNDER + land, level);
        }
        this.want("dread", dread);
        for (Line line : this.lines) {
            // six seconds to come, eight to go
            line.level += Math.clamp(line.to - line.level, -0.004F, 0.0055F);
            line.stuck = line.round != null && line.round.age == line.seen ? line.stuck + 1 : 0;
            line.seen = line.round == null ? 0 : line.round.age;
            if (line.level <= 0 || line.round != null && (Round.loops(line.name) || line.round.age < ROUND.get(line.name) * 20) && line.stuck < 60) continue;
            line.stuck = 0;
            mc.getSoundManager().play(line.round = new Round(line));
        }
        this.lines.removeIf(l -> l.level <= 0 && l.to <= 0);
    }

    int many() {
        return this.lines.size();
    }

    String now() {
        StringBuilder s = new StringBuilder();
        for (Line l : this.lines) s.append(l.name).append(' ').append(Math.round(l.level * 100)).append("% ");
        return s.toString().trim();
    }
}
