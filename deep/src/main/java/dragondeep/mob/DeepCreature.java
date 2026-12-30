package dragondeep.mob;

import dragondeep.DragonDeep;
import dragondeep.noise.Noise;
import dragondungeons.mob.Creature;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.Wrath;
import olympus.net.FxKind;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What the dangerous ones of the Echo share: they do not see, they hear. Whoever makes no noise passes by them a few steps away, and is forgotten again when they fall silent. */
public abstract class DeepCreature extends Creature implements dragondeep.noise.Lamps.Dark {
    private static final class Ripple {
        final Vec3 at;
        final double max, speed, factor;
        final Set<Integer> hit = new HashSet<>();
        double r;

        Ripple(Vec3 at, double max, double speed, double factor) {
            this.at = at;
            this.max = max;
            this.speed = speed;
            this.factor = factor;
        }
    }

    /** seconds of silence after which they give up */
    private static final int FORGETS = 6;
    private final List<Ripple> ripples = new ArrayList<>();
    private int silent, puzzled;

    protected DeepCreature(EntityType<? extends Creature> type, Level level, String id, Theme theme, Voice voice, boolean flies) {
        super(type, level, DragonDeep.ID + ":" + id, theme, voice, flies);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.targetSelector.removeAllGoals(_ -> true);
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, Creature.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (e, _) -> e instanceof Player p && this.hears(p)));
    }

    /** Whether somebody is loud enough, or close enough, to be noticed. */
    public boolean hears(Player player) {
        if (!DragonDeep.here(this.level()) || this.sent()) return true;
        // it has just lost somebody and listens: whoever goes on being silent is not there, not even an arm's length away
        if (this.tickCount < this.puzzled && Noise.of(player) < 12 && Noise.still(player) > 10) return false;
        return this.distanceTo(player) < Noise.carries(player);
    }

    /** The seal of a dungeon or their mother has sent it: it knows where everybody is. */
    private boolean sent() {
        return this.entityTags().contains(dragondungeons.seal.Seals.MOB) || this.entityTags().contains("dragon_deep.child");
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.runRipples();
        // told to the clients: whoever hunts is seen, a little
        this.setAggressive(this.getTarget() != null);
        if (this.tickCount % 20 != 0 || !DragonDeep.here(level) || this.sent()) return;
        LivingEntity prey = this.getTarget();
        Player who = prey instanceof Player p ? p : prey instanceof OwnableEntity pet && pet.getOwner() instanceof Player p ? p : null;
        if (who == null) {
            this.silent = 0;
            return;
        }
        // from afar it goes by what it heard last; from close by it takes three seconds without the least sound
        boolean struck = this.getLastHurtByMob() != null && this.tickCount - this.getLastHurtByMobTimestamp() < 100;
        boolean lost = !struck && Noise.of(who) < 14 && (this.distanceTo(who) > 4 || Noise.still(who) > 40);
        this.silent = lost ? this.silent + 1 : 0;
        if (this.silent < (Noise.still(who) > 40 ? 1 : FORGETS)) return;
        this.silent = 0;
        this.puzzled = this.tickCount + 200;
        if (this.act != null) this.interrupt();
        this.setTarget(null);
        this.getNavigation().stop();
        this.lose();
    }

    /** What can hurt shows its outline before it strikes: skin, bone and teeth catch a trace of light. */
    @Override
    public int shimmer() {
        if (this.isDeadOrDying()) return 0;
        String move = this.animator.move == null ? null : this.playing();
        // whoever hunts is never quite invisible, however dark it is
        return move == null || QUIET.contains(move) ? this.isAggressive() ? 4 : 0 : 9;
    }

    /** moves that announce nothing */
    private static final Set<String> QUIET = Set.of("hang", "listen", "speak", "sink", "rise", "death");

    /** Where it hunts, the lights go out. */
    @Override
    public boolean dark() {
        return this.getTarget() != null && this.isAlive();
    }

    // ---- steps: those that are only imagined sound like the ground one walks on, those of a real danger never do

    private static final net.minecraft.resources.Identifier HAND = DragonDeep.id("fear.hand");
    private static net.minecraft.sounds.@org.jspecify.annotations.Nullable SoundEvent hand;

    /** how heavy it treads: loudness and pitch */
    protected float tread() {
        return 1;
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        if (hand == null) hand = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.getOptional(HAND).orElse(net.minecraft.sounds.SoundEvents.WARDEN_STEP);
        this.playSound(hand, 0.9F * this.tread(), (0.94F + this.random.nextFloat() * 0.12F) / (float) Math.sqrt(this.tread()));
    }

    /** It has lost who it was after. */
    protected void lose() {
    }

    /** A ring that runs over the floor and can be jumped over. */
    protected void ripple(Vec3 at, double max, double speed, double factor) {
        this.ripples.add(new Ripple(at, max, speed, factor));
        this.fx(FxKind.SHOCKWAVE, at, max, (int) Math.ceil(max / speed));
    }

    private void runRipples() {
        this.ripples.removeIf(w -> {
            double before = w.r;
            w.r += w.speed;
            for (LivingEntity e : Wrath.near(this, this.level(), w.at, w.r, 1.4)) {
                double d = e.position().subtract(w.at).horizontalDistance();
                if (d < before - 0.6 || !e.onGround() && e.getY() - w.at.y > 0.5 || !w.hit.add(e.getId())) continue;
                this.hit(e, w.factor, 0.5, 0.35);
            }
            return w.r >= w.max;
        });
    }

    /** Whether it is there by chance: nobody has put it there, called it, or been noticed by it. */
    public boolean strays() {
        EntitySpawnReason reason = this.getSpawnType();
        return (reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION) && !this.isPersistenceRequired() && !this.hasCustomName() && this.getTarget() == null && !this.sent() && this.getLastHurtByMob() == null;
    }

    /** Never by the dozen, never under a bell of calm, and not on top of somebody. */
    static boolean spawns(EntityType<? extends Mob> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !Mob.checkMobSpawnRules(type, level, reason, pos, random)) return false;
        if (EntitySpawnReason.isSpawner(reason) || reason == EntitySpawnReason.CHUNK_GENERATION) return true;
        if (pos.getY() < 40 || random.nextInt(4) != 0) return false;
        ServerLevel world = level.getLevel();
        // the yards before the frames are places of peace, and whoever comes through is let look round first
        if (dragondeep.portal.Gates.yard(world, pos, 48) || dragondeep.noise.Figures.arriving(world, pos, 100)) return false;
        // where somebody has set up a light nothing comes out of the ground
        if (world.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos) > 5) return false;
        // how many there are at all is written in the biomes (spawn_costs)
        if (world.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(32, 30, 32), m -> m.getType() == type).size() > 2) return false;
        return world.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(44, 30, 44), m -> m instanceof Enemy).size() < 4 && !Noise.calm(world, pos) && world.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 26, false) == null;
    }

    @Override
    public boolean friendly(Entity other) {
        return super.friendly(other) || other instanceof Gentle;
    }
}
