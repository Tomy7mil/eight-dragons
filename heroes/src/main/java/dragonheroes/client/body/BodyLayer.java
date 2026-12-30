package dragonheroes.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonheroes.DragonHeroes;
import dragonheroes.Look;
import dragonheroes.Mix;
import dragonheroes.Race;
import dragonheroes.client.Looks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Draws what a lineage adds to the body on players and mannequins, over any skin and any armour. */
@EventBusSubscriber(modid = DragonHeroes.ID, value = Dist.CLIENT)
public final class BodyLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    /**
     * What one lineage gives to the body; a chimera has two of them.
     *
     * @param only the traits that come from it, or null for all
     */
    private record Share(Look look, Identifier picture, @Nullable Set<Mix.Trait> only) {
    }

    /** @param back what the back carries */
    private record Frame(List<Share> shares, Life.Now now, Back back, boolean child) {
    }

    /** Helmets that leave nothing of the face free: ears, beards and tusks stay inside. Horns have found a way out. */
    public static final TagKey<Item> CLOSED = TagKey.create(Registries.ITEM, DragonHeroes.id("closed_helmets"));

    /** @param beardless women and children of the dwarves */
    private static List<Share> shares(Look look, boolean beardless) {
        Mix mix = look.mix();
        int main = look.mainColor();
        if (mix == null) return List.of(new Share(look, Paint.of(look, main), beardless && look.race() == Race.DWARF ? EnumSet.complementOf(EnumSet.of(Mix.Trait.HEAD)) : null));
        List<Share> all = new ArrayList<>(2);
        var parts = mix.parts();
        for (Look one : new Look[]{look, mix.second()}) {
            Set<Mix.Trait> only = EnumSet.noneOf(Mix.Trait.class);
            // the cloaks of humans are no part of the body
            if (one.race() != Race.HUMAN) parts.forEach((trait, race) -> {
                if (race == one.race() && !(beardless && race == Race.DWARF && trait == Mix.Trait.HEAD)) only.add(trait);
            });
            if (!only.isEmpty()) all.add(new Share(one, Paint.of(one, Mix.has(one.race(), Mix.Trait.HIDE) ? main : one.ownColor()), only));
        }
        return all;
    }

    private static final ContextKey<Frame> FRAME = new ContextKey<>(DragonHeroes.id("body"));

    private BodyLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    /** For people who are not players: their renderer adds this layer, and {@link #put} says what they look like. */
    public static BodyLayer on(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        return new BodyLayer(parent);
    }

    /** Call it when the state of somebody is filled in. @param cape whether a cape of their own covers the back */
    public static void put(LivingEntity who, AvatarRenderState state, Look look, boolean cape) {
        put(who, state, look, cape, false, false);
    }

    /**
     * @param beardless women and children of the dwarves
     * @param child     tusks have not grown yet
     */
    public static void put(LivingEntity who, AvatarRenderState state, Look look, boolean cape, boolean beardless, boolean child) {
        if (!state.isInvisible) state.setRenderData(FRAME, new Frame(shares(look, beardless), Life.of(who, Math.clamp(state.partialTick, 0F, 1F), state.ageInTicks), new Back(cape, false, false), child));
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerModelType skin : event.getSkins()) {
            AvatarRenderer<AbstractClientPlayer> player = event.getPlayerRenderer(skin);
            if (player != null) player.addLayer(new BodyLayer(player));
            AvatarRenderer<ClientMannequin> mannequin = event.getMannequinRenderer(skin);
            if (mannequin != null) mannequin.addLayer(new BodyLayer(mannequin));
        }
    }

    @SubscribeEvent
    public static void reload(AddClientReloadListenersEvent event) {
        event.addListener(DragonHeroes.id("body"), (ResourceManagerReloadListener) manager -> {
            Anatomy.forget();
            Paint.forget();
        });
    }

    @SubscribeEvent
    public static void registerModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                Look look = Looks.of(avatar);
                if (look == null || state.isInvisible || state.isSpectator || state.isBaby) return;
                if (look.figure() > 0) Silhouette.put(state, look.figure());
                // a screen may stop the time of the world, but not the life of its picture
                float age = Looks.preview == null ? state.ageInTicks : (Util.getMillis() % 7_200_000) / 50F;
                state.setRenderData(FRAME, new Frame(shares(look, false), Life.of(avatar, Math.clamp(state.partialTick, 0F, 1F), age), Back.of(avatar, state), false));
            }
        });
    }

    private static boolean isArmor(ItemStack stack) {
        return stack.has(DataComponents.EQUIPPABLE) && !stack.has(DataComponents.GLIDER);
    }

    /** Limbs may be hidden by their model or by the state, as in the view of the first person of Dragon Motion. */
    private static boolean shows(AvatarRenderState state, ModelPart limb, Anatomy.Bone bone) {
        var set = state.getModelPartVisibility();
        return set != null && set.containsKey(bone.part) ? set.getBoolean(bone.part) : limb.visible;
    }

    private static ModelPart limb(PlayerModel model, Anatomy.Bone bone) {
        return switch (bone) {
            case HEAD -> model.head;
            case BODY -> model.body;
            case RIGHT_ARM -> model.rightArm;
            case LEFT_ARM -> model.leftArm;
            case RIGHT_LEG -> model.rightLeg;
            case LEFT_LEG -> model.leftLeg;
        };
    }

    @Override
    public void submit(PoseStack stack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        Frame frame = state.getRenderData(FRAME);
        if (frame == null || state.distanceToCameraSq > 128 * 128) return;
        PlayerModel model = this.getParentModel();
        Anatomy.Bone[] bones = Anatomy.Bone.values();
        Matrix4f[] near = new Matrix4f[bones.length], far = new Matrix4f[bones.length];
        float[] bend = new float[bones.length];
        for (int b = 0; b < bones.length; b++) {
            ModelPart limb = limb(model, bones[b]);
            if (!shows(state, limb, bones[b])) continue;
            stack.pushPose();
            limb.translateAndRotate(stack);
            near[b] = new Matrix4f(stack.last().pose());
            stack.popPose();
            // elbows, knees and waists of Dragon Motion: what grows past them goes with the far piece
            Bent bent = Bent.of(limb);
            bend[b] = bent == null ? 99 : bent.at();
            far[b] = bent == null ? near[b] : new Matrix4f(near[b]).translate(0, bent.at() / 16, 0).rotateX(bent.angle()).translate(0, -bent.at() / 16, 0);
        }
        // through the eyes of the player there are only arms, and the shoulders are behind
        boolean eyes = near[0] == null && near[1] == null, slim = state.skin.model() == PlayerModelType.SLIM;
        boolean head = !state.headEquipment.isEmpty(), chest = isArmor(state.chestEquipment), legs = isArmor(state.legsEquipment) || isArmor(state.feetEquipment);
        boolean closed = head && state.headEquipment.is(CLOSED);
        Moves moves = new Moves(frame.now, state, model.head.xRot * Mth.RAD_TO_DEG, frame.back.tail(state));
        for (Share share : frame.shares) {
            Anatomy anatomy = Anatomy.of(share.look);
            Matrix4f[] at = new Matrix4f[anatomy.joints.length];
            for (int k = 0; k < at.length; k++) {
                Anatomy.Joint j = anatomy.joints[k];
                int b = j.bone().ordinal();
                boolean dressed = switch (j.bone()) {
                    case HEAD -> head;
                    case BODY, RIGHT_ARM, LEFT_ARM -> chest;
                    case RIGHT_LEG, LEFT_LEG -> legs;
                };
                Matrix4f m;
                if (j.parent() >= 0) {
                    if (at[j.parent()] == null) continue;
                    m = new Matrix4f(at[j.parent()]);
                } else {
                    if (near[b] == null || dressed && j.hide() || share.only != null && !share.only.contains(anatomy.traits[k]) || closed && inside(share.look.race(), j)) continue;
                    if (frame.child && share.look.race() == Race.ORC && j.bone() == Anatomy.Bone.HEAD && j.pivot()[2] < -4) continue;
                    if (frame.back.hides(j) || eyes && j.pivot()[1] < 2) continue;
                    m = new Matrix4f(j.pivot()[1] > bend[b] ? far[b] : near[b]);
                    fit(m, j, slim, dressed);
                    if (j.kind() == Anatomy.Kind.WING) m.translate(j.side() * frame.back.wide() / 16, 0, frame.back.deep() / 16);
                    else if (j.kind() == Anatomy.Kind.TAIL && moves.covered()) m.translate(0, 0, -1.3F / 16);
                }
                m.translate(j.pivot()[0] / 16, j.pivot()[1] / 16, j.pivot()[2] / 16);
                moves.turn(j, m);
                at[k] = m;
            }
            draw(stack, collector, anatomy, at, share.picture, frame.now, light, LivingEntityRenderer.getOverlayCoords(state, 0));
        }
    }

    /** What a closed helmet has no room for. */
    private static boolean inside(Race race, Anatomy.Joint j) {
        if (j.bone() != Anatomy.Bone.HEAD) return false;
        return switch (j.kind()) {
            case EAR, FIN, HANG, SWAY -> true;
            // eyebrows, beards, tusks and whiskers; but horns, flames and what floats over the head go on
            default -> race == Race.DWARF || race == Race.ORC || race == Race.FELINE || race == Race.ELF || race == Race.STONEKIN || j.pivot()[2] < -4;
        };
    }

    /** Thin arms and armour. */
    private static void fit(Matrix4f m, Anatomy.Joint j, boolean slim, boolean dressed) {
        boolean arm = j.bone() == Anatomy.Bone.RIGHT_ARM || j.bone() == Anatomy.Bone.LEFT_ARM;
        if (arm && slim) {
            float side = j.bone() == Anatomy.Bone.LEFT_ARM ? 1 : -1;
            m.translate(side * 0.5F / 16, 0, 0).scale(0.8F, 1, 1).translate(-side / 16, 0, 0);
        }
        if (!dressed) return;
        if (j.push() != null) m.translate(j.push()[0] / 16, j.push()[1] / 16, j.push()[2] / 16);
        if (j.grow() != null) {
            float x = arm ? (j.bone() == Anatomy.Bone.LEFT_ARM ? 1 : -1) / 16F : 0;
            m.translate(x, 0, 0).scale(j.grow()[0], j.grow()[1], j.grow()[2]).translate(-x, 0, 0);
        }
    }

    private static void draw(PoseStack stack, SubmitNodeCollector collector, Anatomy anatomy, Matrix4f[] at, Identifier picture, Life.Now now, int light, int overlay) {
        int pulse = 226 + (int) (Mth.sin(now.age * 0.09F) * 28), shine = 0xFF000000 | pulse << 16 | pulse << 8 | pulse;
        collector.submitCustomGeometry(stack, RenderTypes.entityCutout(picture), (pose, buffer) -> {
            for (int k = 0; k < at.length; k++) if (at[k] != null && anatomy.joints[k].solid() != null) anatomy.joints[k].solid().draw(at[k], buffer, light, overlay, -1, shine, true);
        });
        if (anatomy.clear) collector.submitCustomGeometry(stack, RenderTypes.entityTranslucent(picture), (pose, buffer) -> {
            for (int k = 0; k < at.length; k++) if (at[k] != null && anatomy.joints[k].clear() != null) anatomy.joints[k].clear().draw(at[k], buffer, light, overlay, -1, shine, false);
        });
    }

    /** The bare arm of the first person. */
    @SubscribeEvent
    public static void renderArm(RenderArmEvent event) {
        AvatarRenderState state = event.getPlayerRenderState().avatarRenderState;
        Frame frame = state == null ? null : state.getRenderData(FRAME);
        if (frame == null) return;
        boolean left = event.getArm() == HumanoidArm.LEFT;
        Anatomy.Bone bone = left ? Anatomy.Bone.LEFT_ARM : Anatomy.Bone.RIGHT_ARM;
        PoseStack stack = event.getPoseStack();
        stack.pushPose();
        // where the game puts the arm of the first person
        stack.translate((left ? 5 : -5) / 16F, 2 / 16F, 0);
        stack.rotate(Axis.ZP.rotation(left ? -0.1F : 0.1F));
        Moves moves = new Moves(frame.now, state, 0, 99);
        for (Share share : frame.shares) {
            Anatomy anatomy = Anatomy.of(share.look);
            Matrix4f[] at = new Matrix4f[anatomy.joints.length];
            boolean any = false;
            for (int k = 0; k < at.length; k++) {
                Anatomy.Joint j = anatomy.joints[k];
                // the shoulder is behind the eyes
                if (j.bone() != bone || share.only != null && !share.only.contains(anatomy.traits[k]) || j.parent() < 0 && j.pivot()[1] < 2 || j.parent() >= 0 && at[j.parent()] == null) continue;
                Matrix4f m = new Matrix4f(j.parent() >= 0 ? at[j.parent()] : stack.last().pose());
                if (j.parent() < 0) fit(m, j, state.skin.model() == PlayerModelType.SLIM, false);
                m.translate(j.pivot()[0] / 16, j.pivot()[1] / 16, j.pivot()[2] / 16);
                moves.turn(j, m);
                at[k] = m;
                any = true;
            }
            if (any) draw(stack, event.getSubmitNodeCollector(), anatomy, at, share.picture, frame.now, event.getLightCoords(), OverlayTexture.NO_OVERLAY);
        }
        stack.popPose();
    }
}
