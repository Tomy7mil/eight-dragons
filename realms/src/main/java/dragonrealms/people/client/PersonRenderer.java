package dragonrealms.people.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonheroes.client.body.BodyLayer;
import dragonrealms.people.Act;
import dragonrealms.people.Age;
import dragonrealms.people.Citizen;
import dragonrealms.people.Seen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws people: citizens, and the villagers of the game if they are to look like people too. */
class PersonRenderer<T extends Mob> extends LivingEntityRenderer<T, AvatarRenderState, PlayerModel> {
    private final PersonModel wide, slim;

    PersonRenderer(EntityRendererProvider.Context context) {
        super(context, new PersonModel(context.bakeLayer(PeopleClient.WIDE), false), 0.45F);
        this.wide = (PersonModel) this.model;
        this.slim = new PersonModel(context.bakeLayer(PeopleClient.SLIM), true);
        this.addLayer(new Armour(this, context, false));
        this.addLayer(new Armour(this, context, true));
        this.addLayer(new Hands(this));
        this.addLayer(new ClothLayer(this));
        this.addLayer(BodyLayer.on(this));
        this.addLayer(new Load(this));
    }

    @Override
    public AvatarRenderState createRenderState() {
        PersonState state = new PersonState();
        state.by = this;
        return state;
    }

    private Recipe recipe(T who) {
        if (!(who instanceof Citizen citizen)) return who instanceof Seen seen ? PeopleClient.recipe(who, seen.guise()) : PeopleClient.villager(who);
        if (citizen.drawn instanceof Recipe recipe) return recipe;
        Recipe recipe = Wardrobe.of(citizen.guise(), citizen.means());
        citizen.drawn = recipe;
        return recipe;
    }

    @Override
    public void extractRenderState(T who, AvatarRenderState state, float partial) {
        super.extractRenderState(who, state, partial);
        HumanoidMobRenderer.extractHumanoidRenderState(who, state, partial, this.itemModelResolver);
        PersonState s = (PersonState) state;
        s.recipe = this.recipe(who);
        s.painted = Skins.of(s.recipe);
        s.number = who.getUUID().hashCode() & 0xFFFFFF;
        s.angry = who.isAggressive();
        s.isCrouching = false;
        if (who instanceof Seen seen) {
            Act act = seen.act();
            PeopleClient.Doing doing = PeopleClient.doing(who);
            s.age = seen.guise().age();
            if (act != doing.now) doing.change(act, who.tickCount);
            s.act = doing.now;
            s.before = doing.before;
            s.actTime = Math.max(0, s.ageInTicks - doing.since);
            s.actWeight = Math.min(1, s.actTime / 8);
            Component line = PeopleClient.line(who);
            s.line = line;
            s.lineLeft = PeopleClient.left(who, partial);
            s.speaks = line != null && s.lineLeft > 25 && (int) (s.ageInTicks / 2.5F + s.number) % 3 != 0 || s.act == Act.TALK && (int) (s.ageInTicks / 2.5F) % 4 < 2 && (int) (s.ageInTicks / 17 + s.number) % 3 != 0;
        }
        if (dragonrealms.date.client.DateClient.watches()) s.nameTag = s.scoreText = null;
        s.tag = dragonrealms.date.client.DateClient.watches() ? null : s.line == null && s.nameTag == null && !Minecraft.getInstance().gui.hud.isHidden() ? Tags.of(who) : null;
        s.doing = s.line == null && s.nameTag != null && who == this.entityRenderDispatcher.crosshairPickEntity && (!dragonheroes.client.Quiet.fight() || dragonheroes.client.Quiet.asked()) ? Looks.of(who) : null;
        s.doingSeen = Looks.seen(partial);
        // the hearts of whoever is hurt are right over the head
        if (s.doing != null && s.nameTagAttachment != null && who.getHealth() < who.getMaxHealth() - 0.5F) s.nameTagAttachment = s.nameTagAttachment.add(0, 0.15, 0);
        s.loaded = s.act == Act.CARRY && s.pose != Pose.SLEEPING && who.getPassengers().stream().noneMatch(p -> p instanceof Seen baby && baby.guise().age() == Age.BABY);
        if (s.loaded) {
            BlockState block = s.rightHandItemStack.getItem() instanceof BlockItem item ? item.getBlock().defaultBlockState() : Blocks.BARREL.defaultBlockState();
            if (block.hasProperty(BlockStateProperties.FACING)) block = block.setValue(BlockStateProperties.FACING, Direction.UP);
            Minecraft.getInstance().getBlockModelResolver().update(s.load, block, LOADS);
        }
        s.shift = Vec3.ZERO;
        // what the player carries says nothing right before their eyes
        boolean mine = who.getVehicle() != null && who.getVehicle() == Minecraft.getInstance().player;
        if (mine) {
            s.tag = s.doing = null;
            s.nameTag = s.scoreText = null;
            if (Minecraft.getInstance().options.getCameraType().isFirstPerson()) s.line = null;
        }
        if (s.age != Age.BABY && who instanceof Seen && s.age.child() && who.getVehicle() instanceof LivingEntity parent) {
            // on the shoulders, right behind the head
            float yaw = Mth.rotLerp(partial, parent.yBodyRotO, parent.yBodyRot), size = parent.getScale();
            s.shift = parent.getPosition(partial).add(Vec3.directionFromRotation(0, yaw).scale(-0.36 * size)).add(0, (parent.isCrouching() ? 1.38 : 1.62) * size - 0.62 * who.getScale(), 0).subtract(who.getPosition(partial));
            s.bodyRot = yaw;
            s.isPassenger = true;
        }
        if (s.age == Age.BABY && who.getVehicle() instanceof LivingEntity parent) {
            // across the arms of who carries it, the head on the left elbow
            float yaw = Mth.rotLerp(partial, parent.yBodyRotO, parent.yBodyRot), size = parent.getScale();
            s.shift = parent.getPosition(partial).add(Vec3.directionFromRotation(0, yaw).scale(0.36 * size)).add(0, ((parent.isCrouching() ? 0.7 : 0.93) - (mine && Minecraft.getInstance().options.getCameraType().isFirstPerson() ? 0.24 : 0)) * size, 0).subtract(who.getPosition(partial));
            s.bodyRot = yaw + 90;
            s.yRot = s.xRot = 0;
        }
        // eyes close for a moment, now and then twice
        float t = (s.ageInTicks + s.number % 997) % (70 + s.number % 40);
        s.blinks = t < 3 || t > 6 && t < 8.5F && s.number % 3 == 0 || state.pose == Pose.SLEEPING || state.deathTime > 0;
        s.covered = s.painted.parts().contains(Skins.Part.CAPE);
        s.who = who;
        Poser.ONE.look(who, s);
    }

