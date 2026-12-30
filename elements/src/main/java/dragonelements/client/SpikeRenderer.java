package dragonelements.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonelements.DragonElements;
import dragonelements.earth.SpikeEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Fangs of rock and some crystals that shoot out of the ground together, tremble, and sink again. */
public final class SpikeRenderer extends EntityRenderer<SpikeEntity, SpikeRenderer.State> {
    static final Identifier TEXTURE = DragonElements.id("textures/entity/rock.png");

    public SpikeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SpikeEntity entity, State state, float partial) {
        super.extractRenderState(entity, state, partial);
        state.id = entity.getId();
        state.size = entity.size();
        state.age = entity.tickCount + partial - entity.delay();
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        float age = state.age, size = state.size;
        if (age <= 0) return;
        float out = Math.clamp(age / 2.5F, 0F, 1F), left = Math.clamp((SpikeEntity.LIFE - age) / 12, 0F, 1F);
        float grow = out * (1 + 0.14F * (float) Math.sin(Math.min(age, 7) / 7 * Math.PI)) * left * left * (3 - 2 * left);
        if (grow < 0.02F) return;
        int light = state.lightCoords, id = state.id;
        collector.submitCustomGeometry(poses, RenderTypes.entityCutoutCull(TEXTURE), (pose, buffer) -> {
            double turn = id * 1.7;
            for (int i = 0; i < 7; i++) {
                boolean main = i == 0, crystal = i == 2 || i == 5;
                double a = turn + i * Math.PI * 2 / 6 + Facets.dice(id, i) * 0.5, away = main ? 0 : 0.30 + 0.14 * Facets.dice(id, i + 9), lean = main ? 0.10 : 0.45 + 0.35 * Facets.dice(id, i + 30);
                double tall = (main ? 1.95 : crystal ? 0.95 : 0.75 + 0.7 * Facets.dice(id, i + 40)) * size, thick = (main ? 0.34 : crystal ? 0.13 : 0.23) * size;
                Vec3 way = new Vec3(Math.cos(a) * lean, 1, Math.sin(a) * lean).normalize().scale(tall + 0.5);
                // it does not get longer: it comes up
                Vec3 foot = new Vec3(Math.cos(a) * away * size, -0.5, Math.sin(a) * away * size).subtract(way.scale(1 - grow));
                Facets.spike(buffer, pose, crystal ? 0xF000F0 : light, foot, way, thick, crystal ? 6 : 5, id + i * 13, crystal ? 0.5F : 0, crystal);
            }
        });
    }

    public static final class State extends EntityRenderState {
        private int id;
        private float size, age;
    }
}
