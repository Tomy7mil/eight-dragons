package dragonrelics.client;

import com.iafenvoy.iceandfire.render.misc.Through;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.mojang.blaze3d.platform.InputConstants;
import dragonrelics.Cooldowns;
import dragonrelics.DragonRelics;
import dragonrelics.Relic;
import dragonrelics.Worn;
import dragonrelics.effect.Movement;
import dragonrelics.network.Payloads;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.Tags;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Keys, the list of active relics on the screen, jumps in the air and what some relics let one see. */
@EventBusSubscriber(modid = DragonRelics.ID, value = Dist.CLIENT)
public final class ClientRelics {
    private static final KeyMapping.Category CATEGORY = com.iafenvoy.iceandfire.registry.IafKeyMappings.CATEGORY;
    static final KeyMapping USE = new KeyMapping("key." + DragonRelics.ID + ".use", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, CATEGORY);
    static final KeyMapping WHEEL = new KeyMapping("key." + DragonRelics.ID + ".wheel", InputConstants.Type.KEYBOARD, InputConstants.KEY_J, CATEGORY);
    private static final Identifier SLOT = DragonRelics.id("textures/gui/hud_slot.png"), CHOSEN = DragonRelics.id("textures/gui/hud_chosen.png");
    private static final int MOST_JUMPS = 20;

    static String selected = "";
    private static boolean jumpHeld, grounded = true;
    private static int jumps, readyFlash;
    private static final Map<Relic, Boolean> WAITING = new HashMap<>();
    private static final Map<BlockPos, Integer> SEEN = new HashMap<>();

    private ClientRelics() {
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(USE);
        event.register(WHEEL);
    }

