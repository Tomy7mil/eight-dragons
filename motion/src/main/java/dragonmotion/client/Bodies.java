package dragonmotion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonmotion.DragonMotion;
import dragonmotion.Settings;
import dragonmotion.anim.Body;
import dragonmotion.anim.Ctx;
import dragonmotion.anim.Hands;
import dragonmotion.anim.Pose;
import dragonmotion.anim.Rig;
import dragonmotion.anim.WeaponKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Brings the poses of the engine to the models of the game. */
@EventBusSubscriber(modid = DragonMotion.ID, value = Dist.CLIENT)
public final class Bodies {
    /** One drawing of one player. The pose is worked out when it is asked for, because the inventory changes where the player looks after the state was filled. */
    static final class Frame {
        final Motion motion;
        final boolean eyes;
        final Lights.Held[] held = new Lights.Held[2];
        private final Rig rig = new Rig();
        private float yaw = Float.NaN, pitch;

        Frame(Motion motion, boolean eyes, boolean slim) {
            this.motion = motion;
            this.rig.eyes = this.eyes = eyes;
            this.rig.slim = slim;
        }

        Rig rig(float yaw, float pitch) {
            if (this.yaw != yaw || this.pitch != pitch) {
                this.yaw = yaw;
                this.pitch = pitch;
                solve(this.motion, this.rig, yaw, pitch);
            }
            return this.rig;
        }
    }

    static final ContextKey<Frame> FRAME = new ContextKey<>(DragonMotion.id("frame"));
    private static final Body BODY = new Body();
    private static final Hands HANDS = new Hands();

    private Bodies() {
    }

    /** What another part has a player do with the whole body, such as sitting at a table: written over the pose at the last moment, never over what the own eyes see. */
    public interface Play {
        void pose(Avatar who, Pose pose, float now);
    }

    @org.jspecify.annotations.Nullable
    public static Play play;

    static Pose solve(Motion motion, Rig rig, float yaw, float pitch) {
        motion.ctx.lookYaw = yaw;
        motion.ctx.lookPitch = pitch;
        for (int side = 0; side < 2; side++) {
            WeaponKind kind = side == 0 != motion.ctx.leftHanded ? motion.ctx.main : motion.ctx.off;
            rig.reach[side] = kind.reach;
            rig.tail[side] = kind.tail();
        }
        Pose pose = rig.eyes ? HANDS.compose(motion.ctx) : BODY.compose(motion.ctx);
        if (!rig.eyes && play != null) play.pose(motion.who(), pose, motion.now());
        rig.solve(pose, yaw, pitch).holdShaft(pose, motion.ctx.leftHanded ? 1 : 0);
        return pose;
    }

    /** Where the player is now, to go on from there. */
    static void pose(Motion motion, boolean eyes, Pose out) {
        out.set(eyes ? HANDS.compose(motion.ctx) : BODY.compose(motion.ctx));
    }

