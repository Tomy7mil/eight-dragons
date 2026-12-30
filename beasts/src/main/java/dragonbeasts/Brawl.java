package dragonbeasts;

import dragonheroes.Allies;
import dragonheroes.Hero;
import dragonheroes.Levels;
import dragonheroes.Stat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Decides when a creature does something special. A creature without prey, or far from every player, costs one look every five ticks.
 * However many there are, only two or three at a time prepare something against the same one, and never all at once.
 */
@EventBusSubscriber(modid = DragonBeasts.ID)
public final class Brawl {
    private static final double SEEN = 48;
    
    private static int atOnce(int rank) {
        return rank < 35 ? 2 : 3;
    }

    /** What comes at somebody at the moment. */
    private static final class Pressure {
        long next;
        final List<Doing> now = new ArrayList<>();
    }

    private static final Map<LivingEntity, Pressure> UNDER = new WeakHashMap<>();

    private Brawl() {
    }

    /** What is being done to this one now: also for whoever wants to be clever about it. */
    public static List<Doing> against(LivingEntity e) {
        Pressure p = UNDER.get(e);
        if (p == null) return List.of();
        p.now.removeIf(d -> d.over || d.mob.isRemoved() || !d.mob.isAlive() || d.stale());
        return p.now;
    }

    /** From the mixin, every tick of a creature that thinks. @return whether it is busy with a trick */
    public static boolean step(Mob mob, @Nullable Mood mood) {
        if (mood != null && mood.doing != null) {
            Doing doing = mood.doing;
            if (doing.tick()) return true;
            finish(mob, mood, doing);
            return false;
        }
        if ((mob.tickCount + mob.getId()) % 5 != 0) return false;
        Kit kit = Kits.of(mob.getType());
        if (kit == null) return false;
        LivingEntity prey = kit.prey.apply(mob);
        if (prey != null && prey.isAlive()) look(mob, kit, prey);
        return false;
    }

    private static void finish(Mob mob, Mood mood, Doing doing) {
        doing.over = true;
        mood.doing = null;
        long now = mob.level().getGameTime();
        mood.ready = now + calm(mob, doing.target, doing.rank);
        if (doing.time < doing.trick.length) Posture.send(mob, dragonbeasts.Pose.NONE, 0, 0);
        doing.trick.after.accept(doing);
        Pressure p = UNDER.get(doing.target);
        if (p != null) p.now.remove(doing);
    }

    /** Ticks until it thinks of the next thing: from some nine seconds to about three. */
    private static int calm(Mob mob, LivingEntity prey, int rank) {
        float base = rank < 10 ? 340 : rank < 35 ? Mth.map(rank, 10, 35, 160, 90) : Mth.clampedMap(rank, 35, 60, 90, 55);
        // guards, golems and villages must live through their nights as they always have
        if (mob instanceof Enemy && !(prey instanceof Player) && Allies.owner(prey) == null) base *= 1.7F;
        return Math.round(base * (0.75F + mob.getRandom().nextFloat() * 0.5F) / Config.OFTEN.get().floatValue());
    }

    /** What common ones without a level may know at most: their first trick, and seldom. */
    private static final int PLAIN = 12;

    /** Its level; for whoever has none that of the player it fights, and that of somebody who knows how to fight among themselves. */
    static int rank(Mob mob, LivingEntity prey) {
        int level = Levels.of(mob);
        if (level > 0) return level;
        ServerPlayer lead = prey instanceof ServerPlayer p ? p : Allies.owner(prey);
        if (lead == null) return 30;
        Hero hero = Hero.of(lead);
        int theirs = hero.born() ? Stat.level(hero) : 1;
        return Levels.plain(mob) ? Math.min(theirs, PLAIN) : theirs;
    }

    private static void look(Mob mob, Kit kit, LivingEntity prey) {
        ServerLevel level = (ServerLevel) mob.level();
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        long now = level.getGameTime();
        Mood mood = Mood.of(mob);
        if (now - mood.seen > 200) {
            // a new fight: nobody begins with the best they have
            mood.ready = Math.max(mood.ready, now + (rank(mob, prey) < 35 ? 18 : 10) + mob.getRandom().nextInt(45));
            Voices.notice(level, mob, prey, mood);
        }
        mood.seen = now;
        if (now < mood.ready || !Config.TRICKS.get()) return;
        int rank = rank(mob, prey);
        if (rank < Config.FIRST.get() || level.getNearestPlayer(mob, SEEN) == null || mob.isSleeping() || mob.hasPose(Pose.DYING)) return;
        Pressure p = UNDER.computeIfAbsent(prey, _ -> new Pressure());
        if (now < p.next && p.next - now < 200) return;
        if (against(prey).size() >= atOnce(rank)) return;
        Trick trick = choose(mob, mood, kit, prey, rank, now);
        if (trick == null) {
            mood.ready = now + 8;
            return;
        }
        begin(mob, mood, kit, trick, prey, rank);
        p.next = now + Math.round((rank < 10 ? 80 : rank < 35 ? Mth.map(rank, 10, 35, 40, 20) : Mth.clampedMap(rank, 35, 60, 20, 12)) / Config.OFTEN.get().floatValue());
    }

