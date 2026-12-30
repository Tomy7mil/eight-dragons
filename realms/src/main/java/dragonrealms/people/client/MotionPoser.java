package dragonrealms.people.client;

import net.minecraft.client.model.HumanoidModel;
import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import dragonmotion.anim.Body;
import dragonmotion.anim.Ctx;
import dragonmotion.anim.Ease;
import dragonmotion.anim.Gait;
import dragonmotion.anim.Pose;
import dragonmotion.anim.Rig;
import dragonmotion.anim.WeaponKind;
import dragonmotion.client.Bend;
import dragonmotion.client.Figure;
import dragonmotion.client.Grips;
import dragonmotion.combat.Kinds;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/** The poses of Dragon Motion for people who are not players: its steps and blows, and the work of every trade on top. */
final class MotionPoser implements Poser {
    /** What has to be remembered of somebody from one frame to the next. */
    private static final class Memory {
        final Ctx ctx = new Ctx();
        final Pose from = new Pose();
        float last = -1, yaw, airborne, deep = 1.3F, steep;
        Vec3 at = Vec3.ZERO;
        LivingEntity.@Nullable SwingDescription swing;
        float swung, windUp, hit, rest;
        int blow, strikes = -1;
    }

    /** The pose of one drawing, solved when it is known where the head looks: screens change that at the last moment. */
    /** As if they stood and did nothing. */
    static void upright(PersonState state) {
        if (state.solved instanceof Solved s) s.pose.clear();
    }

    private static final class Solved {
        final Pose pose = new Pose();
        final Rig rig = new Rig();
        float yaw = Float.NaN, pitch;

        Rig rig(PersonState state) {
            if (this.yaw != state.yRot || this.pitch != state.xRot) {
                this.yaw = state.yRot;
                this.pitch = state.xRot;
                this.rig.solve(this.pose, this.yaw, this.pitch).holdShaft(this.pose, 0);
            }
            return this.rig;
        }
    }

    private static final Map<LivingEntity, Memory> ALL = new MapMaker().weakKeys().makeMap();
    private static final Body BODY = new Body();
    private static final Pose WAS = new Pose();

    private static float ease(float value, float to, float half, float dt) {
        return to + (value - to) * (float) Math.pow(0.5, dt / half);
    }

    @Override
    public void look(LivingEntity who, PersonState state) {
        Memory m = ALL.computeIfAbsent(who, _ -> new Memory());
        Ctx c = m.ctx;
        float now = state.ageInTicks, dt = now - m.last;
        Vec3 at = who.getPosition(state.partialTick);
        if (m.last < 0 || dt < 0 || dt > 20 || at.distanceToSqr(m.at) > 64) {
            m.at = at;
            m.yaw = state.bodyRot;
            c.speed = c.moving = dt = 0;
        }
        m.last = now;
        c.time = now + state.number % 4000;
        ItemStack main = state.rightHandItemStack, off = state.leftHandItemStack;
        c.main = Kinds.of(main);
        c.off = c.main.twoHanded() ? WeaponKind.NONE : Kinds.of(off);
        c.dual = Kinds.dual(who);
        // some stride and swing their arms, others hardly lift them
        c.walkStrength = 0.84F + state.number % 31 / 100F;
        c.idleStrength = 0.8F + state.number / 31 % 60 / 100F;
        c.lookYaw = state.yRot;
        c.lookPitch = state.xRot;
        if (dt > 0) go(who, state, m, c, at, dt);
        Solved solved = new Solved();
        solved.rig.slim = state.recipe.slim();
        solved.rig.reach[0] = c.main.reach;
        solved.rig.tail[0] = c.main.tail();
        solved.rig.reach[1] = c.off.reach;
        solved.rig.tail[1] = c.off.tail();
        if (state.age == dragonrealms.people.Age.BABY) Acts.swaddled(solved.pose.clear(), state);
        else if (state.pose == net.minecraft.world.entity.Pose.SLEEPING || state.deathTime > 0) Acts.lie(solved.pose.clear(), state);
        else {
            solved.pose.set(BODY.compose(c));
            if (!state.angry) {
                // from what it did before to what it does now
                float w = Ease.smooth(state.actWeight);
                if (w < 1) {
                    WAS.set(solved.pose);
                    Acts.apply(WAS, state.before, state, state.actTime + 40);
                }
                Acts.apply(solved.pose, state.act, state, state.actTime);
                if (w < 1) solved.pose.set(WAS.blend(solved.pose, w));
            }
            Acts.breathe(solved.pose, state);
        }
        state.solved = solved;
    }

