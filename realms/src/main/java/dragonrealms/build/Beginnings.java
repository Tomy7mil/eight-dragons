package dragonrealms.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonheroes.Race;
import dragonrealms.DragonRealms;
import dragonrealms.people.Person;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Where a life begins: every new world has its spawn in the square of the closest village, town or city, and whoever comes into it
 * for the first time is welcome there. Worlds that exist already keep their spawn unless an operator says something else.
 */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Beginnings {
    /** how far it looks, in blocks, and how long, in milliseconds */
    private static final int REACH = 3200, PATIENCE = 6000;
    /** for so many days, and thought of so well */
    private static final int DAYS = 10, REGARD = 25;

    /** The place where people begin. In the overworld of worlds that have one. */
    static final class Cradle extends SavedData {
        private static final Codec<Cradle> CODEC = RecordCodecBuilder.create(i -> i.group(Realm.CODEC.optionalFieldOf("realm").forGetter(c -> Optional.ofNullable(c.realm)), BlockPos.CODEC.listOf().fieldOf("stands").forGetter(c -> c.stands),
                BlockPos.CODEC.optionalFieldOf("rest").forGetter(c -> Optional.ofNullable(c.rest)), BlockPos.CODEC.optionalFieldOf("away").forGetter(c -> Optional.ofNullable(c.away)), UUIDUtil.CODEC.listOf().fieldOf("welcomed").forGetter(c -> List.copyOf(c.welcomed)),
                Codec.BOOL.optionalFieldOf("chest", false).forGetter(c -> c.chest)).apply(i, Cradle::new));
        static final SavedDataType<Cradle> TYPE = new SavedDataType<>(DragonRealms.id("cradle"), Cradle::new, CODEC, null);

        @Nullable
        Realm realm;
        /** where one can stand in its square; where one wakes up again without a bed; and where those do who are not liked there */
        List<BlockPos> stands = List.of();
        @Nullable
        BlockPos rest, away;
        final Set<UUID> welcomed = new HashSet<>();
        /** the chest of the beginning is still to come */
        boolean chest;

        Cradle() {
        }

        private Cradle(Optional<Realm> realm, List<BlockPos> stands, Optional<BlockPos> rest, Optional<BlockPos> away, List<UUID> welcomed, boolean chest) {
            this.realm = realm.orElse(null);
            this.stands = stands;
            this.rest = rest.orElse(null);
            this.away = away.orElse(null);
            this.welcomed.addAll(welcomed);
            this.chest = chest;
        }

        void lie(Realm realm, Guide guide) {
            BlockPos c = realm.centre();
            this.realm = realm;
            this.stands = guide.stands.stream().map(p -> p.offset(c)).toList();
            this.rest = guide.rest == null ? null : guide.rest.offset(c);
            this.away = realm.kind().walled() ? Gates.outside(realm) : guide.away == null ? null : guide.away.offset(c);
            this.setDirty();
        }
    }

    /** players who have just come, and for how many seconds somebody may still greet them */
    private static final Map<UUID, Integer> NEW = new HashMap<>();
    /** a place that is to be the spawn as soon as its drawing is there, and for how many seconds to wait */
    @Nullable
    private static Realm wanted;
    private static int patience;

    private Beginnings() {
    }

    @Nullable
    private static Cradle cradle(ServerLevel overworld) {
        Cradle cradle = overworld.getDataStorage().get(Cradle.TYPE);
        return cradle == null || cradle.realm == null || cradle.stands.isEmpty() ? null : cradle;
    }

    // ---- a new world

    @SubscribeEvent
    public static void onSpawn(LevelEvent.CreateSpawnPosition event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        var options = level.getServer().getWorldGenSettings().options();
        if (!options.generateStructures()) return;
        long time = System.nanoTime();
        try {
            Realm realm = search(level);
            if (realm == null) {
                LoggerFactory.getLogger("Dragon Realms").info("No place to begin was found in {} ms: the world gets the spawn of the game", (System.nanoTime() - time) / 1000000);
                return;
            }
            var generator = level.getChunkSource().getGenerator();
            Guide guide = Guides.now(level, realm);
            if (guide.stands.isEmpty()) {
                LoggerFactory.getLogger("Dragon Realms").warn("Nobody can stand in the squares of {} {}: the world gets the spawn of the game", realm.name(), realm);
                return;
            }
            Cradle cradle = level.getDataStorage().computeIfAbsent(Cradle.TYPE);
            cradle.lie(realm, guide);
            Realms.of(level).meet(realm);
            cradle.chest = options.generateBonusChest();
            event.getSettings().setSpawn(LevelData.RespawnData.of(level.dimension(), cradle.stands.getFirst(), 0, 0));
            // nobody appears on a roof
            level.getGameRules().set(GameRules.RESPAWN_RADIUS, 1, level.getServer());
            event.setCanceled(true);
            LoggerFactory.getLogger("Dragon Realms").info("This world begins in {} ({} {} {}), found in {} ms", realm.name(), realm.kind().id(), realm.race().id(), realm.centre().toShortString(), (System.nanoTime() - time) / 1000000);
        } catch (RuntimeException e) {
            LoggerFactory.getLogger("Dragon Realms").error("No place to begin was found; the world gets the spawn of the game", e);
        }
    }

    /** The closest place where one would like to wake up. It asks the generator itself, so what it finds is what will stand there. */
    @Nullable
    private static Realm search(ServerLevel level) {
        record Try(ChunkPos chunk, double far) {
        }
        var state = level.getChunkSource().getGeneratorState();
        ChunkPos origin = level.getChunkSource().getGenerator().getOrigin(state.randomState());
        List<Try> tries = new ArrayList<>();
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (!(set.value().placement() instanceof RandomSpreadStructurePlacement spread) || !(set.value().structures().getFirst().structure().value() instanceof PlaceStructure place)) continue;
            // rather a village than a city, and rather a great one than a small one
            double weight = switch (place.kind()) {
                case TOWN -> 0.8;
                case BIG_HAMLET -> 0.85;
                case INN -> 1.6;
                case HAMLET -> 1;
                case CITY -> 1.35;
                case KINGDOM -> 1.6;
            };
            int cells = REACH / 16 / spread.spacing() + 1;
            for (int x = -cells; x <= cells; x++) for (int z = -cells; z <= cells; z++) {
                ChunkPos chunk = spread.getPotentialStructureChunk(state.getLevelSeed(), origin.x() + x * spread.spacing(), origin.z() + z * spread.spacing());
                double far = Math.hypot(chunk.x() - origin.x(), chunk.z() - origin.z()) * 16;
                if (far <= REACH) tries.add(new Try(chunk, far * weight));
            }
        }
        tries.sort(Comparator.comparingDouble(Try::far));
        long until = System.nanoTime() + PATIENCE * 1000000L;
        Realm second = null;
        for (Try t : tries) {
            // a slow computer gets more time as long as nothing at all has been found
            long now = System.nanoTime();
            if (now > until && (second != null || now > until + PATIENCE * 1500000L)) break;
            ChunkAccess chunk = level.getChunk(t.chunk.x(), t.chunk.z(), ChunkStatus.STRUCTURE_STARTS);
            for (var start : chunk.getAllStarts().entrySet()) {
                if (!(start.getKey() instanceof PlaceStructure)) continue;
                Realm realm = realm(start.getValue());
                if (realm == null || realm.race() == Race.TRITON) continue;
                if (realm.faith() != Faith.SATANIC) return realm;
                if (second == null) second = realm;
            }
            if (second != null && t.far > 1400) return second;
        }
        return second;
    }

    @Nullable
    static Realm realm(StructureStart start) {
        return start.getPieces().stream().filter(p -> p instanceof PlacePiece).map(p -> ((PlacePiece) p).realm).findFirst().orElse(null);
    }

    // ---- an old one

    /** Lets the world begin in a place that is known, as soon as its drawing is at hand. */
    static void move(Realm realm) {
        wanted = realm;
        patience = 30;
    }

    private static void moved(ServerLevel level) {
        if (wanted == null) return;
        Guide guide = Guides.of(level, wanted);
        if (guide == null && patience-- > 0) return;
        Realm realm = wanted;
        wanted = null;
        if (guide == null || guide.stands.isEmpty()) {
            level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.dragon_realms.no_spawn", realm.name()).withStyle(ChatFormatting.RED), false);
            return;
        }
        Cradle cradle = level.getDataStorage().computeIfAbsent(Cradle.TYPE);
        cradle.lie(realm, guide);
        level.setRespawnData(LevelData.RespawnData.of(level.dimension(), cradle.stands.getFirst(), 0, 0));
        level.getGameRules().set(GameRules.RESPAWN_RADIUS, 1, level.getServer());
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.dragon_realms.spawn", realm.name()), false);
    }

    // ---- whoever comes

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = player.level().getServer().overworld();
        Cradle cradle = cradle(level);
        if (cradle == null || !cradle.welcomed.add(player.getUUID())) return;
        cradle.setDirty();
        // somebody who has lived here for long is no newcomer
        if (player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) > 100) return;
        BlockPos at = null;
        for (int i = 0; i < cradle.stands.size() && at == null; i++) {
            BlockPos p = cradle.stands.get((cradle.welcomed.size() - 1 + i) % cradle.stands.size());
            if (safe(level, p)) at = p;
        }
        if (at != null) {
            BlockPos c = cradle.realm.centre();
            float turn = (float) Math.toDegrees(Math.atan2(-(c.getX() - at.getX()), c.getZ() - at.getZ()));
            player.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), turn, 0, true);
        }
        Realms realms = Realms.of(level);
        Realms.Standing now = realms.standing(cradle.realm, player);
        realms.set(cradle.realm, player, now.withRegard(Math.max(now.regard(), REGARD)).withLeave(Math.max(now.leave(), level.getGameTime() + DAYS * 24000L)));
        player.sendSystemMessage(Component.translatable("message.dragon_realms.begin", Component.literal(cradle.realm.name()).withStyle(ChatFormatting.GOLD)));
        if (cradle.realm.kind().walled()) player.sendSystemMessage(Component.translatable("message.dragon_realms.begin.leave", DAYS));
        player.sendSystemMessage(Component.translatable("message.dragon_realms.begin.map", Component.keybind("key.dragon_realms.map").withStyle(ChatFormatting.GOLD)));
        NEW.put(player.getUUID(), 180);
        if (cradle.chest) chest(level, cradle, at);
    }

    /** the chest that one may ask for when a world is made */
    private static void chest(ServerLevel level, Cradle cradle, @Nullable BlockPos taken) {
        cradle.chest = false;
        for (int i = cradle.stands.size() - 1; i > 0; i--) {
            BlockPos p = cradle.stands.get(i);
            if (!safe(level, p) || p.equals(taken)) continue;
            level.setBlockAndUpdate(p, Blocks.CHEST.defaultBlockState());
            RandomizableContainer.setBlockEntityLootTable(level, level.getRandom(), p, BuiltInLootTables.SPAWN_BONUS_CHEST);
            for (Direction f : Kit.SIDES) if (level.getBlockState(p.relative(f)).isAir() && level.getBlockState(p.relative(f).below()).isFaceSturdy(level, p.relative(f).below(), Direction.UP)) level.setBlockAndUpdate(p.relative(f), Blocks.TORCH.defaultBlockState());
            return;
        }
    }

    private static boolean safe(ServerLevel level, BlockPos p) {
        return level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                && level.getFluidState(p).isEmpty();
    }

    /** Without a bed of one's own one wakes up in the tavern, or in the temple if there is none. */
    @SubscribeEvent
    public static void onRespawn(PlayerRespawnPositionEvent event) {
        if (event.isFromEndFight()) return;
        ServerPlayer player = event.getEntity();
        if (player.getRespawnConfig() != null && !event.getOriginalTeleportTransition().missingRespawnBlock()) return;
        ServerLevel level = player.level().getServer().overworld();
        Cradle cradle = cradle(level);
        if (cradle == null || event.getTeleportTransition().newLevel() != level) return;
        Realms realms = Realms.of(level);
        Realms.Standing now = realms.standing(cradle.realm, player);
        boolean liked = now.regard() > -30 && now.bounty() == 0;
        BlockPos at = liked ? cradle.rest : cradle.away;
        if (at != null && !liked) at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
        if (at == null || !safe(level, at)) {
            at = null;
            for (BlockPos p : cradle.stands) if (at == null && safe(level, p)) at = p;
            if (at == null) return;
        }
        TeleportTransition old = event.getTeleportTransition();
        event.setTeleportTransition(new TeleportTransition(level, Vec3.atBottomCenterOf(at), Vec3.ZERO, old.yRot(), 0, old.missingRespawnBlock(), false, Set.of(), old.postTeleportTransition()));
        // nobody is thrown out of the city for having been carried into it
        if (liked && cradle.realm.kind().walled() && now.leave() < level.getGameTime() + 24000) realms.set(cradle.realm, player, now.withLeave(level.getGameTime() + 24000));
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 3) return;
        moved(event.getServer().overworld());
        NEW.entrySet().removeIf(entry -> {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            entry.setValue(entry.getValue() - 1);
            if (player == null || entry.getValue() <= 0) return true;
            // give them time to look around, and the people time to come
            if (player.tickCount < 100) return false;
            LivingEntity best = null;
            for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(12, 4, 12), e -> e instanceof Person))
                if (((Person) e).awake() && ((Person) e).sees(player) && (best == null || e.distanceToSqr(player) < best.distanceToSqr(player))) best = e;
            if (best == null) return false;
            if (best instanceof Mob mob) mob.getLookControl().setLookAt(player, 60, 60);
            ((Person) best).say("message.dragon_realms.begin.say." + (1 + player.getRandom().nextInt(4)));
            return true;
        });
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        NEW.clear();
        wanted = null;
    }
}
