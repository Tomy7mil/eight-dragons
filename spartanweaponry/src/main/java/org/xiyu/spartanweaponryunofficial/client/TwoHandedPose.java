package org.xiyu.spartanweaponryunofficial.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.xiyu.spartanweaponryunofficial.ModSpartanWeaponry;
import org.xiyu.spartanweaponryunofficial.api.IWeaponTraitContainer;
import org.xiyu.spartanweaponryunofficial.api.WeaponTraits;
import org.xiyu.spartanweaponryunofficial.api.trait.TwoHandedWeaponTrait;
import org.xiyu.spartanweaponryunofficial.event.TwoHandedEvents;

/** Player pose and swing animation for two-handed weapons: both hands stay on the grip, also while attacking. */
@EventBusSubscriber(modid = ModSpartanWeaponry.ID, value = Dist.CLIENT)
public final class TwoHandedPose {
    private static final ContextKey<Style> STYLE = new ContextKey<>(Identifier.fromNamespaceAndPath(ModSpartanWeaponry.ID, "two_handed_style"));

    private enum Style {
        /** Swords, axes and hammers: guard in front of the chest, overhead slash. */
        SLASH,
        /** Long shafts: held low across the body with the hands apart, wide sweep. */
        POLEARM
    }

    private TwoHandedPose() {
    }

    @SubscribeEvent
    public static void registerModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                boolean twoHanded = TwoHandedWeaponTrait.isTwoHanded(avatar.getMainHandItem());
                state.setRenderData(STYLE, !twoHanded || state.isUsingItem ? null : styleOf(avatar));
                if (twoHanded) {
                    if (state.mainArm == HumanoidArm.RIGHT) state.leftHandItemState.clear();
                    else state.rightHandItemState.clear();
                }
            }
        });
    }

    private static Style styleOf(Avatar avatar) {
        // Reach is what sets polearms (halberd, glaive, pike, quarterstaff) apart; the greatsword also has it but is a sword
        IWeaponTraitContainer<?> weapon = (IWeaponTraitContainer<?>) avatar.getMainHandItem().getItem();
        return weapon.hasWeaponTraitWithType(WeaponTraits.TYPE_REACH) && !weapon.hasWeaponTrait(WeaponTraits.SWEEP_3.get()) ? Style.POLEARM : Style.SLASH;
    }

    /** First person: the item in the other hand is put away while both hands are on the weapon. */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() == InteractionHand.OFF_HAND && Minecraft.getInstance().player != null && TwoHandedWeaponTrait.isTwoHanded(Minecraft.getInstance().player.getMainHandItem()))
            event.setCanceled(true);
    }

    /** Called at the end of HumanoidModel#setupAnim (see HumanoidModelMixin); armour uses the same state, so it follows. */
    public static void apply(HumanoidModel<?> model, HumanoidRenderState state) {
        Style style = state.getRenderData(STYLE);
        if (style == null || state.swimAmount > 0.0F || state.isFallFlying) return;
        boolean right = state.mainArm == HumanoidArm.RIGHT;
        float side = right ? 1.0F : -1.0F;
        ModelPart main = right ? model.rightArm : model.leftArm;
        ModelPart off = right ? model.leftArm : model.rightArm;

        float sway = Mth.cos(state.walkAnimationPos * 0.6662F) * 0.12F * Math.min(state.walkAnimationSpeed, 1.0F);
        float breath = Mth.sin(state.ageInTicks * 0.067F) * 0.03F;
        float swing = state.swingAnimation;
        float crouch = state.isCrouching ? 0.25F : 0.0F;

        if (style == Style.SLASH) {
            main.xRot = -0.95F + sway + breath + crouch;
            main.yRot = -0.45F * side;
            main.zRot = 0.0F;
            if (swing > 0.0F) {
                // wind up over the shoulder, then cut down to the opposite side
                float up = bump(swing, 0.0F, 0.22F, 0.5F);
                float down = bump(swing, 0.25F, 0.6F, 1.0F);
                main.xRot += -1.35F * up + 0.75F * down;
                main.yRot += side * (0.35F * up - 0.35F * down);
                model.body.yRot = side * (0.35F * up - 0.45F * down);
                followBody(model, state, main, off, side);
            }
            reachFor(main, off, 9.0F, 0.0F, side);
        } else {
            main.xRot = -0.55F + sway + breath + crouch;
            main.yRot = -0.25F * side;
            main.zRot = 0.0F;
            if (swing > 0.0F) {
                float back = bump(swing, 0.0F, 0.2F, 0.45F);
                float forward = bump(swing, 0.22F, 0.55F, 1.0F);
                main.xRot += 0.35F * back - 0.85F * forward;
                main.yRot += side * (0.55F * back - 0.55F * forward);
                model.body.yRot = side * (0.5F * back - 0.55F * forward);
                followBody(model, state, main, off, side);
            }
            reachFor(main, off, 9.0F, 3.0F, side);
        }
    }

    /** 0 at start and end, 1 at peak, smooth in between. */
    private static float bump(float t, float start, float peak, float end) {
        if (t <= start || t >= end) return 0.0F;
        return Mth.smoothstep(t < peak ? (t - start) / (peak - start) : (end - t) / (end - peak));
    }

    /** Shoulders turn with the torso, like vanilla does for one-handed attacks. */
    private static void followBody(HumanoidModel<?> model, HumanoidRenderState state, ModelPart main, ModelPart off, float side) {
        float yaw = model.body.yRot;
        float reach = 5.0F * state.ageScale;
        main.z = Mth.sin(yaw) * reach * side;
        main.x = -Mth.cos(yaw) * reach * side;
        off.z = -main.z;
        off.x = -main.x;
    }

    /**
     * Points the other arm at the main hand, so both hands meet on the grip whatever the main arm does.
     *
     * @param armLength distance from the shoulder to the palm, in model pixels
     * @param ahead     how far in front of the main hand the other hand grabs the shaft
     */
    private static void reachFor(ModelPart main, ModelPart off, float armLength, float ahead, float side) {
        Vector3f hand = new Vector3f(0.0F, armLength, -ahead).rotate(new Quaternionf().rotationZYX(main.zRot, main.yRot, main.xRot)).add(main.x, main.y, main.z);
        Vector3f direction = hand.sub(off.x, off.y, off.z).normalize();
        // ModelPart rotates Z*Y*X, so (0,1,0) becomes (sin x sin y, cos x, sin x cos y) when z is 0
        off.xRot = -(float) Math.acos(Math.clamp(direction.y, -1.0F, 1.0F));
        off.yRot = (float) Math.atan2(-direction.x, -direction.z);
        off.zRot = 0.0F;
    }
}
