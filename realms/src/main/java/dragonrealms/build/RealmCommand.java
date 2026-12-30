package dragonrealms.build;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dragonheroes.Race;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.List;

/** For operators: builds a place around oneself whatever the ground is like, and says which ones there are. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class RealmCommand {
    /** a place that is going up, some chunks at each tick */
    private record Work(ServerLevel level, Realm realm, Site site, ArrayDeque<ChunkPos> left) {
    }

    private static final ArrayDeque<Work> WORKS = new ArrayDeque<>();
    /** the family of plans that is built next, or null for what suits the ground */
    private static Design.@Nullable Family wanted;

    private RealmCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var build = Commands.literal("build");
        for (Kind kind : Kind.values()) {
            LiteralArgumentBuilder<CommandSourceStack> k = Commands.literal(kind.id());
            for (Race race : Race.values()) {
                LiteralArgumentBuilder<CommandSourceStack> r = Commands.literal(race.id()).executes(c -> build(c, kind, race, Faith.OLD));
                for (Faith faith : Faith.values()) r.then(Commands.literal(faith.id()).executes(c -> build(c, kind, race, faith)));
                k.then(r);
            }
            build.then(k);
        }
        var family = Commands.literal("family").then(Commands.literal("any").executes(c -> family(c, null)));
        for (Design.Family f : Design.Family.values()) family.then(Commands.literal(f.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> family(c, f)));
        event.getDispatcher().register(Commands.literal("reino").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(build).then(family).then(Commands.literal("grow").executes(RealmCommand::grow)).then(Commands.literal("list").executes(RealmCommand::list)).then(Commands.literal("check").executes(RealmCommand::check)).then(Commands.literal("signs").executes(RealmCommand::signs)).then(Commands.literal("spawn").executes(RealmCommand::spawn))
                .then(Commands.literal("gate").then(Commands.literal("open").executes(c -> gate(c, true))).then(Commands.literal("close").executes(c -> gate(c, false)))));
    }

    private static int family(CommandContext<CommandSourceStack> c, Design.@Nullable Family family) {
        wanted = family;
        c.getSource().sendSuccess(() -> Component.literal(family == null ? "any" : family.name().toLowerCase(java.util.Locale.ROOT)), false);
        return 1;
    }

    /** as if the place where one is had prospered */
    private static int grow(CommandContext<CommandSourceStack> c) {
        Realm realm = Realms.of(c.getSource().getLevel()).at(c.getSource().getPosition());
        boolean works = realm != null && Growth.prosper(c.getSource().getLevel(), realm);
        Guide guide = realm == null ? null : Guides.known(realm);
        c.getSource().sendSuccess(() -> Component.literal(works ? guide == null ? "?" : guide.halves + " half built" : "-"), false);
        return works ? 1 : 0;
    }

    private static int build(CommandContext<CommandSourceStack> c, Kind kind, Race race, Faith faith) {
        ServerLevel level = c.getSource().getLevel();
        BlockPos at = BlockPos.containing(c.getSource().getPosition());
        int r = (kind.radius + 60) / 16 + 1;
        // all of its chunks have to be there to know the ground
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) level.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
        Land.Ground ground = (x, z) -> {
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
            while (y > level.getMinY() && !Mason.ground(level.getBlockState(new BlockPos(x, y, z)))) y--;
            return y;
        };
        int sea = level.getSeaLevel();
        // rather a few steps away than on a cliff
        BlockPos good = Survey.seat(kind, race, ground, sea, at.getX(), at.getZ());
        BlockPos centre = good != null ? good : at.atY(Math.max(sea + 1, ground.at(at.getX(), at.getZ())));
        var biome = level.getBiome(centre);
        Realm realm = new Realm(kind, race, faith, centre, Design.choose(kind, race, ground, centre, sea, Design.soil(biome), Design.woods(biome), level.getRandom().nextLong(), wanted));
        long time = System.nanoTime();
        Site site = Sites.get(level, realm, sea, Guides.Drafts.of(level).keep(centre, ground));
        BoundingBox box = PlacePiece.box(kind, centre);
        ArrayDeque<ChunkPos> left = new ArrayDeque<>(ChunkPos.rangeClosed(ChunkPos.containing(new BlockPos(box.minX(), 0, box.minZ())), ChunkPos.containing(new BlockPos(box.maxX(), 0, box.maxZ())))
                .sorted(Comparator.comparingInt(p -> p.getChessboardDistance(ChunkPos.containing(centre)))).toList());
        WORKS.add(new Work(level, realm, site, left));
        c.getSource().sendSuccess(() -> Component.translatable("message.dragon_realms.building", realm.name(), site.houses, site.plan.spots.size(), (System.nanoTime() - time) / 1000000), true);
        return 1;
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        Work work = WORKS.peek();
        if (work == null || event.getLevel() != work.level) return;
        long until = System.nanoTime() + 60_000_000;
        while (!work.left.isEmpty() && System.nanoTime() < until) {
            ChunkPos p = work.left.poll();
            PlacePiece.place(work.level, work.site, work.realm.centre(), work.realm, new BoundingBox(p.getMinBlockX(), work.level.getMinY(), p.getMinBlockZ(), p.getMaxBlockX(), work.level.getMaxY(), p.getMaxBlockZ()), work.level.getRandom());
        }
        if (work.left.isEmpty()) WORKS.poll();
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        WORKS.clear();
        wanted = null;
        Sites.forget();
        Road.forget();
        Crowns.forget();
        Wilds.forget();
        Guides.forget();
    }

    private static int list(CommandContext<CommandSourceStack> c) {
        List<Realm> all = Realms.of(c.getSource().getLevel()).all();
        for (Realm realm : all) c.getSource().sendSuccess(() -> Component.literal(realm.name() + " - " + realm.kind().id() + " " + realm.race().id() + " " + realm.faith().id() + " " + realm.centre().toShortString() + (Places.fresh(realm.seed()) ? " " + Design.of(realm.seed()).family().name().toLowerCase(java.util.Locale.ROOT) : "")), false);
        if (all.isEmpty()) c.getSource().sendFailure(Component.translatable("message.dragon_realms.no_realms"));
        return all.size();
    }

    /** walks through the place where one is, and says how long the making of places takes */
    private static int check(CommandContext<CommandSourceStack> c) {
        ServerLevel level = c.getSource().getLevel();
        long drawn = Math.max(1, Sites.drawings.sum()), chunks = Math.max(1, Sites.chunks.sum());
        c.getSource().sendSuccess(() -> Component.literal(String.format("%d drawn, %.0f ms each; %d chunks, %.2f ms each", drawn, Sites.drawing.sum() / 1e6 / drawn, chunks, Sites.time.sum() / 1e6 / chunks)), false);
        Realm realm = Realms.of(level).at(c.getSource().getPosition());
        if (realm == null) {
            c.getSource().sendFailure(Component.translatable("message.dragon_realms.no_realms"));
            return 0;
        }
        var source = level.getChunkSource();
        Land.Ground draft = Guides.Drafts.of(level).ground(realm.centre());
        Site site = Sites.get(level, realm, source.getGenerator().getSeaLevel(), draft != null ? draft : new Relief(source.getGenerator(), source.randomState(), level));
        int r = (site.land.radius + 4) / 16 + 1;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) level.getChunk((realm.centre().getX() >> 4) + x, (realm.centre().getZ() >> 4) + z);
        List<String> wrong = SiteCheck.examine((x, y, z) -> level.getBlockState(new BlockPos(x, y, z)), site, realm.centre());
        long owned = site.plan.loot.keySet().stream().filter(p -> Property.owned(level, p.offset(realm.centre()))).count();
        c.getSource().sendSuccess(() -> Component.literal(realm.name() + ": " + site.houses + " houses, " + site.plan.spots.size() + " people, " + owned + " of " + site.plan.loot.size() + " containers owned, " + wrong.size() + " wrong"), false);
        for (String text : wrong.subList(0, Math.min(8, wrong.size()))) c.getSource().sendFailure(Component.literal(text));
        return wrong.size();
    }

    /** lets the world begin in the closest place that is known */
    private static int spawn(CommandContext<CommandSourceStack> c) {
        ServerLevel level = c.getSource().getServer().overworld();
        Vec3 from = c.getSource().getPosition();
        Realm realm = Realms.of(level).all().stream().filter(r -> r.race() != Race.TRITON).min(Comparator.comparingDouble(r -> Vec3.atCenterOf(r.centre()).distanceToSqr(from))).orElse(null);
        if (realm == null || c.getSource().getLevel() != level) {
            c.getSource().sendFailure(Component.translatable("message.dragon_realms.no_realms"));
            return 0;
        }
        Beginnings.move(realm);
        return 1;
    }

    /** puts up the signs that are missing where one is */
    private static int signs(CommandContext<CommandSourceStack> c) {
        Realm realm = Realms.of(c.getSource().getLevel()).at(c.getSource().getPosition());
        if (realm == null) {
            c.getSource().sendFailure(Component.translatable("message.dragon_realms.no_realms"));
            return 0;
        }
        if (Fitters.again(c.getSource().getLevel(), realm)) c.getSource().sendSuccess(() -> Component.translatable("message.dragon_realms.signs", realm.name()), true);
        else c.getSource().sendFailure(Component.translatable("message.dragon_realms.no_signs", realm.name()));
        return 1;
    }

    private static int gate(CommandContext<CommandSourceStack> c, boolean open) {
        Realm realm = Realms.of(c.getSource().getLevel()).at(c.getSource().getPosition());
        if (realm == null || !realm.kind().walled()) {
            c.getSource().sendFailure(Component.translatable("message.dragon_realms.no_realms"));
            return 0;
        }
        Gates.set(c.getSource().getLevel(), realm, open);
        return 1;
    }
}
