package dragondeep.client.fear;

import dragondeep.DragonDeep;
import dragondeep.client.EyesParticle;
import dragondeep.client.Night;
import dragondeep.client.TrackParticle;
import dragondeep.noise.Dark;
import dragondeep.noise.Dread;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** What is seen in the dark that is not there: the scenes of {@link Dread}, as far as they happen before the eyes of each player and not in the world. */
public final class Sights {
    /** a light that has been blown out, only here: what it is, what it looks like, when it goes out and comes back */
    private record Lamp(BlockPos at, BlockState was, BlockState dark, int out, int back) {
    }

    private record Print(Vec3 at, float yaw, boolean right) {
    }

    private static final List<Lamp> LAMPS = new ArrayList<>();
    private static final Deque<Print> OWN = new ArrayDeque<>();
    /** the tracks that are still to come, the latest first */
    private static final Deque<Print> OTHERS = new ArrayDeque<>();
    private static int clock, wait;
    private static boolean foot;

    private Sights() {
    }

    public static void start() {
        Dread.sight = Omens::show;
    }

    public static double sees(Vec3 at) {
        return Senses.sees(at);
    }

    /** A sound of this name, if there is one: fear.eyes, eyes.shut, track, peek, turn, gutter (it begins), gutter.out and gutter.back. */
    public static void sound(String name, Vec3 at, float volume) {
        if (Director.eerie() > 0 && Minecraft.getInstance().getSoundManager().getSoundEvent(DragonDeep.id("fear." + name)) != null) Omens.sound(name, at, volume);
    }

    static void show(Dread.Scene scene, List<BlockPos> at) {
        ClientLevel level = Minecraft.getInstance().level;
        LocalPlayer you = Minecraft.getInstance().player;
        if (level == null || you == null) return;
        RandomSource dice = level.getRandom();
        // one thing at a time: no fright for the ears follows at once
        Frights.later(1500);
        switch (scene) {
            case EYES -> {
                EyesParticle.Pack pack = new EyesParticle.Pack(at.size() > 2);
                for (int i = 0; i < at.size(); i++) Minecraft.getInstance().particleEngine.add(new EyesParticle(level, Vec3.atBottomCenterOf(at.get(i)).add(dice.nextDouble() - 0.5, 0.5 + dice.nextDouble() * (at.size() > 2 ? 2.2 : 1.1), dice.nextDouble() - 0.5), pack, i));
                sound("eyes", Vec3.atCenterOf(at.getFirst()), 0.6F);
            }
            case TRACKS -> tracks(level, dice);
            case SNUFF -> {
                int step = Math.clamp(150 / at.size(), 9, 26), last = clock + 20 + step * at.size();
                for (int i = 0; i < at.size(); i++) {
                    BlockState was = level.getBlockState(at.get(i)), dark = Dark.can(was) ? Dark.out(was) : null;
                    if (dark != null) LAMPS.add(new Lamp(at.get(i), was, dark, clock + 12 + i * step + dice.nextInt(4), last + 70 + (at.size() - i) * 3));
                }
            }
            case TURN -> sound("turn", Vec3.atCenterOf(at.getFirst()), 0.7F);
            case GUTTER -> {
                boolean over = at.getFirst().equals(BlockPos.ZERO);
                Night.fail(over ? -1 : 0);
                if (!over) sound("gutter", you.getEyePosition(), 0.9F);
            }
            case PEEK -> sound("peek", Vec3.atCenterOf(at.getFirst()), 0.6F);
        }
    }

    /** Beside one's own way somebody has gone on bare feet, up to a few steps behind one. */
    private static void tracks(ClientLevel level, RandomSource dice) {
        if (OWN.size() < 12 || !OTHERS.isEmpty()) return;
        double side = dice.nextBoolean() ? 0.62 : -0.62;
        int n = 0;
        for (Print p : OWN) {
            Minecraft.getInstance().particleEngine.add(new TrackParticle(level, p.at, p.yaw, p.right, false, 700));
            // its steps are longer than one's own
            if (n++ % 2 == 0) {
                double a = Math.toRadians(p.yaw);
                Vec3 at = p.at.add(Math.cos(a) * side, 0, Math.sin(a) * side);
                BlockPos below = BlockPos.containing(at.x, at.y - 0.1, at.z);
                if (level.getBlockState(below).isSolidRender() && level.getBlockState(below.above()).getCollisionShape(level, below.above()).isEmpty()) OTHERS.addFirst(new Print(at, p.yaw + (float) dice.nextGaussian() * 5, n % 4 == 1));
            }
        }
        wait = 10;
    }

    /** Every tick, in the Echo. */
    public static void tick(ClientLevel level, LocalPlayer you) {
        clock++;
        boolean dark = Night.out();
        Night.tick();
        if (Night.out() != dark) sound(dark ? "gutter.back" : "gutter.out", you.getEyePosition(), 0.8F);
        if (!OWN.isEmpty() && OWN.getFirst().at.distanceToSqr(you.position()) > 36) OWN.clear();
        if (you.onGround() && !you.isInWater() && (OWN.isEmpty() || OWN.getFirst().at.subtract(you.position()).horizontalDistance() > 1.05)) {
            foot = !foot;
            Vec3 way = OWN.isEmpty() ? Vec3.directionFromRotation(0, you.getYRot()) : you.position().subtract(OWN.getFirst().at);
            float yaw = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90;
            double a = Math.toRadians(yaw), side = foot ? -0.14 : 0.14;
            OWN.addFirst(new Print(new Vec3(you.getX() + Math.cos(a) * side, you.getY(), you.getZ() + Math.sin(a) * side), yaw, foot));
            while (OWN.size() > 22) OWN.removeLast();
        }
        // one after the other, as if it walked now; when somebody looks back it does not take another step
        // and when one stands still, so does it
        if (!OTHERS.isEmpty() && Director.FEEL.stands < 8 && --wait <= 0) {
            Print p = OTHERS.pollFirst();
            if (OTHERS.isEmpty() || p.at.distanceTo(you.position()) < 1.8 || !Director.bodies()) OTHERS.clear();
            else if (sees(p.at) > 0.55 && p.at.distanceTo(you.position()) < 9) OTHERS.clear();
            else {
                Minecraft.getInstance().particleEngine.add(new TrackParticle(level, p.at, p.yaw, p.right, true, 640));
                sound("track", p.at, 0.5F);
            }
            wait = 9;
        }
        lamps(level, you);
    }

    private static void lamps(ClientLevel level, LocalPlayer you) {
        for (var i = LAMPS.iterator(); i.hasNext(); ) {
            Lamp l = i.next();
            if (!level.isLoaded(l.at)) {
                i.remove();
                continue;
            }
            BlockState now = level.getBlockState(l.at);
            if (clock == l.out && now == l.was) {
                level.setBlock(l.at, l.dark, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                Vec3 at = Vec3.atCenterOf(l.at);
                level.addParticle(ParticleTypes.SMOKE, at.x, at.y + 0.2, at.z, 0, 0.02, 0);
                // not the sound of a lamp that really goes out because of a danger
                sound("snuff", at, 0.62F);
            }
            // they are back after a while, or as soon as one goes to look
            boolean near = l.at.closerToCenterThan(you.position(), 5);
            if (clock > l.out && (clock >= l.back || near || now != l.dark)) {
                if (now == l.dark) level.setBlock(l.at, l.was, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                i.remove();
            }
        }
    }

    /** Another world, or none. */
    public static void forget() {
        LAMPS.clear();
        OWN.clear();
        OTHERS.clear();
        Night.fail(-1);
    }
}
