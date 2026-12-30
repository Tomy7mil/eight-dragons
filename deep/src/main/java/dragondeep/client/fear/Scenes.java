package dragondeep.client.fear;

import dragonrealms.people.Citizen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** The little plays of the Echo. Each one is a handful of sounds that belong together, most of them from behind, from above or out of a wall. */
final class Scenes {
    /**
     * What can be heard: how many seconds after one has come it may be heard for the first time, how long it rests afterwards (seconds), how likely it is, from which tension to which, and whether it could be
     * taken for a creature. At first there are only creaks and drops; what is worse comes one after the other.
     */
    enum Scene {
        SETTLE(0, 14, 34, 0, 1, false), DRIPS(0, 50, 11, 0, 0.8, false), ICE(20, 60, 11, 0, 1, false), CHAINS(10, 45, 11, 0, 1, false), BELL(30, 110, 10, 0, 0.9, false), DOOR(60, 80, 10, 0.1, 1, false), CLOSER(80, 80, 14, 0.2, 1, false),
        KNOCKS(75, 150, 13, 0.18, 1, true), MURMUR(100, 130, 12, 0.2, 1, true), CHOIR(130, 230, 10, 0.2, 0.9, true), DRAG(120, 210, 10, 0.26, 1, true), STRANGER(140, 200, 13, 0.36, 1, true), SCRATCH(170, 190, 11, 0.32, 1, true), VOICE(200, 320, 8, 0.24, 1, true),
        BREATH(190, 190, 11, 0.36, 1, true), NAME(170, 260, 13, 0.26, 1, true);

        final int first, rest, weight;
        final double from, to;
        final boolean body;

        Scene(int first, int rest, int weight, double from, double to, boolean body) {
            this.first = first;
            this.rest = rest;
            this.weight = weight;
            this.from = from;
            this.to = to;
            this.body = body;
        }
    }

    /** what each land is made of, and how often one hears it: the names of the sounds and their weights */
    private static final Map<String, List<Map.Entry<String, Integer>>> MATTER = Map.of(
            "gardens", List.of(Map.entry("creak.root", 6), Map.entry("creak.wood", 3), Map.entry("stone", 1)),
            "ossuary", List.of(Map.entry("creak.bone", 7), Map.entry("stone", 3)),
            "sea", List.of(Map.entry("creak.wood", 4), Map.entry("stone", 2), Map.entry("crack.ice", 1)),
            "quarter", List.of(Map.entry("creak.wood", 6), Map.entry("chain", 3), Map.entry("stone", 1)),
            "desert", List.of(Map.entry("stone", 4), Map.entry("crack.ice", 3), Map.entry("creak.bone", 1)),
            "cradle", List.of(Map.entry("creak.root", 5), Map.entry("creak.bone", 5)),
            "above", List.of(Map.entry("stone", 4), Map.entry("creak.wood", 4), Map.entry("creak.bone", 1)));
    private static final RandomSource DICE = Director.DICE;
    private static final long[] AFTER = new long[Scene.values().length];
    private static final Scene[] LAST = new Scene[3];
    private static String matter = "";
    private static long time;
    private static int beat, crumb = 200;

    private Scenes() {
    }

    static void forget() {
        Arrays.fill(AFTER, 0);
        Arrays.fill(LAST, null);
        time = 0;
    }

    /** Somebody has come through the door. */
    static void arrive() {
        for (Scene s : Scene.values()) AFTER[s.ordinal()] = Math.max(AFTER[s.ordinal()], time + (long) (s.first * 20 * between(0.8, 1.4) / Math.max(0.5, Director.eerie())));
    }

    // ---- places

    /** A place behind somebody, more or less: how far away, how many degrees to each side, how high above the eyes. */
    static Vec3 behind(double far, double spread, double up) {
        LocalPlayer you = Director.you();
        double a = Math.toRadians(you.getYRot() + 180 + (DICE.nextDouble() * 2 - 1) * spread);
        return you.getEyePosition().add(-Math.sin(a) * far, up, Math.cos(a) * far);
    }

    private static double between(double a, double b) {
        return a + DICE.nextDouble() * (b - a);
    }

