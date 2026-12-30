package dragonmotion.client;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import dragonmotion.Settings;
import dragonmotion.anim.Ctx;
import dragonmotion.anim.Ease;
import dragonmotion.anim.Gait;
import dragonmotion.anim.Move;
import dragonmotion.anim.Pose;
import dragonmotion.anim.WeaponKind;
import dragonmotion.combat.Kinds;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** What the client remembers of one player to animate it: springs, steps and the strike in course. Goes on once per frame. */
public final class Motion {
    private static final Map<Integer, Motion> ALL = new HashMap<>();
    /** Counts frames, so that a player drawn several times (world, mirror of the inventory, hands) only moves once. */
    static int frame;

    final Ctx ctx = new Ctx();
    private Avatar avatar;
    private int seen = -1;
    private float last = -1;
    private Vec3 at = Vec3.ZERO;
    private float bodyYaw, slowForward, slowSide, fastForward, fastSide, squash, squashSpeed, airborne, highest, wasFalling, headYaw, headPitch, slowYaw, slowPitch;
    private boolean landed = true;
    private final Item[] held = new Item[2];
    private float calm, nextGesture = 160;
    /** Ticks that the stance of a fight still lasts. It only counts down: nothing here may compare the clock of one body with that of the next one, who begins again at 0 after a death or in another world. */
    private float guardLeft;
    /** Whether an enemy is close, as it was seen a moment ago. */
    private boolean foe;
    private float foeSeen = -1000;
    /** The swing of the game that is going on, and whether it is work: digging, placing or touching something. */
    private LivingEntity.@Nullable SwingDescription swing;
    private boolean works;
    /** Pendulum of a lantern in each hand: angle and speed, forward and to the side. */
    final float[][] lantern = new float[2][4];

    // ---- strike in course
    Strike strike;
    private int step = -1;
    private float strikeEnd = -1000;

    /** @param windUp  @param hit  @param rest ticks of each part @param color of what the weapon that strikes leaves in the air @param reach its length @param otherColor and of the other one, for strikes with both */
    record Strike(Move move, int step, boolean off, boolean dual, float start, float windUp, float hit, float rest, int color, float reach, int otherColor, float otherReach) {
        float time(float now) {
            float t = now - this.start;
            if (t < this.windUp) return Math.max(0, t / this.windUp);
            t -= this.windUp;
            return t < this.hit ? 1 + t / this.hit : 2 + Math.min(1, (t - this.hit) / this.rest);
        }
    }

    private final Pose from = new Pose(), fromEyes = new Pose();

    static Motion of(Avatar avatar) {
        Motion motion = ALL.computeIfAbsent(avatar.getId(), id -> new Motion());
        if (motion.avatar != avatar) {
            // who comes back from the dead or goes to another world has the same number, but is somebody new
            if (motion.avatar != null) ALL.put(avatar.getId(), motion = new Motion());
            motion.avatar = avatar;
        }
        motion.advance();
        return motion;
    }

    static void clear() {
        ALL.clear();
        Grips.clear();
    }

    static void sweep() {
        ALL.values().removeIf(m -> m.avatar == null || m.avatar.isRemoved() || frame - m.seen > 600);
    }

    Avatar who() {
        return this.avatar;
    }

    float now() {
        return this.last;
    }

    /** Moves a value towards another, half of the way in the given ticks. */
    private static float ease(float value, float to, float half, float dt) {
        return to + (value - to) * (float) Math.pow(0.5, dt / half);
    }

    /** The value itself when it is small, and never more than the limit. */
    private static float soft(float value, float limit) {
        return limit * (float) Math.tanh(value / limit);
    }

    // ---- strikes

    /** Which of the chain comes next when the player strikes now. */
    int nextStep() {
        return this.last - this.strikeEnd < 24 ? this.step + 1 : 0;
    }

    boolean busy() {
        return this.strike != null && this.strike.time(this.last) < 1.7F;
    }

    /** Keeps the chain going without showing it. */
    void count(int step) {
        this.step = step;
        this.strikeEnd = this.last + 12;
    }

    /** What a blow goes to: at nobody it needs no stance afterwards, and at a block or a plant it is no fight at all. */
    static final int NOTHING = 0, BLOCK = 1, SOMEBODY = 2;

