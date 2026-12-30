package dragonlegends.client;

import com.iafenvoy.iceandfire.registry.IafRegistries;
import com.iafenvoy.iceandfire.render.dragon.DragonMotion;
import com.iafenvoy.iceandfire.render.dragon.LivingDragon;
import dragonelements.arcane.ArcaneDragonEntity;
import dragonelements.arcane.ArcaneElement;
import dragonelements.arcane.StarParticleType;
import dragonlegends.DragonLegends;
import dragonlegends.fight.Body;
import dragonlegends.fight.LastFall;
import dragonlegends.fight.Pose;
import dragonlegends.fight.Show;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The body of the dragon of the End: a whole arcane dragon that only this client knows. What the dragon does decides
 * how it moves, blow by blow, in the very ticks in which the server lets them fall.
 */
final class EndDouble extends ArcaneDragonEntity {
    private static final Map<EnderDragon, EndDouble> ALL = new WeakHashMap<>();
    /** how much deeper it hangs in the air than its feet would stand, in blocks: there the game knows only its middle */
    private static final float HANG = 1.7F;
    private Vec3 last = Vec3.ZERO, speed = Vec3.ZERO;
    private float yaw, turn, sit, climb, shine, oldShine, lookYaw, lookPitch;
    private boolean begun;
    private int still;
    // what the body is told
    private Pose pose = Pose.NONE;
    private float t, length;
    private boolean sits, dying;

    private EndDouble(EntityType<? extends ArcaneDragonEntity> type, Level level) {
        super(type, level);
    }

    static EndDouble of(EnderDragon dragon) {
        EndDouble body = ALL.get(dragon);
        if (body == null || body.level() != dragon.level()) {
            body = new EndDouble(ArcaneElement.DRAGON.get(), dragon.level());
            LastFall.dress(body);
            body.place(dragon.position(), dragon.getYRot());
            body.setOldPosAndRot();
            ALL.put(dragon, body);
        }
        return body;
    }

    private void place(Vec3 p, float yaw) {
        this.setPos(p.x, p.y - HANG * (1 - Posing.smooth(this.sit)), p.z);
        this.setYRot(yaw + 180);
        this.yBodyRot = this.yHeadRot = yaw + 180;
    }

    /** Its runes never sleep: they burn brighter with every phase, and flare before it breathes. */
    @Override
    public float runes(float partial) {
        return Mth.lerp(partial, this.oldShine, this.shine);
    }

    void tick(EnderDragon d) {
        Vec3 p = d.position(), step = p.subtract(this.last);
        boolean begins = !this.begun || step.lengthSqr() > 150;
        Show show = d.getData(DragonLegends.SHOW);
        this.t = d.level().getGameTime() - show.since();
        this.length = show.length();
        this.pose = this.t <= show.length() + 1 ? show.pose() : Pose.NONE;
        this.dying = d.dragonDeathTime > 0;
        this.sits = !this.dying && d.getPhaseManager().getCurrentPhase().isSitting();
        if (begins) {
            step = this.speed = Vec3.ZERO;
            this.yaw = d.getYRot();
            this.turn = 0;
            this.sit = this.sits ? 1 : 0;
        }
        this.last = p;
        this.speed = this.speed.lerp(step, 0.4);
        float before = this.yaw;
        this.yaw += Mth.wrapDegrees(d.getYRot() - this.yaw);
        this.turn += (this.yaw - before - this.turn) * 0.3F;
        this.sit = Mth.approach(this.sit, this.sits || this.dying || this.pose == Pose.LAND && this.t > this.length - 14 ? 1 : 0, 1 / 14F);
        float h = (float) this.speed.horizontalDistance();
        this.climb = (float) Mth.atan2(this.speed.y, Math.max(h, 0.1)) * Mth.RAD_TO_DEG;
        this.still = step.y > -0.04 ? this.still + 1 : 0;
        this.look(d);

        this.setOldPosAndRot();
        this.yBodyRotO = this.yBodyRot;
        this.yHeadRotO = this.yHeadRot;
        this.place(p, this.yaw);
        this.tickCount++;
        this.hurtTime = d.hurtTime;
        if (this.dying != this.isModelDead()) this.setModelDead(this.dying);
        this.shines(show.phase());
        LivingDragon living = LivingDragon.of(this);
        if (living.also == null) living.also = this::told;
        if (begins) {
            this.begun = true;
            this.setOldPosAndRot();
        }
        living.tick();
        // the wings are heard when these ones beat, not when the game thinks that they do
        d.oFlapTime = d.flapTime = 0;
        if (!this.dying) Body.place(d, this.sits, this.pose == Pose.STUNNED);
        this.dust();
    }

    /** At whom it looks: at its prey, or into its turn. */
    private void look(EnderDragon d) {
        float yaw = Math.clamp(this.turn * 9, -38F, 38F), pitch = -this.climb * 0.5F;
        Player near = d.level().getNearestPlayer(d, 70);
        if (near != null && (this.sits || this.pose == Pose.CAST || this.pose == Pose.BREATH || this.pose == Pose.ECLIPSE)) {
            Vec3 to = near.getEyePosition().subtract(d.position().add(0, 4.5, 0));
            float off = Mth.wrapDegrees((float) (Mth.atan2(to.x, -to.z) * Mth.RAD_TO_DEG) - this.yaw);
            yaw = Math.clamp(off, -72F, 72F) * (Math.abs(off) > 130 ? 0.3F : 1);
            pitch = Math.clamp(-(float) (Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG), -40F, 40F);
        }
        if (this.sits && (this.pose == Pose.BEAM || this.pose == Pose.BREATH || this.pose == Pose.BITE)) {
            yaw = 0;
            pitch = this.pose == Pose.BEAM ? -5 : this.pose == Pose.BREATH ? 1 : 14;
        }
        if (this.pose == Pose.RUN) pitch = 46;
        this.lookYaw = yaw;
        this.lookPitch = pitch;
    }

