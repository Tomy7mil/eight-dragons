package dragonrealms.people.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonrealms.people.Act;
import dragonrealms.people.Body;
import dragonrealms.people.Citizen;
import dragonrealms.people.People;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Somebody dead: drawn as they were, on the floor or on the shoulder of who carries them. */
final class BodyRenderer extends EntityRenderer<Body, BodyRenderer.State> {
    static final class State extends EntityRenderState {
        @Nullable
        AvatarRenderState person;
        boolean carried;
        float yaw;
    }

    private final PersonRenderer<Citizen> people;

    BodyRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.people = new PersonRenderer<>(context);
        this.shadowRadius = 0;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    private static Citizen shape(Body body) {
        if (body.drawn instanceof Citizen citizen) return citizen;
        Citizen citizen = People.CITIZEN.get().create(body.level(), EntitySpawnReason.LOAD);
        citizen.setId(-1000 - body.getId());
        citizen.become(body.guise());
        citizen.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
        citizen.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, net.minecraft.world.item.ItemStack.EMPTY);
        citizen.deathTime = 20;
        citizen.act(Act.IDLE);
        body.drawn = citizen;
        return citizen;
    }

    @Override
    public void extractRenderState(Body body, State state, float partial) {
        super.extractRenderState(body, state, partial);
        Citizen shape = shape(body);
        Player by = body.carrier();
        state.carried = by != null;
        state.yaw = body.getYRot(partial);
        shape.setPos(body.getX(), body.getY(), body.getZ());
        shape.face(by != null ? 0 : state.yaw);
        Minecraft mc = Minecraft.getInstance();
        // one does not see what lies on one's own shoulder
        state.person = by != null && by == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson() ? null : this.people.createRenderState(shape, partial);
        if (state.person != null) {
            state.person.hasRedOverlay = false;
            state.person.lightCoords = state.lightCoords;
            state.person.nameTag = null;
            state.person.scoreText = null;
            state.person.outlineColor = state.outlineColor;
        }
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.person != null) {
            stack.pushPose();
            if (state.carried) {
                stack.translate(0, 1.42F, 0);
                stack.rotate(com.mojang.math.Axis.YP.rotationDegrees(-state.yaw + 90));
                stack.translate(-0.95F, 0, 0);
            }
            this.people.submit(state.person, stack, collector, camera);
            stack.popPose();
        }
        super.submit(state, stack, collector, camera);
    }
}