    private static @Nullable BlockHitResult ray(Vec3 way, double far) {
        LocalPlayer you = Director.you();
        Vec3 eyes = you.getEyePosition();
        BlockHitResult hit = Director.mc().level.clip(new ClipContext(eyes, eyes.add(way.scale(far)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, you));
        return hit.getType() == HitResult.Type.BLOCK ? hit : null;
    }

    /** Inside a wall that is not in front of one's eyes; a few looks are enough, and when there is no wall there is none. */
    static @Nullable Vec3 wall(double near, double far) {
        LocalPlayer you = Director.you();
        ClientLevel level = Director.mc().level;
        for (int i = 0; i < 7; i++) {
            double a = Math.toRadians(you.getYRot() + 180 + (DICE.nextDouble() * 2 - 1) * 130);
            Vec3 way = new Vec3(-Math.sin(a), between(-0.05, 0.12), Math.cos(a)).normalize();
            BlockHitResult hit = ray(way, far);
            if (hit == null || hit.getLocation().distanceTo(you.getEyePosition()) < near || !hit.getDirection().getAxis().isHorizontal()) continue;
            BlockPos in = hit.getBlockPos().relative(hit.getDirection().getOpposite());
            if (level.getBlockState(hit.getBlockPos()).isSolidRender() && level.getBlockState(in).isSolidRender()) return hit.getLocation().add(way.scale(0.9));
        }
        return null;
    }

    /** How high the roof is over one's eyes, up to a limit. */
    private static double roof(double most) {
        BlockHitResult hit = ray(new Vec3(0, 1, 0), most);
        return hit == null ? most : hit.getLocation().y - Director.you().getEyeY();
    }

    // ---- what is chosen

    /** Begins the next scene and says how many ticks it takes. */
    static int next() {
        long now = time;
        double t = Director.FEEL.tension;
        boolean bodies = Director.bodies(), above = Director.FEEL.threshold();
        int sum = 0;
        int[] weights = new int[Scene.values().length];
        for (Scene s : Scene.values()) {
            if (AFTER[s.ordinal()] > now || t < s.from || t > s.to || s.body && !bodies || above && s != Scene.SETTLE && s != Scene.CLOSER) continue;
            // what grows with fear becomes likelier with it; and what was heard a moment ago hardly ever comes again
            double w = s.weight * 10 * land(s) * (0.6 + 0.8 * Math.min(1, (t - s.from) * 2 + 0.3));
            // and what has waited long gets its turn: up to three times as likely, two minutes and more after its rest
            if (s != Scene.SETTLE) w *= 1 + Math.min(2, Math.max(0, now - Math.max(AFTER[s.ordinal()], 0)) / 1500.0);
            for (Scene l : LAST) if (l == s && s != Scene.SETTLE) w *= 0.2;
            weights[s.ordinal()] = (int) Math.round(w);
            sum += weights[s.ordinal()];
        }
        if (sum <= 0) return 60;
        int roll = DICE.nextInt(sum);
        for (Scene s : Scene.values()) if ((roll -= weights[s.ordinal()]) < 0) return play(s);
        return 60;
    }

    /** Some things belong to some lands. */
    private static double land(Scene s) {
        String land = Director.FEEL.hondura < 64 ? "cradle" : Director.FEEL.land;
        return switch (s) {
            case DRIPS -> switch (land) {
                case "sea" -> 2.4;
                case "gardens", "cradle" -> 1;
                case "desert" -> 0;
                default -> 0.4;
            };
            case ICE -> switch (land) {
                case "desert" -> 2.6;
                case "sea" -> 1.4;
                default -> 0.25;
            };
            case CHAINS -> land.equals("quarter") ? 2.6 : land.equals("sea") ? 0.7 : land.equals("cradle") ? 0 : 0.35;
            case BELL -> land.equals("sea") ? 2.6 : 0;
            case DOOR -> land.equals("quarter") ? 2.6 : land.equals("sea") ? 0.5 : land.equals("cradle") ? 0 : 0.35;
            case KNOCKS, VOICE -> land.equals("quarter") ? 1.7 : 1;
            case SCRATCH -> land.equals("ossuary") || land.equals("quarter") ? 1.5 : 1;
            case CHOIR -> land.equals("cradle") ? 0 : land.equals("desert") || land.equals("ossuary") ? 1.5 : 1;
            default -> 1;
        };
    }

    static int play(Scene s) {
        int takes = run(s);
        if (takes <= 0) {
            // no wall, no water, nobody walks: another time
            AFTER[s.ordinal()] = time + 200;
            return 10;
        }
        AFTER[s.ordinal()] = time + takes + (long) (s.rest * 20 * between(0.75, 1.5) / Math.max(0.35, Director.eerie()));
        System.arraycopy(LAST, 0, LAST, 1, LAST.length - 1);
        LAST[0] = s;
        Journal.scene(s);
        return takes;
    }

    /** One of the things that this land is made of, never the same as the last time if there is a choice. */
    private static String matter() {
        List<Map.Entry<String, Integer>> all = MATTER.get(!Director.FEEL.here ? "above" : Director.FEEL.hondura < 64 ? "cradle" : Director.FEEL.land);
        for (int i = 0; ; i++) {
            int roll = DICE.nextInt(all.stream().mapToInt(Map.Entry::getValue).sum());
            for (Map.Entry<String, Integer> e : all) if ((roll -= e.getValue()) < 0) {
                if (e.getKey().equals(matter) && i < 2 && all.size() > 1 && DICE.nextInt(3) != 0) break;
                return matter = e.getKey();
            }
        }
    }

    private static Heard settle(String what, Vec3 at, float volume) {
        boolean over = at.y > Director.you().getEyeY() + 3.5;
        String line = !over ? what : what.startsWith("creak") ? "creak.above" : what.equals("stone") ? "stone.above" : what;
        return Director.play(Heard.of(what, at, volume * (float) between(0.75, 1.1), (float) between(0.86, 1.1)).says(line));
    }

    /** From above, from behind or from the side; hardly ever from where one looks. */
    private static Vec3 somewhere(double near, double far) {
        if (DICE.nextInt(5) < 2) return behind(between(2, 7), 180, Math.min(roof(18) + 0.8, between(6, 18)));
        return behind(between(near, far), DICE.nextInt(6) == 0 ? 170 : 100, between(-1, 5));
    }

    private static int run(Scene s) {
        float t = Director.FEEL.tension;
        LocalPlayer you = Director.you();
        switch (s) {
            case SETTLE -> {
                int many = 1 + DICE.nextInt(2 + Math.round(t));
                String what = matter();
                int at = 0;
                for (int i = 0; i < many; i++) {
                    String now = i == 0 || DICE.nextInt(3) > 0 ? what : matter();
                    Director.later(at, () -> settle(now, somewhere(8, 18), 0.55F + 0.25F * t));
                    at += 34 + DICE.nextInt(110);
                }
                return at;
            }
            // the same thing three times, always from the same side and always nearer
            case CLOSER -> {
                String what = matter();
                double from = Math.toRadians(you.getYRot() + 180 + between(-90, 90)), up = DICE.nextBoolean() ? 0 : between(3, 7);
                int at = 0;
                for (int i = 0; i < 3; i++) {
                    double far = 17 - i * between(5, 6.4);
                    Director.later(at, () -> settle(what, you.getEyePosition().add(-Math.sin(from) * far, up, Math.cos(from) * far), 0.6F));
                    at += 50 + DICE.nextInt(60);
                }
                return at;
            }
            case DRIPS -> {
                Vec3 place = behind(between(5, 12), 150, between(-1, 2));
                int gap = 26 + DICE.nextInt(40), many = 2 + DICE.nextInt(4);
                float pitch = (float) between(0.8, 1.15);
                // they keep time, and then one of them does not come
                for (int i = 0; i < many; i++) {
                    int n = i;
                    Director.later(i * gap, () -> Director.play(Heard.of("drop", place, 0.5F, pitch).says(n == 0 ? "drop" : null)));
                }
                return many * gap;
            }
            case ICE -> {
                // it runs over one's head from one side to the other
                double a = DICE.nextDouble() * Math.PI * 2, up = Math.min(roof(24), between(8, 24));
                Vec3 from = you.getEyePosition().add(Math.cos(a) * 26, up, Math.sin(a) * 26), over = new Vec3(-Math.cos(a) * 1.05, 0, -Math.sin(a) * 1.05);
                Director.play(Heard.of("crack.ice", from, 0.85F, (float) between(0.8, 1.1)).walks(i -> from.add(over.scale(Math.min(i, 46)))));
                if (DICE.nextInt(3) == 0) Director.later(70 + DICE.nextInt(60), () -> Director.play(Heard.of("crack.ice", behind(24, 120, 8), 0.6F, 0.8F).says(null)));
                return 80;
            }
            case CHAINS -> {
                Vec3 place = behind(between(7, 14), 140, Math.min(roof(14), between(4, 12)));
                // it swings, and each time it touches less
                int at = 0, many = 4 + DICE.nextInt(4);
                for (int i = 0; i < many; i++) {
                    int n = i;
                    Director.later(at, () -> Director.play(Heard.of("chain", place, (float) (0.62 * (1 - 0.1 * n) * between(0.6, 1)), (float) between(0.86, 1.1)).says(n == 0 ? "chain" : null)));
                    at += i % 2 == 0 ? 3 + DICE.nextInt(4) : 13 + DICE.nextInt(9);
                }
                if (DICE.nextBoolean()) Director.later(at + 20 + DICE.nextInt(50), () -> settle("creak.wood", place, 0.45F));
                return at + 40;
            }
            case BELL -> {
                Director.play(Heard.of("bell", behind(between(14, 22), 170, -9), 0.7F, (float) between(0.9, 1.06)).dull(0.3F));
                return 140;
            }
            case DOOR -> {
                Vec3 place = behind(between(18, 26), 120, between(-2, 5));
                boolean creaks = DICE.nextInt(3) > 0;
                if (creaks) Director.play(Heard.of("creak.wood", place, 0.42F, (float) between(1, 1.25)).says(null).dull(0.35F));
                Director.later(creaks ? 34 + DICE.nextInt(26) : 0, () -> Director.play(Heard.of("door", place, 0.75F, (float) between(0.95, 1.12)).dull(0.3F)));
                // somebody has come in
                if (t > 0.42F && Director.bodies() && AFTER[Scene.STRANGER.ordinal()] < time && DICE.nextInt(3) == 0) Director.later(130 + DICE.nextInt(50), () -> play(Scene.STRANGER));
                return 130;
            }
            case KNOCKS -> {
                Vec3 far = wall(6, 20);
                if (far == null) return 0;
                knock("knock", far, 0.8F, 0.35F);
                int at = 100 + DICE.nextInt(60);
                Director.later(at, () -> {
                    // whoever looks at the wall has frightened it away
                    if (!Director.bodies() || Senses.sees(far) > 0.75) Director.still(240);
                    else knock("knock.near", nearer(far, 0.5), 0.6F, 0.2F);
                });
                if (t > 0.55F && DICE.nextBoolean()) Director.later(at + 80 + DICE.nextInt(40), () -> {
                    if (Director.bodies() && Senses.sees(far) < 0.75) knock("knock.near", nearer(far, 0.2), 0.7F, 0.1F);
                });
                return at + 70;
            }
            case SCRATCH -> {
                // along the roof, from in front of one to behind one, and after one when one walks
                double up = Math.min(roof(9) + 0.3, 9), side = between(-3, 3), yaw = Math.toRadians(you.getYRot());
                float pitch = (float) between(1, 1.2);
                int when = 0, many = 11 + DICE.nextInt(8);
                for (int i = 0; i < many; i++) {
                    double along = 6 - when * 0.075;
                    boolean first = i == 0;
                    Director.later(when, () -> {
                        Vec3 at = you.getEyePosition().add(-Math.sin(yaw) * along + Math.cos(yaw) * side, up, Math.cos(yaw) * along + Math.sin(yaw) * side);
                        // it has been seen, or it thinks so
                        if (Senses.sees(at) > 0.8) Director.still(240);
                        else Director.play(Heard.of("scratch", at, (float) between(0.5, 0.8), pitch * (float) between(0.93, 1.08)).says(first ? "scratch" : null));
                    });
                    when += DICE.nextInt(6) == 0 ? 20 + DICE.nextInt(16) : 5 + DICE.nextInt(6);
                }
                return when + 20;
            }
            case DRAG -> {
                Vec3 from = behind(between(13, 18), 60, 0), to = behind(between(9, 14), 60, 0), step = to.subtract(from).scale(1 / 200.0);
                Director.play(Heard.of("drag", from.add(0, -1, 0), 0.75F, (float) between(0.86, 1.04)).walks(i -> from.add(step.scale(i)).add(0, -1, 0)).shy(0.72, () -> Director.still(300)).dull(0.25F));
                return 220;
            }
            case BREATH -> {
                // behind the shoulder, and it stays there
                double side = DICE.nextBoolean() ? 32 : -32, far = between(1.7, 2.6);
                Director.play(Heard.of("breath", behind(far, 0, 0), 0.5F, (float) between(0.82, 1.02)).walks(_ -> {
                    double a = Math.toRadians(you.getYRot() + 180 + side);
                    return you.getEyePosition().add(-Math.sin(a) * far, 0.1, Math.cos(a) * far);
                }));
                return 90;
            }
            case MURMUR -> {
                Vec3 in = wall(3, 11), place = in == null ? behind(between(6, 10), 90, between(-1, 3)) : in;
                Director.play(Heard.of("murmur", place, 0.26F, (float) between(0.86, 1.06)).shy(0.8, () -> Director.still(200)).dull(in == null ? 0 : 0.35F).comes(8));
                return 130;
            }
            case NAME -> {
                return Names.whisper(you, behind(between(2.4, 4), 50, 0));
            }
            case CHOIR -> {
                // only as long as one walks
                if (Director.FEEL.stands > 0) return 0;
                int which = DICE.nextInt(4);
                Vec3 place = behind(between(18, 24), 120, between(2, 9));
                float pitch = (float) between(0.92, 1.04);
                Heard choir = Director.play(Heard.of("choir." + which, place, 0.5F, pitch).comes(30));
                Director.laterStep(30, () -> listen(choir, which, pitch));
                return 260;
            }
            case VOICE -> {
                return voice(you);
            }
            case STRANGER -> {
                return Steps.known() ? Steps.stranger() + 40 : 0;
            }
        }
        return 0;
    }

    /** Three times, not quite evenly, and always with the same hand. */
    private static void knock(String name, Vec3 at, float volume, float dull) {
        float pitch = (float) between(1, 1.16);
        int when = 0;
        for (int i = 0; i < 3; i++) {
            int n = i;
            Director.later(when, () -> Director.play(Heard.of(name, at, volume * (n == 1 ? 0.8F : 1), pitch).says(n == 0 ? name : null).dull(dull)));
            when += 9 + DICE.nextInt(4);
        }
    }

    private static Vec3 nearer(Vec3 far, double share) {
        Vec3 eyes = Director.you().getEyePosition(), to = far.subtract(eyes);
        double d = Math.max(3.5, to.length() * share);
        return eyes.add(to.normalize().scale(d));
    }

    /** The choir breaks off at one stroke when somebody stands still, and only the vault goes on for a moment. */
    private static void listen(Heard choir, int which, float pitch) {
        if (choir.isStopped() || choir.age() > 230) return;
        if (Director.FEEL.stands < 5) {
            Director.laterStep(1, () -> listen(choir, which, pitch));
            return;
        }
        choir.leave(2);
        Director.play(Heard.of("choir.end." + which, choir.at(), 0.55F, pitch));
        Director.still(200);
        if (Journal.ON) Journal.line("the choir breaks off");
    }

    /** The voice of somebody one knows, the one they always have, from where nobody is. */
    private static int voice(LocalPlayer you) {
        Entity best = null;
        for (Entity e : Director.mc().level.entitiesForRendering()) if ((e instanceof Citizen || e instanceof Villager) && e.distanceTo(you) < 48 && (best == null || e.distanceTo(you) < best.distanceTo(you))) best = e;
        boolean villager = best == null ? DICE.nextInt(3) == 0 : best instanceof Villager, woman = best instanceof Citizen c ? c.woman() : DICE.nextBoolean();
        SoundEvent sound = villager ? SoundEvents.VILLAGER_AMBIENT : woman ? SoundEvents.WITCH_AMBIENT : SoundEvents.PILLAGER_AMBIENT;
        float pitch = villager ? 1 : woman ? 1.18F : 1.1F;
        // from the side away from whoever has this voice
        Vec3 place = behind(between(12, 17), 60, 0);
        if (best != null) {
            Vec3 to = you.position().subtract(best.position()).multiply(1, 0, 1);
            Vec3 away = you.getEyePosition().add(to.normalize().scale(between(12, 16)));
            if (to.length() > 1 && Senses.sees(away) < 0.5) place = away;
        }
        Vec3 at = place;
        // the vault says it again, twice, further away each time
        for (int i = 0; i < 3; i++) {
            int n = i;
            Director.later(i * 13, () -> Director.play(new Heard(sound, at.add(at.subtract(you.getEyePosition()).normalize().scale(n * 5)), (villager ? 0.5F : 0.3F) / (1 + n * 1.3F), pitch * (1 - 0.02F * n)).says(n == 0 ? "voice" : null).dull(0.35F + 0.2F * n)));
        }
        return 70;
    }

    // ---- between the scenes

    /**
     * Every few seconds something small, near or far, over or under one: the place is never quite at rest. Now and then two of them hurry after each other. Too little to be written on the screen, except
     * when one is really close. In the long silences not even this is heard.
     */
    static void crumbs() {
        if (--crumb > 0) return;
        crumb = (int) ((DICE.nextInt(4) == 0 ? between(8, 30) : between(45, 170)) * (1.15 - 0.4 * Director.FEEL.tension) / Math.max(0.5, Director.eerie()));
        if (!Director.FEEL.here) return;
        String land = Director.FEEL.land;
        boolean wet = land.equals("sea") ? DICE.nextInt(5) > 1 : DICE.nextInt(4) == 0 && !land.equals("desert"), close = DICE.nextInt(6) == 0;
        // the squares of a die: most of them far away, some half way, a few close by
        double far = close ? between(5, 9) : 26 - 15 * Math.pow(DICE.nextDouble(), 2);
        String what = wet ? "drop" : matter();
        float dull = (float) Math.clamp((far - 7) / 34, 0, 0.6);
        Director.play(Heard.of(what, behind(far, close ? 110 : 180, between(-3, 11)), (float) (close ? between(0.3, 0.45) : between(0.34, 0.68)), (float) between(0.78, 1.18)).says(close ? what : null).dull(dull));
    }

    // ---- the heart

    /** Far below something beats, faster with every noise. It is silent when nothing is wrong, and near the one whose heart can really be heard. */
    static void heart(LocalPlayer you) {
        time++;
        if (--beat > 0) return;
        float how = Math.max(Director.FEEL.noise * 1.1F, (Director.FEEL.tension - 0.42F) * 1.5F);
        if (!Director.FEEL.here || how < 0.16F || Director.FEEL.hondura < 110) {
            beat = 20;
            return;
        }
        how = Math.min(1, how);
        beat = Math.round(Mth.lerp(how, 38, 14));
        Director.play(Heard.of("heart", you.position().add(0, -13, 0), 0.13F + 0.42F * how, 0.94F + 0.14F * how).says(you.tickCount % 200 < beat ? "heart" : null));
    }

    // ---- two who stand together

    /** What both of them hear, at the same place and at the same moment; the server has chosen the number. */
    static void together(int number, Vec3 at) {
        if (Director.you() == null || !Director.FEEL.here || Director.calm() || Director.eerie() <= 0 || Director.hushed() || !Director.bodies()) return;
        String[] all = {"creak.wood", "stone", "door", "knock", "murmur", "crack.ice", "drag", "creak.bone"};
        String what = all[Math.floorMod(number, all.length)];
        if (what.equals("knock")) {
            Director.next(() -> knock(what, at, 0.8F, 0.3F));
            return;
        }
        Director.next(() -> Director.play(Heard.of(what, at, 0.85F, 0.9F + (number % 7) * 0.025F)));
        if (Journal.ON) Journal.line("together " + what);
    }
}
