package dragondeep.client.fear;

import dragondeep.Config;
import dragondeep.client.Night;
import dragondeep.noise.Dread;
import dragonrealms.bond.Companion;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * What one hears of the scenes of the dark ({@link Dread}, {@link Sights}). Their strongest sound is none: before something is to be seen the air of the land goes away, slowly enough that one only
 * notices that it is gone, and it does not come back before it is over. What is heard then is close and small: a flame that struggles, cloth, a bare foot, once a breath. Never the same way twice in a row.
 */
final class Omens {
    /** ticks in which the air goes away before the first thing is seen */
    private static final int BEFORE = 46;

    /** What happens in the moments of darkness when the light in the hand fails; there are four of them, and the last one is always empty. */
    private enum Dark {
        BREATH_SECOND, BREATH_THIRD, FEET, NAME, NOTHING
    }

    private static Dark dark = Dark.NOTHING;
    private static int outs, shuts, calm;
    /** the flame that fails now has a number, so that what was planned for an older one is not heard; 0 when none does */
    private static int flame, flames;
    private static @Nullable Heard breath;
    private static double side = 40;

    private Omens() {
    }

    static void forget() {
        outs = shuts = flame = 0;
        breath = null;
        calm = 600;
    }

    // ---- silence, and then the scene

    static void show(Dread.Scene scene, List<BlockPos> at) {
        if (Director.eerie() <= 0 || Director.you() == null) {
            Sights.show(scene, at);
            return;
        }
        shuts = 0;
        if (Journal.ON) Journal.line("SIGHT " + scene + " " + at.size());
        switch (scene) {
            case EYES -> {
                // a pair or two, far off, is nothing; a whole pack is
                if (at.size() > 2) after(scene, at, 110);
                else Sights.show(scene, at);
            }
            case SNUFF -> after(scene, at, 250);
            case GUTTER -> {
                boolean over = at.getFirst().equals(BlockPos.ZERO);
                if (over) {
                    flame = 0;
                    Director.release();
                } else {
                    Director.still(700);
                    Director.fadeAway(Dread.FAILS + 60);
                    outs = 0;
                    struggles();
                    Dark before = dark;
                    while (dark == before) dark = Dark.values()[Director.DICE.nextInt(Dark.values().length)];
                }
                Sights.show(scene, at);
            }
            case PEEK, TURN -> {
                Director.still(400);
                if (scene == Dread.Scene.TURN) Director.hush(180);
                else Director.fadeAway(150);
                Sights.show(scene, at);
            }
            case TRACKS -> Sights.show(scene, at);
        }
    }

    /** Before each time that the light goes out one hears it fight for two seconds; the first time comes too soon for that. */
    private static void struggles() {
        int now = flame = ++flames;
        for (int t = 40; t < Dread.FAILS; t++) if (Dread.flame(t) == 0 && Dread.flame(t - 1) != 0) Director.laterStep(t - 40, () -> {
            LocalPlayer you = Director.you();
            if (flame == now && you != null) Director.play(say("gutter", inTheHand(you), 1, 1).walks(_ -> inTheHand(you)).burns(40));
        });
        Director.laterStep(Dread.FAILS + 10, () -> {
            if (flame == now) flame = 0;
        });
    }

    /** where the light is */
    private static Vec3 inTheHand(LocalPlayer you) {
        double a = Math.toRadians(you.getYRot() + 40);
        return you.getEyePosition().add(-Math.sin(a) * 0.7, -0.5, Math.cos(a) * 0.7);
    }

    private static void after(Dread.Scene scene, List<BlockPos> at, int ticks) {
        Director.still(400);
        Director.fadeAway(BEFORE + ticks);
        Director.laterStep(BEFORE, () -> {
            // something real has come in the meantime
            if (Director.bodies()) Sights.show(scene, at);
            else Director.release();
        });
    }

    // ---- what goes with it

    private static Heard say(String name, Vec3 at, float volume, float pitch) {
        return Heard.of(name, at, volume, pitch * (0.94F + Director.DICE.nextFloat() * 0.12F)).alone();
    }

