package dragongrimoires.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragongrimoires.DragonGrimoires;
import dragongrimoires.item.WandItem;
import dragongrimoires.spell.Spell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Body animation of the caster, in third and first person. */
@EventBusSubscriber(modid = DragonGrimoires.ID, value = Dist.CLIENT)
public final class CastPose {
    /** @param charge 0 to 1 while the spell is prepared; @param release 0 before it, then 0 to 1 after the spell left; @param weight blend with the normal pose */
    record Frame(Spell.Pose pose, float charge, float release, float weight, float age) {
    }

    private static final ContextKey<Frame> FRAME = new ContextKey<>(DragonGrimoires.id("cast"));

    private CastPose() {
    }

    @SubscribeEvent
    public static void registerModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                state.setRenderData(FRAME, ClientMagic.frame(avatar.getId(), Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)));
            }
        });
    }

    private static void blend(ModelPart part, float w, float x, float y, float z) {
        part.xRot = Mth.lerp(w, part.xRot, x);
        part.yRot = Mth.lerp(w, part.yRot, y);
        part.zRot = Mth.lerp(w, part.zRot, z);
    }

    public static void apply(HumanoidModel<?> model, HumanoidRenderState state) {
        Frame f = state.getRenderData(FRAME);
        if (f == null || state.swimAmount > 0 || state.isFallFlying) return;
        boolean right = state.mainArm == HumanoidArm.RIGHT;
        float s = right ? 1 : -1, w = f.weight, c = f.charge, r = Fx.easeOut(f.release * 2.2F);
        ModelPart main = right ? model.rightArm : model.leftArm, off = right ? model.leftArm : model.rightArm;
        float tremble = Mth.sin(f.age * 1.9F) * 0.025F * c, breathe = Mth.sin(f.age * 0.25F) * 0.06F;
        float look = model.head.xRot;
        switch (f.pose) {
            case THRUST -> {
                // wand drawn back beside the head, other hand aiming; then the lunge
                blend(main, w, Mth.lerp(r, -1.15F - 0.75F * c, -1.62F + look), s * Mth.lerp(r, 0.75F * c, -0.12F), s * Mth.lerp(r, 0.25F * c, 0) + tremble);
                blend(off, w, Mth.lerp(r, -1.35F * c + look * 0.7F, 0.5F), s * Mth.lerp(r, 0.25F, 0.1F), s * Mth.lerp(r, 0, -0.45F));
                blend(model.body, w, model.body.xRot + 0.1F * r, s * Mth.lerp(r, 0.35F * c, -0.3F), 0);
            }
            case CHANNEL -> {
                // both hands pushing forward, shaking with the force
                float push = Math.max(c * 0.75F, r);
                blend(main, w, -1.5F * push + look + tremble * 1.8F, -s * 0.28F, breathe * 0.4F);
                blend(off, w, -1.5F * push + look - tremble * 1.8F, s * 0.42F, -breathe * 0.4F);
                blend(model.body, w, model.body.xRot + 0.12F * push, 0, 0);
            }
            case SKY -> {
                // both arms rise and open while the power gathers, then swing down
                float down = r;
                blend(main, w, Mth.lerp(down, -2.05F * c, -1.1F), s * Mth.lerp(down, 0, -0.25F), s * (0.28F * c * (1 - down) + breathe) + tremble);
                blend(off, w, Mth.lerp(down, -2.95F * c, -1.1F), s * Mth.lerp(down, 0, 0.25F), -s * (0.28F * c * (1 - down) + breathe) - tremble);
                blend(model.head, w, model.head.xRot - 0.45F * c * (1 - down), model.head.yRot, model.head.zRot);
                blend(model.body, w, model.body.xRot - 0.08F * c * (1 - down) + 0.2F * down, 0, 0);
            }
            case SLAM -> {
                // fist above the head, then into the ground
                blend(main, w, Mth.lerp(r, -2.15F * c, -0.55F), s * -0.1F, s * Mth.lerp(r, 0.2F * c, 0) + tremble);
                blend(off, w, Mth.lerp(r, -0.6F * c, 0.7F), s * 0.3F, s * Mth.lerp(r, -0.15F, -0.6F));
                blend(model.body, w, model.body.xRot + Mth.lerp(r, -0.1F * c, 0.45F * (1 - f.release * 0.4F)), 0, 0);
            }
        }
    }

    /** First person: the wand (or the empty hand) follows the same idea. */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        Frame f = ClientMagic.frame(player.getId(), event.getPartialTick());
        if (f == null) return;
        InteractionHand wandHand = player.getOffhandItem().getItem() instanceof WandItem && !(player.getMainHandItem().getItem() instanceof WandItem) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (event.getHand() != wandHand) return;
        PoseStack pose = event.getPoseStack();
        float s = (player.getMainArm() == HumanoidArm.RIGHT) == (wandHand == InteractionHand.MAIN_HAND) ? 1 : -1;
        float w = f.weight, c = f.charge * w, r = Fx.easeOut(f.release * 2.4F) * w, shake = Mth.sin(f.age * 2.1F) * 0.006F * c;
        switch (f.pose) {
            case THRUST -> {
                pose.translate(s * (0.12F * c * (1 - r) - 0.12F * r), 0.12F * c * (1 - r) + 0.06F * r + shake, 0.18F * c * (1 - r) - 0.42F * r);
                pose.rotate(Axis.XP.rotationDegrees(22 * c * (1 - r) - 32 * r));
                pose.rotate(Axis.ZP.rotationDegrees(-s * 18 * c * (1 - r)));
            }
            case CHANNEL -> {
                pose.translate(-s * 0.18F * c, 0.1F * c + shake * 2, -0.3F * c);
                pose.rotate(Axis.XP.rotationDegrees(-24 * c));
            }
            case SKY -> {
                pose.translate(-s * 0.1F * c, 0.38F * c * (1 - r) - 0.12F * r + shake, -0.08F * c);
                pose.rotate(Axis.XP.rotationDegrees(26 * c * (1 - r) - 48 * r));
            }
            case SLAM -> {
                pose.translate(0, 0.34F * c * (1 - r) - 0.3F * r + shake, -0.1F * r);
                pose.rotate(Axis.XP.rotationDegrees(34 * c * (1 - r) - 62 * r));
            }
        }
    }
}