    void strike(int step, boolean off, boolean dual, float delay, int at) {
        WeaponKind kind = Kinds.of(off ? this.avatar.getOffhandItem() : this.avatar.getMainHandItem());
        this.begin(dual ? kind.dualMove(step) : kind.move(step), step, off, dual, Math.clamp(delay, 6, 34), at);
    }

    /** Any other blow, whatever is in the hand. */
    void play(Move move, float ticks) {
        this.begin(move, 0, false, false, ticks, BLOCK);
        this.step = -1;
    }

    private void begin(Move move, int step, boolean off, boolean dual, float delay, int at) {
        float d = delay * move.weight, windUp = Math.clamp(0.13F * d, 1.2F, 3), hit = Math.clamp(0.24F * d, 2.6F, 6), rest = Math.clamp(d - windUp - hit, 5, 16);
        // flows out of whatever the body was doing; the first pose of a strike is written for the right hand
        Bodies.pose(this, false, this.from);
        Bodies.pose(this, true, this.fromEyes);
        if (off != this.ctx.leftHanded) {
            this.from.mirror();
            this.fromEyes.mirror();
        }
        this.ctx.moveFrom = this.from;
        this.ctx.moveFromEyes = this.fromEyes;
        ItemStack stack = off ? this.avatar.getOffhandItem() : this.avatar.getMainHandItem(), second = off ? this.avatar.getMainHandItem() : this.avatar.getOffhandItem();
        this.strike = new Strike(move, step, off, dual, this.last, windUp, hit, rest, Kinds.color(stack), Grips.reach(stack), Kinds.color(second), Grips.reach(second));
        this.step = step;
        this.strikeEnd = this.last + windUp + hit + rest;
        if (at == SOMEBODY || at == NOTHING && this.foe(true)) this.guardLeft = Math.max(this.guardLeft, AFTER_BLOW);
        else if (at == NOTHING && Kinds.of(stack).weapon()) this.guardLeft = Math.max(this.guardLeft, 8);
        this.calm = 0;
        this.ctx.gesture = -1;
    }

    /** Ticks on guard after a blow, once the arm is back. */
    private static final float AFTER_BLOW = 26;

    /** Somebody close who means harm. */
    private boolean foe(boolean now) {
        if (!now && Math.abs(this.last - this.foeSeen) < 9) return this.foe;
        this.foeSeen = this.last;
        Avatar a = this.avatar;
        this.foe = !a.level().getEntitiesOfClass(LivingEntity.class, a.getBoundingBox().inflate(9, 4, 9), e -> e != a && e.isAlive() && !e.isInvisible()
                && (e instanceof Mob mob && mob.isAggressive() || e instanceof Enemy && e.distanceToSqr(a) < 49) && a.hasLineOfSight(e)).isEmpty();
        return this.foe;
    }

    // ---- every frame