    /** A sound that the scene asks for. */
    static void sound(String name, Vec3 at, float volume) {
        Director.next(() -> {
            LocalPlayer you = Director.you();
            if (you == null || !Director.FEEL.here) return;
            switch (name) {
                case "eyes" -> {
                    // mostly one only sees them
                    if (Director.DICE.nextInt(3) == 0) Director.play(say(name, at, volume, 1).dull(0.25F));
                }
                case "eyes.shut" -> {
                    if (shuts++ < 3) Director.play(say(name, at, volume * (1 - 0.2F * shuts), 1).dull(0.15F).says(shuts == 1 ? name : null));
                }
                case "track" -> {
                    // the skin of the foot, and what it treads on. The prints may be far back; what one hears is never further than a few steps behind one
                    Vec3 way = at.subtract(you.position()), from = way.length() > 4.6 ? you.position().add(way.scale(4.6 / way.length())) : at;
                    Director.play(say(name, from, volume * 1.3F, 1));
                    SoundEvent ground = Steps.ground(at);
                    if (ground != null) Director.play(new Heard(ground, from, 0.2F, 0.72F).says(null).dull(0.3F));
                }
                // when it has come half out, and the air is gone
                case "peek" -> Director.laterStep(24, () -> {
                    Director.play(say(name, at, volume, 1).dull(0.12F));
                    // and then the other foot
                    if (Director.DICE.nextInt(3) > 0) Director.laterStep(22 + Director.DICE.nextInt(14), () -> Director.play(say("track", at.add(0, -1.8, 0), 0.6F, 0.92F).says(null)));
                });
                case "turn" -> cloth(you, volume);
                // it has twelve ticks, see Dread.flame
                case "gutter" -> Director.play(say(name, inTheHand(you), 1, 1).walks(_ -> inTheHand(you)).burns(11));
                case "gutter.out" -> {
                    Director.play(say(name, inTheHand(you), volume, 1));
                    inTheDark(you, ++outs);
                }
                case "gutter.back" -> {
                    // and whoever it was is not there
                    if (breath != null) breath.leave(5);
                    breath = null;
                    Director.play(say(name, inTheHand(you), volume, 1));
                }
                default -> Director.play(say(name, at, volume, 1));
            }
        });
    }

    /** All of them turn round, and that is all there is to hear: it takes them a second, and by then the air is gone. */
    private static void cloth(LocalPlayer you, float volume) {
        int n = 0;
        for (Entity e : Director.mc().level.entitiesForRendering()) {
            if (!(e instanceof Companion) || e.distanceTo(you) > 18 || n >= 5) continue;
            boolean first = n++ == 0;
            Director.laterStep(9 + Director.DICE.nextInt(5), () -> Director.play(say("turn", e.position().add(0, 1.2, 0), volume, 1).says(first ? "turn" : null)));
        }
    }

    private static Vec3 behind(LocalPlayer you, double far, double down) {
        double a = Math.toRadians(you.getYRot() + 180 + side);
        return you.getEyePosition().add(-Math.sin(a) * far, down, Math.cos(a) * far);
    }

    /** Once in all that darkness there is something, or there is nothing, and that is worse. */
    private static void inTheDark(LocalPlayer you, int which) {
        if (!Config.FRIGHTS.get() || which == 1 || which > 3) return;
        side = Director.DICE.nextBoolean() ? 38 : -38;
        switch (dark) {
            case BREATH_SECOND, BREATH_THIRD -> {
                if (which == (dark == Dark.BREATH_SECOND ? 2 : 3)) Director.laterStep(5, () -> {
                    if (Director.bodies() && Night.out()) breath = Director.play(say("breath", behind(you, 0.8, 0), 0.62F, 1));
                });
            }
            case FEET -> {
                double far = which == 2 ? 4.2 : 2.1;
                for (int i = 0; i < 2; i++) {
                    double at = far - i * 0.8;
                    Director.laterStep(6 + i * 11, () -> {
                        if (Director.bodies()) sound("track", behind(you, at, -1.5), 0.62F);
                    });
                }
            }
            case NAME -> {
                if (which == 3) Director.laterStep(4, () -> {
                    if (Director.bodies()) Names.near(you, behind(you, 1.1, 0));
                });
            }
            case NOTHING -> {
            }
        }
    }

    // ---- just beyond the light

    /** The one at the border of the fog stands still for a long time. Now and then, when one looks elsewhere, it shifts its weight. */
    static void tick(LocalPlayer you) {
        if (calm > 0) calm--;
        if (calm > 0 || Director.FEEL.figure > 30 || Director.FEEL.stares || Director.hushed() || !Director.bodies() || Director.DICE.nextInt(160) != 0) return;
        Vec3 at = Director.FEEL.figureAt;
        if (Senses.sees(at.add(0, 3, 0)) > 0.6) return;
        calm = (int) ((900 + Director.DICE.nextInt(1400)) / Director.eerie());
        Director.play(Heard.of(Director.DICE.nextBoolean() ? "peek" : "track", at.add(0, 0.3, 0), 0.7F, 0.9F).dull(0.2F));
    }
}