    @Override
    public void submit(AvatarRenderState state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        PersonState s = (PersonState) state;
        this.model = s.recipe.slim() ? this.slim : this.wide;
        // not while the state is filled in: the game throws away what others add then
        if (s.recipe.look() != null && s.who != null) BodyLayer.put(s.who, s, s.recipe.look(), s.covered, s.recipe.beardless(), s.age.child());
        s.who = null;
        super.submit(state, stack, collector, camera);
        if (s.line != null) Bubble.draw(s, this.getFont(), stack, collector, camera);
        else if (s.tag != null) Tags.draw(s, this.getFont(), stack, collector, camera);
        if (s.doing != null) Tags.under(s, this.getFont(), stack, collector, camera);
    }

    private static final BlockDisplayContext LOADS = BlockDisplayContext.create();

    @Override
    public Vec3 getRenderOffset(AvatarRenderState state) {
        return super.getRenderOffset(state).add(((PersonState) state).shift);
    }

    @Override
    public Identifier getTextureLocation(AvatarRenderState state) {
        return ((PersonState) state).painted.id();
    }

    @Nullable
    @Override
    protected RenderType getRenderType(AvatarRenderState state, boolean visible, boolean ghost, boolean glowing) {
        return visible && !ghost ? RenderTypes.entityCutout(this.getTextureLocation(state)) : super.getRenderType(state, visible, ghost, glowing);
    }

    /** Whoever swims lies flat, just under the surface; under water the body points to where the head looks. */
    @Override
    protected void setupRotations(AvatarRenderState state, PoseStack stack, float yaw, float size) {
        super.setupRotations(state, stack, yaw, size);
        float swim = state.swimAmount;
        if (swim <= 0 || state.deathTime > 0 || state.pose == Pose.SLEEPING) return;
        PersonState s = (PersonState) state;
        stack.translate(0, swim * Mth.lerp(s.under, Math.max(0.2F, s.surface / size - 0.34F), 0.9F), 0);
        stack.rotateDegrees(com.mojang.math.Axis.XP, swim * Mth.lerp(s.under, -84, -90 + s.steep));
        stack.translate(0, -0.9F * swim, 0);
    }

    @Override
    protected void scale(AvatarRenderState state, PoseStack stack) {
        PersonState s = (PersonState) state;
        float w = 0.9375F * s.recipe.wide();
        // children are a little shorter for their width: the head makes up for it
        stack.scale(w, 0.9375F * (s.age.child() ? 0.93F : 1), w);
        if (state.pose != Pose.SLEEPING) Poser.ONE.root(s, stack);
    }

    // ---- names: only of whom one looks at from close

    @Override
    protected boolean shouldShowName(T who, double distance) {
        if (inTheWay(who)) return false;
        // the window says it already
        if (Minecraft.getInstance().gui.screen() instanceof TalkScreen talk && talk.who == who) return false;
        if (!(who instanceof Seen)) return super.shouldShowName(who, distance) && (who.shouldShowName() || who.hasCustomName() && who == this.entityRenderDispatcher.crosshairPickEntity);
        // the names of one's own people are always over their heads
        if (who instanceof Citizen citizen && citizen.bonded()) return distance < 28 * 28 && !Minecraft.getInstance().gui.hud.isHidden() && PeopleClient.line(who) == null && !who.isInvisible();
        return distance < 49 && who == this.entityRenderDispatcher.crosshairPickEntity && !Minecraft.getInstance().gui.hud.isHidden() && PeopleClient.line(who) == null && !who.isInvisible();
    }

