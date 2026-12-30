package dragonpacks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonpacks.DragonPacks;
import dragonpacks.Pack;
import dragonpacks.PackItem;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Hangs the sculpt of a pack on the back of whoever wears it. Curios only asks for slots that are set to be shown. */
public final class WornRenderer implements ICurioRenderer {
    private final Pack pack;

    WornRenderer(Pack pack) {
        this.pack = pack;
    }

    /** Whether others see a pack on somebody. */
    public static boolean shown(LivingEntity wearer) {
        return visible(wearer, DragonPacks.SLOT).getItem() instanceof PackItem;
    }

    /** What is in the first place of a slot, if it is set to be shown. */
    private static ItemStack visible(LivingEntity wearer, String slot) {
        var inventory = CuriosApi.getCuriosInventoryOrNull(wearer);
        var handler = inventory == null ? null : inventory.getStacksHandler(slot).orElse(null);
        if (handler == null || handler.getSlots() == 0 || !handler.getRenders().isEmpty() && !handler.getRenders().getFirst()) return ItemStack.EMPTY;
        return handler.getStacks().getStackInSlot(0);
    }

    /** How many pixels away from the body, for what is under the pack. */
    private static float away(HumanoidRenderState state, LivingEntity wearer) {
        if (glider(state)) return state.isFallFlying ? 0.8F : 1.5F;
        float out = state.chestEquipment.has(DataComponents.EQUIPPABLE) ? 1 : 0;
        ItemStack back = visible(wearer, "back");
        return !back.isEmpty() && BuiltInRegistries.ITEM.getKey(back.getItem()).getPath().matches(".*(cape|cloak|mantle).*") ? out + 0.9F : out;
    }

    private static boolean glider(HumanoidRenderState state) {
        return state.chestEquipment.has(DataComponents.GLIDER);
    }

    /** Folded wings stand out more and more downwards: the pack lies on them. */
    private static final float ON_WINGS = 0.27F;

    @Override
    public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(ItemStack stack, SlotContext context, PoseStack pose, SubmitNodeCollector collector, int light, S state,
                                                                                            RenderLayerParent<S, M> parent, EntityRendererProvider.Context provider, float yRot, float xRot) {
        if (state.isInvisible || !(parent.getModel() instanceof HumanoidModel<?> model) || !(state instanceof HumanoidRenderState human) || !shows(human, model.body)) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0), dye = DyedItemColor.getOrDefault(stack, this.pack.dye());
        float age = state.ageInTicks, partial = age - Mth.floor(age);
        boolean armor = human.chestEquipment.has(DataComponents.EQUIPPABLE) && !human.chestEquipment.has(DataComponents.GLIDER);
        Sway sway = Sway.of(context.entity());
        float pulse = this.pack == Pack.TITAN || this.pack == Pack.VOID || this.pack.element() != null ? 0.86F + 0.14F * Mth.sin(age * 0.08F) : 1;
        pose.pushPose();
        model.body.translateAndRotate(pose);
        Matrix4f body = new Matrix4f(pose.last().pose());
        Joint joint = Joint.of(model.body);
        for (Sculpt.Part part : Sculpt.of(this.pack.id())) {
            pose.pushPose();
            boolean straps = part.motion() == Sculpt.Motion.STRAPS;
            if (straps) {
                if (armor) {
                    pose.translate(0, 6 / 16F, 0);
                    pose.scale(1.24F, 1, 1.5F);
                    pose.translate(0, -6 / 16F, 0);
                }
            } else {
                // the whole pack hangs from the shoulders
                pose.translate(0, sway.lift(partial) / 16, away(human, context.entity()) / 16);
                turn(pose, 0, 1 / 16F, 2 / 16F, sway.lean(partial) + (glider(human) && !human.isFallFlying ? ON_WINGS : 0), sway.roll(partial));
                Vector3f pivot = part.pivot();
                switch (part.motion()) {
                    case SWING -> turn(pose, pivot.x, pivot.y, pivot.z, sway.swingX(partial) * part.reach(), sway.swingZ(partial) * part.reach());
                    case JAW -> turn(pose, pivot.x, pivot.y, pivot.z, sway.jaw(age, partial) * part.reach(), 0);
                    case FLOAT -> pose.translate(0, Mth.sin(age * 0.07F + pivot.x * 40) * 0.025F * part.reach(), 0);
                    case SPIN -> {
                        pose.translate(pivot.x, pivot.y + Mth.sin(age * 0.07F) * 0.025F, pivot.z);
                        pose.rotate(Axis.YP.rotation(age * 0.05F * part.reach()));
                        pose.translate(-pivot.x, -pivot.y, -pivot.z);
                    }
                    default -> {
                    }
                }
            }
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(Sculpt.WHITE), (p, buffer) -> Sculpt.draw(p, buffer, part.quads(), dye, pulse, straps ? joint : null, body, light, overlay));
            if (part.halo() != null) {
                float[] h = part.halo();
                float flicker = 0.85F + 0.08F * Mth.sin(age * 0.33F) + 0.07F * Mth.sin(age * 0.71F + 1);
                Glow.submit(pose, collector, new Vector3f(h[0], h[1], h[2]).div(16), h[3] / 16 * flicker, h[4] < 0 ? dye : (int) h[4], 0.6F * flicker);
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private static void turn(PoseStack pose, float x, float y, float z, float rotX, float rotZ) {
        pose.translate(x, y, z);
        pose.rotate(Axis.XP.rotation(rotX));
        pose.rotate(Axis.ZP.rotation(rotZ));
        pose.translate(-x, -y, -z);
    }

    /** The body may be hidden by its model or by the state, as in the view of the first person of Dragon Motion. */
    private static boolean shows(HumanoidRenderState state, ModelPart body) {
        var set = state.getModelPartVisibility();
        return set != null && set.containsKey("body") ? set.getBoolean("body") : body.visible;
    }
}
