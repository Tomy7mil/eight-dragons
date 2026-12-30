package dragondeep.client.fear;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

/** Steps. One's own come back a moment later from behind, with the sound of the very block; and when one stops there is sometimes one more. */
final class Steps {
    private record Print(Vec3 at, SoundEvent sound, float volume, float pitch) {
    }

    private static final int TRAIL = 10;
    private static final Deque<Print> TRAILS = new ArrayDeque<>();
    /** ticks: how long the steps still come back (or, below nothing, how long they do not), until there may be one too many again, since the last tail of a step */
    private static int back = -400, more = 500, tail;
    /** how near they are this time: 1 far behind, more than 2 close at one's heels */
    private static float clear = 1.8F;
    private static Vec3 last = Vec3.ZERO;
    private static boolean sure;

    private Steps() {
    }

    static void forget() {
        TRAILS.clear();
        last = Vec3.ZERO;
        back = -300;
        more = 400;
    }

    /** For trying it out: they come back now, clearly, and when one stops there is one more. */
    static void now() {
        back = 900;
        clear = 2.2F;
        more = 0;
        sure = true;
    }

    /** A step of one's own has just been heard. */
    static void own(SoundEvent sound, float volume, float pitch) {
        LocalPlayer you = Director.you();
        TRAILS.addFirst(new Print(you.position(), sound, volume, pitch));
        while (TRAILS.size() > TRAIL) TRAILS.removeLast();
        if (back <= 0 || Director.calm() || !Director.bodies() || Director.hushed() || Director.eerie() <= 0) return;
        Director.laterStep(9 + Director.DICE.nextInt(4), () -> {
            Print print = behind(3.2);
            if (print == null || Senses.sees(print.at) > 0.5) return;
            foot(print.at, print.sound, print.volume * clear * (0.72F + 0.5F * Director.FEEL.tension), print.pitch * 0.82F, "step.late", 0.34F - 0.09F * clear);
        });
    }

    /** The last own print that is at least so far away. */
    private static @Nullable Print behind(double far) {
        LocalPlayer you = Director.you();
        for (Print p : TRAILS) if (p.at.distanceTo(you.position()) >= far) return p.at.distanceTo(you.position()) < 14 ? p : null;
        return null;
    }

    private static String tail(SoundEvent sound, Vec3 at) {
        String name = sound.location().getPath();
        if (Director.mc().level != null && Director.mc().level.getFluidState(BlockPos.containing(at)).isSource()) return "tail.wet";
        for (String soft : new String[]{"moss", "soil", "dirt", "sand", "wool", "fung", "leaves", "grass", "root", "sprout", "snow", "sculk", "shroom", "nylium", "mud", "vine"}) if (name.contains(soft)) return "tail.soft";
        return "tail.hard";
    }

    /** One foot is set down, and the vault answers it. */
    static void foot(Vec3 at, SoundEvent sound, float volume, float pitch, @Nullable String line, float dull) {
        Director.play(new Heard(sound, at.add(0, 0.1, 0), volume, pitch * (0.96F + Director.DICE.nextFloat() * 0.08F)).says(line).dull(dull));
        if (tail > 0) return;
        tail = 16 + Director.DICE.nextInt(12);
        Director.play(Heard.of(tail(sound, at), at, Math.min(0.16F, 0.05F + volume * 0.13F), 0.94F + Director.DICE.nextFloat() * 0.12F));
    }