    @SubscribeEvent
    public static void registerModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                if (Minecraft.getInstance().level == null || avatar.level() != Minecraft.getInstance().level) return;
                Motion motion = Motion.of(avatar);
                solid(motion, avatar, state);
                if (!Settings.BODY.get() || state.isBaby || avatar.isSleeping() || state.deathTime > 0 || state.isAutoSpinAttack) return;
                Frame frame = new Frame(motion, false, state.skin.model() == PlayerModelType.SLIM);
                Lights.look(frame, avatar, state);
                motion.ctx.cast = Foreign.castWeight(state);
                Foreign.release(state);
                state.setRenderData(FRAME, frame);
            }
        });
    }

    /** Looks at the models of what is in the hands, for the next frame. */
    static void solid(Motion motion, Avatar avatar, AvatarRenderState state) {
        boolean left = avatar.getMainArm() == HumanoidArm.LEFT;
        motion.solid[left ? 1 : 0] = state.rightHandItemState.usesBlockLight();
        motion.solid[left ? 0 : 1] = state.leftHandItemState.usesBlockLight();
    }

    static Rig rig(HumanoidRenderState state) {
        Frame frame = state.getRenderData(FRAME);
        return frame == null ? null : frame.rig(state.yRot, state.xRot);
    }

    /** End of {@link HumanoidModel#setupAnim}, also of armour and robes, which are posed from the same state. */
    public static void pose(HumanoidModel<?> model, HumanoidRenderState state) {
        Rig rig = rig(state);
        Figure figure = rig != null && rig.eyes ? null : state.getRenderData(Figure.KEY);
        if (rig == null) {
            if (figure != null) Bend.shape(model, figure, state instanceof AvatarRenderState avatar && avatar.skin.model() == PlayerModelType.SLIM);
            return;
        }
        ModelPart[] parts = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
        for (int i = 0; i < parts.length; i++) {
            Rig.Part from = rig.parts[i];
            parts[i].setPos(from.pos.x, from.pos.y, from.pos.z);
            parts[i].setRotation(from.angles.x, from.angles.y, from.angles.z);
            Bend.set(parts[i], from.bend, from.bendAt, rig.eyes ? Rig.SEEN_LENGTH : 1);
        }
        if (figure != null) Bend.shape(model, figure, rig.slim);
    }

    /** The whole body turns, sinks and leans with everything on it. The stack stands at the feet with y down, in blocks. */
    public static void root(AvatarRenderState state, PoseStack stack) {
        Rig rig = rig(state);
        if (rig != null) stack.mulPose(pixels(rig.root));
    }

    static Matrix4f pixels(Matrix4f matrix) {
        Matrix4f m = new Matrix4f(matrix);
        return m.m30(m.m30() / 16).m31(m.m31() / 16).m32(m.m32() / 16);
    }

    /** From the end of a straight arm to the hand of the bent one. */
    public static void elbow(HumanoidRenderState state, HumanoidArm arm, PoseStack stack) {
        Rig rig = rig(state);
        if (rig == null) return;
        int side = arm == HumanoidArm.RIGHT ? 0 : 1;
        Rig.Part part = rig.parts[Rig.RIGHT_ARM + side];
        float x = (side == 0 ? -1 : 1) / 16F, y = Rig.FIST / 16;
        if (rig.slim) {     // the game moves thin arms along the shoulders instead of across the arm
            Vector3f moved = new Quaternionf(part.rot).invert().transform(new Vector3f(x / 2, 0, 0));
            stack.translate(moved.x, moved.y, moved.z);
        }
        Bend.follow(stack, part.bend, part.bendAt);
        stack.translate(rig.slim ? x / 2 : x, y, 0);
        stack.rotate(rig.wrist[side]);
        stack.translate(-x, -y, 0);
    }

    /** Wings hang from the back, wherever it is. */
    public static void back(HumanoidRenderState state, PoseStack stack) {
        Rig rig = rig(state);
        if (rig != null) stack.mulPose(pixels(rig.parts[Rig.BODY].matrix(new Matrix4f(), false)));
    }

    public static boolean posed(AvatarRenderState state) {
        return state.getRenderData(FRAME) != null;
    }

    /** Things that are put away while both hands are needed. */
    public static boolean stowed(AvatarRenderState state, HumanoidArm arm) {
        Ctx c = state.getRenderData(FRAME).motion.ctx;
        return c.stowed(arm == HumanoidArm.RIGHT != c.leftHanded ? 0 : 1);
    }

    /** Something in this hand is drawn back to be thrown. */
    public static boolean aimed(AvatarRenderState state, HumanoidArm arm) {
        Ctx c = state.getRenderData(FRAME).motion.ctx;
        return c.use == Ctx.Use.THROW && c.useWeight > 0.1F && c.useOff == (arm == HumanoidArm.RIGHT == c.leftHanded);
    }

    public static boolean drawLight(AvatarRenderState state, HumanoidArm arm, PoseStack stack, net.minecraft.client.renderer.SubmitNodeCollector collector, int light) {
        return Lights.draw(state.getRenderData(FRAME), state, arm, stack, collector, light);
    }
}
