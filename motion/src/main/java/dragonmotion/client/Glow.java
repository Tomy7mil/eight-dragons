package dragonmotion.client;

import dragonmotion.DragonMotion;
import dragonmotion.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Light of what is held, worn by the fire or lying on the floor. It only exists on the screen: the world is lit when it is drawn, no block is ever placed.
 * Chunks are built on other threads, so they read an array that is replaced as a whole.
 */
@EventBusSubscriber(modid = DragonMotion.ID, value = Dist.CLIENT)
public final class Glow {
    private record Source(int entity, double x, double y, double z, float level) {
    }

    private static final int MOST = 32;
    private static final double FAR = 56;
    private static volatile Source[] sources = {};
    private static ClientLevel world;

    private static final Map<Item, Integer> LIGHTS = Map.ofEntries(Map.entry(Items.LAVA_BUCKET, 15), Map.entry(Items.BLAZE_ROD, 9), Map.entry(Items.BLAZE_POWDER, 6), Map.entry(Items.GLOWSTONE_DUST, 8),
            Map.entry(Items.GLOW_BERRIES, 8), Map.entry(Items.GLOW_INK_SAC, 6), Map.entry(Items.MAGMA_CREAM, 6), Map.entry(Items.FIRE_CHARGE, 9), Map.entry(Items.NETHER_STAR, 10), Map.entry(Items.SPECTRAL_ARROW, 5),
            Map.entry(Items.ENCHANTED_GOLDEN_APPLE, 5), Map.entry(Items.END_CRYSTAL, 12));

    private Glow() {
    }

    public static boolean dark() {
        return sources.length == 0;
    }

    public static int brighten(int light, BlockState state, BlockPos pos) {
        return state.isSolidRender() ? light : brighten(light, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    /** Light in sixteenths, so that it fades smoothly instead of in rings. */
    public static int brighten(int light, double x, double y, double z) {
        float best = 0;
        for (Source s : sources) {
            double dx = s.x - x, dy = s.y - y, dz = s.z - z, d = dx * dx + dy * dy + dz * dz;
            if (d < s.level * s.level) best = Math.max(best, s.level - (float) Math.sqrt(d));
        }
        int block = (int) (best * 16);
        return block <= (light & 0xFF) ? light : light & 0xFF0000 | Math.min(block, 240);
    }

    private static int level(ItemStack stack, boolean wet) {
        if (stack.isEmpty()) return 0;
        if (stack.getItem() instanceof BlockItem block) {
            if (wet && block.getBlock() instanceof BaseTorchBlock) return 0;
            return block.getBlock().defaultBlockState().getLightEmission();
        }
        return LIGHTS.getOrDefault(stack.getItem(), 0);
    }

    private static float level(Entity entity) {
        boolean wet = entity.isUnderWater();
        float light = entity.isOnFire() && !entity.isSpectator() ? 11 : 0;
        // candles and lanterns that are only a picture of one
        if (entity instanceof net.minecraft.world.entity.Display.BlockDisplay block && block.blockRenderState() != null) return block.blockRenderState().blockState().getLightEmission();
        if (entity instanceof ItemEntity item) light = Math.max(light, level(item.getItem(), wet) - 1);
        else if (entity instanceof LivingEntity living && !entity.isSpectator()) light = Math.max(light, Math.max(level(living.getMainHandItem(), wet), level(living.getOffhandItem(), wet)));
        return light;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world) {
            world = mc.level;
            sources = new Source[0];
        }
        if (mc.level == null || mc.player == null || mc.isPaused() || mc.player.tickCount % 2 != 0) return;
        List<Source> now = new ArrayList<>();
        if (Settings.GLOW.get()) for (Entity entity : mc.level.entitiesForRendering()) {
            if (now.size() >= MOST) break;
            if (entity.distanceToSqr(mc.player) > FAR * FAR) continue;
            float level = level(entity);
            if (level < 1.5F) continue;
            now.add(new Source(entity.getId(), entity.getX(), entity instanceof LivingEntity ? entity.getEyeY() - 0.4 : entity.getY() + 0.3, entity.getZ(), level));
        }
        Source[] before = sources;
        if (before.length == 0 && now.isEmpty()) return;
        // what hardly moved stays where it was, and its chunks are not built again
        Set<Long> dirty = new HashSet<>();
        List<Source> gone = new ArrayList<>(List.of(before));
        for (int i = 0; i < now.size(); i++) {
            Source s = now.get(i), old = null;
            for (Source o : gone) if (o.entity == s.entity) old = o;
            if (old != null) gone.remove(old);
            if (old != null && old.level == s.level && sq(old.x - s.x) + sq(old.y - s.y) + sq(old.z - s.z) < 0.12) now.set(i, old);
            else {
                touch(dirty, s);
                if (old != null) touch(dirty, old);
            }
        }
        for (Source o : gone) touch(dirty, o);
        sources = now.toArray(Source[]::new);
        for (long section : dirty) mc.level.setSectionRangeDirty(SectionPos.x(section), SectionPos.y(section), SectionPos.z(section), SectionPos.x(section), SectionPos.y(section), SectionPos.z(section));
    }

    private static double sq(double x) {
        return x * x;
    }

    /** Sections that the light reaches. */
    private static void touch(Set<Long> dirty, Source s) {
        double r = s.level - 1;
        for (int x = SectionPos.posToSectionCoord(s.x - r); x <= SectionPos.posToSectionCoord(s.x + r); x++)
            for (int y = SectionPos.posToSectionCoord(s.y - r); y <= SectionPos.posToSectionCoord(s.y + r); y++)
                for (int z = SectionPos.posToSectionCoord(s.z - r); z <= SectionPos.posToSectionCoord(s.z + r); z++) {
                    double dx = s.x - Math.clamp(s.x, x * 16, x * 16 + 16), dy = s.y - Math.clamp(s.y, y * 16, y * 16 + 16), dz = s.z - Math.clamp(s.z, z * 16, z * 16 + 16);
                    if (dx * dx + dy * dy + dz * dz < r * r) dirty.add(SectionPos.asLong(x, y, z));
                }
    }
}
