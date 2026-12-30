package dragonelements.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonelements.earth.QuakeEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** The blocks of the ground themselves jump when the wave passes below them, and tilt outwards. */
public final class QuakeRenderer extends EntityRenderer<QuakeEntity, QuakeRenderer.State> {
    public QuakeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(QuakeEntity entity, Frustum culler, double x, double y, double z, float partial) {
        return true;
    }

    @Override
    public void extractRenderState(QuakeEntity entity, State state, float partial) {
        super.extractRenderState(entity, state, partial);
        state.blocks.clear();
        if (!(entity.level() instanceof ClientLevel level)) return;
        float front = (entity.tickCount + partial) * QuakeEntity.SPEED;
        for (QuakeEntity.Cell cell : entity.cells()) {
            float phase = (front - cell.distance()) / QuakeEntity.WIDTH;
            if (phase <= 0 || phase >= 1) continue;
            Block block = new Block();
            block.lift = (float) Math.sin(phase * Math.PI) * cell.height() * (1.15F - 0.45F * cell.distance() / entity.radius());
            block.tilt = (float) Math.cos(phase * Math.PI) * 24;
            block.at.set((float) (cell.pos().getX() + 0.5 - entity.getX()), (float) (cell.pos().getY() - entity.getY()), (float) (cell.pos().getZ() + 0.5 - entity.getZ()));
            block.model.randomSeedPos = cell.pos();
            block.model.blockPos = cell.pos().above();
            block.model.blockState = cell.state();
            block.model.biome = level.getBiome(cell.pos());
            block.model.cardinalLighting = level.cardinalLighting();
            block.model.lightEngine = level.getLightEngine();
            state.blocks.add(block);
        }
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        for (Block block : state.blocks) {
            poses.pushPose();
            poses.translate(block.at.x, block.at.y + block.lift, block.at.z);
            // around the axis that is across the way out
            poses.rotate(Axis.of(new Vector3f(block.at.z, 0, -block.at.x).normalize()).rotationDegrees(block.tilt));
            poses.translate(-0.5, 0, -0.5);
            collector.submitMovingBlock(poses, block.model, state.outlineColor);
            poses.popPose();
        }
    }

    private static final class Block {
        private final MovingBlockRenderState model = new MovingBlockRenderState();
        private final Vector3f at = new Vector3f();
        private float lift, tilt;
    }

    public static final class State extends EntityRenderState {
        private final List<Block> blocks = new ArrayList<>();
    }
}