    /** Whoever stands between the player and the eye behind the player is not drawn: it would fill the screen. */
    private static boolean inTheWay(LivingEntity who) {
        Minecraft mc = Minecraft.getInstance();
        if (dragonrealms.date.client.DateClient.watches()) return who instanceof Seen && dragonrealms.date.client.DateClient.between(who, who.getBoundingBox().distanceToSqr(mc.gameRenderer.mainCamera().position()));
        return !mc.options.getCameraType().isFirstPerson() && who != mc.getCameraEntity() && who instanceof Seen && who.getBoundingBox().distanceToSqr(mc.gameRenderer.mainCamera().position()) < 1.5 * 1.5;
    }

    /** A child that the player carries is only seen if one looks down at it: it must not cover the way. */
    private static boolean inTheFace(LivingEntity who) {
        Minecraft mc = Minecraft.getInstance();
        if (who.getVehicle() == null || who.getVehicle() != mc.player || !mc.options.getCameraType().isFirstPerson() || !(who instanceof Seen seen)) return false;
        return seen.guise().age() != Age.BABY || mc.player.getXRot() < 52;
    }

    @Override
    public boolean shouldRender(T who, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z, float partial) {
        return !inTheWay(who) && !inTheFace(who) && super.shouldRender(who, frustum, x, y, z, partial);
    }

    @Override
    protected void extractNameTags(T who, AvatarRenderState state, float partial) {
        super.extractNameTags(who, state, partial);
        if (!(who instanceof Seen seen) || seen.guise().age().child() || state.nameTag == null) return;
        // what they do, and how far they have got in it; of the own people only if one looks at them
        if (who instanceof Citizen mate && mate.bonded()) {
            Component busy = Tags.of(who);
            if (busy != null) state.scoreText = busy;
            else if (mate.rank() > 0 && who == this.entityRenderDispatcher.crosshairPickEntity) state.scoreText = net.minecraft.network.chat.Component.translatable("gui.dragon_realms.saga.level", mate.rank()).withStyle(net.minecraft.ChatFormatting.GOLD);
            return;
        }
        state.scoreText = who instanceof Citizen c ? c.calling().withStyle(c.outlaw() ? net.minecraft.ChatFormatting.RED : net.minecraft.ChatFormatting.GOLD) : seen.guise().title().withStyle(net.minecraft.ChatFormatting.GOLD);
        if (who instanceof Citizen c && c.rank() > 0) state.scoreText = net.minecraft.network.chat.Component.translatable("gui.dragon_realms.saga.tag", state.scoreText, c.rank());
        // in company it matters more what they are at than what they are
        Component busy = Tags.busy(who);
        if (busy != null) state.scoreText = busy;
    }

    // ---- what they wear and hold

    private static final class Armour extends HumanoidArmorLayer<AvatarRenderState, PlayerModel, PersonModel> {
        private final boolean slim;

        Armour(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityRendererProvider.Context context, boolean slim) {
            super(parent, ArmorModelSet.bake(slim ? ModelLayers.PLAYER_SLIM_ARMOR : ModelLayers.PLAYER_ARMOR, context.getModelSet(), part -> new PersonModel(part, slim)), context.getEquipmentRenderer());
            this.slim = slim;
        }

        @Override
        public void submit(PoseStack stack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
            if (((PersonState) state).recipe.slim() == this.slim) super.submit(stack, collector, light, state, yRot, xRot);
        }
    }

    /** A crate or a sack before the chest, on both arms. */
    private static final class Load extends RenderLayer<AvatarRenderState, PlayerModel> {
        Load(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack stack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
            if (!((PersonState) state).loaded || state.isInvisible) return;
            stack.pushPose();
            this.getParentModel().body.translateAndRotate(stack);
            stack.translate(0, 6.6F / 16, -7.4F / 16);
            stack.rotateDegrees(Axis.ZP, 180);
            stack.scale(0.56F, 0.56F, 0.56F);
            stack.translate(-0.5F, -0.5F, -0.5F);
            ((PersonState) state).load.submit(stack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            stack.popPose();
        }
    }

    private static final class Hands extends ItemInHandLayer<AvatarRenderState, PlayerModel> {
        Hands(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
            super(parent);
        }

        @Override
        protected void submitArmWithItem(AvatarRenderState state, ItemStackRenderState item, ItemStack stack, HumanoidArm arm, PoseStack pose, SubmitNodeCollector collector, int light) {
            if (item.isEmpty() || state.pose == Pose.SLEEPING || ((PersonState) state).act.both() || Poser.ONE.light((PersonState) state, stack, arm, pose, collector, light)) return;
            pose.pushPose();
            this.getParentModel().translateToHand(state, arm, pose);
            if (!Poser.ONE.seat(item, stack, arm == HumanoidArm.LEFT, pose)) {
                pose.rotateDegrees(Axis.XP, -90);
                pose.rotateDegrees(Axis.YP, 180);
                pose.translate((arm == HumanoidArm.LEFT ? -1 : 1) / 16F, 2 / 16F, -10 / 16F);
            }
            item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.popPose();
        }
    }
}
