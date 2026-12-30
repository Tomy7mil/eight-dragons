package dragonrealms.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;

import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Puts up the signs, one after another, once the chunks of a place are there: in new places as well as in those that were made
 * before there were any. Each is put up once; who takes one down will not find it there again. Nothing that is in the way is
 * touched, but for grass and flowers.
 */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Fitters {
    /** to be raised when there are other signs than before: then all of them are looked through again */
    private static final int VERSION = 1;

    /** what has been put up already, or could not be */
    static final class Done extends SavedData {
        private record Entry(BlockPos centre, int version, BitSet groups) {
            static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("centre").forGetter(Entry::centre), Codec.INT.fieldOf("version").forGetter(Entry::version),
                    Codec.LONG.listOf().xmap(l -> BitSet.valueOf(l.stream().mapToLong(Long::longValue).toArray()), b -> java.util.Arrays.stream(b.toLongArray()).boxed().toList()).fieldOf("groups").forGetter(Entry::groups)).apply(i, Entry::new));
        }

        private static final Codec<Done> CODEC = Entry.CODEC.listOf().xmap(Done::new, d -> List.copyOf(d.entries.values()));
        private static final SavedDataType<Done> TYPE = new SavedDataType<>(DragonRealms.id("signs"), Done::new, CODEC, null);
        private final Map<BlockPos, Entry> entries = new HashMap<>();

        Done() {
        }

        private Done(List<Entry> entries) {
            for (Entry entry : entries) this.entries.put(entry.centre, entry);
        }

        static Done of(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(TYPE);
        }

        BitSet groups(Realm realm) {
            Entry entry = this.entries.get(realm.centre());
            if (entry == null || entry.version != VERSION) this.entries.put(realm.centre(), entry = new Entry(realm.centre(), VERSION, new BitSet()));
            return entry.groups;
        }

        void forget(Realm realm) {
            this.entries.remove(realm.centre());
            this.setDirty();
        }
    }

    /** the signs of one place, by groups */
    private record Round(Realm realm, Map<Integer, List<Mark>> groups) {
    }

    private static final Map<ServerLevel, List<Round>> ROUNDS = new WeakHashMap<>();

    private Fitters() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.players().isEmpty()) return;
        long time = level.getGameTime();
        if (time % 40 == 7) look(level);
        if (time % 2 != 0) return;
        List<Round> rounds = ROUNDS.get(level);
        if (rounds == null) return;
        for (Round round : rounds) if (work(level, round)) return;
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        ROUNDS.clear();
    }

    /** which places somebody is close to. Whoever comes near makes the guide of the place be drawn, for the law and the maps too */
    private static void look(ServerLevel level) {
        List<Round> rounds = new ArrayList<>();
        for (Realm realm : Realms.of(level).all()) {
            boolean near = false;
            for (ServerPlayer player : level.players()) near |= Math.hypot(player.getX() - realm.centre().getX(), player.getZ() - realm.centre().getZ()) < realm.kind().radius + 150;
            if (!near) continue;
            Guide guide = Guides.of(level, realm);
            if (guide == null || !Guides.proven(level, realm)) continue;
            BitSet done = Done.of(level).groups(realm);
            Map<Integer, List<Mark>> groups = new LinkedHashMap<>();
            for (Mark mark : guide.marks) if (!done.get(mark.group())) groups.computeIfAbsent(mark.group(), _ -> new ArrayList<>()).add(mark);
            if (!groups.isEmpty()) rounds.add(new Round(realm, groups));
            else if (!done.get(CROWN)) crown(level, realm, guide, done);
        }
        ROUNDS.put(level, rounds);
    }

    /** the number of the group of the arms that point to the next capital */
    private static final int CROWN = 4000;

    /** The posts of the square get arms with the names of the closest capital or of its villages; also those that have been there for long. */
    private static void crown(ServerLevel level, Realm realm, Guide guide, BitSet done) {
        Crowns.Near near = Crowns.closest(level, realm.centre());
        if (near == null) return;
        List<Mark> posts = guide.marks.stream().filter(m -> m.sort() == Mark.Sort.POST && Math.hypot(m.at().getX(), m.at().getZ()) < 27).toList();
        for (Mark mark : posts) if (!level.isLoaded(mark.at().offset(realm.centre()))) return;
        done.set(CROWN);
        Done.of(level).setDirty();
        if (near.capital() == null) return;
        // in the capital itself they point to its villages
        List<Realm> goals = near.capital().centre().equals(realm.centre()) ? near.villages() : List.of(near.capital());
        if (goals.isEmpty()) return;
        dragonrealms.accord.Fortunes.tell(level, goals);
        for (Mark mark : posts) for (int up = 1; up <= 3; up++) {
            BlockPos at = mark.at().offset(realm.centre()).above(up);
            if (!(level.getBlockEntity(at) instanceof WayEntity way)) continue;
            List<Mark.Arm> arms = new ArrayList<>();
            for (Realm goal : goals) {
                BlockPos to = goal.centre();
                int far = (int) Math.round(Math.hypot(to.getX() - at.getX(), to.getZ() - at.getZ()) / 50) * 50;
                arms.add(new Mark.Arm("realm:" + far + ":" + goal.name(), Math.round((float) Math.toDegrees(Math.atan2(-(to.getX() - at.getX()), to.getZ() - at.getZ())) / 15) * 15));
            }
            // the last ones give way where there are many
            for (Mark.Arm arm : way.arms()) if (!arm.to().startsWith("realm:") && arms.size() < 8) arms.add(arm);
            way.write(realm, way.text(), arms);
        }
    }

    /** @return whether something has been put up */
    private static boolean work(ServerLevel level, Round round) {
        BlockPos c = round.realm.centre();
        for (var it = round.groups.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, List<Mark>> entry = it.next();
            boolean here = true;
            for (Mark mark : entry.getValue()) for (int x = -2; x <= 2; x += 4) for (int z = -2; z <= 2; z += 4) here &= level.isLoaded(mark.at().offset(c).offset(x, 0, z));
            if (!here) continue;
            it.remove();
            boolean up = false;
            for (Mark mark : entry.getValue()) if (up = put(level, round.realm, mark)) break;
            Done done = Done.of(level);
            done.groups(round.realm).set(entry.getKey());
            done.setDirty();
            if (up) return true;
        }
        return false;
    }

    // ---- one sign

    static BlockState state(Mark mark) {
        return (switch (mark.sort()) {
            case POST -> Ways.SIGNPOST;
            case BOARD -> Ways.NOTICE_BOARD;
            case WELCOME -> Ways.CITY_BOARD;
            case TRADE -> Ways.TRADE_SIGN;
            case TAVERN -> Ways.TAVERN_SIGN;
            case PLATE -> Ways.PLATE;
        }).get().defaultBlockState().setValue(WayBlock.FACING, mark.facing());
    }

    private static boolean put(ServerLevel level, Realm realm, Mark mark) {
        BlockPos at = mark.at().offset(realm.centre());
        BlockState state = state(mark);
        if (level.getBlockState(at).is(state.getBlock())) return true;
        boolean stands = mark.sort() == Mark.Sort.POST || mark.sort() == Mark.Sort.BOARD || mark.sort() == Mark.Sort.WELCOME;
        // the world may have settled a block higher or lower than it was drawn
        for (int up : stands ? new int[]{0, -1, 1} : new int[]{0}) if (put(level, realm, mark, at.above(up), state, stands)) return true;
        return false;
    }

    private static boolean put(ServerLevel level, Realm realm, Mark mark, BlockPos at, BlockState state, boolean stands) {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        if (mark.sort() == Mark.Sort.POST) for (int i = 0; i < 3; i++) blocks.put(at.above(i), state.setValue(WayBlock.Post.PIECE, i));
        else if (stands) for (int i = 0; i < 6; i++) blocks.put(at.relative(WayBlock.Stand.right(mark.facing()), i % 3 - 1).above(i / 3), state.setValue(WayBlock.Stand.SIDE, i % 3).setValue(WayBlock.Stand.UPPER, i >= 3));
        else blocks.put(at, state);
        for (BlockPos p : blocks.keySet()) {
            if (!free(level, p)) return false;
            if (stands && p.getY() == at.getY() && !level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) return false;
            if (stands && !level.getEntitiesOfClass(Player.class, new AABB(p)).isEmpty()) return false;
        }
        if (!stands) {
            BlockPos wall = at.relative(mark.facing(), -1);
            if (!level.getBlockState(wall).isFaceSturdy(level, wall, mark.facing())) return false;
        }
        blocks.forEach((p, s) -> level.setBlock(p, s, Block.UPDATE_ALL));
        BlockPos main = mark.sort() == Mark.Sort.POST ? at.above(2) : at;
        if (level.getBlockEntity(main) instanceof WayEntity entity) entity.write(realm, Dwelling.index(mark.text()) >= 0 ? Homes.words(level, realm, Dwelling.index(mark.text())) : mark.text(), mark.arms());
        return true;
    }

    /** air, grass, snow, or the small sign that hung there before */
    private static boolean free(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.isAir()) return true;
        if (!s.getFluidState().isEmpty()) return false;
        if (level.getBlockEntity(p) instanceof SignBlockEntity sign) {
            var line = sign.getText(SignTextSlot.FRONT).getMessages(false).get(1);
            return line.getContents() instanceof TranslatableContents text && text.getKey().startsWith("sign." + DragonRealms.ID);
        }
        return !s.hasBlockEntity() && (s.canBeReplaced() || s.getBlock() instanceof net.minecraft.world.level.block.VegetationBlock && !(s.getBlock() instanceof net.minecraft.world.level.block.CropBlock));
    }

    /** Puts up again whatever is missing. @return whether this place is known to be as it is drawn */
    static boolean again(ServerLevel level, Realm realm) {
        Done.of(level).forget(realm);
        return Guides.of(level, realm) != null && Guides.proven(level, realm);
    }
}
