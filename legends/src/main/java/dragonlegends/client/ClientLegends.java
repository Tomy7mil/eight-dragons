package dragonlegends.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonlegends.Config;
import dragonlegends.DragonLegends;
import dragonlegends.fight.Shard;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import olympus.client.RigModel;
import olympus.client.RigRenderer;
import olympus.rig.Rig;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = DragonLegends.ID, value = Dist.CLIENT)
public final class ClientLegends {
    private ClientLegends() {
    }

    @SubscribeEvent
    public static void onRenderers(RegisterEvent event) {
        event.register(ClientRegistries.ENTITY_RENDERER, helper -> helper.register(DragonLegends.SHARD.getId(), (EntityRendererProvider<Shard>) ShardRenderer::new));
    }

    /**
     * With the shader mod come three keys that everybody here uses for something else: R, K and I. Once, and only when nobody has changed them, they are set free;
     * its page is still in the video settings, and whoever wants keys for it chooses them there.
     */
    @SubscribeEvent
    static void onFirst(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn event) {
        if (!net.neoforged.fml.ModList.get().isLoaded("iris")) return;
        var mc = net.minecraft.client.Minecraft.getInstance();
        java.nio.file.Path done = mc.gameDirectory.toPath().resolve("config").resolve(DragonLegends.ID + "-keys.txt");
        if (java.nio.file.Files.exists(done)) return;
        boolean changed = false;
        for (var key : mc.options.keyMappings)
            if (java.util.Set.of("iris.keybind.reload", "iris.keybind.toggleShaders", "iris.keybind.shaderPackSelection").contains(key.getName()) && key.isDefault()) {
                key.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
                changed = true;
            }
        if (changed) {
            net.minecraft.client.KeyMapping.resetMapping();
            mc.options.save();
        }
        try {
            java.nio.file.Files.writeString(done, "The keys of the shader mod were set free once, because R, K and I belong to abilities here.");
        } catch (java.io.IOException ignored) {
        }
    }

    /** Its body moves on once in a tick, after the dragon itself. */
    @SubscribeEvent
    static void onTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (event.getEntity().level().isClientSide() && event.getEntity() instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon) EndDouble.of(dragon).tick(dragon);
    }

    /** The game has drawn its own ones already; these take their places. */
    public static Map<EntityType<?>, EntityRenderer<?, ?>> renewed(Map<EntityType<?>, EntityRenderer<?, ?>> old, EntityRendererProvider.Context context) {
        old.values().forEach(renderer -> {
            if (renderer instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?, ?> living) Remade.dress(living);
        });
        if (!Config.LOOKS.get()) return old;
        Map<EntityType<?>, EntityRenderer<?, ?>> all = new HashMap<>(old);
        all.put(EntityTypes.ENDER_DRAGON, new EndDragonRenderer(context));
        all.put(EntityTypes.WITHER, new WitherLook(context));
        all.put(EntityTypes.WARDEN, new WardenLook(context));
        return all;
    }

    private static final class ShardRenderer extends EntityRenderer<Shard, RigModel.State> {
        ShardRenderer(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0.7F;
        }

        @Override
        public RigModel.State createRenderState() {
            return new RigModel.State();
        }

        @Override
        public void extractRenderState(Shard shard, RigModel.State state, float partial) {
            super.extractRenderState(shard, state, partial);
            state.rig = Rig.get(DragonLegends.ID + ":shard");
            state.size = Math.min(1, (shard.tickCount + partial) / 14) * 1.15F;
            state.pose = RigModel.pose(state.rig, "idle", shard.tickCount + partial);
            // it can always be found, also behind a pillar
            state.outlineColor = 0xFFC060FF;
        }

        @Override
        public void submit(RigModel.State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            RigRenderer.draw(state, pose, collector, RigModel.get(state.rig.name).texture, OverlayTexture.NO_OVERLAY, true);
            super.submit(state, pose, collector, camera);
        }
    }
}
