package dragonmotion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonmotion.DragonMotion;
import dragonmotion.anim.WeaponKind;
import dragonmotion.combat.Kinds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** A weapon for two hands leaves none for the shield: it hangs on the back meanwhile. */
@EventBusSubscriber(modid = DragonMotion.ID, value = Dist.CLIENT)
public final class Stowed extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final ContextKey<ItemStackRenderState> SHIELD = new ContextKey<>(DragonMotion.id("stowed_shield"));

    private Stowed(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerModelType skin : event.getSkins()) {
            AvatarRenderer<AbstractClientPlayer> player = event.getPlayerRenderer(skin);
            if (player != null) player.addLayer(new Stowed(player));
            AvatarRenderer<ClientMannequin> mannequin = event.getMannequinRenderer(skin);
            if (mannequin != null) mannequin.addLayer(new Stowed(mannequin));
        }
    }

    @SubscribeEvent
    public static void registerModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                ItemStack off = avatar.getOffhandItem();
                // a pack takes its place on the back: then it is among the things inside
                if (off.isEmpty() || Kinds.of(off) != WeaponKind.SHIELD || !Kinds.of(avatar.getMainHandItem()).twoHanded() || state.isInvisible || state.isFallFlying || Foreign.pack(avatar)) {
                    state.setRenderData(SHIELD, null);
                    return;
                }
                ItemStackRenderState shield = new ItemStackRenderState();
                Minecraft.getInstance().getItemModelResolver().updateForLiving(shield, off, ItemDisplayContext.NONE, avatar);
                state.setRenderData(SHIELD, shield);
            }
        });
    }

    @Override
    public void submit(PoseStack stack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        ItemStackRenderState shield = state.getRenderData(SHIELD);
        if (shield == null || shield.isEmpty()) return;
        boolean wings = state.chestEquipment.has(DataComponents.GLIDER);
        float away = state.chestEquipment.has(DataComponents.EQUIPPABLE) && !wings ? 1.1F : wings ? 1.6F : 0.3F;
        stack.pushPose();
        this.getParentModel().body.translateAndRotate(stack);
        // its plate looks backwards, a little askew as it hangs from its strap
        stack.translate(0, 6.2F / 16, (2.1F + away) / 16);
        stack.rotateDegrees(Axis.ZP, state.mainArm == net.minecraft.world.entity.HumanoidArm.RIGHT ? 14 : -14);
        stack.rotateDegrees(Axis.ZP, 180);
        stack.scale(0.92F, 0.92F, 0.92F);
        stack.translate(0.5F, 0.5F, 0.5F);
        shield.submit(stack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        stack.popPose();
    }
}
