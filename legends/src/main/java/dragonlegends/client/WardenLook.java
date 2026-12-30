package dragonlegends.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonlegends.fight.Pose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.warden.WardenModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.WardenRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.warden.Warden;

/** The warden with its new body. The animations of the game go on, with a few more for what it has learnt. */
final class WardenLook extends MobRenderer<Warden, WardenLook.State, WardenLook.Body> {
    private static final Identifier SKIN = Sculpture.skin("warden"), GLOW = Sculpture.skin("warden_glow"), HEART = Sculpture.skin("warden_heart"), TENDRILS = Sculpture.skin("warden_tendrils");

    static final class State extends WardenRenderState {
        Posing.Now now = Posing.Now.NOTHING;
    }

    static final class Body extends WardenModel {
        Body(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(WardenRenderState base) {
            super.setupAnim(base);
            if (!(base instanceof State s)) return;
            Posing.Now n = s.now;
            float slam = n.is(Pose.SLAM) + n.is(Pose.SPIKES), leap = n.is(Pose.LEAP), roar = n.is(Pose.ROAR), pant = n.is(Pose.PANT) + n.is(Pose.STUNNED), cry = n.is(Pose.SHRIEK);
            // both fists over the head and down
            float up = slam * n.hump(2, 13, 15, 18), down = slam * n.hump(15, 18, 26, 38);
            this.arms(-2.7F * up - 0.9F * down, 0.12F * up);
            this.body.xRot += -0.38F * up + 0.62F * down;
            this.head.xRot += 0.2F * up - 0.35F * down;
            // it crouches, flies with its arms wide, and lands on its fists
            float crouch = leap * n.hump(1, 9, 11, 14), air = leap * n.hump(11, 15, 24, 28), land = leap * n.hump(26, 29, 34, 45);
            this.bone.y += 6 * crouch + 5 * land;
            this.body.xRot += 0.5F * crouch + 0.2F * air + 0.55F * land;
            this.arms(0.7F * crouch - 2.4F * air - 0.9F * land, 0.5F * air);
            this.leftLeg.xRot += -0.5F * crouch + 0.6F * air;
            this.rightLeg.xRot += -0.5F * crouch - 0.4F * air;
            float shake = Mth.sin(s.ageInTicks * 1.9F) * 0.035F;
            this.body.xRot += -0.28F * roar;
            this.head.xRot += -0.3F * roar - 0.12F * cry;
            this.head.zRot += (roar + cry) * shake;
            this.arms(0.3F * roar, 0.75F * roar + 0.3F * cry);
            // out of breath, on its knuckles, with its chest open
            float heave = Mth.sin(s.ageInTicks * 0.32F);
            this.bone.y += 4 * pant;
            this.body.xRot += (0.42F + 0.05F * heave) * pant;
            this.head.xRot += (0.25F + 0.08F * heave) * pant;
            this.arms((-0.55F - 0.05F * heave) * pant, 0.14F * pant);
            this.leftLeg.xRot -= 0.35F * pant;
            this.rightLeg.xRot -= 0.35F * pant;
            float open = Math.max(pant * (0.75F + 0.12F * heave), Math.max(roar * 0.4F, cry * 0.5F));
            this.leftRibcage.yRot -= open;
            this.rightRibcage.yRot += open;
        }

        private void arms(float turn, float wide) {
            this.leftArm.xRot += turn;
            this.rightArm.xRot += turn;
            this.leftArm.zRot -= wide;
            this.rightArm.zRot += wide;
        }
    }

    private static final class Light extends RenderLayer<State, Body> {
        Light(RenderLayerParent<State, Body> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, State s, float yRot, float xRot) {
            if (s.isInvisible) return;
            Posing.Now n = s.now;
            Body body = this.getParentModel();
            float open = n.is(Pose.PANT) + n.is(Pose.STUNNED), cry = n.is(Pose.SHRIEK) + n.is(Pose.ROAR);
            Sculpture.glow(collector, body, s, pose, GLOW, 0.55F + 0.1F * n.phase() + 0.18F * Mth.sin(s.ageInTicks * 0.045F) + 0.4F * cry, 0xFFFFFF);
            Sculpture.glow(collector, body, s, pose, HEART, 0.6F + 0.9F * s.heartAnimation + 0.7F * open + 0.5F * cry, 0xFFFFFF);
            Sculpture.glow(collector, body, s, pose, TENDRILS, 0.5F + 1.2F * s.tendrilAnimation + 0.4F * cry, 0xFFFFFF);
        }
    }

    WardenLook(EntityRendererProvider.Context context) {
        super(context, new Body(Sculpture.bake("warden")), 1);
        this.addLayer(new Light(this));
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return SKIN;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Warden warden, State state, float partial) {
        super.extractRenderState(warden, state, partial);
        state.tendrilAnimation = warden.getTendrilAnimation(partial);
        state.heartAnimation = warden.getHeartAnimation(partial);
        state.roarAnimationState.copyFrom(warden.roarAnimationState);
        state.sniffAnimationState.copyFrom(warden.sniffAnimationState);
        state.emergeAnimationState.copyFrom(warden.emergeAnimationState);
        state.diggingAnimationState.copyFrom(warden.diggingAnimationState);
        state.attackAnimationState.copyFrom(warden.attackAnimationState);
        state.sonicBoomAnimationState.copyFrom(warden.sonicBoomAnimationState);
        state.now = Posing.of(warden, partial, false);
    }
}
