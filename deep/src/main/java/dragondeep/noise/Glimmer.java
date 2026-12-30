package dragondeep.noise;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.block.GlimmerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** In the Echo a torch or a lantern in either hand gives light, as it does when it stands on the ground. Whoever has none sees as far as the next step: so much every pair of eyes gets used to. */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class Glimmer {
    private static final Map<UUID, BlockPos> AT = new HashMap<>();

    private Glimmer() {
    }

    private static int shines(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(Items.LAVA_BUCKET)) return 12;
        return stack.getItem() instanceof BlockItem b ? b.getBlock().defaultBlockState().getLightEmission() : 0;
    }

    public static int of(ServerPlayer player) {
        return player.isSpectator() || player.isInWater() && player.isUnderWater() ? 0 : Math.max(shines(player.getMainHandItem()), shines(player.getOffhandItem()));
    }

    /** Whether the light at a place still belongs to somebody. */
    public static boolean holds(ServerLevel level, BlockPos pos) {
        for (Map.Entry<UUID, BlockPos> e : AT.entrySet()) if (e.getValue().equals(pos)) {
            net.minecraft.world.entity.Entity who = level.getEntity(e.getKey());
            return who != null && who.isAlive() && who.blockPosition().closerThan(pos, 12) && (!(who instanceof ServerPlayer p) || !p.isSpectator());
        }
        return false;
    }

    private static boolean free(BlockState s) {
        return s.is(Blocks.AIR) || s.is(Blocks.CAVE_AIR) || s.is(Content.GLIMMER.get());
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 2 != 0) return;
        BlockPos old = AT.get(player.getUUID());
        int light = DragonDeep.here(player.level()) ? of(player) : 0;
        // nothing else helps it here, so what is held gives all that it can
        if (light >= 10) light = Math.min(15, light + 1);
        if (light >= 5) light = tremble(player, Dread.held(player, light));
        if (light < 5) {
            if (!DragonDeep.here(player.level()) || player.isSpectator() || lit(player, old)) {
                if (old != null) out(player);
                return;
            }
            light = STEP;
        }
        put(player, player.getEyePosition(), light, 1);
    }

    /** what one sees by without any light: the ground before one's feet, and no more */
    private static final int STEP = 4;

    /** The flame knows it first: when something is after somebody it trembles, the more the closer it is. */
    private static int tremble(ServerPlayer player, int light) {
        if (light < 9 || player.isCreative()) return light;
        Integer near = HUNTED.get(player.getUUID());
        if (player.tickCount % 10 == 0) {
            near = null;
            for (dragondeep.mob.DeepCreature m : player.level().getEntitiesOfClass(dragondeep.mob.DeepCreature.class, player.getBoundingBox().inflate(28, 16, 28), m -> m.isAlive() && m.getTarget() == player)) near = Math.min(near == null ? 99 : near, (int) m.distanceTo(player));
            if (near == null) HUNTED.remove(player.getUUID());
            else HUNTED.put(player.getUUID(), near);
        }
        return near == null || player.tickCount % 4 != 0 && player.getRandom().nextBoolean() ? light : light - player.getRandom().nextInt(near < 12 ? 5 : 3);
    }

    private static final Map<UUID, Integer> HUNTED = new HashMap<>();

    /** Whether there is light enough around somebody that does not come from their own eyes. */
    private static boolean lit(ServerPlayer player, @org.jspecify.annotations.Nullable BlockPos own) {
        BlockPos eyes = BlockPos.containing(player.getEyePosition());
        int here = player.level().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, eyes);
        return here > STEP || here == STEP && own == null;
    }

    /** Whether somebody has a light with them, in a hand or in a bag, or eyes that need none. */
    public static boolean provided(ServerPlayer player) {
        if (player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION)) return true;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (shines(player.getInventory().getItem(i)) >= 5) return true;
        return false;
    }

    /** Companions who hold a torch light the way as well. */
    @SubscribeEvent
    public static void onLevel(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !DragonDeep.here(level) || level.getGameTime() % 3 != 0) return;
        for (ServerPlayer p : level.players()) for (net.minecraft.world.entity.LivingEntity friend : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(48, 24, 48), e -> !(e instanceof net.minecraft.world.entity.player.Player) && dragonheroes.Allies.owner(e) != null)) {
            int light = Math.max(shines(friend.getMainHandItem()), shines(friend.getOffhandItem()));
            if (light >= 5 && friend.isAlive() && !friend.isUnderWater()) put(friend, friend.getEyePosition(), light, 1.5);
            else if (AT.containsKey(friend.getUUID()) && !(friend instanceof dragondeep.mob.LanternStag)) gone(friend.getUUID(), level);
        }
    }

    /** What was held is not held any more. */
    private static void gone(UUID who, ServerLevel level) {
        BlockPos old = AT.remove(who);
        if (old != null && level.isLoaded(old) && level.getBlockState(old).is(Content.GLIMMER.get())) level.setBlock(old, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Whoever shines by itself: its light goes where it goes. */
    public static void carry(net.minecraft.world.entity.LivingEntity who, net.minecraft.world.phys.Vec3 at, int light) {
        if (who.level() instanceof ServerLevel level && DragonDeep.here(level)) put(who, at, light, 1.5);
    }

    /** A light that falls for a moment on the ground below a point. */
    public static void flash(ServerLevel level, BlockPos from, int deep, int light) {
        if (!level.isLoaded(from)) return;
        BlockPos.MutableBlockPos p = from.mutable();
        for (int i = 0; i < deep; i++, p.move(0, -1, 0)) if (!free(level.getBlockState(p))) break;
        p.move(0, 2, 0);
        if (!free(level.getBlockState(p)) || level.getBlockState(p).is(Content.GLIMMER.get())) return;
        BlockState state = Content.GLIMMER.get().defaultBlockState().setValue(GlimmerBlock.LEVEL, light);
        level.setBlock(p, state, Block.UPDATE_CLIENTS);
        level.scheduleTick(p.immutable(), state.getBlock(), 7);
    }

    private static void put(net.minecraft.world.entity.LivingEntity who, net.minecraft.world.phys.Vec3 at, int light, double slack) {
        ServerLevel level = (ServerLevel) who.level();
        BlockPos old = AT.get(who.getUUID()), want = BlockPos.containing(at);
        // no new light for half a step
        if (old != null && old.distToCenterSqr(at) < slack * slack && level.getBlockState(old).is(Content.GLIMMER.get())) want = old;
        if (!free(level.getBlockState(want))) want = free(level.getBlockState(want.below())) ? want.below() : free(level.getBlockState(want.above())) ? want.above() : old;
        if (want == null) return;
        BlockState state = Content.GLIMMER.get().defaultBlockState().setValue(GlimmerBlock.LEVEL, Math.clamp(light, 1, 15));
        if (want.equals(old) && level.getBlockState(want) == state || !level.isLoaded(want)) return;
        AT.put(who.getUUID(), want.immutable());
        level.setBlock(want, state, Block.UPDATE_CLIENTS);
        level.scheduleTick(want, state.getBlock(), 20);
        // the old one goes after the new one has come: no moment of darkness between them
        if (old != null && !old.equals(want) && level.isLoaded(old) && level.getBlockState(old).is(Content.GLIMMER.get())) level.setBlock(old, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void out(ServerPlayer player) {
        BlockPos old = AT.remove(player.getUUID());
        ServerLevel echo = old == null ? null : player.level().getServer().getLevel(DragonDeep.ECHO);
        if (echo != null && echo.isLoaded(old) && echo.getBlockState(old).is(Content.GLIMMER.get())) echo.setBlock(old, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) out(p);
        HUNTED.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        AT.clear();
        HUNTED.clear();
    }
}
