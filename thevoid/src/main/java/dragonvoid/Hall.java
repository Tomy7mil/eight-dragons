package dragonvoid;

import dragonvoid.mob.Shade;
import dragonvoid.mob.TheVoid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Who is there and what comes next: words in the dark, the one who wrote them, and how it ends. One fight at a time; whoever comes later comes into the same one. */
@EventBusSubscriber(modid = DragonVoid.ID)
public final class Hall {
    private enum Stage {
        EMPTY, WORDS, FIGHT, FALLING, OVER
    }

    /** blocks that somebody has put down: they do not stay */
    private record Put(long until, UUID by, ItemStack back) {
    }

    private static final int LINES = 3, EACH = 64, FIRST = 30, ALONE = 60;
    private static Stage stage = Stage.EMPTY;
    private static int time, building = -1, gone;
    private static boolean broken;
    /** the one that is there now. Held here, because when nobody is left the place is not looked after any more and nobody would find it */
    private static @Nullable TheVoid now;
    private static final Map<BlockPos, Put> PUT = new HashMap<>();
    /** who sees the end now, and until when nothing may happen to them */
    private static final Map<UUID, Long> RESTING = new HashMap<>();

    private Hall() {
    }

    // ---- the place

    static void prepare(ServerLevel level) {
        if (building < 0 && !Place.stands(level)) building = 0;
    }

    private static void finish(ServerLevel level) {
        prepare(level);
        while (building >= 0) if (Place.build(level, building++)) building = -1;
    }

