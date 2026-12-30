package dragondeep.mob;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.noise.Figures;
import dragondeep.noise.Lamps;
import dragondeep.noise.Noise;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Somebody stands at the border of the fog and listens. It is gone when one comes near, and the next time it stands a little nearer. It never strikes first: only who is very loud while it is there
 * is visited by it, and whoever falls silent then is left alone again. It has one blow, long announced, that takes half of a life at most and never the last of it.
 */
public class StillOne extends DeepCreature {
    /** so loud, and it comes */
    private static final float TOO_LOUD = 74;
    private @Nullable UUID watched;
    /** nothing but an image: it cannot be touched, does nothing, and is gone as soon as somebody looks too closely */
    private boolean image;
    /** behind which trunk it hides, how far it leans out, how long it has stood there, for how long somebody has looked at it */
    private @Nullable Vec3 back, out;
    private int leans, stared;
    private boolean caught;
    private double shy = 14;
    private boolean comes, seen;
    private final dragondungeons.mob.Act reach;
    private int stood, near;
    /** what that one had when it came, and whether it has struck */
    private float had;
    private boolean struck;
    /** ticks that it stands before somebody, to be seen and heard, before it does anything */
    private static final int WAITS = 84;
    /** ticks of silence after which a blow does not fall, and after which it goes */
    private static final int STAYS = 8, GOES = 66;
    /** what it never takes: two hearts */
    private static final float LEAVES = 4;

