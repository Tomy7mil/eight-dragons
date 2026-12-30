package dragonrealms.bond;

import dragonrealms.faith.mob.Sign;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/** Places that are about to hurt: what the bosses announce on the floor, creepers that hiss, lit powder. Whoever is clever is somewhere else when it happens. */
public final class Dangers {
    /** One place. @param inside how deep a point is in it, in blocks; 0 or less for safe */
    private record Spot(ServerLevel level, long until, ToDoubleFunction<Vec3> inside) {
    }

    private static final boolean OLYMPUS = ModList.get().isLoaded("olympus_wrath");
    private static final List<Spot> TOLD = new ArrayList<>();

    private Dangers() {
    }

    static void listen() {
        if (OLYMPUS) Olympus.listen();
    }

    static void clear() {
        TOLD.clear();
    }

    /** Somebody of the people is about to strike a whole place. @param by who does it, and stays where they are */
    public static void tell(ServerLevel level, Vec3 at, double radius, int ticks, LivingEntity by) {
        TOLD.add(new Spot(level, level.getGameTime() + ticks, p -> p.distanceToSqr(by.position()) < 0.5 ? 0 : radius - p.distanceTo(at)));
    }

    /** Only loaded together with Wrath of Olympus. */
    private static final class Olympus {
        static void listen() {
            olympus.net.Payloads.WATCHERS.add((level, kind, a, b, scale, extra, life) -> {
                ToDoubleFunction<Vec3> inside = switch (kind) {
                    case TELL_CIRCLE -> p -> Math.abs(p.y - a.y) > 6 ? 0 : scale + 0.4 - p.subtract(a).horizontalDistance();
                    case TELL_RING -> p -> {
                        double d = p.subtract(a).horizontalDistance();
                        return Math.abs(p.y - a.y) > 5 ? 0 : Math.min(scale + 0.4 - d, d - extra + 0.4);
                    };
                    case TELL_CONE -> p -> {
                        Vec3 to = p.subtract(a).horizontal();
                        double d = to.length();
                        if (d > scale + 0.4 || Math.abs(p.y - a.y) > 5) return 0;
                        if (d < 0.8) return 1;
                        double off = Math.toDegrees(Math.acos(Math.clamp(to.scale(1 / d).dot(b.horizontal().normalize()), -1.0, 1.0)));
                        return off > extra + 4 ? 0 : Math.min(scale - d + 0.4, Math.sin(Math.toRadians(Math.min(90, extra + 4 - off))) * d + 0.2);
                    };
                    case TELL_LANE -> p -> {
                        Vec3 to = p.subtract(a).horizontal(), way = b.horizontal().normalize();
                        double on = to.dot(way), off = Math.abs(to.x * way.z - to.z * way.x);
                        return on < -0.5 || on > scale + 0.5 || Math.abs(p.y - a.y) > 5 ? 0 : extra + 0.5 - off;
                    };
                    default -> null;
                };
                if (inside == null) return;
                if (TOLD.size() > 200) TOLD.removeFirst();
                TOLD.add(new Spot(level, level.getGameTime() + life + 4, inside));
            });
        }

        @Nullable
        static ToDoubleFunction<Vec3> zone(Entity e) {
            if (!(e instanceof olympus.entity.Zone zone)) return null;
            double r = zone.radius() * switch (zone.kind()) {
                case WHIRLPOOL, HURRICANE -> 1.8;
                default -> 1;
            } + 0.4;
            return p -> Math.abs(p.y - zone.getY()) > 5 ? 0 : r - p.subtract(zone.position()).horizontalDistance();
        }
    }

    /** All that matters around somebody now. */
    static List<ToDoubleFunction<Vec3>> near(ServerLevel level, LivingEntity who) {
        List<ToDoubleFunction<Vec3>> all = new ArrayList<>();
        long now = level.getGameTime();
        TOLD.removeIf(s -> s.level == level && s.until < now);
        for (Spot s : TOLD) if (s.level == level) all.add(s.inside);
        for (Entity e : level.getEntities(who, who.getBoundingBox().inflate(9, 5, 9))) {
            if (e instanceof Creeper c) {
                if (c.isAlive() && (c.getSwellDir() > 0 || c.isIgnited())) all.add(ball(c, c.isPowered() ? 8 : 4.8));
            } else if (e instanceof PrimedTnt) all.add(ball(e, 5.5));
            else if (e instanceof AreaEffectCloud cloud) {
                if (!(cloud.getOwner() instanceof Player) && harmful(cloud)) all.add(ball(cloud, cloud.getRadius() + 0.5));
            } else if (e instanceof Sign sign) {
                boolean strikes = sign.kind() == Sign.Kind.JUDGEMENT || sign.kind() == Sign.Kind.RUNE, burns = sign.kind() == Sign.Kind.PENTAGRAM;
                if ((burns || strikes && sign.tickCount <= sign.delay()) && !(sign.from() instanceof Player)) all.add(ball(sign, sign.radius() + 0.4));
            } else if (OLYMPUS) {
                ToDoubleFunction<Vec3> zone = Olympus.zone(e);
                if (zone != null) all.add(zone);
            }
        }
        return all;
    }

    private static boolean harmful(AreaEffectCloud cloud) {
        var contents = cloud.get(DataComponents.POTION_CONTENTS);
        if (contents == null) return true;
        for (var effect : contents.getAllEffects()) if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) return true;
        return !contents.hasEffects();
    }

    private static ToDoubleFunction<Vec3> ball(Entity e, double radius) {
        return p -> radius - p.distanceTo(e.position());
    }

    static double depth(List<ToDoubleFunction<Vec3>> all, Vec3 at) {
        double most = 0;
        for (ToDoubleFunction<Vec3> one : all) most = Math.max(most, one.applyAsDouble(at));
        return most;
    }

    /** The closest place out of all of them that one can run to, or the least bad one; null if there is no need. */
    @Nullable
    static Vec3 escape(ServerLevel level, LivingEntity who, List<ToDoubleFunction<Vec3>> all) {
        Vec3 from = who.position(), best = null;
        double least = depth(all, from), turn = who.getRandom().nextDouble();
        if (least <= 0) return null;
        for (double r : new double[]{1.6, 2.6, 3.8, 5.2, 7, 9})
            for (int i = 0; i < 12; i++) {
                double a = (i + turn) * Math.PI / 6;
                Vec3 to = Ground.floor(level, from.add(Math.cos(a) * r, 0, Math.sin(a) * r), 1);
                if (to == null) continue;
                double deep = depth(all, to);
                if (deep >= least || !Ground.clear(level, who, to)) continue;
                if (deep <= 0) return to;
                least = deep;
                best = to;
            }
        return best;
    }
}