    static void tick(LocalPlayer you) {
        double eerie = Director.eerie();
        // whoever has been carried away in an instant has left nothing behind here
        if (you.position().distanceToSqr(last) > 64) TRAILS.clear();
        last = you.position();
        if (tail > 0) tail--;
        if (more > 0) more--;
        // they come back for a while, and then again they do not, for longer
        if (back > 0 && --back == 0) back = -(int) ((500 + Director.DICE.nextInt(1100)) * (1.25 - Director.FEEL.tension) / eerie);
        else if (back < 0 && ++back == 0) {
            back = (int) ((400 + Director.DICE.nextInt(800)) * (0.7 + Director.FEEL.tension));
            clear = 1.1F + Director.DICE.nextFloat() * 1.3F;
        }
        if (back == 0) back = -200;
        if (Director.FEEL.stands != 7 || TRAILS.isEmpty() || !you.onGround() || you.isPassenger() || Director.hushed() || !Director.bodies()) return;
        if (more > 0 || !sure && Director.DICE.nextFloat() > (back > 0 ? 0.65F : 0.35F) + 0.3F * Director.FEEL.tension) return;
        Print print = TRAILS.getFirst(), from = behind(2.2);
        sure = false;
        more = (int) ((340 + Director.DICE.nextInt(600)) / eerie);
        Vec3 at = from == null ? Scenes.behind(2.8, 30, 0) : from.at;
        int first = 7 + Director.DICE.nextInt(9);
        Director.laterStep(first, () -> one(print, at));
        if (Director.DICE.nextInt(4) == 0) Director.laterStep(first + 9 + Director.DICE.nextInt(5), () -> one(print, at.lerp(Director.you().position(), 0.3)));
    }

    private static void one(Print print, Vec3 at) {
        if (at.distanceTo(Director.you().position()) > 8) return;
        // whoever walks on or turns round has been quicker than it
        if (Director.FEEL.moves || Senses.sees(at) > 0.4 || !Director.bodies()) return;
        // this one is meant to be heard: louder than one's own
        foot(at, print.sound, print.volume * (3 + 1.2F * Director.FEEL.tension), print.pitch * 0.86F, "step.more", 0.08F);
    }

    /** The sound of a step on the ground at a place, or that of the last own step where there is no ground. */
    static @Nullable SoundEvent ground(Vec3 at) {
        ClientLevel level = Director.mc().level;
        BlockPos.MutableBlockPos p = BlockPos.containing(at.x, at.y + 1.5, at.z).mutable();
        for (int i = 0; i < 7; i++, p.move(0, -1, 0)) {
            BlockState s = level.getBlockState(p);
            if (!s.getCollisionShape(level, p).isEmpty()) return s.getSounds(level).stepSound().map(Holder::value).orElse(null);
        }
        return TRAILS.isEmpty() ? null : TRAILS.getFirst().sound;
    }

    static boolean known() {
        return !TRAILS.isEmpty();
    }

    /** Somebody comes from far behind, pace by pace, and stops when one turns round, or when they have arrived. */
    static int stranger() {
        LocalPlayer you = Director.you();
        Vec3 start = Scenes.behind(17 + Director.DICE.nextInt(5), 25, 0);
        int pace = 10 + Director.DICE.nextInt(3), many = 11 + Director.DICE.nextInt(6);
        double[] left = {start.subtract(you.position()).horizontalDistance()};
        boolean[] over = {false};
        double stop = 2.6 + Director.DICE.nextDouble() * 2;
        for (int i = 0; i < many; i++) Director.laterStep(i * pace + Director.DICE.nextInt(2), () -> {
            if (over[0]) return;
            Vec3 now = Director.you().position(), to = start.subtract(now).multiply(1, 0, 1).normalize();
            left[0] = Math.max(stop, left[0] - 1.15);
            Vec3 at = now.add(to.scale(left[0]));
            if (Senses.sees(at) > 0.35 || !Director.bodies() || Director.hushed()) {
                over[0] = true;
                Director.still(260);
                return;
            }
            SoundEvent sound = ground(at);
            if (sound != null) foot(at, sound, 0.36F + 0.02F * (float) left[0], 0.8F, "step.strange", (float) Math.clamp(left[0] / 40, 0.08, 0.4));
            // it stands right behind one now
            if (left[0] <= stop) over[0] = true;
        });
        return many * pace;
    }
}
