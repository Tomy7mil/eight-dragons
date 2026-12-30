package dragondeep.noise;

import com.mojang.serialization.Codec;
import dragondeep.Config;
import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.Visitor;
import dragondeep.block.BloomBlock;
import dragondeep.block.CalmBellBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The rule of the Echo: noise wakes things, silence protects. What counts as noise is what the game itself takes for a vibration, so that sneaking and wool help here as they do
 * beside a sculk sensor. Each player has a measure of their own, from 0 to 100; it goes down by itself.
 */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class Noise {
    public static final float FULL = 100, WARN = 62;
    /** what is forgotten each tick: ten seconds from full to nothing */
    private static final float FADES = 0.5F;
    /** ticks of silence before the place itself takes one for a part of it */
    public static final int STILL = 1200;

    /** How loud somebody is. */
    private static final class Ear {
        float level;
        int still, sent = -1, fresh = 200;
        /** inside a dungeon, where nobody else listens */
        boolean warned, hall;
        @Nullable
        Vec3 last;
    }

    /** The bells under which nothing counts. */
    private static final class Calm extends SavedData {
        private static final Codec<Calm> CODEC = BlockPos.CODEC.listOf().xmap(l -> {
            Calm c = new Calm();
            c.bells.addAll(l);
            return c;
        }, c -> List.copyOf(c.bells));
        private static final SavedDataType<Calm> TYPE = new SavedDataType<>(DragonDeep.id("calm"), Calm::new, CODEC, null);
        final Set<BlockPos> bells = new HashSet<>();
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.levelgen.structure.Structure> DUNGEONS = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE, net.minecraft.resources.Identifier.fromNamespaceAndPath("dragon_dungeons", "dungeons"));
    private static final Map<UUID, Ear> EARS = new HashMap<>();
    /** what each thing that happens is worth */
    private static final Map<Holder<GameEvent>, Float> WORTH = new HashMap<>();

    static {
        WORTH.put(GameEvent.STEP, 1.5F);
        WORTH.put(GameEvent.HIT_GROUND, 4F);
        WORTH.put(GameEvent.SPLASH, 5F);
        WORTH.put(GameEvent.SWIM, 1.5F);
        WORTH.put(GameEvent.ELYTRA_GLIDE, 1F);
        WORTH.put(GameEvent.BLOCK_DESTROY, 7F);
        WORTH.put(GameEvent.BLOCK_PLACE, 2.5F);
        WORTH.put(GameEvent.BLOCK_OPEN, 2F);
        WORTH.put(GameEvent.BLOCK_CLOSE, 2F);
        WORTH.put(GameEvent.CONTAINER_OPEN, 3F);
        WORTH.put(GameEvent.CONTAINER_CLOSE, 2F);
        WORTH.put(GameEvent.EAT, 2F);
        WORTH.put(GameEvent.DRINK, 2F);
        WORTH.put(GameEvent.ENTITY_DIE, 5F);
        WORTH.put(GameEvent.ENTITY_PLACE, 5F);
        WORTH.put(GameEvent.PROJECTILE_SHOOT, 4F);
        WORTH.put(GameEvent.PROJECTILE_LAND, 2F);
        WORTH.put(GameEvent.EXPLODE, 45F);
        WORTH.put(GameEvent.PRIME_FUSE, 12F);
        WORTH.put(GameEvent.INSTRUMENT_PLAY, 30F);
        WORTH.put(GameEvent.NOTE_BLOCK_PLAY, 10F);
        WORTH.put(GameEvent.LIGHTNING_STRIKE, 40F);
    }

    private Noise() {
    }

    // ---- what is asked

    public static float of(Player player) {
        Ear ear = EARS.get(player.getUUID());
        return ear == null ? 0 : ear.level;
    }

    /** Where the last noise of a player was. */
    public static Vec3 where(Player player) {
        Ear ear = EARS.get(player.getUUID());
        return ear == null || ear.last == null ? player.position() : ear.last;
    }

    /** From how far away somebody is heard: a step to the side for who is silent, half a hall for who shouts. */
    public static double carries(Player player) {
        return 6 + of(player) * 0.42;
    }

    /** Whether nobody has made any noise around a place. */
    public static boolean quiet(ServerLevel level, BlockPos pos) {
        for (ServerPlayer p : level.players()) if (!p.isSpectator() && of(p) > 22 && p.blockPosition().closerThan(pos, 14)) return false;
        return true;
    }

    public static boolean calm(ServerLevel level, BlockPos pos) {
        for (BlockPos bell : level.getDataStorage().computeIfAbsent(Calm.TYPE).bells) if (bell.closerThan(pos, CalmBellBlock.REACH + 0.5)) return true;
        return false;
    }

    public static void calm(ServerLevel level, BlockPos bell, boolean there) {
        Calm calm = level.getDataStorage().computeIfAbsent(Calm.TYPE);
        if (there ? calm.bells.add(bell.immutable()) : calm.bells.remove(bell)) calm.setDirty();
    }

    // ---- what is heard

    private static @Nullable ServerPlayer who(@Nullable Entity cause) {
        Entity e = cause instanceof Projectile p && p.getOwner() != null ? p.getOwner() : cause;
        if (e != null && !(e instanceof Player) && e.getFirstPassenger() instanceof Player rider) e = rider;
        return e instanceof ServerPlayer player ? player : null;
    }

    @SubscribeEvent
    public static void onEvent(VanillaGameEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !DragonDeep.here(level)) return;
        Float worth = WORTH.get(event.getVanillaEvent());
        if (worth == null) return;
        BlockState on = event.getContext().affectedState();
        if (on != null && on.is(BlockTags.DAMPENS_VIBRATIONS)) return;
        ServerPlayer player = who(event.getCause());
        if (player == null) return;
        // to be struck, and to be thrown by a blow, is no noise of one's own: silence has to help whoever is caught as well
        if (event.getVanillaEvent() == GameEvent.HIT_GROUND && player.tickCount - player.getLastHurtByMobTimestamp() < 30 && player.getLastHurtByMob() != null) return;
        boolean step = event.getVanillaEvent() == GameEvent.STEP;
        if (step && player.getVehicle() instanceof dragondeep.mob.Soft) return;
        make(player, event.getEventPosition(), step ? player.isSprinting() ? 5.2F : player.isPassenger() ? 3.4F : worth : worth);
    }

    /** Whoever strikes is heard. */
    @SubscribeEvent
    public static void onBlow(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player && event.getEntity().level() instanceof ServerLevel level && DragonDeep.here(level)) make(player, event.getEntity().position(), 3);
    }

    /** Somebody has made some noise at a place. */
    public static void make(ServerPlayer player, Vec3 at, float worth) {
        if (player.isSpectator() || player.isCreative() && !testing || worth <= 0) return;
        Ear ear = EARS.computeIfAbsent(player.getUUID(), _ -> new Ear());
        if (ear.fresh > 0 || ear.hall || dragondeep.magic.DeepSpells.quiet(player)) return;
        ear.level = Math.min(FULL + 15, ear.level + worth * Config.NOISE.get().floatValue() * dragondeep.item.Tuning.hush(player));
        ear.last = at;
        if (worth > 1) ear.still = 0;
        if (worth >= 2.5F) for (int i = 0; i < 6; i++) {
            BlockPos p = BlockPos.containing(at).offset(player.getRandom().nextInt(13) - 6, player.getRandom().nextInt(5) - 2, player.getRandom().nextInt(13) - 6);
            BlockState s = player.level().getBlockState(p);
            if (s.getBlock() instanceof BloomBlock && s.getValue(BloomBlock.OPEN)) BloomBlock.shut(player.level(), p, s);
        }
    }

    /** also players in creative mode are heard: only for trying things out */
    public static boolean testing;

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!DragonDeep.here(player.level())) {
            if (EARS.remove(player.getUUID()) != null) PacketDistributor.sendToPlayer(player, new Payloads.Loud((byte) -1));
            return;
        }
        Ear ear = EARS.computeIfAbsent(player.getUUID(), _ -> new Ear());
        if (ear.fresh > 0) ear.fresh--;
        if (player.tickCount % 40 == 3) ear.hall = player.level().structureManager().getStructureWithPieceAt(player.blockPosition(), DUNGEONS) != null;
        ear.level = Math.max(0, ear.level - FADES);
        ear.still++;
        if (player.tickCount % 5 == 0) {
            if (ear.level > 0 && player.tickCount % 10 == 0 && calm(player.level(), player.blockPosition())) ear.level = 0;
            int now = Math.round(Math.min(FULL, ear.level));
            if (now != ear.sent) {
                ear.sent = now;
                PacketDistributor.sendToPlayer(player, new Payloads.Loud((byte) now));
            }
        }
        // the lights around go out, the further the louder one is
        if (ear.level > 32 && player.tickCount % 16 == 0) Lamps.frighten(player.level(), where(player), 4 + (ear.level - 32) * 0.3, 0.9);
        if (ear.level < 30) ear.warned = false;
        if (ear.level >= WARN && !ear.warned) {
            ear.warned = true;
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), Content.HUSH.get(), SoundSource.AMBIENT, 0.9F, 1);
            player.sendOverlayMessage(Component.translatable("message.dragon_deep.noise.warn").withStyle(ChatFormatting.AQUA));
            if (Visitor.mark(player, "noise")) player.sendSystemMessage(Component.translatable("message.dragon_deep.noise.explain").withStyle(ChatFormatting.DARK_AQUA));
        }
        if (ear.level >= FULL) {
            ear.level = FULL * 0.7F;
            Listeners.wake(player, where(player));
        }
        if (ear.still == STILL) {
            // under a bell it is no merit
            if (ear.hall || calm(player.level(), player.blockPosition())) ear.still = STILL - 100;
            else Listeners.welcome(player);
        }
    }

    /** How long somebody has been silent. */
    public static int still(Player player) {
        Ear ear = EARS.get(player.getUUID());
        return ear == null ? 0 : ear.still;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        EARS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        EARS.clear();
        Listeners.clear();
        testing = false;
    }
}