    private static void go(LivingEntity who, PersonState state, Memory m, Ctx c, Vec3 at, float dt) {
        boolean seated = state.act.seated();
        double dx = at.x - m.at.x, dz = at.z - m.at.z;
        float yaw = state.bodyRot, sin = Mth.sin(yaw * Ease.RAD), cos = Mth.cos(yaw * Ease.RAD), distance = (float) Math.sqrt(dx * dx + dz * dz);
        float forward = (float) (-sin * dx + cos * dz) / dt * 20, side = (float) (-cos * dx - sin * dz) / dt * 20, speed = (float) Math.sqrt(forward * forward + side * side);
        c.speed = ease(c.speed, speed, 1.4F, dt);
        c.moving = ease(c.moving, seated ? 0 : Ease.smooth(0.2F, 1.2F, c.speed), 0.9F, dt);
        if (speed > 0.3F) {
            c.forward = ease(c.forward, forward / speed, 1.5F, dt);
            c.side = ease(c.side, side / speed, 1.5F, dt);
        }
        float turned = Mth.wrapDegrees(yaw - m.yaw);
        c.turn = ease(c.turn, Math.clamp(turned / dt / 9, -1.4F, 1.4F), 1.4F, dt);
        c.stepping = ease(c.stepping, Math.abs(turned / dt) > 1.5F && c.speed < 0.6F && !seated ? 1 : 0, 1.5F, dt);
        if (c.swim > 0.5F) c.phase = Ease.frac(c.phase + (float) Math.sqrt(distance * distance + (at.y - m.at.y) * (at.y - m.at.y) * c.underwater) / (c.underwater > 0.5F ? 3.6F : 2.7F));
        else c.phase = Ease.frac(c.phase + distance / Gait.at(Math.max(c.speed, 0.6F), 0).cycle() + (c.speed < 0.6F ? Math.abs(turned) / 110 * c.stepping : 0));
        if (c.moving < 0.02F && c.stepping < 0.02F && c.swim < 0.1F) c.phase = 0.1F;
        c.rising = ease(c.rising, (float) (at.y - m.at.y) / dt, 0.6F, dt);
        boolean air = !who.onGround() && !who.isInWater() && !who.isPassenger() && !seated;
        m.airborne = air ? m.airborne + dt : 0;
        c.airTime = m.airborne;
        c.air = ease(c.air, m.airborne > 3.4F ? 1 : 0, 0.8F, dt);
        float deep = who.isInWater() && !who.isPassenger() ? (float) who.getFluidHeight(net.minecraft.tags.FluidTags.WATER) : 0;
        boolean floats = !who.onGround() && deep > who.getBbHeight() * 0.45F;
        c.swim = ease(c.swim, floats && c.speed > 1.1F ? 1 : 0, 3, dt);
        if (c.swim < 0.01F) c.swim = 0;
        c.tread = ease(c.tread, floats ? 1 - c.swim : 0, 1.5F, dt);
        c.underwater = ease(c.underwater, who.isUnderWater() ? 1 : 0, 3, dt);
        m.deep = floats ? ease(m.deep, deep, 2, dt) : m.deep;
        state.swimAmount = c.swim;
        state.surface = m.deep;
        state.under = c.underwater;
        m.steep = ease(m.steep, Math.clamp((float) Math.toDegrees(Math.atan2(at.y - m.at.y, Math.max(distance, 0.02F * dt))), -75, 75) * c.underwater, 3, dt);
        state.steep = m.steep;
        c.guard = ease(c.guard, state.angry ? 1 : 0, 3, dt);
        c.sprint = ease(c.sprint, c.speed > 4 ? 0.6F : 0, 3, dt);
        c.hurt = ease(c.hurt, who.hurtTime > 5 ? 1 : 0, 0.6F, dt);
        c.rideOther = who.isPassenger() ? 1 : 0;
        m.yaw = yaw;
        m.at = at;
        // shields and bows
        c.use = who.isUsingItem() ? switch (who.getUseItem().getUseAnimation()) {
            case BLOCK -> Ctx.Use.BLOCK;
            case BOW -> Ctx.Use.BOW;
            case CROSSBOW -> Ctx.Use.CROSSBOW;
            default -> Ctx.Use.NONE;
        } : c.use;
        if (who.isUsingItem()) {
            c.useOff = who.getUsedItemHand() == InteractionHand.OFF_HAND;
            c.useTicks = who.getTicksUsingItem(state.partialTick);
        }
        c.useWeight = ease(c.useWeight, who.isUsingItem() && c.use != Ctx.Use.NONE ? 1 : 0, 1, dt);
        // blows
        LivingEntity.SwingDescription swing = who.getCurrentSwing();
        // whoever goes with a player says which hand it is; the hands of all others take turns by themselves
        int strikes = c.dual && who instanceof dragonrealms.bond.Companion mate ? mate.strikes() : 0;
        boolean told = strikes > 0, begins = told ? m.strikes >= 0 && strikes != m.strikes : swing != null && swing != m.swing;
        m.strikes = strikes;
        if (begins) {
            m.from.set(BODY.compose(c));
            c.moveFrom = m.from;
            // who has a blade in each hand strikes with one and then with the other
            int blow = told ? strikes - 1 : m.blow++;
            c.moveOff = c.dual && WeaponKind.turn(blow, true) == blow;
            c.move = c.dual ? (c.moveOff ? c.off : c.main).dualMove(blow) : c.main.move(blow);
            if (c.moveOff) m.from.mirror();
            float d = (told ? 13 : 17) * c.move.weight;
            m.swung = m.last;
            m.windUp = 0.13F * d;
            m.hit = 0.24F * d;
            m.rest = d - m.windUp - m.hit;
        }
        m.swing = swing;
        if (c.move == null) return;
        float t = m.last - m.swung;
        c.moveTime = t < m.windUp ? Math.max(0, t / m.windUp) : t - m.windUp < m.hit ? 1 + (t - m.windUp) / m.hit : 2 + (t - m.windUp - m.hit) / m.rest;
        c.moveWeight = 1 - Ease.smooth(2.3F, 3, c.moveTime);
        if (c.moveTime >= 3) c.move = null;
    }

