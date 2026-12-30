package dragonskills.client;

import com.iafenvoy.iceandfire.render.misc.Through;
import com.mojang.blaze3d.platform.InputConstants;
import dragonskills.DragonSkills;
import dragonskills.Payloads;
import dragonskills.Skill;
import dragonskills.SkillData;
import dragonskills.effect.MinerSkills;
import dragonskills.effect.RogueWay;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.Tags;


import java.util.HashMap;
import java.util.Map;

/** The key, the jump in the air and the sense for ores. What is learnt on the way makes no noise: it is seen on the screen of the tree. */
@EventBusSubscriber(modid = DragonSkills.ID, value = Dist.CLIENT)
public final class ClientSkills {
    private static final KeyMapping.Category CATEGORY = com.iafenvoy.iceandfire.registry.IafKeyMappings.CATEGORY;
    static final KeyMapping OPEN = new KeyMapping("key." + DragonSkills.ID + ".open", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, CATEGORY);
    /** It lies under the way back, and is that of the dragon only for whoever sits on one. */
    static final KeyMapping DASH = new KeyMapping("key." + DragonSkills.ID + ".dash", InputConstants.Type.KEYBOARD, InputConstants.KEY_X, CATEGORY);
    static final Identifier BAR = DragonSkills.id("textures/gui/bar.png"), BAR_FILL = DragonSkills.id("textures/gui/bar_fill.png"), EMBLEM = DragonSkills.id("textures/gui/emblem.png");
    private static int jumps, walls, walledAt = -1;
    private static boolean jumpHeld, grounded = true;
    private static final Map<BlockPos, Integer> ORES = new HashMap<>();

    private ClientSkills() {
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
        event.register(DASH);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        while (OPEN.consumeClick()) if (mc.gui.screen() == null) mc.gui.setScreen(new SkillScreen());
        jump(mc, player);
        dash(mc, player);
        senseOres(mc, player);
        smellChests(mc, player);
    }

    /** ticks that are left of a dash, and where it goes; when the next one is ready, how long that takes in all, and whether there has been one since the ground */
    private static int dashing;
    private static Vec3 way = Vec3.ZERO;
    private static int ready, rest = 1;
    private static boolean flown;

    private static void dash(Minecraft mc, LocalPlayer player) {
        if (ready > 0) ready--;
        if (grounded) flown = false;
        boolean pressed = false;
        while (DASH.consumeClick()) pressed = true;
        if (pressed && mc.gui.screen() == null && ready <= 0 && !(flown && !grounded) && RogueWay.dashes(player)) {
            var keys = player.input.keyPresses;
            int ahead = (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0), left = (keys.left() ? 1 : 0) - (keys.right() ? 1 : 0);
            // where the legs want to go, and straight on if they stand still
            float yaw = player.getYRot() - (float) Math.toDegrees(Math.atan2(left, ahead));
            way = Vec3.directionFromRotation(0, yaw);
            dashing = RogueWay.DASH;
            rest = ready = RogueWay.dashWait(player);
            flown = true;
            ClientPacketDistributor.sendToServer(new Payloads.Dash(yaw));
        }
        if (dashing <= 0) return;
        if (!RogueWay.dashes(player) || player.horizontalCollision && dashing < RogueWay.DASH) dashing = 0;
        else dashing--;
        // what is left of it at the end slides on for not quite half a block
        double speed = (Skill.DASH.value(player) - 0.44) / (RogueWay.DASH - 1), up = player.getDeltaMovement().y;
        // off the ground nobody shoots over the edge of a cliff or into lava: whoever wants that jumps first
        if (player.onGround() && deadly(player, new Vec3(way.x * speed, 0, way.z * speed))) {
            dashing = 0;
            player.setDeltaMovement(0, up, 0);
            return;
        }
        // it ends as fast as one runs, not like a stone from a sling
        player.setDeltaMovement(dashing > 0 ? new Vec3(way.x * speed, Math.max(up, player.onGround() ? up : -0.05), way.z * speed) : new Vec3(way.x * 0.2, up, way.z * 0.2));
    }

