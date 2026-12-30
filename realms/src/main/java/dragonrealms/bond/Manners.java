package dragonrealms.bond;

import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Minds;
import dragonrealms.people.Trait;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What a player says without words, as players do: ducks twice for a greeting, jumps for joy, waves an arm, nods or shakes the head, looks at something for a while or holds something out. People see it and answer in the same way. */
public final class Manners {
    /** What is known of the body of a player. */
    private static final class Body {
        boolean ducked, high;
        int ducks, duckSince, hops, hopSince, waves, waveSince;
        @Nullable
        Object swing;
        Vec3 stood = Vec3.ZERO;
        float yaw, pitch, turned, bent;
        int yaws, pitches, yawSince, pitchSince, yawWay, pitchWay;
        /** what the eyes are on, and for how long */
        @Nullable
        BlockPos block;
        int entity = -1, stare, calm;
        ItemStack held = ItemStack.EMPTY;
        int shows;
        final Map<String, Integer> seen = new HashMap<>();
    }

    private static final Map<UUID, Body> ALL = new HashMap<>();

    private Manners() {
    }

    static void clear() {
        ALL.clear();
    }

    static void gone(ServerPlayer player) {
        ALL.remove(player.getUUID());
    }

    // ---- every tick

    static void tick(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator()) return;
        Body b = ALL.computeIfAbsent(p.getUUID(), _ -> new Body());
        int t = p.tickCount;
        if (t < b.duckSince || t < b.hopSince || t < b.calm - 400) {
            ALL.put(p.getUUID(), b = new Body());
        }
        head(p, b, t);
        boolean ducks = p.isShiftKeyDown();
        if (ducks != b.ducked) {
            b.ducked = ducks;
            if (t - b.duckSince > 30) {
                b.ducks = 0;
                b.duckSince = t;
            }
            if (++b.ducks >= 4) {
                b.ducks = 0;
                if (t > b.calm) greeted(p, b, t);
            }
        }
        boolean up = !p.onGround() && p.getDeltaMovement().y > 0.1 || p.getY() - b.stood.y > 0.6 && !p.onGround();
        if (up && !b.high) {
            if (t - b.hopSince > 50 || p.position().subtract(b.stood).horizontalDistanceSqr() > 2.5) {
                b.hops = 0;
                b.hopSince = t;
            }
            if (++b.hops >= 3) {
                b.hops = 0;
                if (t > b.calm) hopped(p, b, t);
            }
        }
        b.high = up;
        if (p.onGround()) b.stood = p.position();
        Object swing = p.getCurrentSwing();
        if (swing != null && swing != b.swing) {
            if (t - b.waveSince > 30) {
                b.waves = 0;
                b.waveSince = t;
            }
            if (++b.waves == 2 && t > b.calm && b.entity >= 0) waved(p, b, t);
        }
        b.swing = swing;
        if (t % 4 == p.getId() % 4) stare(p, b, t);
    }

    // ---- yes and no

    /** The head goes up and down, or from side to side, some times in a row. */
    private static void head(ServerPlayer p, Body b, int t) {
        float yaw = Mth.wrapDegrees(p.getYRot() - b.yaw), pitch = p.getXRot() - b.pitch;
        b.yaw = p.getYRot();
        b.pitch = p.getXRot();
        if (Math.abs(yaw) > 60 || Math.abs(pitch) > 60) return;
        int way = yaw > 0.4 ? 1 : yaw < -0.4 ? -1 : 0;
        if (way != 0 && way != b.yawWay) {
            if (Math.abs(b.turned) >= 11) {
                if (t - b.yawSince > 34) b.yaws = 0;
                if (b.yaws++ == 0) b.yawSince = t;
            }
            b.yawWay = way;
            b.turned = 0;
        }
        b.turned += yaw;
        way = pitch > 0.4 ? 1 : pitch < -0.4 ? -1 : 0;
        if (way != 0 && way != b.pitchWay) {
            if (Math.abs(b.bent) >= 8) {
                if (t - b.pitchSince > 34) b.pitches = 0;
                if (b.pitches++ == 0) b.pitchSince = t;
            }
            b.pitchWay = way;
            b.bent = 0;
        }
        b.bent += pitch;
        boolean yes = b.pitches >= 3 && b.pitches > b.yaws, no = b.yaws >= 3 && b.yaws > b.pitches;
        if (!yes && !no) return;
        b.yaws = b.pitches = 0;
        if (Ideas.answer(p, yes) || t < b.calm) return;
        // no question: whoever is looked at nods too
        if (b.entity >= 0 && p.level().getEntity(b.entity) instanceof Citizen c && c.distanceToSqr(p) < 49) {
            b.calm = t + 80;
            Shows.play(c, yes ? Shows.What.NOD : Shows.What.LAUGH, 8, p, null);
            if (c instanceof Companion) Quips.say(c, p, yes ? "nod.yes" : "nod.no", 1200);
        }
    }

    // ---- greetings

    /** Whoever would answer: the ones of the player, the one that is looked at, and else who stands close before the eyes. */
    static List<Citizen> around(ServerPlayer p, double range, int most) {
        ServerLevel level = p.level();
        Vec3 look = p.getLookAngle();
        List<Citizen> all = new ArrayList<>(level.getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(range, 4, range), c -> {
            if (!Shows.free(c) || c.outlaw() || c.distanceToSqr(p) > range * range) return false;
            if (c instanceof Companion m && m.lead() == p) return true;
            Vec3 way = c.getEyePosition().subtract(p.getEyePosition());
            return (way.length() < 3 || way.normalize().dot(look) > 0.55) && c.hasLineOfSight(p);
        }));
        all.sort(Comparator.comparingDouble(c -> c.distanceToSqr(p) - (c instanceof Companion m && m.lead() == p ? 60 : 0)));
        return all.size() > most ? all.subList(0, most) : all;
    }

    private static boolean likes(ServerPlayer p, Citizen c) {
        return c.bonded() || Minds.liking(p, c) > -25;
    }

    private static void greeted(ServerPlayer p, Body b, int t) {
        List<Citizen> all = around(p, 9, 4);
        if (all.isEmpty()) return;
        b.calm = t + 60;
        int i = 0;
        for (Citizen c : all) {
            if (!likes(p, c)) {
                if (i == 0) Quips.say(c, p, "greet.cold", 900);
                continue;
            }
            Shows.play(c, Shows.What.BOB, 7 + i * 6 + c.getRandom().nextInt(6), p, null);
            if (i++ == 0 && c.getRandom().nextInt(3) > 0) Shows.after(24, () -> Quips.say(c, p, c.bonded() ? "greet.mate" : "greet.bob", 900));
        }
    }

    private static void hopped(ServerPlayer p, Body b, int t) {
        List<Citizen> all = around(p, 9, 4);
        b.calm = t + 60;
        int i = 0;
        for (Citizen c : all) {
            if (!likes(p, c) || c.act().seated()) continue;
            boolean dull = Trait.of(c.guise()).contains(Trait.GRUMPY) || Trait.of(c.guise()).contains(Trait.LAZY);
            if (!dull) Shows.play(c, Shows.What.HOP, 6 + i * 5 + c.getRandom().nextInt(6), p, null);
            if (i++ == 0) Shows.after(20, () -> Quips.say(c, p, dull ? "hop.dull" : "hop", 1200));
        }
    }

    private static void waved(ServerPlayer p, Body b, int t) {
        if (!(p.level().getEntity(b.entity) instanceof Citizen c) || c.distanceToSqr(p) < 9 || !Shows.free(c) || !likes(p, c)) return;
        b.calm = t + 60;
        Shows.play(c, Shows.What.WAVE, 10, p, null);
        Shows.after(26, () -> Quips.say(c, p, c.bonded() ? "greet.mate" : "greet.wave", 900));
    }

    // ---- where the eyes are

    private static void stare(ServerPlayer p, Body b, int t) {
        ServerLevel level = p.level();
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(30));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, eye, end, p.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1), e -> e instanceof LivingEntity && e.isPickable(), eye.distanceToSqr(end));
        int entity = hit == null ? -1 : hit.getEntity().getId();
        BlockPos at = hit != null || block.getType() == HitResult.Type.MISS ? null : block.getBlockPos();
        boolean same = entity >= 0 ? entity == b.entity : at != null && b.entity < 0 && b.block != null && at.closerThan(b.block, 1.6);
        b.entity = entity;
        b.stare = same ? b.stare + 4 : 0;
        if (!same) b.block = at;
        if (entity >= 0 && level.getEntity(entity) instanceof Citizen c && c.distanceToSqr(p) < 20) shows(p, b, c, t);
        else b.shows = 0;
        if (b.stare < 28 || b.stare % 40 != 28) return;
        // "what are you looking at?": the others look there too
        Vec3 to = entity >= 0 ? level.getEntity(entity).getEyePosition() : at == null ? null : Vec3.atCenterOf(at);
        if (to == null) return;
        for (Companion c : Band.near(p, 14)) if (c.getId() != entity && !c.battle.on() && !c.chores.busy() && c.stride.idle() && c.getRandom().nextInt(4) > 0) c.wits.regard(to, 46 + c.getRandom().nextInt(40));
        if (b.stare > 60 && to.distanceToSqr(eye) < 20 * 20) Eyes.wonder(p, at, entity >= 0 ? level.getEntity(entity) : null);
    }

    /** Something held out to somebody for a moment, without a word. */
    private static void shows(ServerPlayer p, Body b, Citizen c, int t) {
        ItemStack held = p.getMainHandItem();
        if (held.isEmpty() || !ItemStack.isSameItem(held, b.held)) {
            b.held = held.copy();
            b.shows = 0;
            return;
        }
        b.shows += 4;
        if (b.shows != 36 || !Shows.free(c) || !likes(p, c)) return;
        String kind = Care.kind(c, held);
        if (kind == null || t - b.seen.getOrDefault(kind, -100000) < 4000) return;
        b.seen.put(kind, t);
        if (c.act() == Act.IDLE && kind.equals("flower")) Shows.play(c, Shows.What.CHEER, 6, p, null);
        Quips.say(c, p, "shows." + kind, 200, held.getHoverName());
    }

    /** The one that a player looks at, if there is anybody. */
    @Nullable
    static Citizen looked(ServerPlayer p) {
        Body b = ALL.get(p.getUUID());
        return b != null && b.entity >= 0 && p.level().getEntity(b.entity) instanceof Citizen c ? c : null;
    }

    @Nullable
    static LivingEntity target(ServerPlayer p) {
        Body b = ALL.get(p.getUUID());
        return b != null && b.entity >= 0 && p.level().getEntity(b.entity) instanceof LivingEntity e ? e : null;
    }

    /** The block that the player looks at, and which side of it, as far as one can shout; or null. */
    static net.minecraft.world.phys.@Nullable BlockHitResult points(ServerPlayer p) {
        var eye = p.getEyePosition();
        var hit = p.level().clip(new net.minecraft.world.level.ClipContext(eye, eye.add(p.getLookAngle().scale(32)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? null : hit;
    }

    @Nullable
    static BlockPos block(ServerPlayer p) {
        Body b = ALL.get(p.getUUID());
        return b == null ? null : b.block;
    }
}