    @Nullable
    private static Trick choose(Mob mob, Mood mood, Kit kit, LivingEntity prey, int rank, long now) {
        int sum = 0;
        List<Trick> fit = null;
        for (Trick t : kit.tricks) {
            if (!fits(mob, mood, t, prey, rank, now)) continue;
            if (fit == null) fit = new ArrayList<>();
            fit.add(t);
            sum += t.weight;
        }
        if (fit == null) return null;
        int luck = mob.getRandom().nextInt(sum);
        for (Trick t : fit) if ((luck -= t.weight) < 0) return t;
        return null;
    }

    private static boolean fits(Mob mob, Mood mood, Trick t, LivingEntity prey, int rank, long now) {
        // the first ones come a little before their level, the second ones never
        if (rank < t.level && !(t.level <= 10 && rank >= Config.FIRST.get())) return false;
        if (mood.rests.getOrDefault(t, 0L) > now || mob.isPassenger() && !t.mounted) return false;
        Vec3 to = prey.position().subtract(mob.position());
        double far = to.horizontalDistance() - (mob.getBbWidth() + prey.getBbWidth()) / 2;
        if (far < t.from || far > t.to || Math.abs(to.y) > t.up) return false;
        if (!t.floats && (!mob.onGround() && !(t.swims && mob.isInWater()))) return false;
        if (!t.swims && !t.floats && mob.isInWater()) return false;
        return t.when.test(mob, prey) && (t.blind || mob.getSensing().hasLineOfSight(prey));
    }

    static Doing begin(Mob mob, Mood mood, Kit kit, Trick trick, LivingEntity prey, int rank) {
        Doing doing = new Doing(trick, kit, mob, prey, rank);
        mood.doing = doing;
        mood.rests.put(trick, mob.level().getGameTime() + trick.length + Math.round(trick.rest * Mth.clampedMap(rank, 10F, 50F, 1, 0.55F) / Config.OFTEN.get()));
        UNDER.computeIfAbsent(prey, _ -> new Pressure()).now.add(doing);
        if (mob.isUsingItem()) mob.stopUsingItem();
        Posture.send(mob, trick.pose, trick.wind, Math.max(8, trick.length - trick.wind));
        Voices.tell(doing);
        return doing;
    }

    /** For trials and for the command: this one, now. */
    public static boolean force(Mob mob, String name, LivingEntity prey) {
        Kit kit = Kits.of(mob.getType());
        if (kit == null) return false;
        for (Trick t : kit.tricks) if (t.name.equals(name) || t.name.endsWith("." + name)) {
            begin(mob, Mood.of(mob), kit, t, prey, Math.max(35, rank(mob, prey)));
            return true;
        }
        return false;
    }

    @Nullable
    public static Doing doing(Mob mob) {
        Mood mood = ((Mood.Bearer) mob).dragonBeasts$mood();
        return mood == null || mood.doing == null || mood.doing.over || mood.doing.stale() || !mob.isAlive() ? null : mood.doing;
    }

    /** A good blow in the middle of it. */
    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel)) return;
        Mood mood = ((Mood.Bearer) mob).dragonBeasts$mood();
        if (mood == null || mood.doing == null || mood.doing.over) return;
        Doing doing = mood.doing;
        Entity by = event.getSource().getEntity();
        if (doing.trick.breaks == 0 || doing.time > doing.trick.breaksUntil() || doing.time < 2 || !(by instanceof LivingEntity) || event.getInflictedDamage() < mob.getMaxHealth() * 0.04F) return;
        broken(mob, mood, doing);
    }

    private static void broken(Mob mob, Mood mood, Doing doing) {
        doing.end();
        finish(mob, mood, doing);
        if (!mob.isAlive()) return;
        Posture.send(mob, dragonbeasts.Pose.STAGGER, 2, 12);
        mood.ready += 40;
        Voices.broken(doing);
        doing.level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, mob.getX(), mob.getEyeY(), mob.getZ(), 10, 0.3, 0.2, 0.3, 0.25);
    }

    /** who is being hit by a trick at this moment */
    @Nullable
    static LivingEntity firm;

    @SubscribeEvent
    public static void onArrow(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof Entity arrow && arrow.entityTags().contains(Moves.OURS)) firm = event.getEntity();
    }

    /** Whoever has an abyss or lava behind them is hurt by a trick, but not thrown into it. */
    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        LivingEntity e = event.getEntity();
        if (firm != e) return;
        firm = null;
        Vec3 way = new Vec3(-event.getRatioX(), 0, -event.getRatioZ());
        if (e.level() instanceof ServerLevel level && way.lengthSqr() > 1.0E-4 && Doing.room(level, e, way.normalize(), 4) < 4) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (event.getProjectile().entityTags().contains(Moves.OURS) && event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof Enemy && event.getProjectile().getOwner() instanceof Mob from && from.getTarget() != hit.getEntity()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        UNDER.clear();
        firm = null;
        Voices.clear();
        BeastCommand.clear();
    }
}
