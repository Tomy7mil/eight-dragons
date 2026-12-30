package dragonrealms.bond;

import dragonheroes.Chimes;
import dragonheroes.Content;
import dragonheroes.Growth;
import dragonheroes.Hero;
import dragonheroes.Runes;
import dragonheroes.Vocation;
import dragonrealms.people.Folks;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * In a hardcore world, whoever dies for good and has a grown child may go on as that child. The game itself is not touched: the player
 * becomes a spectator, as always, and only then is asked; whoever says yes gets a body again, where the child was.
 */
final class Heirs {
    private static final EquipmentSlot[] ARMOUR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** who has been asked since they came in */
    private static final Set<UUID> ASKED = new HashSet<>();

    private Heirs() {
    }

    static void clear() {
        ASKED.clear();
    }

    /** The grown child that comes after a player: the one who has come furthest, and only if there is no other one somebody who goes with another player. */
    @Nullable
    static Soul heir(Bonds bonds, UUID player) {
        Soul best = null;
        int most = -1;
        for (Soul s : bonds.souls()) if (s.life != Soul.Life.DEAD && s.birth != null && s.birth.grown() && s.birth.parents.contains(player)) {
            int worth = s.level + (s.life == Soul.Life.BAND && !player.equals(s.owner) ? 0 : 1000);
            if (worth <= most) continue;
            most = worth;
            best = s;
        }
        return best;
    }

    static void fell(ServerPlayer player) {
        if (player.level().getServer().isHardcore()) Kinship.fell(player);
        if (!player.level().getServer().isHardcore() || !BondConfig.HEIRS.get()) return;
        Bonds bonds = Bonds.of(player);
        Soul heir = heir(bonds, player.getUUID());
        if (heir == null) return;
        bonds.fallen.add(player.getUUID());
        bonds.setDirty();
        ASKED.remove(player.getUUID());
        PacketDistributor.sendToPlayer(player, new BondNet.Hope(heir.name()));
    }

    static void left(ServerPlayer player) {
        ASKED.remove(player.getUUID());
    }