    public StillOne(EntityType<? extends StillOne> type, Level level) {
        super(type, level, "still_one", Theme.SOUL, new Voice(SoundEvents.WARDEN_AMBIENT, SoundEvents.WARDEN_HURT, SoundEvents.WARDEN_DEATH, 0.5F), false);
        this.reach = this.act("reach").reach(3.8).rest(50).weight(0).aim(20).at(1, () -> {
            this.warnLane(4.6, 0.9, 26);
            this.playSound(SoundEvents.WARDEN_SONIC_CHARGE, 1.4F, 0.6F);
        }).at(27, () -> {
            this.struck = true;
            LivingEntity prey = this.getTarget();
            if (prey != null && this.lane(4.6, 0.9).contains(prey)) this.hit(prey, 1, 0.5, 0.15);
            this.playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 1.4F, 0.5F);
        }).at(44, this::fade);
    }

    /** Whatever armour, level or world: half of what somebody had when it came, and two hearts always stay. */
    @net.neoforged.fml.common.EventBusSubscriber(modid = DragonDeep.ID)
    static final class Mercy {
        @net.neoforged.bus.api.SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
        static void onHurt(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
            if (event.getSource().getEntity() instanceof StillOne it) event.setNewDamage(it.most(event.getEntity(), event.getNewDamage()));
        }
    }

    private float most(LivingEntity who, float damage) {
        return who.getUUID().equals(this.watched) ? Math.clamp(Math.min(this.had * 0.5F, who.getHealth() - LEAVES), 0, damage) : 0;
    }

    /** Whom it listens to, and how close that one may come. */
    public void watch(ServerPlayer player, double shy) {
        this.watched = player.getUUID();
        this.shy = shy;
        this.face(player, 360);
    }

    /** Only the picture of it, before this one's eyes. */
    public void image(ServerPlayer player) {
        this.image = true;
        this.watch(player, 0);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** It leans out from behind something, slowly, and draws back at once when somebody looks. */
    public void lean(ServerPlayer player, Vec3 back, Vec3 out) {
        this.back = back;
        this.out = out;
    }

    private void imageStep(ServerLevel level, ServerPlayer p) {
        this.face(p, 30);
        if (this.distanceTo(p) < 3.6) {
            this.discard();
            return;
        }
        if (this.back == null || this.out == null) return;
        boolean looked = false;
        for (ServerPlayer q : level.getPlayers(q -> !q.isSpectator() && q.distanceTo(this) < 30)) looked |= looks(q, this.position().add(0, this.getBbHeight() * 0.85, 0), 0.97) && q.hasLineOfSight(this);
        if (looked && this.leans > 14) {
            if (!this.seen) dragonheroes.Chronicle.learn(p, "echo.still_one");
            this.seen = true;
            // long enough to be sure that there was somebody
            if (++this.stared > 7) this.caught = true;
        }
        this.caught |= this.stood > 260 || this.distanceTo(p) < 6;
        this.leans += this.caught ? -5 : this.leans < 44 ? 1 : 0;
        if (this.leans < 0) {
            this.discard();
            return;
        }
        float t = net.minecraft.util.Mth.smoothstep(Math.clamp(this.leans / 44F, 0, 1));
        Vec3 at = this.back.lerp(this.out, t);
        this.setPos(at.x, at.y, at.z);
        if (this.leans == 44 && !this.caught && this.stood % 60 == 0) this.play("listen");
    }

    public boolean seen() {
        return this.seen;
    }

    @Override
    public boolean hears(Player player) {
        return this.comes && player.getUUID().equals(this.watched);
    }

    @Override
    public boolean dark() {
        return this.comes && this.isAlive();
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // it does not walk about, and it does not look round
        this.goalSelector.removeAllGoals(g -> !g.getClass().getName().contains("Fight") && !(g instanceof net.minecraft.world.entity.ai.goal.FloatGoal));
        this.targetSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal);
    }

    private static boolean looks(Player p, Vec3 at, double least) {
        return p.getLookAngle().dot(at.subtract(p.getEyePosition()).normalize()) > least;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.isStill() || this.watched == null) return;
        this.stood++;
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(this.watched);
        if (p == null || p.level() != level || !p.isAlive() || p.isSpectator() || this.distanceTo(p) > 90) {
            this.discard();
            return;
        }
        if (this.image) {
            this.imageStep(level, p);
            return;
        }
        if (this.comes) {
            int still = Noise.still(p);
            // a blow that has not fallen yet does not fall on somebody who is silent
            if (this.act != null && this.time < 27 && still > STAYS) {
                this.interrupt();
                this.near = Math.min(this.near, WAITS - 40);
            }
            if (this.struck) return;
            if (still > GOES || Noise.calm(level, p.blockPosition()) || Figures.elsewhere(level, p)) {
                this.fade();
                return;
            }
            boolean before = this.distanceTo(p) < 7.5 && this.hasLineOfSight(p);
            if (before && this.act == null) {
                // it stands there, bent over a little, and one hears it listen
                if (this.near++ % 70 == 0) level.playSound(null, this, Content.STILL_NEAR.get(), SoundSource.HOSTILE, 1.6F, 1);
                if (this.near < WAITS || this.distanceTo(p) > 5) {
                    if (this.near < WAITS && this.distanceTo(p) < 5) this.getNavigation().stop();
                } else if (still <= STAYS) this.begin();
            }
            return;
        }
        this.face(p, 4);
        double far = this.distanceTo(p);
        Vec3 head = this.position().add(0, this.getBbHeight() * 0.9, 0);
        boolean sees = looks(p, head, 0.93) && p.hasLineOfSight(this);
        if (sees && !this.seen) {
            this.seen = true;
            dragonheroes.Chronicle.learn(p, "echo.still_one");
        }
        if (this.stood % 20 == 0 && Noise.of(p) > 24 && this.random.nextInt(3) == 0) this.play("listen");
        if (Noise.of(p) >= TOO_LOUD && level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL && !p.isCreative()) {
            this.comes = true;
            this.had = p.getHealth();
            this.setTarget(p);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), Content.HEARD.get(), SoundSource.HOSTILE, 1.2F, 0.7F);
            p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.dragon_deep.still_one.comes").withStyle(net.minecraft.ChatFormatting.RED));
            Lamps.frighten(level, this.position(), 30, 0.7);
            return;
        }
        // whoever comes near finds nobody; whoever has seen it and looks away finds nobody either
        if (far < this.shy) this.fade();
        else if (this.seen && this.stood > 60 && !looks(p, head, 0.4) || this.stood > 1800) this.discard();
    }

    private void begin() {
        this.getNavigation().stop();
        this.start(this.reach);
    }

    /** Nobody is there. Nobody has been there. */
    private void fade() {
        if (this.isStill()) return;
        ServerLevel level = (ServerLevel) this.level();
        this.setTarget(null);
        this.comes = false;
        this.watched = null;
        this.stopAct();
        this.play("sink");
        this.still(60);
        Lamps.frighten(level, this.position(), 12, 1);
        olympus.Tasks.later(level, 12, () -> {
            if (this.isRemoved()) return;
            level.sendParticles(ParticleTypes.ASH, this.getX(), this.getY() + 1.6, this.getZ(), 60, 0.4, 1.4, 0.4, 0);
            this.discard();
        });
    }

    @Override
    protected void lose() {
        this.fade();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        // an arrow into the fog hits nothing
        if (!this.comes && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (source.getEntity() instanceof Player) {
                if (this.image) this.discard();
                else this.fade();
            }
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    /** Somebody who cannot be seen frightens nobody: however dark it is, there is a trace of something pale. */
    @Override
    public int shimmer() {
        // but the one that comes with the failing light is only seen when the light is back
        return this.isSilent() ? 0 : Math.max(5, super.shimmer());
    }

    /** it makes no sound at all */
    @Override
    protected net.minecraft.sounds.@Nullable SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return true;
    }

    /** when it really comes one hears it come */
    @Override
    protected float tread() {
        return 1.7F;
    }

    @Override
    public float gaze() {
        return 0;
    }

    @Override
    protected float stride() {
        return 7;
    }

    /** For {@link dragondeep.noise.Figures}: whether it is somebody that has only been imagined. */
    public boolean imagined() {
        return !this.comes && DragonDeep.here(this.level());
    }
}