    private static List<ServerPlayer> here(ServerLevel level) {
        return level.getPlayers(p -> p.isAlive() && !p.isSpectator());
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 == 0) for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) Omens.tick(p);
        ServerLevel level = server.getLevel(DragonVoid.VOID);
        if (level == null) return;
        if (building >= 0 && Place.build(level, building++)) building = -1;
        List<ServerPlayer> all = here(level);
        if (all.isEmpty() && stage == Stage.EMPTY) return;
        time++;
        if (!PUT.isEmpty()) dissolve(level, false);
        for (ServerPlayer p : all) if (p.getY() < Place.Y - 22) fish(level, p);
        if (time % 20 == 0) for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(-120, -64, -120, 120, Place.Y - 22, 120), e -> !(e instanceof ServerPlayer))) e.teleportTo(0.5, Place.Y + 1, 12.5);
        switch (stage) {
            case EMPTY -> {
                finish(level);
                if (broken) {
                    Place.mend(level);
                    broken = false;
                }
                begin(Stage.WORDS);
            }
            case WORDS -> {
                if (all.isEmpty()) {
                    empty(level);
                    return;
                }
                if (time == 5) for (ServerPlayer p : all) PacketDistributor.sendToPlayer(p, new Net.Gloom(1));
                if (time == FIRST) {
                    boolean again = all.stream().allMatch(p -> Fate.of(p).falls() > 0 || Fate.of(p).won() > 0);
                    for (ServerPlayer p : all) PacketDistributor.sendToPlayer(p, again ? Net.Words.of(EACH, "again") : Net.Words.of(EACH, "wake0", "wake1", "wake2"));
                    if (again) time += EACH * (LINES - 1);
                }
                if (time == FIRST + EACH * LINES + 10) {
                    wake(level);
                    begin(Stage.FIGHT);
                }
            }
            case FIGHT -> {
                TheVoid it = it(level);
                if (all.isEmpty()) {
                    if (gone == 0 && it != null) it.unseen();
                    if (++gone > ALONE) empty(level);
                    return;
                }
                gone = 0;
                if (time == 108) for (ServerPlayer p : all) PacketDistributor.sendToPlayer(p, Net.Words.of(70, "name"));
                if (it == null && time > 40) begin(Stage.WORDS);
            }
            case FALLING -> {
                if (it(level) == null && time > 400) empty(level);
            }
            case OVER -> {
                if (time == 45) for (ServerPlayer p : List.copyOf(level.players())) Passage.back(p, false);
                if (time > 60) empty(level);
            }
        }
    }

    private static void begin(Stage next) {
        stage = next;
        time = 0;
        gone = 0;
    }

    private static @Nullable TheVoid it(ServerLevel level) {
        return now == null || now.isRemoved() || now.level() != level ? null : now;
    }

    private static void wake(ServerLevel level) {
        TheVoid it = Content.THE_VOID.get().create(level, EntitySpawnReason.EVENT);
        if (it == null) return;
        it.snapTo(Place.MIDDLE.x, Place.MIDDLE.y, Place.MIDDLE.z, 0, 0);
        it.settle(BlockPos.containing(Place.MIDDLE));
        level.addFreshEntity(it);
        now = it;
        it.awaken();
    }

    /** Nobody is left: as if nothing had been. */
    private static void empty(ServerLevel level) {
        if (now != null) now.discard();
        now = null;
        level.getEntitiesOfClass(LivingEntity.class, new AABB(-110, -64, -110, 110, 200, 110), e -> e instanceof TheVoid || e instanceof Shade).forEach(e -> e.discard());
        dissolve(level, true);
        broken = true;
        begin(Stage.EMPTY);
    }

    // ---- the end

    public static void falls(ServerLevel level, TheVoid it) {
        if (!DragonVoid.here(level)) return;
        begin(Stage.FALLING);
        for (Shade s : level.getEntitiesOfClass(Shade.class, it.getBoundingBox().inflate(100))) s.discard();
        for (ServerPlayer p : level.players()) {
            PacketDistributor.sendToPlayer(p, Net.Words.of(56, "falls0", "falls1", "falls2"));
            RESTING.put(p.getUUID(), level.getGameTime() + 400);
        }
    }

    public static void fallen(ServerLevel level, Set<UUID> fighters) {
        List<ServerPlayer> all = List.copyOf(level.players());
        List<net.minecraft.network.chat.Component> heroes = new ArrayList<>();
        for (ServerPlayer p : all) heroes.add(p.getDisplayName());
        for (ServerPlayer p : all) {
            boolean first = Fate.of(p).won() == 0;
            Fate.set(p, Fate.of(p).closed());
            RESTING.put(p.getUUID(), level.getGameTime() + 4800);
            if (first || p.getRandom().nextInt(4) == 0) give(p, new ItemStack(Content.STAR.get()));
            for (ItemStack more : Spoils.of(p, first)) give(p, more);
            p.giveExperiencePoints(3000);
            var deed = level.getServer().getAdvancements().get(DragonVoid.id("end"));
            if (deed != null) p.getAdvancements().award(deed, "done");
            PacketDistributor.sendToPlayer(p, tale(p, heroes));
        }
        dawn(level.getServer());
        begin(Stage.OVER);
    }

    private static void give(ServerPlayer p, ItemStack stack) {
        if (p.addItem(stack) && stack.isEmpty()) return;
        ItemEntity item = p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        if (item != null) item.setUnlimitedLifetime();
    }

    static Net.Finale tale(ServerPlayer p, List<net.minecraft.network.chat.Component> heroes) {
        var stats = p.getStats();
        var kills = dragonheroes.Chronicle.of(p).kills();
        int gods = kills.entrySet().stream().filter(e -> e.getKey().startsWith("boss.")).mapToInt(Map.Entry::getValue).sum(), dragons = kills.entrySet().stream().filter(e -> e.getKey().startsWith("dragon.")).mapToInt(Map.Entry::getValue).sum();
        int walked = 0;
        for (var way : List.of(Stats.WALK_ONE_CM, Stats.SPRINT_ONE_CM, Stats.CROUCH_ONE_CM, Stats.SWIM_ONE_CM)) walked += stats.getValue(Stats.CUSTOM.get(way)) / 100;
        return new Net.Finale((int) (p.level().getServer().overworld().getGameTime() / 24000), heroes, dragonrealms.bond.Kinsfolk.friends(p), dragonrealms.bond.Kinsfolk.family(p),
                List.of(stats.getValue(Stats.CUSTOM.get(Stats.MOB_KILLS)), dragons, gods, walked, stats.getValue(Stats.CUSTOM.get(Stats.DEATHS)), Fate.of(p).falls()));
    }

    /** It is morning when they come back, whatever it was before. */
    private static void dawn(MinecraftServer server) {
        long now = server.overworld().getOverworldClockTime() % 24000;
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "time add " + (24000 - now + 23200) % 24000);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "weather clear 12000");
    }

    /** What can be tried out, for whoever writes the command. */
    static List<String> attacks(ServerLevel level) {
        TheVoid it = level == null ? null : it(level);
        return it == null ? List.of() : it.attacks();
    }

    /** Lets it do something now, for trying it out. */
    static boolean force(ServerLevel level, String what) {
        TheVoid it = it(level);
        return it != null && it.force(what);
    }

    static void seen(ServerPlayer p) {
        RESTING.computeIfPresent(p.getUUID(), (_, _) -> p.level().getGameTime() + 60);
    }

    // ---- who falls

    /** Down there is nothing. It costs, but nobody dies of it. */
    private static void fish(ServerLevel level, ServerPlayer p) {
        Vec3 out = p.position().multiply(1, 0, 1), to = out.length() < 1 ? new Vec3(0, 0, 14) : out.normalize().scale(16);
        p.teleportTo(to.x, Place.Y + 1.2, to.z);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        p.setHealth(Math.max(1, p.getHealth() - p.getMaxHealth() * 0.2F));
        p.level().playSound(null, p, Content.STRIKE.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1, 1.4F);
        p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.dragon_void.edge").withColor(0xE05048));
    }

    /** Nobody dies in there. Called before anybody notes down a death: runes, graves, heirs and the chronicle never hear of it. */
    static void mercy(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !DragonVoid.here(p.level()) || Config.DEADLY.get() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && p.getY() > Place.Y - 60) return;
        event.setCanceled(true);
        p.setHealth(p.getMaxHealth() * 0.4F);
        p.clearFire();
        p.removeAllEffects();
        p.getFoodData().setFoodLevel(Math.max(12, p.getFoodData().getFoodLevel()));
        PacketDistributor.sendToPlayer(p, new Net.Taken(4));
        p.level().getServer().execute(() -> Passage.back(p, true));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (RESTING.isEmpty() || !(event.getEntity() instanceof ServerPlayer p) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Long until = RESTING.get(p.getUUID());
        if (until == null) return;
        if (until < p.level().getGameTime()) RESTING.remove(p.getUUID());
        else event.setCanceled(true);
    }

    // ---- nothing is built there

    @SubscribeEvent
    public static void onPlace(net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !DragonVoid.here(p.level()) || p.isCreative()) return;
        PUT.put(event.getPos().immutable(), new Put(p.level().getGameTime() + 100, p.getUUID(), new ItemStack(event.getPlacedBlock().getBlock().asItem())));
        p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.dragon_void.place").withColor(0xE05048));
    }

    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
        if (event.getPlayer() instanceof ServerPlayer p && DragonVoid.here(p.level()) && !p.isCreative()) event.setCanceled(true);
    }

    /** What was put down goes back to whom it belongs. */
    private static void dissolve(ServerLevel level, boolean all) {
        for (var e : List.copyOf(PUT.entrySet())) {
            if (!all && e.getValue().until > level.getGameTime()) continue;
            PUT.remove(e.getKey());
            if (level.getBlockState(e.getKey()).getBlock().asItem() != e.getValue().back.getItem()) continue;
            level.setBlockAndUpdate(e.getKey(), Blocks.AIR.defaultBlockState());
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(e.getValue().by);
            if (p != null) give(p, e.getValue().back.copy());
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        stage = Stage.EMPTY;
        now = null;
        building = -1;
        broken = true;
        PUT.clear();
        RESTING.clear();
    }
}
