package dragonrealms.date;

import com.mojang.serialization.Codec;
import dragonrealms.DragonRealms;
import dragonrealms.Safely;
import dragonrealms.bond.Band;
import dragonrealms.bond.Bonds;
import dragonrealms.bond.Companion;
import dragonrealms.bond.Dear;
import dragonrealms.bond.Ground;
import dragonrealms.bond.Soul;
import dragonrealms.bond.Stride;
import dragonrealms.bond.Tie;
import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Said;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Keeps what has been agreed to, and everything of that kind that is going on. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Dates extends SavedData {
    private static final Codec<Dates> CODEC = Plan.CODEC.listOf().optionalFieldOf("plans", List.of()).codec().xmap(Dates::new, d -> List.copyOf(d.plans));
    private static final SavedDataType<Dates> TYPE = new SavedDataType<>(DragonRealms.id("dates"), Dates::new, CODEC, null);
    /** before the hour, in ticks: when the table is laid; and when the small panel begins to show the way */
    private static final int LAID = 900, SOON = 2400;

    private static final List<Scene> LIVE = new ArrayList<>();
    private static final Map<UUID, DateNet.Panel> SHOWN = new HashMap<>();

    private final List<Plan> plans = new ArrayList<>();

    private Dates() {
    }

    private Dates(List<Plan> plans) {
        this.plans.addAll(plans);
        // whatever was going on when the world stopped has not been anybody's fault
        this.plans.removeIf(p -> !p.state.equals("set"));
    }

    static Dates of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    // ---- plans

    @Nullable
    Plan plan(ServerPlayer player) {
        for (Plan p : this.plans) if (p.player.equals(player.getUUID())) return p;
        return null;
    }

    /** Whether somebody has something to do with any player already. */
    boolean busy(long soul) {
        for (Plan p : this.plans) if (p.soul == soul) return true;
        return false;
    }

    void add(Plan plan) {
        this.plans.removeIf(p -> p.player.equals(plan.player));
        this.plans.add(plan);
        this.setDirty();
    }

    void drop(Plan plan) {
        this.plans.remove(plan);
        this.setDirty();
    }

    // ---- what goes on

    @Nullable
    public static Scene in(ServerPlayer player) {
        for (Scene s : LIVE) if (!s.over && s.has(player)) return s;
        return null;
    }

    /** Whether somebody or a player is out for the evening, or has one with somebody in the next moments: then nobody comes with other ideas. @param ticks of the clock */
    public static boolean soon(ServerPlayer player, long soul, int ticks) {
        if (in(player) != null || playing(soul)) return true;
        long now = Plan.clock(player.level());
        for (Plan p : of(player.level()).plans) if ((p.player.equals(player.getUUID()) || p.soul == soul) && p.due() - now < ticks) return true;
        return false;
    }

    static void begin(Scene scene) {
        LIVE.add(scene);
    }

    static void over(Scene scene) {
        if (scene instanceof Supper s) of(s.level).drop(s.plan);
    }

    /** The player has gone away again before it began: it can still begin. */
    static void suspend(Supper scene) {
        scene.clean();
        scene.plan.state = "set";
        home(scene.level, scene.soul);
    }

    static void choose(ServerPlayer player, int scene, int answer) {
        for (Scene s : List.copyOf(LIVE)) if (s.id == scene && !s.over && s.has(player)) Safely.run("An answer", () -> s.choose(player, answer));
    }

    static void stepped(ServerPlayer player, int scene, int grade) {
        for (Scene s : List.copyOf(LIVE)) if (s.id == scene && !s.over && s.has(player)) s.stepped(player, grade);
    }

    /** They have waited for nothing. */
    static void missed(Supper scene) {
        scene.clean();
        of(scene.level).drop(scene.plan);
        missed(scene.host(), scene.plan, scene.soul);
        home(scene.level, scene.soul);
    }

    private static void missed(ServerPlayer player, Plan plan, @Nullable Soul soul) {
        panel(player, null);
        if (soul == null) return;
        Tie tie = Dear.bind(player, soul.id);
        int day = Dear.day(player);
        Dear.mark(tie, "stood", day);
        Dear.like(player, soul.id, plan.love ? -7 : -5, "stood up");
        if (plan.love) {
            tie.love = Math.max(0, tie.love - (plan.special ? 8 : 5));
            if (tie.couple()) tie.quarrel = day + 2;
        }
        soul.remember("waited");
        Dear.tell(player, Component.translatable("date.dragon_realms.missed." + (plan.love ? "love" : "friend"), soul.title()));
    }

    // ---- the clock

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (Scene s : List.copyOf(LIVE)) {
            if (!s.over && !Safely.run("An evening", s::tick)) {
                s.clean();
                over(s);
            }
        }
        LIVE.removeIf(s -> s.over);
        LEAVING.removeIf(l -> l.tick());
        Hands.tick();
        if (server.getTickCount() % 20 == 3) for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) if (p.tickCount > 60) Safely.run("What has been agreed to", () -> look(p));
    }

    private static void look(ServerPlayer player) {
        ServerLevel level = player.level();
        Dates all = of(level);
        // left over from an evening that a crash has ended
        for (Soul s : Bonds.of(player).band(player.getUUID())) if (s.outing.equals(Band.DATE) && !playing(s.id)) Band.release(level, s);
        Plan plan = all.plan(player);
        if (plan == null) {
            panel(player, in(player) instanceof Company c ? c.panel(player) : null);
            return;
        }
        Soul soul = Bonds.of(player).soul(plan.soul);
        if (soul == null || soul.life == Soul.Life.DEAD || !Dear.near(player, soul) && !playing(plan.soul)) {
            all.drop(plan);
            if (soul != null) Dear.tell(player, Story.text("off", soul.title()));
            panel(player, null);
            return;
        }
        long left = plan.due() - Plan.clock(level);
        boolean on = in(player) instanceof Supper s && s.plan == plan;
        if (!on && plan.state.equals("set")) {
            if (left < -Supper.WAITS) {
                all.drop(plan);
                missed(player, plan, soul);
                return;
            }
            if (left < LAID && in(player) == null && player.level().dimension().equals(plan.at.dimension()) && plan.at.pos().closerToCenterThan(player.position(), 90) && level.isLoaded(plan.at.pos())) start(player, plan, soul);
        }
        if (plan.state.equals("on")) panel(player, null);
        else show(player, plan, soul, left);
    }

    private static boolean playing(long soul) {
        for (Scene s : LIVE) for (Actor a : s.actors) if (!s.over && a.body.soul() == soul) return true;
        for (Leaving l : LEAVING) if (l.soul != null && l.soul.id == soul) return true;
        return false;
    }

    private static void show(ServerPlayer player, Plan plan, Soul soul, long left) {
        boolean waits = in(player) instanceof Supper s && s.plan == plan;
        int minutes = (int) Math.max(1, (left + 1199) / 1200);
        Component when = left > SOON ? Story.text(plan.day > Plan.today(player.level()) ? "panel.tomorrow" : "panel.later", minutes) : left > 0 ? Story.text("panel.soon", minutes) : Story.text("panel.now", Math.max(1, (Supper.WAITS + left + 1199) / 1200));
        if (left <= 0 && (plan.place.equals("sky") || plan.place.equals("wild"))) when = Story.text("panel.go");
        Component where = Story.text("place." + plan.place, soul.title(), plan.town);
        panel(player, new DateNet.Panel(Story.text(plan.place.equals("sky") ? "panel.sky" : plan.place.equals("wild") ? "panel.wild" : plan.love ? "panel.love" : "panel.friends", soul.title()), when, where, plan.at.pos(), plan.at.dimension().equals(player.level().dimension()), left > SOON ? 0 : left > 0 && !waits ? 1 : 2, plan.love));
    }

    static void panel(ServerPlayer player, DateNet.@Nullable Panel panel) {
        DateNet.Panel p = panel == null ? DateNet.Panel.NOTHING : panel;
        if (p.equals(SHOWN.getOrDefault(player.getUUID(), DateNet.Panel.NOTHING))) return;
        SHOWN.put(player.getUUID(), p);
        DateNet.send(player, p);
    }

    /** The table is laid and they come. @return whether it could begin */
    static boolean start(ServerPlayer player, Plan plan, Soul soul) {
        ServerLevel level = player.level();
        int people = plan.family ? 5 : 2 + (int) (plan.love ? 0 : level.players().stream().filter(p -> p != player && !p.isSpectator() && p.distanceToSqr(player) < 40 * 40).count());
        Venue venue = null;
        if (plan.place.equals("tavern") && soul.realm != null) {
            // the town knows its taverns only while it is awake
            BlockPos near = plan.at.pos();
            List<BlockPos> taverns = Folks.taverns(level, soul.realm, Vec3.atCenterOf(near));
            if (!taverns.isEmpty() && level.isLoaded(taverns.getFirst()) && taverns.getFirst().closerThan(near, 200)) plan.at = net.minecraft.core.GlobalPos.of(level.dimension(), Venue.tavern(level, taverns, 90));
        }
        for (int n = people; n >= 2 && venue == null; n--) venue = switch (plan.place) {
            case "sky", "wild" -> Venue.blanket(level, plan.at.pos(), plan.place.equals("sky") ? look(level, plan) : Float.NaN);
            default -> Venue.table(level, plan.at.pos(), 9, n);
        };
        if (venue == null && plan.place.equals("theirs") && soul.realm != null) {
            // there are houses in which one can hardly turn round
            List<BlockPos> taverns = Folks.taverns(level, soul.realm, Vec3.atCenterOf(plan.at.pos()));
            if (!taverns.isEmpty()) for (int n = people; n >= 2 && venue == null; n--) venue = Venue.table(level, Venue.tavern(level, taverns, 90), 9, n);
            if (venue != null) {
                plan.place = "tavern";
                Dear.tell(player, Story.text("instead", soul.title()));
            }
        }
        if (venue == null) venue = Venue.near(level, plan.at.pos(), plan.place.equals("sky") ? 90 : Float.NaN);
        if (venue == null) {
            of(level).drop(plan);
            Dear.tell(player, Story.text("noplace", soul.title()));
            return false;
        }
        Citizen body = body(player, plan, soul, venue);
        if (body == null) return false;
        plan.at = net.minecraft.core.GlobalPos.of(level.dimension(), venue.pos());
        of(level).setDirty();
        begin(new Supper(level, player, plan, soul, body, venue));
        return true;
    }

    private static float look(ServerLevel level, Plan plan) {
        return Folks.hour(level) < 13400 ? 90 : Math.floorMod(plan.at.pos().getX() * 31 + plan.at.pos().getZ(), 4) * 90;
    }

    /** Who is to sit there, wherever they are now; null as long as they are not to be had. */
    @Nullable
    private static Citizen body(ServerPlayer player, Plan plan, Soul soul, Venue venue) {
        ServerLevel level = player.level();
        if (soul.body instanceof Companion c && !c.isRemoved()) return c.level() == level && c.awake() && !c.battle().pressed(level) && c.distanceToSqr(venue.middle) < 80 * 80 ? c : null;
        if (soul.life != Soul.Life.SPOT) return null;
        Citizen at = soul.spot != null && soul.realm != null && soul.spot.dimension().equals(level.dimension()) && level.isLoaded(soul.spot.pos()) ? Folks.body(level, soul.realm, soul.spot.pos(), soul.id) : null;
        if (at == null) for (Citizen c : level.getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(48, 16, 48), c -> c.soul() == soul.id && !c.bonded())) at = c;
        boolean local = plan.place.equals("tavern") || plan.place.equals("theirs");
        if (at != null) {
            if (Folks.busy(at) && !at.isSleeping() || at.isCaptive() || at.visitor() != null) return null;
            if (at.isSleeping()) at.stopSleeping();
            return local ? at : Band.date(player, at, 12000);
        }
        // in their own town somebody is born again at their door in a moment
        if (local && soul.spot != null && level.isLoaded(soul.spot.pos())) return null;
        BlockPos from = null;
        for (int i = 0; i < 24 && from == null; i++) {
            double a = level.getRandom().nextDouble() * Math.PI * 2, r = 12 + level.getRandom().nextInt(14);
            BlockPos p = BlockPos.containing(venue.middle.add(Math.cos(a) * r, 0, Math.sin(a) * r));
            if (level.isLoaded(p) && Ground.floor(level, Vec3.atBottomCenterOf(p), 4) instanceof Vec3 floor && (i > 16 || Folks.unseen(level, floor))) from = BlockPos.containing(floor.add(0, 0.2, 0));
        }
        return Band.date(player, soul, level, from == null ? venue.seats.get(1).out() : Vec3.atBottomCenterOf(from), 0, 12000);
    }

    // ---- going home

    /** Somebody who walks away for a moment before they are what they were. */
    private static final class Leaving implements Drive {
        @Nullable
        final Soul soul;
        private final Citizen body;
        private final int until;
        private final Vec3 to;

        Leaving(@Nullable Soul soul, Citizen body, Vec3 to) {
            this.soul = soul;
            this.body = body;
            this.to = to;
            this.until = body.tickCount + (soul == null ? 50 : 150);
            body.drive = this;
        }

        @Override
        public boolean tick(ServerLevel level, Citizen who) {
            who.act(this.soul == null ? Act.WAVE : Act.IDLE);
            if (this.soul == null) return true;
            if (who instanceof Companion mate) mate.stride.go(this.to, Stride.WALK, 1);
            return true;
        }

        /** @return whether they are gone */
        boolean tick() {
            if (!this.body.isRemoved() && this.body.isAlive() && this.body.tickCount < this.until && this.body.drive == this && !(this.soul != null && this.body.tickCount > this.until - 90 && Folks.unseen((ServerLevel) this.body.level(), this.body.position()))) return false;
            if (this.body.drive == this) this.body.drive = null;
            ServerLevel level = (ServerLevel) this.body.level();
            if (this.soul != null) Band.release(level, this.soul);
            else if (!this.body.isRemoved()) {
                level.sendParticles(ParticleTypes.POOF, this.body.getX(), this.body.getY(0.5), this.body.getZ(), 6, 0.2, 0.3, 0.2, 0.01);
                this.body.discard();
            }
            return true;
        }
    }

    private static final List<Leaving> LEAVING = new ArrayList<>();

    /** Back to their own life, if they were only there for this. */
    static void home(ServerLevel level, Soul soul) {
        if (!soul.outing.equals(Band.DATE)) return;
        if (!(soul.body instanceof Companion body) || body.isRemoved()) {
            Band.release(level, soul);
            return;
        }
        Vec3 way = body.position();
        ServerPlayer near = level.getNearestPlayer(body, 16) instanceof ServerPlayer p ? p : null;
        Vec3 off = soul.spot != null && soul.spot.dimension().equals(level.dimension()) ? Vec3.atCenterOf(soul.spot.pos()).subtract(way) : near == null ? new Vec3(1, 0, 0) : way.subtract(near.position());
        off = off.horizontal().lengthSqr() < 0.1 ? new Vec3(1, 0, 0) : off.horizontal().normalize();
        LEAVING.add(new Leaving(soul, body, way.add(off.scale(14))));
    }

    /** A child that goes to bed. */
    static void vanish(Citizen kid) {
        if (!kid.isRemoved()) LEAVING.add(new Leaving(null, kid, kid.position()));
    }

    // ---- when things end

    /** Before anything is written down: nobody is kept sitting on something that is not there. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (Scene s : List.copyOf(LIVE)) if (!s.over && s.has(player)) {
            s.broken(player);
            if (!s.over) s.leave(player);
        }
        Hands.off(player);
        SHOWN.remove(player.getUUID());
        for (Soul s : Bonds.of(player).band(player.getUUID())) if (s.outing.equals(Band.DATE)) Band.release(player.level(), s);
    }

    @SubscribeEvent
    static void onStopping(ServerStoppingEvent event) {
        for (Scene s : List.copyOf(LIVE)) s.clean();
        for (Leaving l : LEAVING) if (l.soul == null) l.body.discard();
        LIVE.clear();
        LEAVING.clear();
    }

    @SubscribeEvent
    static void onStop(ServerStoppedEvent event) {
        LIVE.clear();
        LEAVING.clear();
        SHOWN.clear();
        Props.forget();
        Topics.forget();
        Hands.clear();
        Whims.clear();
    }

    @SubscribeEvent
    static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getVehicle() != null && Props.orphan(player.getVehicle())) {
            var seat = player.getVehicle();
            player.stopRiding();
            seat.discard();
        }
    }

    /** Things of an evening that nobody knows any more. */
    @SubscribeEvent
    static void onAppear(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && Props.orphan(event.getEntity())) event.setCanceled(true);
    }

    /** Whoever sits at a table hits nobody and is not teleported about by a click. */
    static void say(Citizen who, String key, Object... with) {
        Said.tell(who, Story.text(key, with));
    }
}