    @Nullable
    private static Rig rig(PersonState state) {
        return state.solved instanceof Solved solved ? solved.rig(state) : null;
    }

    @Override
    public void pose(HumanoidModel<?> model, PersonState state) {
        Rig rig = rig(state);
        if (rig == null) return;
        ModelPart[] parts = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
        for (int i = 0; i < parts.length; i++) {
            Rig.Part from = rig.parts[i];
            parts[i].setPos(from.pos.x, from.pos.y, from.pos.z);
            parts[i].setRotation(from.angles.x, from.angles.y, from.angles.z);
            Bend.set(parts[i], from.bend, from.bendAt, 1);
        }
        // from afar nobody could tell
        if (state.distanceToCameraSq < 32 * 32) Bend.shape(model, FIGURES[state.recipe.figure()], state.recipe.slim());
    }

    private static final Figure[] FIGURES = new Figure[Builds.ALL.length];

    static {
        for (int i = 1; i < FIGURES.length; i++) {
            float[] f = Builds.ALL[i];
            FIGURES[i] = new Figure(f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7]);
        }
    }

    @Override
    public boolean light(PersonState state, ItemStack stack, HumanoidArm arm, PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector, int light) {
        dragonmotion.client.Lights.Held held = dragonmotion.client.Lights.of(stack);
        Rig rig = held == null ? null : rig(state);
        if (rig == null) return false;
        float walk = Math.min(1, state.walkAnimationSpeed), beat = state.walkAnimationPos * 0.6662F;
        float[] swing = {0.05F * walk * Mth.sin(beat * 2), 0, 0.06F * walk * Mth.sin(beat) + 0.015F * Mth.sin(state.ageInTicks * 0.06F + state.number % 9)};
        dragonmotion.client.Lights.draw(held, rig, arm == HumanoidArm.RIGHT ? 0 : 1, false, state.xRot, swing, state.ageInTicks + state.number % 100, pose, collector, light, state.outlineColor);
        return true;
    }

    @Override
    public float side(PersonState state, float y) {
        Figure figure = FIGURES[state.recipe.figure()];
        return figure == null ? 0 : figure.side(y);
    }

    @Override
    public float front(PersonState state, float x, float y) {
        Figure figure = FIGURES[state.recipe.figure()];
        return figure == null ? 0 : figure.front(x, y);
    }

    @Override
    public void root(PersonState state, PoseStack stack) {
        Rig rig = rig(state);
        if (rig == null) return;
        Matrix4f m = new Matrix4f(rig.root);
        stack.mulPose(m.m30(m.m30() / 16).m31(m.m31() / 16).m32(m.m32() / 16));
    }

    @Override
    public void elbow(PersonState state, HumanoidArm arm, PoseStack stack) {
        Rig rig = rig(state);
        if (rig == null) return;
        int side = arm == HumanoidArm.RIGHT ? 0 : 1;
        Rig.Part part = rig.parts[Rig.RIGHT_ARM + side];
        float x = (side == 0 ? -1 : 1) / 16F, y = Rig.FIST / 16;
        if (rig.slim) {     // as Dragon Motion does for players with thin arms
            Vector3f moved = new Quaternionf(part.rot).invert().transform(new Vector3f(x / 2, 0, 0));
            stack.translate(moved.x, moved.y, moved.z);
        }
        Bend.follow(stack, part.bend, part.bendAt);
        stack.translate(rig.slim ? x / 2 : x, y, 0);
        stack.rotate(rig.wrist[side]);
        stack.translate(-x, -y, 0);
    }

    @Override
    public boolean seat(ItemStackRenderState item, ItemStack stack, boolean left, PoseStack pose) {
        return Grips.seat(item, stack, left, false, pose);
    }

    @Override
    public float bend(ModelPart part) {
        return ((Bend.Bendable) (Object) part).dragonMotion$angle();
    }

    @Override
    public float bendAt(ModelPart part) {
        return ((Bend.Bendable) (Object) part).dragonMotion$at();
    }
}
