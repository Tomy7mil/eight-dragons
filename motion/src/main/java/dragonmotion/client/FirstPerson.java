package dragonmotion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonmotion.Settings;
import dragonmotion.anim.Ctx;
import dragonmotion.anim.Hands;
import dragonmotion.anim.WeaponKind;
import dragonmotion.combat.Kinds;
import dragonmotion.mixin.LivingEntityRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;

/** The own arms, drawn with the real model: skin, sleeves, armour and what the hands hold. */
public final class FirstPerson {
    /** draws rings, bracelets and gloves; by name, because the mod may not be there */
    private static final String CURIOS = "top.theillusivec4.curios.client.CuriosLayer";
    /** fur, fins and rock on the arms, by Dragon Heroes */
    private static final String LINEAGE = "dragonheroes.client.body.BodyLayer";
    private static final String[] HIDDEN = {"head", "body", "right_leg", "left_leg"};

    private FirstPerson() {
    }

    /** @return false to leave it to the game */
/** Whether the own hands are not to be seen now, because somebody else says what is looked at. */
    public static java.util.function.BooleanSupplier away = () -> false;

    public static boolean submit(float partial, PoseStack stack, SubmitNodeCollector collector, PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState hands) {
        if (away.getAsBoolean()) return true;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!Settings.HANDS.get() || player == null || playerState.avatarRenderState == null || hands.handRenderSelection == null) return false;
        if (mc.getCameraEntity() != player || player.isAutoSpinAttack()) return false;
        // maps are read on the paper of the game, with its own two hands
        if (Kinds.of(player.getMainHandItem()) == WeaponKind.MAP || Kinds.of(player.getOffhandItem()) == WeaponKind.MAP) return false;
        if (hands.isScoping) return true;
        EntityRenderer<? super LocalPlayer, ?> found = mc.getEntityRenderDispatcher().getRenderer(player);
        if (!(found instanceof AvatarRenderer<?>)) return false;
        @SuppressWarnings("unchecked") AvatarRenderer<LocalPlayer> renderer = (AvatarRenderer<LocalPlayer>) found;
        AvatarRenderState state = renderer.createRenderState(player, partial);
        Motion motion = Motion.of(player);
        Foreign.Cast cast = Foreign.cast(state);
        Ctx c = motion.ctx;
        c.wide = Math.clamp(0.4F + 0.6F * mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight()) / (16 / 9F), 0.86F, 1.3F);
        c.cast = cast == null ? 0 : cast.weight();
        if (cast != null) {
            c.castPose = cast.pose();
            c.castCharge = cast.charge();
            c.castRelease = cast.release();
            c.castOff = c.off == WeaponKind.WAND && c.main != WeaponKind.WAND;
        }
        Foreign.releaseAll(state);
        Bodies.Frame frame = new Bodies.Frame(motion, true, state.skin.model() == PlayerModelType.SLIM);
        state.setRenderData(Bodies.FRAME, frame);
        state.isCrouching = false;
        state.swimAmount = 0;
        Lights.look(frame, player, state);
        boolean right = state.mainArm == HumanoidArm.RIGHT;
        for (String part : HIDDEN) state.overrideModelPartVisibility(part, false);
        // other mods may hide a hand; the one that Spartan Weaponry hides for its two-handed weapons holds the shaft here
        for (InteractionHand hand : InteractionHand.values()) {
            boolean main = hand == InteractionHand.MAIN_HAND;
            ItemStack item = main ? hands.mainHandItem : hands.offHandItem;
            boolean gone = ClientHooks.renderSpecificFirstPersonHand(hand, new PoseStack(), collector, playerState, partial, state.xRot, 0, 0, item);
            if (gone && (main || !c.main.twoHanded()) || state.isInvisible) state.overrideModelPartVisibility(main == right ? "right_arm" : "left_arm", false);
        }

        stack.pushPose();
        stack.scale(-1, -1, 1);
        stack.translate(0, Hands.EYE_DOWN / 16, -Hands.EYE_AHEAD / 16);
        PlayerModel model = renderer.getModel();
        if (!state.isInvisible) collector.submitModel(model, state, stack, RenderTypes.entityTranslucent(state.skin.body().texturePath()), state.lightCoords, OverlayTexture.NO_OVERLAY, -1, null, 0);
        model.setupAnim(state);
        for (RenderLayer<?, ?> layer : ((LivingEntityRendererAccessor) renderer).dragonMotion$layers())
            if (layer instanceof HumanoidArmorLayer<?, ?, ?> || layer instanceof ItemInHandLayer<?, ?> || layer instanceof Trails
                    || layer.getClass().getName().equals(CURIOS) || layer.getClass().getName().equals(LINEAGE)) draw(layer, stack, collector, state);
        stack.popPose();
        return true;
    }

    @SuppressWarnings("unchecked")
    private static void draw(RenderLayer<?, ?> layer, PoseStack stack, SubmitNodeCollector collector, AvatarRenderState state) {
        ((RenderLayer<AvatarRenderState, PlayerModel>) layer).submit(stack, collector, state.lightCoords, state, state.yRot, state.xRot);
    }
}