    /** Whether there is no ground within a few blocks below where that step leads, or lava. */
    private static boolean deadly(LocalPlayer player, Vec3 step) {
        for (double part = 0.5; part <= 1.3; part += 0.4) {
            AABB there = player.getBoundingBox().deflate(0.05, 0, 0.05).move(step.scale(part));
            if (player.level().noCollision(player, there.expandTowards(0, -7, 0))) return true;
            BlockPos at = BlockPos.containing(player.position().add(step.scale(part)));
            for (int down = 0; down <= 7; down++) {
                BlockState state = player.level().getBlockState(at.below(down));
                if (state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)) return true;
                if (!state.getCollisionShape(player.level(), at.below(down)).isEmpty()) break;
            }
        }
        return false;
    }

    /** A thin line under the cross while the next one is not ready: nothing at all once it is. */
    @SubscribeEvent
    public static void layers(net.neoforged.neoforge.client.event.RegisterHudLayersEvent event) {
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaHudLayers.CROSSHAIR, DragonSkills.id("dash"), g -> {
            Minecraft mc = Minecraft.getInstance();
            if (ready <= 0 || mc.player == null || mc.gui.hud.isHidden() || !mc.options.getCameraType().isFirstPerson() || !Skill.DASH.has(mc.player)) return;
            int x = g.guiWidth() / 2 - 8, y = g.guiHeight() / 2 + 18;
            g.fill(x, y, x + 16, y + 1, 0x60000000);
            g.fill(x, y, x + Math.round(16F * (rest - ready) / Math.max(1, rest)), y + 1, 0xC045C98C);
        });
    }

    private static void jump(Minecraft mc, LocalPlayer player) {
        boolean held = mc.options.keyJump.isDown() && mc.gui.screen() == null, pressed = held && !jumpHeld;
        jumpHeld = held;
        // the press that leaves the ground is already in the air at the end of its tick, and it is no second jump
        boolean stood = grounded;
        grounded = player.onGround() || player.isInWater() || player.isInLava() || player.onClimbable();
        if (grounded) jumps = walls = 0;
        else if (pressed && !stood && offWall(player)) {
            walls++;
            walledAt = player.tickCount;
            Vec3 away = wall(player).scale(-0.34), look = player.getLookAngle();
            player.jumpFromGround();
            player.setDeltaMovement(player.getDeltaMovement().multiply(0.3, 1.08, 0.3).add(away.x + look.x * 0.16, 0, away.z + look.z * 0.16));
            player.resetFallDistance();
            ClientPacketDistributor.sendToServer(new Payloads.WallJump());
        } else if (pressed && !stood && jumps < Skill.DOUBLE_JUMP.rank(player) && !player.getAbilities().mayfly && !player.isPassenger() && !player.isFallFlying()) {
            jumps++;
            player.jumpFromGround();
            player.resetFallDistance();
            ClientPacketDistributor.sendToServer(new Payloads.DoubleJump());
        }
    }

    /** Towards the walls that the player touches; nothing without one. */
    private static Vec3 wall(LocalPlayer player) {
        Vec3 sum = Vec3.ZERO;
        for (Direction side : Direction.Plane.HORIZONTAL) if (!player.level().noCollision(player, player.getBoundingBox().move(side.getStepX() * 0.12, 0, side.getStepZ() * 0.12).deflate(0.02, 0.1, 0.02))) sum = sum.add(side.getStepX(), 0, side.getStepZ());
        return sum.lengthSqr() < 0.01 ? Vec3.ZERO : sum.normalize();
    }

    /** Whether pressing the key now is a jump off a wall, or just was: the jumps of other mods wait then. */
    public static boolean offWall(LocalPlayer player) {
        return player.tickCount == walledAt || walls < Math.round(Skill.WALL_JUMP.value(player)) && !player.getAbilities().mayfly && !player.isPassenger() && !player.isFallFlying() && wall(player) != Vec3.ZERO;
    }

    private static final Map<BlockPos, Integer> CHESTS = new HashMap<>();

    /** Crouching, what is full of things can be smelled through the walls. */
    private static void smellChests(Minecraft mc, LocalPlayer player) {
        if (!player.isCrouching() || !Skill.TREASURE_NOSE.has(player)) {
            CHESTS.clear();
            return;
        }
        if (CHESTS.isEmpty() && player.tickCount % 5 == 1 || player.tickCount % 20 == 1) {
            CHESTS.clear();
            int r = Math.round(Skill.TREASURE_NOSE.value(player)), cx = player.blockPosition().getX(), cz = player.blockPosition().getZ();
            for (int x = cx - r >> 4; x <= cx + r >> 4; x++) for (int z = cz - r >> 4; z <= cz + r >> 4; z++) {
                var chunk = player.level().getChunkSource().getChunkNow(x, z);
                if (chunk != null) chunk.getBlockEntities().forEach((pos, entity) -> {
                    if ((entity instanceof ChestBlockEntity || entity instanceof BarrelBlockEntity) && pos.closerThan(player.blockPosition(), r + 0.5)) CHESTS.put(pos.immutable(), entity instanceof BarrelBlockEntity ? 0xD8A060 : 0xFFC83C);
                });
            }
        }
        CHESTS.forEach((pos, color) -> Through.box(new AABB(pos).inflate(-0.06), 0xFF000000 | color, 0x30000000 | color));
    }

    private static int sensed, senseTicks;

    /** For other mods: ores through the rock for a while, crouching or not. */
    public static void sense(int radius, int ticks) {
        sensed = Math.min(24, radius);
        senseTicks = ticks;
        ORES.clear();
    }

    /** Crouching below ground, the ores around shine through the rock. */
    private static void senseOres(Minecraft mc, LocalPlayer player) {
        if (senseTicks > 0) senseTicks--;
        boolean own = player.isCrouching() && Skill.ORE_SENSE.has(player) && MinerSkills.underground(player);
        if (!own && senseTicks <= 0) {
            ORES.clear();
            return;
        }
        if (ORES.isEmpty() && player.tickCount % 5 == 0 || player.tickCount % 20 == 0) {
            ORES.clear();
            int r = Math.max(own ? Math.round(Skill.ORE_SENSE.value(player)) : 0, senseTicks > 0 ? sensed : 0);
            for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-r, -r, -r), player.blockPosition().offset(r, r, r))) {
                BlockState state = player.level().getBlockState(pos);
                if (state.is(Tags.BlockItems.ORES.block()) && pos.closerThan(player.blockPosition(), r + 0.5)) ORES.put(pos.immutable(), color(state));
            }
        }
        ORES.forEach((pos, color) -> Through.box(new AABB(pos).inflate(-0.12), 0xFF000000 | color, 0x38000000 | color));
    }

    private static int color(BlockState state) {
        String name = state.getBlock().getDescriptionId();
        return name.contains("diamond") ? 0x5CF0E6 : name.contains("emerald") ? 0x36E868 : name.contains("sapphire") ? 0x3C7CFF : name.contains("silver") ? 0xDCE8F6 : name.contains("gold") ? 0xFFD23C
                : name.contains("redstone") ? 0xFF3A2A : name.contains("lapis") ? 0x3A5CE0 : name.contains("copper") ? 0xF08A52 : name.contains("iron") ? 0xE2B898 : name.contains("coal") ? 0x707078
                : name.contains("debris") ? 0xB4745C : 0xF4F0E8;
    }

    static void drawBar(GuiGraphicsExtractor g, int x, int y, int width, SkillData data, int alpha) {
        int tint = alpha | 0xFFFFFF;
        // the ends as they are, the middle stretched
        g.blit(GuiPipeline.TEXTURED, BAR, x, y, 0, 0, 4, 7, 4, 7, 32, 7, tint);
        g.blit(GuiPipeline.TEXTURED, BAR, x + 4, y, 4, 0, width - 8, 7, 24, 7, 32, 7, tint);
        g.blit(GuiPipeline.TEXTURED, BAR, x + width - 4, y, 28, 0, 4, 7, 4, 7, 32, 7, tint);
        float share = data.level() >= SkillData.maxLevel() ? 1 : data.xp() / SkillData.xpFor(data.level());
        int filled = Math.round((width - 4) * Math.clamp(share, 0, 1));
        if (filled > 0) g.blit(GuiPipeline.TEXTURED, BAR_FILL, x + 2, y + 2, 0, 0, filled, 3, Math.max(1, filled * 64 / (width - 4)), 3, 64, 3, tint);
    }
}