    static void tick(MinecraftServer server) {
        Bonds bonds = Bonds.of(server);
        if (bonds.fallen.isEmpty()) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            if (!bonds.fallen.contains(id) || !player.isAlive() || player.tickCount < 40) continue;
            // somebody has brought them back by other means
            if (!player.isSpectator()) {
                bonds.fallen.remove(id);
                bonds.setDirty();
                continue;
            }
            Soul heir = heir(bonds, id);
            if (heir == null || !ASKED.add(id)) continue;
            Vows.ask(player, "heir", Words.text("heir.ask", heir.title(), heir.guise.title()), (p, yes) -> {
                if (yes) go(p);
                else p.sendSystemMessage(Words.text("heir.later").withColor(0xE9D8B0));
            });
        }
    }

    private static Vocation calling(Job job) {
        return switch (job) {
            case GUARD -> Vocation.WARRIOR;
            case MAGE, PRIEST -> Vocation.MAGE;
            case HUNTER -> Vocation.ARCHER;
            case SMITH -> Vocation.SMITH;
            case MINER -> Vocation.MINER;
            case COOK, FARMER -> Vocation.COOK;
            case TAMER -> Vocation.TAMER;
            default -> Vocation.WANDERER;
        };
    }

    private static void go(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        Bonds bonds = Bonds.of(server);
        UUID id = player.getUUID();
        Soul heir = heir(bonds, id);
        if (heir == null || !player.isSpectator() || !bonds.fallen.remove(id)) return;
        // where the child is now, or else at home, or where the player began
        ServerLevel level = null;
        Vec3 at = null;
        if (heir.body != null && !heir.body.entity().isRemoved() && heir.body.entity().level() instanceof ServerLevel l) {
            level = l;
            at = heir.body.entity().position();
        }
        GlobalPos home = House.of(server, heir);
        if (at == null && home != null && server.getLevel(home.dimension()) instanceof ServerLevel l) {
            l.getChunkAt(home.pos());
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) if (at == null) {
                List<BlockPos> floor = Ground.around(l, home.pos().relative(d), 4, 20);
                if (!floor.isEmpty()) at = Vec3.atBottomCenterOf(floor.getFirst());
            }
            if (at != null) level = l;
        }
        if (at == null) {
            level = server.overworld();
            BlockPos spawn = level.getRespawnData().pos();
            level.getChunkAt(spawn);
            at = Vec3.atBottomCenterOf(level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn));
        }
        if (heir.body != null) heir.body.entity().discard();

        player.teleportTo(level, at.x, at.y, at.z, Set.of(), player.getYRot(), 0, true);
        GameType usual = server.getWorldData().getGameType();
        player.setGameMode(usual == GameType.SPECTATOR ? GameType.SURVIVAL : usual);

        // the blood and the trade are those of the child; half of what the parent had learnt, and half of the runes that lie where they fell
        Hero before = Hero.of(player);
        Runes.Mark mark = player.getData(Content.MARK);
        int runes = before.runes() + mark.runes() / 2;
        if (mark.runes() > 0) player.setData(Content.MARK, new Runes.Mark(mark.dimension(), mark.pos(), mark.runes() - mark.runes() / 2));
        Growth.inherit(player, heir.guise.look(), calling(heir.guise.job()), before.stats().stream().map(n -> n / 2).toList(), runes);
        player.getFoodData().setFoodLevel(20);

        // what the child had on is what the player has on
        List<ItemStack> things = new ArrayList<>();
        for (int i = 0; i < heir.gear.getContainerSize(); i++) {
            ItemStack stack = heir.gear.getItem(i);
            if (i < ARMOUR.length && player.getItemBySlot(ARMOUR[i]).isEmpty()) player.setItemSlot(ARMOUR[i], stack.copy());
            else things.add(stack);
        }
        for (int i = 0; i < heir.pack.getContainerSize(); i++) things.add(heir.pack.getItem(i));
        things.addAll(Band.belongings(heir));
        for (ItemStack stack : things) if (!stack.isEmpty()) Folks.give(player, stack.copy());

        // a life ends here: marriages too, and those who were the wife, the husband or the lover are not for the child
        for (var e : List.copyOf(bonds.ties(id).entrySet())) if (e.getValue().stage != Tie.Stage.NONE || e.getValue().love > 0) {
            Tie tie = bonds.bind(id, e.getKey());
            tie.stage = Tie.Stage.NONE;
            tie.love = 0;
            tie.quarrel = -1;
            tie.past.removeIf(s -> s.startsWith("expecting:"));
            tie.past.add(Tie.FAMILY);
        }
        UUID partner = bonds.partner(id);
        for (UUID other : heir.birth.parents) if (!other.equals(id)) bonds.kin.add(new Bonds.Pair(id, other, 0));
        if (partner != null) {
            bonds.kin.add(new Bonds.Pair(id, partner, 0));
            GlobalPos fire = bonds.hearth(id);
            bonds.part(id);
            // both of them keep the house
            if (fire != null) for (UUID one : new UUID[]{id, partner}) if (bonds.hearth(one) == null) bonds.settle(one, fire);
        }
        bonds.unpromise(id);
        // those with whom the parent had sworn it are the family of the child
        for (UUID other : bonds.family(id)) if (bonds.siblings(id, other)) {
            bonds.forswear(id, other);
            bonds.kin.add(new Bonds.Pair(id, other, 0));
        }
        bonds.wishes.remove(id);
        String name = heir.name();
        var title = heir.title();
        bonds.forget(heir);
        bonds.setDirty();
        BondNet.scene(player, "heir", Words.text("scene.heir"), List.of(Words.text("scene.heir.0"), Words.text("scene.heir.1", name), Words.text("scene.heir.2")), -1);
        Chimes.tell(player, Chimes.BOND);
        server.getPlayerList().broadcastSystemMessage(Words.text("news.heir", title, player.getDisplayName()).withColor(0xF8D8A8), false);
    }
}
