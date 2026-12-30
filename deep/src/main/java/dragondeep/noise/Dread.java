package dragondeep.noise;

import dragondeep.Config;
import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.mob.Creatures;
import dragondeep.mob.StillOne;
import dragonheroes.Allies;
import dragonrealms.bond.Companion;
import dragonrealms.bond.Quips;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * What the dark shows. Seldom, one single thing, and never the same twice in a row: first something small, then something closer, and at last the light itself fails. After that there is nothing for a long time.
 * None of it can hurt, and none of it comes while something real is about. Those who stand together see the same.
 */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class Dread {
    public enum Scene {
        /** eyes, far off, that close when one looks at them */
        EYES(0),
        /** tracks of bare feet beside one's own */
        TRACKS(0),
        /** somebody leans out from behind a trunk at the edge of the light */
        PEEK(1),
        /** the lights that one has left behind go out one after the other, towards oneself */
        SNUFF(1),
        /** the companions fall silent and all look the same way */
        TURN(1),
        /** the light in the hand fails, three times, and each time the still one stands nearer */
        GUTTER(2);

        final int rung;

        Scene(int rung) {
            this.rung = rung;
        }
    }

    /** told to the clients: which scene, and where */
    public record Sight(byte scene, List<BlockPos> at) implements CustomPacketPayload {
        public static final Type<Sight> TYPE = new Type<>(DragonDeep.id("sight"));
        static final StreamCodec<RegistryFriendlyByteBuf, Sight> CODEC = StreamCodec.composite(ByteBufCodecs.BYTE, Sight::scene, BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(64)), Sight::at, Sight::new);

        @Override
        public Type<Sight> type() {
            return TYPE;
        }
    }

    /** set by the client */
    public static BiConsumer<Scene, List<BlockPos>> sight = (_, _) -> {
    };

    private static final class Mind {
        /** ticks until something may happen again, how far it has built up, how long they have been here, ticks since they were hurt */
        int wait = 3000, rung, here, unhurt = 999;
        @Nullable
        Scene last;
        float health;
        final Deque<Vec3> way = new ArrayDeque<>();
    }

    private static final Map<UUID, Mind> MINDS = new HashMap<>();
    private static final double TOGETHER = 24;
    /** ticks after the crossing in which nothing is shown */
    private static final int ARRIVED = 2400;

    private Dread() {
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Sight.TYPE, Sight.CODEC, (s, _) -> sight.accept(Scene.values()[Math.floorMod(s.scene, Scene.values().length)], s.at));
    }

    // ---- when

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!DragonDeep.here(level)) return;
        FAILING.removeIf(g -> !g.tick());
        TURNED.removeIf(t -> !t.tick());
        if (level.getGameTime() % 10 != 0) return;
        List<ServerPlayer> done = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            Mind m = MINDS.computeIfAbsent(p.getUUID(), _ -> new Mind());
            m.here += 10;
            m.unhurt = p.getHealth() < m.health - 0.4F ? 0 : m.unhurt + 10;
            m.health = p.getHealth();
            if (m.way.isEmpty() || m.way.getLast().distanceToSqr(p.position()) > 1) m.way.addLast(p.position());
            while (m.way.size() > 24) m.way.removeFirst();
        }
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || done.contains(p)) continue;
            List<ServerPlayer> all = level.getPlayers(q -> !q.isSpectator() && q.distanceTo(p) < TOGETHER);
            done.addAll(all);
            Mind m = MINDS.get(p.getUUID());
            // whoever joins them shares what they are in for
            for (ServerPlayer q : all) {
                Mind o = MINDS.get(q.getUUID());
                m.wait = Math.max(m.wait, o.wait);
                m.rung = Math.max(m.rung, o.rung);
                if (m.last == null) m.last = o.last;
            }
            m.wait -= 10;
            for (ServerPlayer q : all) {
                Mind o = MINDS.get(q.getUUID());
                o.wait = m.wait;
                o.rung = m.rung;
                o.last = m.last;
            }
            if (m.wait > 0) continue;
            Scene shown = Config.SIGHTS.get() && Config.EERIENESS.get() > 0.05 && fair(level, all) ? next(level, p, all, m) : null;
            RandomSource dice = level.getRandom();
            double eerie = Math.max(0.4, Config.EERIENESS.get());
            if (shown == null) m.wait = 160;
            else {
                m.last = shown;
                if (shown.rung == 2) {
                    // the worst is over
                    m.rung = 0;
                    m.wait = (int) ((10000 + dice.nextInt(6000)) / eerie);
                } else {
                    if (shown.rung >= m.rung && dice.nextInt(3) > 0) m.rung++;
                    m.wait = (int) ((3800 + dice.nextInt(3600)) / eerie);
                }
            }
            for (ServerPlayer q : all) {
                Mind o = MINDS.get(q.getUUID());
                o.wait = m.wait;
                o.rung = m.rung;
                o.last = m.last;
            }
        }
    }

    /** Never while something real is near, somebody is hurt or in the water, under a bell, in a dungeon, at home, or close to somebody great. */
    private static boolean fair(ServerLevel level, List<ServerPlayer> all) {
        for (ServerPlayer p : all) {
            Mind m = MINDS.get(p.getUUID());
            if (m.here < ARRIVED || m.unhurt < 600 || !p.isAlive() || p.getHealth() < p.getMaxHealth() * 0.6F || p.isPassenger() || p.isInWater() || p.isOnFire() || p.isSleeping() || !p.onGround() && !p.isCreative()) return false;
            if (Noise.calm(level, p.blockPosition()) || Airs.hall(level, p.blockPosition()) || Figures.elsewhere(level, p) || lights(level, p) == null) return false;
            if (!level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(26, 16, 26), e -> e instanceof Enemy && !(e instanceof StillOne s && s.imagined()) && e.isAlive() || e.getTarget() == p).isEmpty()) return false;
            if (level.getEntitiesOfClass(StillOne.class, p.getBoundingBox().inflate(70)).stream().anyMatch(s -> !s.isRemoved())) return false;
        }
        return true;
    }

    private static @Nullable Scene next(ServerLevel level, ServerPlayer p, List<ServerPlayer> all, Mind m) {
        for (int rung = m.rung; rung >= 0; rung--) {
            List<Scene> some = new ArrayList<>();
            for (Scene s : Scene.values()) if (s != m.last && (s.rung == rung || rung == 1 && s == Scene.EYES)) some.add(level.getRandom().nextInt(some.size() + 1), s);
            for (Scene s : some) if (show(level, p, all, s, rung)) return s;
        }
        return null;
    }

    /** For trying it out as well. */
    public static boolean show(ServerLevel level, ServerPlayer p, List<ServerPlayer> all, Scene scene, int rung) {
        boolean good = switch (scene) {
            case EYES -> {
                List<BlockPos> at = eyes(level, p, rung == 0 ? 1 + level.getRandom().nextInt(2) : 4 + level.getRandom().nextInt(5), rung == 0 ? 20 : 13);
                yield !at.isEmpty() && tell(all, scene, at);
            }
            case TRACKS -> walked(p) > 15 && tell(all, scene, List.of(p.blockPosition()));
            case PEEK -> peek(level, p, all);
            case SNUFF -> {
                List<BlockPos> at = lights(level, p);
                yield at != null && at.size() >= 3 && tell(all, scene, at);
            }
            case TURN -> turn(level, p, all);
            case GUTTER -> gutter(level, p, all);
        };
        if (good && scene != Scene.EYES && scene != Scene.TRACKS) all.forEach(q -> Figures.later(q, 2400));
        return good;
    }

    private static boolean tell(List<ServerPlayer> all, Scene scene, List<BlockPos> at) {
        for (ServerPlayer q : all) PacketDistributor.sendToPlayer(q, new Sight((byte) scene.ordinal(), at));
        return true;
    }

    /** how far somebody has walked of late */
    private static double walked(ServerPlayer p) {
        Mind m = MINDS.get(p.getUUID());
        double sum = 0;
        Vec3 last = null;
        if (m != null) for (Vec3 v : m.way) {
            if (last != null && v.distanceTo(last) < 6) sum += v.distanceTo(last);
            last = v;
        }
        return sum;
    }

    // ---- where

    private static Vec3 way(ServerPlayer p, double turn) {
        return Vec3.directionFromRotation(0, p.getYRot()).yRot((float) turn);
    }

    /** The ground below a point, not much higher or lower than somebody, or null. */
    private static @Nullable BlockPos ground(ServerLevel level, Vec3 at, double feet, int up, int down) {
        BlockPos.MutableBlockPos q = BlockPos.containing(at.x, feet + up, at.z).mutable();
        if (!level.isLoaded(q)) return null;
        for (int k = 0; k <= up + down; k++, q.move(0, -1, 0)) if (level.getBlockState(q.below()).isSolidRender() && level.getBlockState(q).getCollisionShape(level, q).isEmpty() && level.getFluidState(q).isEmpty()) return q.immutable();
        return null;
    }

    private static boolean sees(ServerLevel level, ServerPlayer p, Vec3 at) {
        return level.clip(new ClipContext(p.getEyePosition(), at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
    }

    /** In the dark, in front of somebody and to the sides. */
    private static List<BlockPos> eyes(ServerLevel level, ServerPlayer p, int many, double least) {
        List<BlockPos> all = new ArrayList<>();
        RandomSource dice = level.getRandom();
        for (int i = 0; i < 160 && all.size() < many; i++) {
            Vec3 at = p.position().add(way(p, (dice.nextDouble() - 0.5) * 3).scale(least + dice.nextDouble() * 14));
            BlockPos q = ground(level, at, p.getY(), 8, 10);
            if (q == null || level.getBrightness(LightLayer.BLOCK, q.above()) > 1 || !sees(level, p, Vec3.atCenterOf(q).add(0, 0.9, 0))) continue;
            if (all.stream().allMatch(o -> o.distSqr(q) > 9)) all.add(q);
        }
        return all;
    }

    /** The lights around that can be blown out, from far to near, but for the last ones; null where somebody lives. */
    private static @Nullable List<BlockPos> lights(ServerLevel level, ServerPlayer p) {
        List<BlockPos> all = new ArrayList<>();
        int home = 0;
        SectionPos mid = SectionPos.of(p.blockPosition());
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(mid.x() + x, mid.z() + z);
            if (chunk == null) continue;
            for (int y = -2; y <= 2; y++) {
                int k = chunk.getSectionIndexFromSectionY(mid.y() + y);
                if (k < 0 || k >= chunk.getSectionsCount()) continue;
                LevelChunkSection s = chunk.getSection(k);
                if (s.hasOnlyAir() || !s.maybeHas(Dark::can)) continue;
                BlockPos from = SectionPos.of(mid.x() + x, mid.y() + y, mid.z() + z).origin();
                for (int i = 0; i < 4096; i++) {
                    BlockState b = s.getBlockState(i & 15, i >> 8, i >> 4 & 15);
                    // those that somebody has set up, not those that were there
                    if (!Dark.can(b) || b.getBlock() instanceof dragondeep.block.Shy && !b.getValue(dragondeep.block.Shy.STEADY)) continue;
                    BlockPos at = from.offset(i & 15, i >> 8, i >> 4 & 15);
                    double far = Math.sqrt(at.distSqr(p.blockPosition()));
                    if (far < 14) home++;
                    if (far >= 6 && far < 46 && Math.abs(at.getY() - p.getY()) < 12) all.add(at);
                }
            }
        }
        // so many lights close together: this is a home, and it is left alone
        if (home > 7) return null;
        all.sort(Comparator.comparingDouble(q -> -q.distSqr(p.blockPosition())));
        return all.size() > 16 ? List.copyOf(all.subList(all.size() - 16, all.size())) : all;
    }

    // ---- somebody behind a trunk

    private static boolean peek(ServerLevel level, ServerPlayer p, List<ServerPlayer> all) {
        RandomSource dice = level.getRandom();
        for (int i = 0; i < 90; i++) {
            Vec3 dir = way(p, (dice.nextBoolean() ? 1 : -1) * (0.08 + dice.nextDouble() * 0.74));
            // what stands in the way, as tall as it is
            double near = 99;
            boolean stands = true;
            for (double up : new double[]{1.4, 3.4}) {
                Vec3 from = p.position().add(0, up, 0);
                HitResult hit = level.clip(new ClipContext(from, from.add(dir.scale(11)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
                stands &= hit.getType() == HitResult.Type.BLOCK && hit.getLocation().distanceTo(from) > 4;
                near = Math.min(near, hit.getLocation().distanceTo(from));
            }
            if (!stands) continue;
            Vec3 wall = p.position().add(dir.scale(near));
            for (double deep = 1; deep < 5; deep += 0.7) for (int side : new int[]{1, -1}) for (double far = 0.6; far < 4.2; far += 0.4) {
                Vec3 across = dir.yRot((float) (Math.PI / 2 * side)), spot = wall.add(dir.scale(deep)).add(across.scale(far));
                BlockPos q = ground(level, spot, p.getY(), 4, 5);
                if (q == null || spot.distanceTo(p.position()) > 14) continue;
                Vec3 out = new Vec3(spot.x, q.getY(), spot.z), back = out.subtract(across.scale(1.15));
                if (!level.noCollision(Creatures.STILL_ONE.get().getDimensions().makeBoundingBox(out).deflate(0.15)) || !level.noCollision(Creatures.STILL_ONE.get().getDimensions().makeBoundingBox(back).deflate(0.15))) continue;
                boolean hidden = true;
                for (double up : new double[]{0.8, 2.4, 3.7}) hidden &= !sees(level, p, back.add(0, up, 0)) && !sees(level, p, back.add(across.scale(0.3)).add(0, up, 0));
                if (!hidden || !sees(level, p, out.add(0, 3.6, 0)) || !sees(level, p, out.add(0, 2, 0))) continue;
                if (level.getBrightness(LightLayer.BLOCK, BlockPos.containing(out.add(0, 3, 0))) > 9) continue;
                StillOne one = image(level, back, p);
                if (one == null) return false;
                one.lean(p, back, out);
                return tell(all, Scene.PEEK, List.of(BlockPos.containing(out.add(0, 2, 0))));
            }
        }
        return false;
    }

    private static @Nullable StillOne image(ServerLevel level, Vec3 at, ServerPlayer p) {
        StillOne one = Creatures.STILL_ONE.get().create(level, EntitySpawnReason.EVENT);
        if (one == null) return null;
        one.snapTo(at.x, at.y, at.z, 0, 0);
        one.image(p);
        level.addFreshEntity(one);
        return one;
    }

    // ---- the companions

    private static final class Turned {
        final List<Mob> who;
        final Vec3 at;
        /** where each of them looks now */
        final Map<Mob, Float> looks = new HashMap<>();
        int left = 96;

        Turned(List<Mob> who, Vec3 at) {
            this.who = who;
            this.at = at;
        }

        boolean tick() {
            this.who.removeIf(m -> !m.isAlive() || m.getTarget() != null || m.hurtTime > 0);
            for (Mob m : this.who) {
                m.getNavigation().stop();
                // their own thoughts turn their heads as well: this comes after them
                Vec3 to = this.at.subtract(m.getEyePosition());
                float want = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90, now = net.minecraft.util.Mth.approachDegrees(this.looks.getOrDefault(m, m.getYHeadRot()), want, 8);
                this.looks.put(m, now);
                m.setYHeadRot(now);
                m.setYRot(now);
                m.setYBodyRot(net.minecraft.util.Mth.approachDegrees(m.yBodyRot, now, 6));
                m.setXRot((float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
            }
            return --this.left > 0 && !this.who.isEmpty();
        }
    }

    private static final List<Turned> TURNED = new ArrayList<>();

    private static boolean turn(ServerLevel level, ServerPlayer p, List<ServerPlayer> all) {
        List<Mob> who = new ArrayList<>();
        for (LivingEntity e : Allies.near(p, 16)) if (e instanceof Mob m && !m.isSleeping() && !m.isVehicle() && !m.isPassenger() && m.getTarget() == null && (e instanceof Companion || e instanceof net.minecraft.world.entity.animal.wolf.Wolf)) who.add(m);
        if (who.stream().noneMatch(Companion.class::isInstance)) return false;
        List<BlockPos> dark = eyes(level, p, 1, 15);
        if (dark.isEmpty()) return false;
        TURNED.add(new Turned(who, Vec3.atCenterOf(dark.getFirst()).add(0, 1.4, 0)));
        all.forEach(q -> Quips.hush(q, 700));
        return tell(all, Scene.TURN, dark);
    }

    // ---- the light in the hand

    /** in ticks: from when on the light is there (1), flickers (2) or is gone (0); the last one ends it */
    private static final int[][] FLAME = {{0, 2}, {12, 0}, {38, 1}, {92, 2}, {102, 0}, {132, 1}, {184, 2}, {190, 0}, {226, 1}, {262, 2}, {268, 0}, {288, 1}};
    /** where the still one stands when the light comes back: how far away */
    private static final Map<Integer, Double> STANDS = Map.of(16, 11.5, 106, 8.2, 194, 5.4);
    public static final int FAILS = 288;

    /** How the light is after so many ticks: 1 as always, 0 gone. */
    public static int flame(int t) {
        int now = 1;
        for (int[] f : FLAME) if (t >= f[0]) now = f[1];
        return now;
    }

    private static final class Failing {
        final ServerLevel level;
        final ServerPlayer lead;
        final List<ServerPlayer> all;
        @Nullable
        StillOne one;
        int t;

        Failing(ServerLevel level, ServerPlayer lead, List<ServerPlayer> all) {
            this.level = level;
            this.lead = lead;
            this.all = all;
        }

        boolean tick() {
            this.t++;
            boolean good = this.t < FAILS && this.lead.isAlive() && this.lead.level() == this.level;
            for (ServerPlayer p : this.all) good &= p.hurtTime == 0 && !p.isSprinting();
            if (good && this.t % 10 == 0) good = firm(this.level, this.lead) && this.level.getEntitiesOfClass(Mob.class, this.lead.getBoundingBox().inflate(24), e -> e != this.one && (e.getTarget() == this.lead || e instanceof Enemy && e.isAggressive())).isEmpty();
            // it is only seen when the light comes back, and gone before it is there for good
            Double far = STANDS.get(this.t);
            if (this.one != null && (!good || this.t == 270 || this.one.isRemoved())) {
                this.one.discard();
                this.one = null;
            }
            if (good && far != null) {
                if (this.one != null) this.one.discard();
                Vec3 at = this.spot(far);
                this.one = at == null ? null : image(this.level, at, this.lead);
                if (this.one != null) this.one.setSilent(true);
                if (this.one != null && far < 6) this.one.play("listen");
            }
            if (!good) tell(this.all, Scene.GUTTER, List.of(BlockPos.ZERO));
            return good;
        }

        private @Nullable Vec3 spot(double far) {
            for (int i = 0; i < 30; i++) {
                Vec3 at = this.lead.position().add(way(this.lead, (this.level.getRandom().nextDouble() - 0.5) * 0.04 * i).scale(far));
                BlockPos q = ground(this.level, at, this.lead.getY(), 2, 2);
                if (q == null) continue;
                Vec3 foot = Vec3.atBottomCenterOf(q);
                if (this.level.noCollision(Creatures.STILL_ONE.get().getDimensions().makeBoundingBox(foot)) && sees(this.level, this.lead, foot.add(0, 3.6, 0)) && sees(this.level, this.lead, foot.add(0, 1, 0))) return foot;
            }
            return null;
        }
    }

    private static final List<Failing> FAILING = new ArrayList<>();

    private static boolean gutter(ServerLevel level, ServerPlayer p, List<ServerPlayer> all) {
        if (all.stream().noneMatch(q -> Glimmer.of(q) >= 5)) return false;
        for (ServerPlayer q : all) if (!firm(level, q)) return false;
        List<BlockPos> other = lights(level, p);
        // where other lights stand nothing gets dark
        if (other == null || other.stream().anyMatch(q -> q.closerThan(p.blockPosition(), 18)) || !FAILING.isEmpty()) return false;
        Failing g = new Failing(level, p, List.copyOf(all));
        if (g.spot(11.5) == null) return false;
        FAILING.add(g);
        return tell(all, Scene.GUTTER, List.of(p.blockPosition()));
    }

    /** What is left of a light that somebody holds. */
    static int held(ServerPlayer p, int light) {
        for (Failing g : FAILING) if (g.all.contains(p)) return switch (flame(g.t)) {
            case 0 -> 0;
            case 2 -> 5 + p.getRandom().nextInt(8);
            default -> light;
        };
        return light;
    }

    /** No fall within a few steps: whoever stands in the dark for a moment must not come to harm by it. */
    private static boolean firm(ServerLevel level, ServerPlayer p) {
        for (int i = 0; i < 12; i++) for (int r = 1; r <= 6; r++) {
            BlockPos.MutableBlockPos q = BlockPos.containing(p.getX() + Math.cos(i * Math.PI / 6) * r, p.getY() + 0.5, p.getZ() + Math.sin(i * Math.PI / 6) * r).mutable();
            boolean firm = false;
            for (int down = 0; down < 5 && !firm; down++, q.move(0, -1, 0)) {
                if (!level.getFluidState(q).isEmpty()) return false;
                firm = !level.getBlockState(q).getCollisionShape(level, q).isEmpty();
            }
            if (!firm) return false;
        }
        return true;
    }

    // ---- the end

    @SubscribeEvent
    public static void onChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        Mind m = MINDS.get(event.getEntity().getUUID());
        if (m == null) return;
        m.here = 0;
        m.way.clear();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        MINDS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        MINDS.clear();
        TURNED.clear();
        FAILING.clear();
    }
}
