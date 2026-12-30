package dragondungeons.wild;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragondungeons.Config;
import dragondungeons.Content;
import dragondungeons.DragonDungeons;
import dragondungeons.mob.Creatures;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Now and then the moon rises red: nobody can sleep, the monsters are many and strong, and they carry more. Whoever holds out until dawn is paid for it. */
@EventBusSubscriber(modid = DragonDungeons.ID)
public final class RedMoon extends SavedData {
    private static final int DUSK = 12800, DAWN = 23200, FIRST_DAY = 5, REST = 6, ENOUGH = 8, CROWD = 14;
    private static final Codec<RedMoon> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.BOOL.fieldOf("up").forGetter(m -> m.up), Codec.LONG.fieldOf("last").forGetter(m -> m.last), Codec.LONG.fieldOf("asked").forGetter(m -> m.asked),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).fieldOf("kills").forGetter(m -> m.kills)).apply(i, RedMoon::new));
    private static final SavedDataType<RedMoon> TYPE = new SavedDataType<>(DragonDungeons.id("red_moon"), RedMoon::new, CODEC, null);
    private static final String TAG = DragonDungeons.ID + ".red_moon";

    /** For everybody in the overworld: the moon is red, or not any more. */
    public record Sky(boolean red) implements CustomPacketPayload {
        public static final Type<Sky> TYPE = new Type<>(DragonDungeons.id("red_moon"));
        static final StreamCodec<ByteBuf, Sky> CODEC = ByteBufCodecs.BOOL.map(Sky::new, Sky::red);

        @Override
        public Type<Sky> type() {
            return TYPE;
        }
    }

    /** What the client knows; {@link dragondungeons.mixin.SkyRendererMixin} paints it. */
    public static volatile boolean seen;

    private boolean up;
    /** day of the last one, and the last day that was asked about */
    private long last, asked;
    private final Map<UUID, Integer> kills = new HashMap<>();

    RedMoon() {
        this(false, -REST, -1, Map.of());
    }

    private RedMoon(boolean up, long last, long asked, Map<UUID, Integer> kills) {
        this.up = up;
        this.last = last;
        this.asked = asked;
        this.kills.putAll(kills);
    }

    static RedMoon of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static boolean isUp(Level level) {
        return level instanceof ServerLevel server && server.dimension() == Level.OVERWORLD && of(server).up;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(Sky.TYPE, Sky.CODEC, (sky, _) -> seen = sky.red);
    }

    // ---- when

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % 20 != 3) return;
        RedMoon moon = of(level);
        long clock = level.getDefaultClockTime(), day = Math.floorDiv(clock, 24000L);
        int hour = (int) Math.floorMod(clock, 24000L);
        boolean night = hour >= DUSK && hour < DAWN;
        if (moon.up) {
            if (!night || level.getDifficulty() == Difficulty.PEACEFUL) moon.set(level, false);
            else if (level.getGameTime() % 100 == 3) moon.crowd(level);
        } else if (night && hour < DUSK + 600 && moon.asked != day) {
            moon.asked = day;
            moon.setDirty();
            if (day >= FIRST_DAY && day - moon.last >= REST && level.getDifficulty() != Difficulty.PEACEFUL && !level.players().isEmpty() && level.getRandom().nextDouble() < Config.RED_MOON.get()) moon.set(level, true);
        }
    }

    /** For operators; it only lasts while it is night. */
    public static int command(ServerLevel level, boolean up) {
        of(level).set(level, up);
        return 1;
    }

    void set(ServerLevel level, boolean up) {
        this.up = up;
        if (up) {
            this.last = Math.floorDiv(level.getDefaultClockTime(), 24000L);
            this.kills.clear();
        }
        this.setDirty();
        for (ServerPlayer player : level.players()) {
            PacketDistributor.sendToPlayer(player, new Sky(up));
            if (up) {
                player.connection.send(new ClientboundSetTitlesAnimationPacket(15, 60, 25));
                player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("message." + DragonDungeons.ID + ".red_moon.sub").withColor(0xE8B0A8)));
                player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("message." + DragonDungeons.ID + ".red_moon").withColor(0xD02828)));
                level.playSound(null, player.blockPosition(), SoundEvent.createVariableRangeEvent(Identifier.parse("dragon_heroes:ui.nemesis")), SoundSource.AMBIENT, 0.8F, 0.8F);
            } else this.pay(player);
        }
        if (!up) this.kills.clear();
    }

    /** At dawn, for those who fought. */
    private void pay(ServerPlayer player) {
        int count = this.kills.getOrDefault(player.getUUID(), 0);
        if (count < ENOUGH || !player.isAlive()) {
            player.sendSystemMessage(Component.translatable("message." + DragonDungeons.ID + ".red_moon.over").withColor(0xE8B0A8));
            return;
        }
        player.sendSystemMessage(Component.translatable("message." + DragonDungeons.ID + ".red_moon.paid", count).withColor(0xFFC24C));
        player.giveExperiencePoints(40 + count * 6);
        give(player, new ItemStack(BuiltInRegistries.ITEM.getValue(DragonDungeons.id(count >= 30 ? "epic_casket" : "rare_casket"))));
        give(player, new ItemStack(Content.SHARD.get(), Math.min(12, count / 4)));
        Wild.award(player, "red_moon");
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
    }

    // ---- what comes

    private void crowd(ServerLevel level) {
        if (!level.getGameRules().get(GameRules.SPAWN_MOBS)) return;
        RandomSource random = level.getRandom();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative() || !level.canSeeSky(player.blockPosition().above())) continue;
            // towns look after themselves
            if (!level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(40), m -> BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getNamespace().equals("dragon_realms") && !(m instanceof Enemy)).isEmpty()) continue;
            if (level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48), m -> m instanceof Enemy).size() >= CROWD) continue;
            for (int i = 0; i < 2; i++) for (int tries = 0; tries < 8; tries++) {
                double angle = random.nextDouble() * Math.PI * 2, far = 22 + random.nextDouble() * 18;
                BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(player.getX() + Math.cos(angle) * far, 0, player.getZ() + Math.sin(angle) * far));
                if (!level.isLoaded(at) || !level.getFluidState(at.below()).isEmpty()) continue;
                EntityType<? extends Mob> type = random.nextInt(5) > 0 ? List.of(net.minecraft.world.entity.EntityTypes.ZOMBIE, net.minecraft.world.entity.EntityTypes.SKELETON, net.minecraft.world.entity.EntityTypes.SPIDER, net.minecraft.world.entity.EntityTypes.HUSK, net.minecraft.world.entity.EntityTypes.WITCH).get(Math.min(4, random.nextInt(9) / 2)) : List.of(Creatures.GHOUL.get(), Creatures.BONE_GUARD.get(), Creatures.NECROMANCER.get()).get(random.nextInt(3));
                if (!SpawnPlacements.checkSpawnRules(type, level, EntitySpawnReason.EVENT, at, random)) continue;
                Mob mob = type.spawn(level, at, EntitySpawnReason.EVENT);
                if (mob != null) {
                    redden(mob, random);
                    mob.setTarget(player);
                }
                break;
            }
        }
    }

    private static void redden(Mob mob, RandomSource random) {
        if (mob.entityTags().contains(TAG)) return;
        mob.addTag(TAG);
        Wild.strengthen(mob, 0.3 + random.nextDouble() * 0.4, 0.2);
    }

    @SubscribeEvent
    public static void onSpawn(FinalizeSpawnEvent event) {
        if (event.getSpawnType() == EntitySpawnReason.NATURAL && event.getEntity() instanceof Enemy && event.getLevel().getLevel() instanceof ServerLevel level && isUp(level) && event.getEntity().getMaxHealth() < 100) {
            Mob mob = event.getEntity();
            RandomSource random = level.getRandom();
            level.getServer().schedule(new net.minecraft.server.TickTask(level.getServer().getTickCount(), () -> {
                if (mob.isAlive()) redden(mob, random);
            }));
        }
    }

    // ---- what it is good for

    @SubscribeEvent
    public static void onExperience(LivingExperienceDropEvent event) {
        if (event.getEntity().entityTags().contains(TAG)) event.setDroppedExperience(event.getDroppedExperience() * 2);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (!dead.entityTags().contains(TAG) || !(event.getSource().getEntity() instanceof ServerPlayer player) || !(dead.level() instanceof ServerLevel level)) return;
        RedMoon moon = of(level);
        if (moon.up) {
            int count = moon.kills.merge(player.getUUID(), 1, Integer::sum);
            moon.setDirty();
            player.sendOverlayMessage(Component.translatable("message." + DragonDungeons.ID + ".red_moon.count", count).withColor(0xE86858));
        }
        float chance = level.getRandom().nextFloat();
        ItemStack extra = chance < 0.10F ? new ItemStack(Content.SHARD.get()) : chance < 0.115F ? new ItemStack(Content.MAPS.get(0).get()) : chance < 0.12F ? new ItemStack(BuiltInRegistries.ITEM.getValue(DragonDungeons.id("rare_casket"))) : ItemStack.EMPTY;
        if (!extra.isEmpty()) event.getDrops().add(new ItemEntity(level, dead.getX(), dead.getY(0.5), dead.getZ(), extra));
    }

    @SubscribeEvent
    public static void onSleep(CanPlayerSleepEvent event) {
        if (isUp(event.getLevel())) event.setProblem(new Player.BedSleepingProblem(Component.translatable("message." + DragonDungeons.ID + ".red_moon.sleep")));
    }

    // ---- who gets to know

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        tell(event.getEntity());
    }

    @SubscribeEvent
    public static void onTravel(PlayerEvent.PlayerChangedDimensionEvent event) {
        tell(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        tell(event.getEntity());
    }

    private static void tell(Player player) {
        if (player instanceof ServerPlayer server) PacketDistributor.sendToPlayer(server, new Sky(isUp(server.level())));
    }
}