    private void advance() {
        if (this.seen == frame) return;
        boolean gap = frame - this.seen > 40;
        this.seen = frame;
        Avatar a = this.avatar;
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), now = a.tickCount + partial, dt = now - this.last;
        Vec3 pos = a.getPosition(partial);
        if (this.last < 0 || dt < -5 || dt > 20 || gap || pos.distanceToSqr(this.at) > 64) {
            this.reset(a, pos, partial, now);
            return;
        }
        if (dt <= 0) return;
        this.last = now;
        Ctx c = this.ctx;
        c.time = now;
        c.leftHanded = a.getMainArm() == HumanoidArm.LEFT;
        c.walkStrength = Settings.of(Settings.WALK);
        c.idleStrength = Settings.of(Settings.IDLE);
        this.travel(a, pos, partial, dt);
        this.where(a, partial, dt);
        this.hands(a, partial, dt);
        this.fight(a, partial, dt);
        this.at = pos;
        for (int i = 0; i < 2; i++) swing(this.lantern[i], c, dt, i);
    }

    private void reset(Avatar a, Vec3 pos, float partial, float now) {
        this.last = now;
        this.at = pos;
        this.bodyYaw = Mth.rotLerp(partial, a.yBodyRotO, a.yBodyRot);
        this.headYaw = this.slowYaw = a.getViewYRot(partial);
        this.headPitch = this.slowPitch = a.getXRot(partial);
        this.fastForward = this.fastSide = this.slowForward = this.slowSide = this.squash = this.squashSpeed = 0;
        this.highest = (float) pos.y;
        this.landed = true;
        this.stop();
        this.guardLeft = this.ctx.guard = this.ctx.useWeight = 0;
        this.ctx.time = now;
        this.held[0] = a.getMainHandItem().getItem();
        this.held[1] = a.getOffhandItem().getItem();
        this.ctx.main = Kinds.of(a.getMainHandItem());
        this.ctx.off = Kinds.of(a.getOffhandItem());
        this.ctx.dual = Kinds.dual(a);
    }

    private void travel(Avatar a, Vec3 pos, float partial, float dt) {
        Ctx c = this.ctx;
        Entity vehicle = a.getVehicle();
        double dx = pos.x - this.at.x, dz = pos.z - this.at.z;
        float yaw = Mth.rotLerp(partial, a.yBodyRotO, a.yBodyRot), sin = Mth.sin(yaw * Ease.RAD), cos = Mth.cos(yaw * Ease.RAD);
        float forward = (float) (-sin * dx + cos * dz) / dt * 20, side = (float) (-cos * dx - sin * dz) / dt * 20, distance = (float) Math.sqrt(dx * dx + dz * dz);
        this.fastForward = ease(this.fastForward, forward, 0.7F, dt);
        this.fastSide = ease(this.fastSide, side, 0.7F, dt);
        this.slowForward = ease(this.slowForward, this.fastForward, 3, dt);
        this.slowSide = ease(this.slowSide, this.fastSide, 3, dt);
        float speed = (float) Math.sqrt(this.fastForward * this.fastForward + this.fastSide * this.fastSide);
        c.speed = speed;
        boolean ride = vehicle != null;
        // who is carried through the air takes no steps, and its speed is not felt in the arms
        float feet = ride ? 0 : (1 - c.fly) * (1 - c.elytra) * (1 - Ease.smooth(8, 16, this.airborne));
        c.push = feet * soft((this.fastForward - this.slowForward) / 4, 1);
        c.sway = feet * soft((this.fastSide - this.slowSide) / 4, 1);
        c.moving = ease(c.moving, feet * Ease.smooth(0.25F, 1.5F, speed), 0.8F, dt);
        if (speed > 0.3F) {
            c.forward = ease(c.forward, this.fastForward / speed, 1.2F, dt);
            c.side = ease(c.side, this.fastSide / speed, 1.2F, dt);
        }
        float turned = Mth.wrapDegrees(yaw - this.bodyYaw);
        this.bodyYaw = yaw;
        c.turn = ease(c.turn, Math.clamp(turned / dt / 9, -1.6F, 1.6F), 1.2F, dt);
        c.stepping = ease(c.stepping, Math.abs(turned / dt) > 1.5F && speed < 0.6F && !ride && a.onGround() ? 1 : 0, 1.5F, dt);
        // steps come from the ground that passes below, so feet do not slide
        float cycle;
        if (c.swim > 0.5F) cycle = c.crawl > 0.5F ? 0.95F : c.underwater > 0.5F ? 3.6F : 2.7F;
        else if (ride) cycle = Math.max(2.2F, speed / 1.6F);
        else cycle = Gait.at(Math.max(speed, 0.6F), c.crouch).cycle();
        float steps = c.swim > 0.5F ? (float) Math.sqrt(distance * distance + (pos.y - this.at.y) * (pos.y - this.at.y)) : distance;
        c.phase = Ease.frac(c.phase + steps / cycle + (speed < 0.6F ? Math.abs(turned) / 110 * c.stepping : 0));
        if (c.moving < 0.02F && c.stepping < 0.02F && c.swim < 0.1F && !ride) c.phase = 0.1F;

        // hands are left behind by the view
        float viewYaw = a.getViewYRot(partial), viewPitch = a.getXRot(partial);
        this.headYaw += Mth.wrapDegrees(viewYaw - this.headYaw);
        this.headPitch = viewPitch;
        this.slowYaw = ease(this.slowYaw, this.headYaw, 1.3F, dt);
        this.slowPitch = ease(this.slowPitch, this.headPitch, 1.3F, dt);
        float sway = Settings.of(Settings.SWAY);
        c.lagYaw = soft(this.headYaw - this.slowYaw, 13) * -sway;
        c.lagPitch = soft(this.headPitch - this.slowPitch, 13) * sway;
        c.rising = ease(c.rising, (float) (pos.y - this.at.y) / dt, 0.5F, dt);
    }

    private void where(Avatar a, float partial, float dt) {
        Ctx c = this.ctx;
        Entity vehicle = a.getVehicle();
        boolean fluid = a.isInSwimmableLiquid(), flying = a instanceof Player p && p.getAbilities().flying, climbing = a.onClimbable() && !a.onGround() && !flying, gliding = a.isFallFlying();
        float swim = a.getSwimAmount(partial);
        c.swim = swim;
        c.crawl = ease(c.crawl, swim > 0 && !fluid ? swim : 0, 1, dt);
        c.underwater = ease(c.underwater, a.isUnderWater() ? 1 : 0, 3, dt);
        boolean deep = fluid && !a.onGround() && a.getFluidHeight(net.minecraft.tags.FluidTags.WATER) > 0.7;
        c.tread = ease(c.tread, deep && vehicle == null && !flying ? 1 - swim : 0, 1.5F, dt);
        c.climb = ease(c.climb, climbing ? 1 : 0, 0.9F, dt);
        c.climbPhase = Ease.frac(c.climbPhase + (float) (a.getPosition(partial).y - this.at.y) / 1.25F);
        c.elytra = ease(c.elytra, gliding ? 1 : 0, 2, dt);
        c.fly = ease(c.fly, flying && !gliding ? 1 : 0, 2, dt);
        c.crouch = ease(c.crouch, a.isCrouching() ? 1 : 0, 0.9F, dt);
        c.sprint = ease(c.sprint, a.isSprinting() && !fluid ? 1 : 0, 2.5F, dt);

        // ---- in the air
        boolean free = !a.onGround() && !deep && !climbing && !gliding && !flying && vehicle == null && swim < 0.5F;
        float y = (float) a.getPosition(partial).y;
        if (free) {
            this.airborne += dt;
            this.highest = Math.max(this.highest, y);
            this.wasFalling = Math.max(0, -c.rising);
            this.landed = false;
        } else {
            if (!this.landed && a.onGround()) {
                float hit = Math.clamp((Math.max(this.wasFalling, (this.highest - y) * 0.12F) - 0.16F) * 1.05F, 0, 1);
                this.squashSpeed += hit * 1.5F;
            }
            this.landed = true;
            this.airborne = 0;
            this.highest = y;
            this.wasFalling = 0;
        }
        c.airTime = this.airborne;
        c.fallen = ease(c.fallen, this.highest - y, 0.4F, dt);
        // a step down is not a jump
        c.air = ease(c.air, free && (this.airborne > 2.4F || Math.abs(c.rising) > 0.2F) ? 1 : 0, free ? 0.8F : 0.5F, dt);
        // critically damped, whatever the frame rate
        float k = 0.55F;
        for (float left = dt; left > 0; left -= 0.25F) {
            float h = Math.min(left, 0.25F);
            this.squashSpeed += (-2 * k * this.squashSpeed - k * k * this.squash) * h;
            this.squash += this.squashSpeed * h;
        }
        c.squash = Math.clamp(this.squash, 0, 1);

        // ---- saddles and benches
        boolean boat = vehicle instanceof AbstractBoat, dragon = vehicle instanceof DragonBaseEntity, horse = vehicle instanceof LivingEntity && !dragon;
        c.rideBoat = ease(c.rideBoat, boat ? 1 : 0, 1, dt);
        c.rideDragon = ease(c.rideDragon, dragon ? 1 : 0, 1, dt);
        c.rideHorse = ease(c.rideHorse, horse ? 1 : 0, 1, dt);
        c.rideOther = ease(c.rideOther, vehicle != null && !boat && !dragon && !horse ? 1 : 0, 1, dt);
        if (vehicle instanceof AbstractBoat b) {
            boolean first = b.getPassengers().indexOf(a) == 0;
            c.rowLeft = ease(c.rowLeft, first && b.getPaddleState(0) ? 1 : 0, 1.5F, dt);
            c.rowRight = ease(c.rowRight, first && b.getPaddleState(1) ? 1 : 0, 1.5F, dt);
            if (c.rowLeft + c.rowRight > 0.1F) c.phase = Ease.frac(b.getRowingTime(b.getPaddleState(0) ? 0 : 1, partial) / Mth.TWO_PI);
        } else c.rowLeft = c.rowRight = 0;

        // ---- wounds
        float hurt = 0;
        if (a.hurtTime > 0 && a.hurtDuration > 0) {
            float t = (a.hurtDuration - a.hurtTime + partial) / a.hurtDuration;
            hurt = Ease.bump(t, -0.05F, 0.18F, 1);
        }
        c.hurt = ease(c.hurt, hurt, 0.4F, dt);
        if (a.hurtTime == a.hurtDuration - 1) c.hurtSide = Mth.sin(a.getHurtDir() * Ease.RAD);
        c.weak = ease(c.weak, a.isAlive() ? Ease.smooth(0.32F, 0.15F, a.getHealth() / a.getMaxHealth()) : 0, 8, dt);
    }

    /** Whether what each hand holds (0 the main one) is drawn as a solid thing and not as a picture. */
    final boolean[] solid = new boolean[2];

    /** Stairs, chests and anvils stand on the palm as whole blocks do. */
    private WeaponKind kind(ItemStack stack, int hand) {
        WeaponKind kind = Kinds.of(stack);
        return kind == WeaponKind.ITEM && this.solid[hand] && stack.getItem() instanceof net.minecraft.world.item.BlockItem && !(stack.getItem() instanceof net.minecraft.world.item.BannerItem) ? WeaponKind.BLOCK : kind;
    }

    private void hands(Avatar a, float partial, float dt) {
        Ctx c = this.ctx;
        ItemStack main = a.getMainHandItem(), off = a.getOffhandItem();
        for (int i = 0; i < 2; i++) {
            Item item = (i == 0 ? main : off).getItem();
            if (item != this.held[i]) {
                this.held[i] = item;
                c.hold[i] = 0;
                if (i == 0) this.stop();
                if (!this.foe) this.guardLeft = 0;
            }
            c.hold[i] = ease(c.hold[i], 1, 1.6F, dt);
        }
        c.main = this.kind(main, 0);
        c.off = c.main.twoHanded() ? WeaponKind.NONE : this.kind(off, 1);
        c.dual = Kinds.dual(a);

        boolean aims = main.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(main), aimsOff = !aims && off.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(off);
        if (a.isUsingItem()) {
            ItemStack stack = a.getUseItem();
            c.useOff = a.getUsedItemHand() == InteractionHand.OFF_HAND;
            c.use = switch (stack.getUseAnimation()) {
                case EAT -> Ctx.Use.EAT;
                case DRINK -> Ctx.Use.DRINK;
                case BLOCK -> Ctx.Use.BLOCK;
                case BOW -> Ctx.Use.BOW;
                case CROSSBOW -> Ctx.Use.CROSSBOW;
                case TRIDENT -> Ctx.Use.THROW;
                case SPEAR -> Ctx.Use.SPEAR;
                case SPYGLASS -> Ctx.Use.SPYGLASS;
                case TOOT_HORN -> Ctx.Use.HORN;
                case BRUSH -> Ctx.Use.BRUSH;
                default -> (c.useOff ? c.off : c.main) == WeaponKind.BOOK ? Ctx.Use.READ : Ctx.Use.NONE;
            };
            c.useTicks = a.getTicksUsingItem(partial);
            c.useProgress = c.use == Ctx.Use.CROSSBOW ? c.useTicks / Math.max(1, CrossbowItem.getChargeDuration(stack, a)) : 0;
            c.useWeight = ease(c.useWeight, c.use == Ctx.Use.NONE ? 0 : 1, 0.9F, dt);
            // a shield is part of the fight; to eat, drink or read one lets the fists down at once
            if (c.use != Ctx.Use.BLOCK || !this.foe(false)) this.guardLeft = 0;
            this.calm = 0;
        } else if (aims || aimsOff) {
            c.useOff = aimsOff;
            c.use = Ctx.Use.AIM;
            c.useTicks += dt;
            c.useWeight = ease(c.useWeight, this.strike == null ? 1 : 0, 1.2F, dt);
        } else c.useWeight = ease(c.useWeight, 0, 1.1F, dt);

        // ---- work and small touches: a swing of the game that is no strike
        LivingEntity.SwingDescription swing = a.getCurrentSwing();
        boolean digs = a == Minecraft.getInstance().player ? Minecraft.getInstance().gameMode != null && Minecraft.getInstance().gameMode.isDestroying() : swing != null && !(c.main.hold == WeaponKind.Hold.PALM);
        // a swing that began with a blow is no work, not even when it lasts longer than the blow
        if (swing != this.swing) this.works = swing != null && this.strike == null;
        this.swing = swing;
        boolean works = swing != null && this.works && this.strike == null;
        if (works) this.guardLeft = 0;
        if (swing != null) {
            float t = a.getSwingAnimation(partial);
            if (works) {
                c.miningPhase = t;
                c.miningOff = swing.hand() == InteractionHand.OFF_HAND;
            }
            this.calm = 0;
        }
        c.mining = ease(c.mining, works && digs ? 1 : 0, 0.8F, dt);
        c.poke = ease(c.poke, works && !digs ? 1 : 0, works ? 0.3F : 1, dt);
    }

    private void fight(Avatar a, float partial, float dt) {
        Ctx c = this.ctx;
        // a wound calls for it only when somebody made it; on guard one stays while there is an enemy
        if (a.hurtTime > 0 && this.foe(false) || this.guardLeft > 0 && this.foe(false)) this.guardLeft = Math.max(this.guardLeft, AFTER_BLOW);
        if (this.strike == null) this.guardLeft = Math.max(0, this.guardLeft - dt);
        boolean on = Settings.STANCE.get() && this.guardLeft > 0 && a.isAlive() && !a.isSpectator(), busy = c.useWeight > 0.1F && c.use != Ctx.Use.BLOCK || c.mining + c.poke > 0.1F;
        c.guard = ease(c.guard, on ? 1 : 0, on ? 1 : busy ? 0.8F : 3.6F, dt);
        if (!on && c.guard < 0.004F) c.guard = 0;
        if (this.strike != null) {
            float t = this.strike.time(this.last);
            c.move = this.strike.move;
            c.moveOff = this.strike.off;
            c.moveTime = t;
            c.moveWeight = 1 - Ease.smooth(2.35F, 3, t);
            if (t >= 3) this.stop();
        }
        // ---- bored
        boolean still = c.moving < 0.05F && c.air < 0.05F && c.guard < 0.05F && c.swim == 0 && c.climb < 0.05F && c.stepping < 0.1F && c.useWeight < 0.05F && a.getVehicle() == null && c.crouch < 0.05F && c.fly < 0.05F;
        this.calm = still && Settings.GESTURES.get() ? this.calm + dt : 0;
        if (this.calm == 0) this.nextGesture = 140 + Math.abs((a.getId() * 31 + a.tickCount * 17) % 160);
        if (c.gesture >= 0) {
            c.gestureTime += dt;
            c.gestureWeight = ease(c.gestureWeight, still && c.gestureTime < 74 ? 1 : 0, 3, dt);
            if (c.gestureTime > 74 && c.gestureWeight < 0.02F || !still && c.gestureWeight < 0.05F) {
                c.gesture = -1;
                this.nextGesture = this.calm + 180 + a.getRandom().nextInt(260);
            }
        } else if (this.calm > this.nextGesture) {
            c.gesture = a.getRandom().nextInt(5);
            c.gestureTime = c.gestureWeight = 0;
        }
    }

    private void stop() {
        this.strike = null;
        this.ctx.move = null;
        this.ctx.moveFrom = null;
        this.ctx.moveWeight = 0;
    }

    /** A heavy lantern: a few degrees on every step, a little more on a sharp turn or a landing, and it soon hangs still. */
    private static void swing(float[] s, Ctx c, float dt, int side) {
        float step = c.moving * Math.min(1, c.speed / 4.5F);
        float fore = 0.08F * c.push + 0.035F * step * Mth.sin(c.phase * Mth.TWO_PI * 2) + 0.1F * c.squash + 0.004F * c.lagPitch;
        float across = 0.07F * c.sway - 0.04F * c.turn - 0.006F * c.lagYaw + 0.028F * step * Mth.sin(c.phase * Mth.TWO_PI) * (side == 0 ? 1 : -1);
        for (float left = dt; left > 0; left -= 0.25F) {
            float h = Math.min(left, 0.25F);
            s[1] += (0.2F * (fore - s[0]) - 0.62F * s[1]) * h;
            s[0] = Math.clamp(s[0] + s[1] * h, -0.2F, 0.2F);
            s[3] += (0.2F * (across - s[2]) - 0.62F * s[3]) * h;
            s[2] = Math.clamp(s[2] + s[3] * h, -0.2F, 0.2F);
        }
    }
}