    private void shines(int phase) {
        this.oldShine = this.shine;
        float beat = 0.5F + 0.5F * Mth.sin(this.tickCount * (0.06F + 0.05F * phase)), want = 0.42F + 0.1F * phase + 0.14F * beat;
        switch (this.pose) {
            case BEAM, BREATH, RUN, CAST, ROAR -> want = 1;
            case ECLIPSE -> want = 0.7F + 0.3F * beat;
            case STUNNED -> want = 0.12F;
        }
        // all its light breaks out once more, and then it is gone
        if (this.dying) want = this.t < 0 ? 1 : this.deathLight;
        this.shine += (want - this.shine) * 0.25F;
    }

    private float deathLight = 1;

    void fades(float light) {
        this.deathLight = light;
    }

    /** Stars that fall from it, and more of them the faster it flies: one finds it by that in the dark. */
    private void dust() {
        if (this.sits || this.dying) {
            if (this.random.nextInt(4) == 0) this.star(0.8F, 5, 3);
            return;
        }
        for (int i = 0; i < 3; i++) this.star(1.1F, 13, 1.5F);
    }

    private void star(float size, float wide, float high) {
        double r = this.yBodyRot * Mth.DEG_TO_RAD, side = (this.random.nextDouble() * 2 - 1) * wide, back = this.random.nextDouble() * 5;
        this.level().addAlwaysVisibleParticle(new StarParticleType(size), true, this.getX() + Math.cos(r) * side + Math.sin(r) * back, this.getY() + 4 + (this.random.nextDouble() - 0.5) * high, this.getZ() + Math.sin(r) * side - Math.cos(r) * back,
                this.speed.x * 0.1, -0.02, this.speed.z * 0.1);
    }

    private static float span(float x, float a, float b, float from, float to) {
        return from + (to - from) * Math.clamp((x - a) / (b - a), 0F, 1F);
    }

    /** The last word on what the body does: every attack becomes the move of an arcane dragon that hits in the same tick. */
    private void told(DragonMotion.Body b) {
        float t = this.t, end = this.length;
        b.alert = true;
        b.dead = this.dying;
        b.sitting = b.sleeping = b.swimming = b.shoulder = b.ridden = false;
        boolean falls = this.pose == Pose.STUNNED && !this.sits, leaps = this.sits && this.pose == Pose.TAKEOFF && t >= 8;
        b.flying = !this.dying && !falls && (!this.sits || leaps);
        b.hovering = b.flying && (this.pose == Pose.ECLIPSE || this.speed.horizontalDistance() < 0.2);
        b.onGround = this.dying ? this.still > 2 : this.sits && !leaps;
        b.tackling = this.pose == Pose.DIVE && !this.sits;
        b.pitch = this.sits || this.dying || this.pose == Pose.ECLIPSE ? 0 : Math.clamp(-this.climb * 0.75F, -48F, 55F);
        b.lookYaw = this.lookYaw;
        b.lookPitch = this.lookPitch;
        b.breathing = false;
        b.breathTicks = 0;
        DragonMotion.Act act = DragonMotion.Act.NONE;
        float at = t;
        switch (this.pose) {
            case BITE -> {
                act = DragonMotion.Act.SNAP;
                at = t + 1.5F;
            }
            case CLAW -> act = DragonMotion.Act.CLAWS;
            case TAIL -> act = DragonMotion.Act.LASH;
            case STOMP -> act = DragonMotion.Act.STOMP;
            case STUNNED -> act = this.sits ? DragonMotion.Act.LIMP : DragonMotion.Act.NONE;
            case ECLIPSE -> act = DragonMotion.Act.CURL;
            // three blows of the wings, thirteen ticks apart
            case GUST -> {
                act = DragonMotion.Act.BLAST;
                at = t < 18 ? span(t, 0, 18, 0, 15) : 15 + (t - 18) * 10 / 13;
            }
            // it roars as long as the stars fall
            case ROAR, CAST -> {
                boolean whole = this.sits && this.pose == Pose.ROAR;
                act = whole ? DragonMotion.Act.EPIC : DragonMotion.Act.ROAR;
                float in = whole ? 20 : 13, out = whole ? 44 : 27, last = whole ? 60 : 39;
                at = t < in ? t : t < end - 16 ? span(t, in, end - 16, in, out) : span(t, end - 16, end, out, last);
            }
            case BEAM, BREATH -> {
                b.breathing = t < end - 11;
                b.breathTicks = b.breathing ? (int) t + 1 : 0;
            }
            case RUN -> {
                b.breathing = t < end - 4;
                b.breathTicks = b.breathing ? (int) t + 14 : 0;
            }
        }
        b.act = act;
        b.actTick = Math.max(1, Math.round(at));
    }
}