    @SubscribeEvent
    public static void registerLayers(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.HOTBAR, DragonRelics.id("relics"), ClientRelics::render);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        Fx.clear();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.isPaused()) return;
        Fx.tick();
        Cape.tickAll();
        List<Relic> actives = Worn.of(player).actives();
        while (WHEEL.consumeClick()) if (mc.gui.screen() == null && !actives.isEmpty()) mc.gui.setScreen(new RelicWheel(actives));
        while (USE.consumeClick()) if (mc.gui.screen() == null && selected(actives) instanceof Relic relic) use(player, relic);
        for (Relic relic : actives) {
            boolean ready = Cooldowns.ready(player, relic);
            if (ready && Boolean.TRUE.equals(WAITING.get(relic)) && relic == selected(actives)) readyFlash = 10;
            WAITING.put(relic, !ready);
        }
        if (readyFlash > 0) readyFlash--;
        jump(mc, player);
        see(mc, player);
    }

    static void use(LocalPlayer player, Relic relic) {
        if (Cooldowns.ready(player, relic)) ClientPacketDistributor.sendToServer(new Payloads.Use(relic.id));
    }

    @Nullable
    static Relic selected(List<Relic> actives) {
        return actives.stream().filter(r -> r.id.equals(selected)).findFirst().orElse(actives.isEmpty() ? null : actives.getFirst());
    }

    /** The first jump in the air belongs to the skill of Path of the Dragon, if the player has it. */
    private static void jump(Minecraft mc, LocalPlayer player) {
        boolean held = mc.options.keyJump.isDown() && mc.gui.screen() == null, pressed = held && !jumpHeld;
        jumpHeld = held;
        if (Relic.WIND_NECKLACE.on(player) && held && player.getDeltaMovement().y < -0.12 && !player.isFallFlying() && !player.getAbilities().flying && !player.isInLiquid()) {
            Vec3 speed = player.getDeltaMovement();
            player.setDeltaMovement(speed.x * 1.01, Math.max(speed.y * 0.72, -0.35), speed.z * 1.01);
        }
        if (Movement.climbs(player) && !player.isCrouching()) {
            Vec3 speed = player.getDeltaMovement();
            player.setDeltaMovement(speed.x, 0.2 * (1 + Relic.SPIDER_CAPE.a(player)), speed.z);
        }
        // the tick of the jump itself ends in the air already
        boolean stood = grounded;
        grounded = player.onGround() || player.isInWater() || player.isInLava() || player.onClimbable();
        if (grounded) jumps = 0;
        else if (pressed && !stood && !(net.neoforged.fml.ModList.get().isLoaded("dragon_skills") && Walls.off(player)) && !player.getAbilities().mayfly && !player.isPassenger() && !player.isFallFlying()) {
            int own = jumps - (Movement.skillJump(player) ? 1 : 0);
            jumps = Math.min(MOST_JUMPS, jumps + 1);
            if (own < 0 || own >= Movement.airJumps(player)) return;
            player.jumpFromGround();
            player.resetFallDistance();
            ClientPacketDistributor.sendToServer(new Payloads.AirJump());
        }
    }

    /** Jumps off a wall belong to Path of the Dragon. Apart, so that it is only loaded with that mod. */
    private static final class Walls {
        static boolean off(LocalPlayer player) {
            return dragonskills.client.ClientSkills.offWall(player);
        }
    }

    // ---- seeing through walls

    private static void see(Minecraft mc, LocalPlayer player) {
        boolean deep = player.level().getBrightness(LightLayer.SKY, player.blockPosition().above()) == 0;
        boolean ores = Relic.MINER_LAMP.on(player) && player.isCrouching() && deep;
        if (!ores && !Relic.TREASURE_NECKLACE.on(player) && !Relic.DRAGON_EYE.on(player)) {
            SEEN.clear();
            return;
        }
        if (player.tickCount % 10 == 0) {
            SEEN.clear();
            if (ores) {
                int r = Math.round(Relic.MINER_LAMP.a(player));
                for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-r, -r, -r), player.blockPosition().offset(r, r, r))) {
                    BlockState state = player.level().getBlockState(pos);
                    if (state.is(Tags.BlockItems.ORES.block()) && pos.closerThan(player.blockPosition(), r + 0.5)) SEEN.put(pos.immutable(), 0xFFE9A0);
                }
            }
            if (Relic.TREASURE_NECKLACE.on(player)) {
                float range = Relic.TREASURE_NECKLACE.a(player);
                int chunks = Mth.ceil(range / 16), cx = player.chunkPosition().x(), cz = player.chunkPosition().z();
                for (int x = -chunks; x <= chunks; x++) for (int z = -chunks; z <= chunks; z++)
                    for (BlockEntity entity : player.level().getChunk(cx + x, cz + z).getBlockEntities().values())
                        if (isTreasure(entity) && entity.getBlockPos().closerThan(player.blockPosition(), range)) SEEN.put(entity.getBlockPos(), 0xFFC23A);
            }
        }
        int pulse = (int) (0x30 + 0x18 * Mth.sin(player.tickCount * 0.15F));
        SEEN.forEach((pos, color) -> Through.box(new AABB(pos).inflate(-0.1), 0xFF000000 | color, pulse << 24 | color));
        if (Relic.DRAGON_EYE.on(player)) for (DragonBaseEntity dragon : player.level().getEntitiesOfClass(DragonBaseEntity.class, player.getBoundingBox().inflate(Relic.DRAGON_EYE.b(player)), d -> !d.isModelDead() && !d.hasPassenger(player)))
            Through.box(dragon.getBoundingBox(), dragon.isOwnedBy(player) ? 0xFF7CFF8A : 0xFFFF5A3A, 0x10FF5A3A);
    }

    private static boolean isTreasure(BlockEntity entity) {
        return entity instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity && !(entity instanceof net.minecraft.world.level.block.entity.HopperBlockEntity)
                || entity instanceof net.minecraft.world.level.block.entity.vault.VaultBlockEntity || entity instanceof net.minecraft.world.level.block.entity.BrushableBlockEntity;
    }

    // ---- on the screen

    private static final com.iafenvoy.iceandfire.client.Calm.Slide CORNER = new com.iafenvoy.iceandfire.client.Calm.Slide();

    private static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator() || mc.gui.hud.isHidden()) return;
        List<Relic> actives = Worn.of(mc.player).actives();
        if (actives.isEmpty()) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Relic chosen = selected(actives);
        // in a fight, and while one of them rests
        float there = CORNER.to(readyFlash > 0 || com.iafenvoy.iceandfire.client.Calm.fight.getAsBoolean() || actives.stream().anyMatch(r -> Cooldowns.share(mc.player, r, partial) > 0));
        if (there <= 0.01F) return;
        g.pose().pushMatrix();
        g.pose().translate(0, (1 - there) * 46);
        int x = 6, y = g.guiHeight() - 32;
        slot(g, mc, chosen, x, y, 26, partial, true);
        int small = x + 30;
        for (Relic relic : actives) {
            if (relic == chosen) continue;
            slot(g, mc, relic, small, y + 8, 18, partial, false);
            small += 20;
        }
        g.text(mc.font, USE.getTranslatedKeyMessage(), x + 1, y - 9, 0xFFFFE6A8);
        if (actives.size() > 1) g.text(mc.font, WHEEL.getTranslatedKeyMessage(), x + 31, y - 2, 0xFFB0B8C8);
        g.pose().popMatrix();
    }

    static void slot(GuiGraphicsExtractor g, Minecraft mc, Relic relic, int x, int y, int size, float partial, boolean chosen) {
        g.blit(chosen ? CHOSEN : SLOT, x, y, x + size, y + size, 0, 1, 0, 1);
        int in = size / 9 + 1, inner = size - in * 2;
        g.blit(icon(relic), x + in, y + in, x + size - in, y + size - in, 0, 1, 0, 1F / frames(relic));
        float left = Cooldowns.share(mc.player, relic, partial);
        if (left > 0) {
            g.fill(x + in, y + size - in - Mth.ceil(inner * left), x + size - in, y + size - in, 0x80101018);
            int seconds = Mth.ceil(Cooldowns.left(mc.player, relic) / 20F);
            if (size >= 24) g.centeredText(mc.font, String.valueOf(seconds), x + size / 2, y + size / 2 - 4, 0xFFFFFFFF);
        } else if (chosen && readyFlash > 0) g.fill(x + in, y + in, x + size - in, y + size - in, (int) (readyFlash * 14) << 24 | 0xFFF3C0);
    }

    static Identifier icon(Relic relic) {
        return DragonRelics.id("textures/item/" + relic.id + ".png");
    }

    private static final Map<Relic, Integer> FRAMES = new HashMap<>();

    /** Animated icons are strips of several pictures; only the first one is shown here. */
    static int frames(Relic relic) {
        return FRAMES.computeIfAbsent(relic, r -> {
            var resource = Minecraft.getInstance().getResourceManager().getResource(icon(r));
            if (resource.isEmpty()) return 1;
            try (var in = resource.get().open(); var image = com.mojang.blaze3d.platform.NativeImage.read(in)) {
                return Math.max(1, image.getHeight() / image.getWidth());
            } catch (java.io.IOException e) {
                return 1;
            }
        });
    }

    static void forget() {
        FRAMES.clear();
        Sculpt.forget();
        Under.forget();
    }

    // ---- in the world

    @SubscribeEvent
    public static void onGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var camera = event.getLevelRenderState().cameraRenderState;
        Vector3f right = camera.orientation.transform(new Vector3f(1, 0, 0)), up = camera.orientation.transform(new Vector3f(0, 1, 0));
        Painter painter = new Painter(camera.pos, new Vec3(right), new Vec3(up), mc.isPaused() ? 1 : mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        mc.level.players().forEach(p -> Companions.draw(painter, p, p == mc.player && mc.options.getCameraType().isFirstPerson()));
        // and those who wear them without being players, from close enough to see it
        for (var e : mc.level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.LivingEntity guest && dragonrelics.Guests.of(guest) != null && guest.distanceToSqr(camera.pos) < 40 * 40) Companions.draw(painter, guest, false);
        Fx.drawAll(painter);
        painter.submit(event.getPoseStack(), event.getSubmitNodeCollector());
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        float shake = Fx.shake(mc.player.tickCount + (float) event.getPartialTick());
        if (shake != 0) {
            event.setRoll(event.getRoll() + shake);
            event.setPitch(event.getPitch() + shake * 0.5F);
        }
    }
}
