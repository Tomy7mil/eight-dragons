package dragondungeons.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragondungeons.DragonDungeons;
import dragondungeons.mob.Creature;
import dragondungeons.mob.Creatures;
import dragondungeons.mob.Sprout;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import olympus.client.RigModel;
import olympus.client.RigRenderer;

@EventBusSubscriber(modid = DragonDungeons.ID, value = Dist.CLIENT)
public final class CreatureRenderers {
    private CreatureRenderers() {
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(ClientRegistries.ENTITY_RENDERER, helper -> {
            for (Creatures.Entry e : Creatures.ALL) helper.register(e.type().getId(), (EntityRendererProvider<Creature>) context -> new RigRenderer<>(context, e.width() * 0.6F));
            helper.register(Creatures.SPROUT.getId(), (EntityRendererProvider<Sprout>) Growing::new);
        });
    }

    /** Teeth of ice and roots: a rig that does one move. */
    private static final class Growing extends EntityRenderer<Sprout, RigModel.State> {
        Growing(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public RigModel.State createRenderState() {
            return new RigModel.State();
        }

        @Override
        public void extractRenderState(Sprout sprout, RigModel.State state, float partial) {
            super.extractRenderState(sprout, state, partial);
            state.rig = sprout.age() < 0 ? null : sprout.kind().rig();
            if (state.rig != null) state.pose = RigModel.pose(state.rig, "grow", sprout.age() + partial);
            state.size = sprout.scale();
            state.yaw = sprout.getYRot();
        }

        @Override
        public void submit(RigModel.State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            if (state.rig == null) return;
            pose.pushPose();
            pose.rotateDegrees(Axis.YP, state.yaw);
            RigRenderer.draw(state, pose, collector, RigModel.get(state.rig.name).texture, OverlayTexture.NO_OVERLAY, true);
            pose.popPose();
        }
    }
}
