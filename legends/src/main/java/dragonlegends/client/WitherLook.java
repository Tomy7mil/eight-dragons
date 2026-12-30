package dragonlegends.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonlegends.fight.Pose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.wither.WitherBossModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.WitherRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.wither.WitherBoss;

/** The wither with its new body: jaws that speak, a cloak that floats, a soul that beats behind its ribs. */
final class WitherLook extends MobRenderer<WitherBoss, WitherLook.State, WitherLook.Body> {
    private static final Identifier SKIN = Sculpture.skin("wither"), GLOW = Sculpture.skin("wither_glow"), HEART = Sculpture.skin("wither_heart"), EYES = Sculpture.skin("wither_eyes");
    private static final Identifier WARD = Identifier.withDefaultNamespace("textures/entity/wither/wither_armor.png");

    static final class State extends WitherRenderState {
        Posing.Now now = Posing.Now.NOTHING;
    }

    static final class Body extends WitherBossModel {
        private final ModelPart middle, right, left, ribs, tail;
        private final ModelPart[] jaws, rags;

        Body(ModelPart root) {
            super(root);
            this.middle = root.getChild("center_head");
            this.right = root.getChild("right_head");
            this.left = root.getChild("left_head");
            this.ribs = root.getChild("ribcage");
            this.tail = root.getChild("tail");
            this.jaws = new ModelPart[]{this.middle.getChild("center_head_jaw"), this.right.getChild("right_head_jaw"), this.left.getChild("left_head_jaw")};
            ModelPart shoulders = root.getChild("shoulders");
            this.rags = new ModelPart[]{shoulders.getChild("ragl0"), shoulders.getChild("ragl1"), shoulders.getChild("ragr0"), shoulders.getChild("ragr1")};
        }

        @Override
        public void setupAnim(WitherRenderState base) {
            super.setupAnim(base);
            if (!(base instanceof State s)) return;
            Posing.Now n = s.now;
            float age = s.ageInTicks, volley = n.is(Pose.VOLLEY), dash = n.is(Pose.DASH), roar = n.is(Pose.ROAR) + n.is(Pose.SUMMON), stomp = n.is(Pose.STOMP), beam = n.is(Pose.BEAM), limp = n.is(Pose.STUNNED), cast = n.is(Pose.CAST);
            float wind = dash * n.hump(2, 16, 18, 22), run = dash * n.ramp(18, 23);
            this.root.xRot += 0.32F * run - 0.3F * wind - 0.16F * roar + 0.22F * limp;
            this.root.zRot += limp * 0.12F * Mth.sin(age * 0.2F);
            this.root.y += Mth.sin(age * 0.09F) * 0.7F * (1 - limp) + limp * 5 - 3 * stomp * n.hump(2, 18, 20, 24);
            this.middle.xRot += -0.45F * roar + 0.35F * wind + limp * 0.5F - 0.1F * beam;
            this.right.xRot += -0.35F * roar + limp * 0.6F + 0.15F * cast;
            this.left.xRot += -0.35F * roar + limp * 0.4F + 0.15F * cast;
            for (int i = 0; i < 3; i++) {
                // each head spits in its turn
                float turn = volley * Math.max(0, Mth.cos((n.t() - 2 - i * 5) / 15 * Mth.TWO_PI)), idle = 0.06F + 0.05F * Mth.sin(age * 0.11F + i * 2);
                this.jaws[i].xRot = idle + 0.7F * Math.max(Math.max(roar, i == 0 ? beam : 0), Math.max(turn * turn, i == 0 ? volley * n.hump(43, 46, 48, 54) : 0)) + 0.25F * run + 0.35F * limp;
            }
            for (int i = 0; i < 4; i++) {
                this.rags[i].xRot = 0.16F + 0.07F * (i % 2) + 0.09F * Mth.sin(age * 0.08F + i * 1.3F) + 0.75F * run + 0.35F * roar;
                this.rags[i].zRot = (i < 2 ? -0.06F : 0.06F) + 0.05F * Mth.sin(age * 0.06F + i);
            }
            this.tail.xRot += 0.5F * run - 0.25F * roar;
            this.ribs.xRot += 0.12F * run;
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
            float beat = (float) Math.pow(0.5 + 0.5 * Math.sin(s.ageInTicks * (0.12 + 0.07 * n.phase())), 3), charge = Math.max(n.is(Pose.BEAM) + n.is(Pose.VOLLEY) + n.is(Pose.ROAR) + n.is(Pose.CAST), n.is(Pose.STOMP) * n.ramp(1, 20)), birth = Math.clamp(s.invulnerableTicks / 220, 0F, 1F);
            Sculpture.glow(collector, body, s, pose, GLOW, 0.5F + 0.14F * n.phase() + 0.5F * charge + birth - 0.4F * n.is(Pose.STUNNED), 0xFFFFFF);
            Sculpture.glow(collector, body, s, pose, HEART, 0.75F + 0.8F * beat + 0.5F * charge + birth, 0xFFFFFF);
            Sculpture.glow(collector, body, s, pose, EYES, 1 + 0.6F * charge + 0.25F * n.phase() - 0.8F * n.is(Pose.STUNNED), 0xFFFFFF);
            // the shield against arrows, and the light in which it is born
            if (s.isPowered || birth > 0) collector.order(3).submitModel(body, s, pose, RenderTypes.energySwirl(WARD, Mth.cos(s.ageInTicks * 0.02F) * 3 % 1, s.ageInTicks * 0.01F % 1), light, OverlayTexture.NO_OVERLAY, birth > 0 ? 0xFFB0B0B0 : 0xFF606060, null, 0);
        }
    }

    WitherLook(EntityRendererProvider.Context context) {
        super(context, new Body(Sculpture.bake("wither")), 1);
        this.addLayer(new Light(this));
    }

    @Override
    protected int getBlockLightLevel(WitherBoss wither, BlockPos at) {
        return 15;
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
    protected void scale(State state, PoseStack pose) {
        float scale = 2.1F - (state.invulnerableTicks > 0 ? state.invulnerableTicks / 220 * 0.7F : 0);
        pose.scale(scale, scale, scale);
    }

    @Override
    public void extractRenderState(WitherBoss wither, State state, float partial) {
        super.extractRenderState(wither, state, partial);
        int left = wither.getInvulnerableTicks();
        state.invulnerableTicks = left > 0 ? left - partial : 0;
        System.arraycopy(wither.getHeadXRots(), 0, state.xHeadRots, 0, 2);
        System.arraycopy(wither.getHeadYRots(), 0, state.yHeadRots, 0, 2);
        state.isPowered = wither.isPowered();
        state.now = Posing.of(wither, partial, false);
    }
}
