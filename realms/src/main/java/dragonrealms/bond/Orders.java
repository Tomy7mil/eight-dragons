package dragonrealms.bond;

import dragonrealms.people.Said;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** What a player can ask of the band with the key of orders. */
public enum Orders {
    FOLLOW, WAIT, GUARD,
    /** the one that is pointed at */
    ATTACK, WOOD, ORE, CROPS, LOOT, COOK,
    /** torches in dark places: on or off */
    LIGHT,
    /** whether they strike first, only strike back, or never */
    STANCE, HOME,
    /** what the thing that is pointed at asks for */
    THIS,
    /** everybody here, from wherever they are */
    CALL,
    /** pick up what lies around by themselves: on or off */
    PICK,
    /** a quarry, and a tunnel: words of the chat only */
    STONE, TUNNEL,
    /** a home of their own, and the pick wherever the player looks: see {@link House} and {@link Dig}. New ones only at the end */
    HOUSE, MINE;

    /** the six of the wheel */
    public static final java.util.List<Orders> WHEEL = java.util.List.of(FOLLOW, WAIT, GUARD, WOOD, MINE, HOUSE);

    /** Whether something has to be chosen first: how far, how much, how high. */
    public boolean asks() {
        return this == WOOD || this == GUARD || this == HOUSE || this == MINE;
    }

    /** what can be chosen: blocks around for wood and for an area to keep, blocks of length (0 is as far as it makes sense), of height, lines side by side */
    public static final int[] AROUND = {10, 20, 40}, ZONES = {8, 16, 24}, LONG = {10, 20, 30, 40, 60}, DEEP = {10, 20, 40, 60, 0}, HIGH = {2, 3, 4, 5}, WIDE = {1, 2, 3, 4};

    public MutableComponent title() {
        return Component.translatable("bond.dragon_realms.order." + this.name().toLowerCase(java.util.Locale.ROOT));
    }

    public Component hint() {
        return Component.translatable("bond.dragon_realms.order." + this.name().toLowerCase(java.util.Locale.ROOT) + ".hint");
    }

    /** What a pointed finger means. */
    public static Orders meaning(net.minecraft.world.level.Level level, @Nullable Entity entity, BlockPos at) {
        if (entity instanceof ItemEntity) return LOOT;
        if (entity instanceof LivingEntity) return ATTACK;
        BlockState state = level.getBlockState(at);
        if (state.isAir()) return FOLLOW;
        if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) return WOOD;
        if (state.is(Tags.BlockItems.ORES.block())) return ORE;
        if (state.getBlock() instanceof CropBlock) return CROPS;
        if (state.getBlock() instanceof AbstractFurnaceBlock || state.getBlock() instanceof CampfireBlock) return COOK;
        return CALL;
    }

    static void take(ServerPlayer player, BondNet.Order order) {
        if (order.what() < 0 || order.what() >= values().length || !player.isAlive() || player.isSpectator()) return;
        Orders what = values()[order.what()];
        Entity entity = order.entity() < 0 ? null : player.level().getEntity(order.entity());
        BlockPos at = order.at();
        if (at.distToCenterSqr(player.position()) > 80 * 80 || !player.level().isLoaded(at)) at = player.blockPosition();
        if (what == THIS) what = meaning(player.level(), entity, at);
        if (what == STONE || what == TUNNEL || what == MINE) return;
        if (what == GUARD || what == HOUSE) {
            // without a panel: as wide as the last time, and a home to live in
            BondNet.Job last = last(player, what);
            work(player, new BondNet.Job(what.ordinal(), order.soul(), at, true, 0, what == HOUSE ? 1 : last == null ? 16 : last.much(), 0, 0));
            return;
        }
        if (what == CALL) {
            Band.call(player);
            return;
        }
        List<Soul> band = Bonds.of(player).band(player.getUUID()).stream().filter(s -> (order.soul() == 0 || s.id == order.soul()) && s.hurt == 0 && s.down == 0).toList();
        if (band.isEmpty()) return;
        boolean first = true;
        // all of them do the same, whatever each one did before
        boolean on = what == LIGHT ? !band.getFirst().lights : what == PICK && !band.getFirst().picks;
        Soul.Stance stance = Soul.Stance.values()[(band.getFirst().stance.ordinal() + 1) % 3];
        for (Soul soul : band) {
            give(player, soul, what, entity, at, on, stance, first);
            first = false;
        }
        heard(player, band, what, entity, at);
    }

    /** what every player has asked for the last time, for those who only say "a tunnel" */
    private static final java.util.Map<java.util.UUID, java.util.Map<Orders, BondNet.Job>> LAST = new java.util.HashMap<>();

    static BondNet.@Nullable Job last(ServerPlayer player, Orders what) {
        return LAST.getOrDefault(player.getUUID(), java.util.Map.of()).get(what);
    }

    private static final java.util.Map<java.util.UUID, BondNet.Mine> MINES = new java.util.HashMap<>();

    /** What was asked of the pick the last time: which way, how long, and what they take. */
    static BondNet.@Nullable Mine mined(ServerPlayer player) {
        return MINES.get(player.getUUID());
    }

    static void clear() {
        LAST.clear();
        MINES.clear();
    }

    private static List<Soul> listeners(ServerPlayer player, long soul) {
        return Bonds.of(player).band(player.getUUID()).stream().filter(s -> (soul == 0 || s.id == soul) && s.hurt == 0 && s.down == 0).toList();
    }

    /** Work for several of them, an area to keep, or a home. */
    static void work(ServerPlayer player, BondNet.Job job) {
        if (job.what() < 0 || job.what() >= values().length || !player.isAlive() || player.isSpectator()) return;
        Orders what = values()[job.what()];
        if (!what.asks() && what != STONE && what != TUNNEL || what == MINE) return;
        LAST.computeIfAbsent(player.getUUID(), _ -> new java.util.EnumMap<>(Orders.class)).put(what, job);
        ServerLevel level = player.level();
        BlockPos at = job.at();
        if (at.distToCenterSqr(player.position()) > 48 * 48 || !level.isLoaded(at)) at = player.blockPosition();
        List<Soul> band = listeners(player, job.soul());
        if (what == GUARD) {
            BlockPos post = level.getBlockState(at).getCollisionShape(level, at).isEmpty() ? at : at.above();
            // on a field or in the water nobody stands, but the area is there all the same
            BlockPos firm = post;
            if (!Ground.stands(level, post)) for (BlockPos p : BlockPos.withinManhattan(post, 5)) if (Ground.stands(level, p)) {
                firm = p.immutable();
                break;
            }
            guard(player, band, firm, job.much());
            return;
        }
        if (what == HOUSE) {
            House.assign(player, band, at, job.much() != 0);
            return;
        }
        List<Companion> who = workers(player, band, at);
        if (who.isEmpty()) return;
        Companion first = who.getFirst();
        if (what == TUNNEL) {
            BondNet.Mine last = mined(player);
            mine(player, new BondNet.Mine(job.soul(), job.at(), job.top(), Dig.Way.FLAT.ordinal(), job.dir(), job.much(), job.high(), job.wide(), last == null ? Minerals.all().stream().map(Minerals.Kind::id).toList() : last.wanted(), last != null && last.stone()));
            return;
        }
        if (what == WOOD) new Crew.Wood(player, who, at, Math.clamp(job.much(), 4, 40), job.high() == 1 ? trunk(level, at) : null);
        else {
            if (theirs(player, first, at)) return;
            Direction dir = Direction.from2DDataValue(job.dir() & 3);
            // straight ahead of the player, and never under the feet
            int ahead = (at.getX() - player.getBlockX()) * dir.getStepX() + (at.getZ() - player.getBlockZ()) * dir.getStepZ();
            if (ahead < 1) at = at.relative(dir, 1 - ahead);
            if (ahead < 2 && job.top()) at = at.relative(dir, 1);
            int feet = player.getBlockY();
            boolean steps = job.top() && at.getY() <= feet;
            if (!steps && at.getY() >= feet - 1 && at.getY() <= feet + 5) at = at.atY(feet);
            int wide = (int) Math.clamp(who.size() * 2L, 3, 8);
            Direction right = lined(who, dir);
            new Crew.Tunnel(player, List.copyOf(who), steps ? at.relative(right, -((wide - 1) / 2)) : face(level, player, at.relative(right, -beside(level, at, dir, wide)), dir, wide), dir, wide, 3, 64, true, steps, Math.clamp(job.much(), 0, 16) * 64);
        }
        first.mutter("work." + what.name().toLowerCase(java.util.Locale.ROOT));
        heard(player, who.stream().map(Companion::bond).toList(), what, null, job.at());
    }

    /** Those who can lend a hand now, the closest first. */
    private static List<Companion> workers(ServerPlayer player, List<Soul> band, BlockPos at) {
        List<Companion> who = new java.util.ArrayList<>();
        for (Soul s : band) if (s.body instanceof Companion c && !c.isRemoved() && c.level() == player.level() && !c.isSleeping() && c.drive == null && c.distanceToSqr(player) < 64 * 64) who.add(c);
        who.sort(java.util.Comparator.comparingDouble(c -> c.distanceToSqr(Vec3.atCenterOf(at))));
        return who;
    }

    /** From left to right as they stand, so that nobody crosses the way of the others. @return where the right hand is */
    private static Direction lined(List<Companion> who, Direction dir) {
        Direction right = dir.getClockWise();
        who.sort(java.util.Comparator.comparingDouble(c -> c.getX() * right.getStepX() + c.getZ() * right.getStepZ()));
        return right;
    }

    /** Whether the place belongs to somebody else: then one of them says so. */
    private static boolean theirs(ServerPlayer player, Companion first, BlockPos at) {
        String whose = Rock.whose(player.level(), first.bond(), at);
        if (whose == null) return false;
        first.mutter("work." + whose);
        // it is only said once, and not everybody looks at them just then
        player.sendOverlayMessage(Band.text("work.why." + whose).withColor(0xE8B898));
        return true;
    }

    /** The wood of the tree that is pointed at, also by its leaves. */
    private static net.minecraft.world.level.block.@Nullable Block trunk(ServerLevel level, BlockPos at) {
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-6, -8, -6), at.offset(6, 3, 6))) if (level.getBlockState(p).is(BlockTags.LOGS) && (best == null || p.distSqr(at) < best.distSqr(at))) best = p.immutable();
        return best == null ? null : level.getBlockState(best).getBlock();
    }

    /** An area to look after. */
    private static void guard(ServerPlayer player, List<Soul> band, BlockPos post, int wide) {
        if (band.isEmpty()) return;
        int zone = Math.clamp(wide, 4, 32);
        for (Soul soul : band) {
            Band.order(player, soul, Soul.Order.GUARD, post);
            soul.zone = zone;
        }
        if (band.getFirst().body instanceof Companion c && !c.isRemoved()) Said.tell(c, Said.pick("bond.dragon_realms.yes.guard", c.getRandom()));
        heard(player, band, GUARD, null, post, zone);
    }

    // ---- the pick

    /** How far down there are diamonds, and how far down in the Nether ancient debris: deeper it is mostly lava. */
    static int deepest(net.minecraft.world.level.Level level) {
        return level.dimension() == net.minecraft.world.level.Level.OVERWORLD ? -54 : level.dimension() == net.minecraft.world.level.Level.NETHER ? 15 : level.getMinY() + 8;
    }

    static void mine(ServerPlayer player, BondNet.Mine job) {
        if (!player.isAlive() || player.isSpectator()) return;
        MINES.put(player.getUUID(), job);
        ServerLevel level = player.level();
        BlockPos at = job.at();
        if (at.distToCenterSqr(player.position()) > 48 * 48 || !level.isLoaded(at)) at = player.blockPosition();
        List<Companion> who = workers(player, listeners(player, job.soul()), at);
        if (who.isEmpty()) return;
        Companion first = who.getFirst();
        Dig.Way way = Dig.Way.of(job.way());
        Direction dir = Direction.from2DDataValue(job.dir() & 3);
        java.util.Set<Minerals.Kind> wanted = new java.util.LinkedHashSet<>();
        for (Minerals.Kind k : Minerals.all()) if (job.wanted().contains(k.id())) wanted.add(k);
        BlockPos feet = floor(level, player.blockPosition());
        int wide = way.round() ? 1 : Math.clamp(job.wide() <= 0 ? who.size() : job.wide(), 1, 6);
        BlockPos base;
        if (way.round()) {
            // far below or above: there where they look, otherwise right before the player
            BlockPos from = job.top() && at.getY() < feet.getY() - 4 ? at.above() : feet;
            Direction free = from == feet ? dir : null;
            for (Direction d : new Direction[]{dir, dir.getClockWise(), dir.getCounterClockWise(), dir.getOpposite()}) if (clear(level, from.relative(d, 4), feet.getY())) {
                free = d;
                break;
            }
            dir = free == null ? dir : free;
            // one step of room between the player and the mouth of it, unless there is a wall right there
            int off = Ground.stands(level, floor(level, from.relative(dir))) ? 2 : 1;
            base = floor(level, from.relative(dir, off));
            if (Math.abs(base.getY() - from.getY()) > 1) base = from.relative(dir, off);
        } else {
            int ahead = (at.getX() - player.getBlockX()) * dir.getStepX() + (at.getZ() - player.getBlockZ()) * dir.getStepZ();
            BlockPos start = at;
            if (way == Dig.Way.STEPS_DOWN) {
                // the first step goes down right there; nobody has it under their feet
                int far = Math.clamp(ahead, job.top() ? 2 : 1, 24);
                BlockPos ground = floor(level, player.blockPosition().relative(dir, far).atY(job.top() ? at.getY() + 1 : feet.getY()));
                start = Ground.stands(level, ground) && Math.abs(ground.getY() - feet.getY()) < 12 ? ground : player.blockPosition().relative(dir, far).atY(feet.getY());
                base = start.relative(dir.getClockWise(), -((wide - 1) / 2));
            } else {
                if (ahead < 1) start = start.relative(dir, 1 - ahead);
                if (ahead < 2 && job.top()) start = start.relative(dir, 1);
                // sideways the line of the eyes counts, however far away the block is
                start = dir.getAxis() == Direction.Axis.X ? new BlockPos(start.getX(), start.getY(), Math.abs(start.getZ() - player.getBlockZ()) > 3 ? start.getZ() : player.getBlockZ()) : new BlockPos(Math.abs(start.getX() - player.getBlockX()) > 3 ? start.getX() : player.getBlockX(), start.getY(), start.getZ());
                if (way == Dig.Way.STEPS_UP || start.getY() >= feet.getY() - 1 && start.getY() <= feet.getY() + 5) start = start.atY(feet.getY());
                base = face(level, player, start.relative(dir.getClockWise(), -beside(level, start, dir, wide)), dir, wide);
            }
        }
        if (theirs(player, first, base)) return;
        int most = job.much();
        if (most <= 0) {
            most = way.sinks() ? base.getY() - deepest(level) : way.rises() ? 200 : 60;
            if (way.sinks() && most < 1) {
                first.mutter("work.bottom");
                player.sendOverlayMessage(Band.text("work.why.bottom").withColor(0xE8B898));
                return;
            }
        }
        if (way == Dig.Way.STEPS_DOWN || way == Dig.Way.STEPS_UP) most = Math.min(most, 150);
        else if (way == Dig.Way.FLAT) most = Math.min(most, 100);
        first.mutter("work.mine");
        // what is too hard for what they have is said before anybody begins
        List<Minerals.Kind> here = Minerals.in(level), hard = wanted.stream().filter(k -> who.stream().noneMatch(c -> c.chores.masters(level, k))).toList();
        if (!hard.isEmpty()) {
            var names = Component.empty();
            List<Minerals.Kind> told = hard.stream().filter(here::contains).toList();
            for (int i = 0; i < told.size(); i++) names.append(i == 0 ? Component.empty() : Component.literal(", ")).append(told.get(i).name());
            Component line = Band.text(who.stream().anyMatch(c -> c.chores.picks()) ? "work.weak" : "work.none", names);
            if (!told.isEmpty()) {
                Said.tell(first, line);
                Component whole = Component.empty().append(first.bond().title()).append(": ").append(line).withColor(0xE8B898);
                // after the line that says who has understood
                Shows.after(50, () -> player.sendOverlayMessage(whole));
            }
            hard.forEach(wanted::remove);
        }
        if (!way.round()) lined(who, dir);
        new Dig(player, List.copyOf(who), way, base, dir, wide, job.high(), Math.max(1, most), wanted, job.stone());
        heard(player, who.stream().map(Companion::bond).toList(), MINE, null, way.round() ? base.relative(dir, 2).below() : base, hard.isEmpty() ? 0 : 1);
    }

    /** Where one stands around that height, or the same place if there is none. */
    private static BlockPos floor(ServerLevel level, BlockPos at) {
        for (int d = 0; d < 4; d++) {
            if (Ground.stands(level, at.below(d))) return at.below(d);
            if (Ground.stands(level, at.above(d))) return at.above(d);
        }
        return at;
    }

    /** Whether nothing of somebody stands where a shaft would go down. */
    private static boolean clear(ServerLevel level, BlockPos middle, int y) {
        for (BlockPos p : BlockPos.betweenClosed(middle.offset(-2, -2, -2).atY(y - 2), middle.offset(2, 0, 2).atY(y + 2))) if (Rock.house(level.getBlockState(p))) return false;
        return true;
    }

    /** Which one of the lines the block is in that they have pointed at: the middle one, but if they stand in a tunnel already it goes on just as wide. */
    private static int beside(ServerLevel level, BlockPos at, Direction dir, int wide) {
        int best = (wide - 1) / 2, least = Integer.MAX_VALUE;
        for (int i = 0; i < wide; i++) {
            int rock = 0;
            for (int side = 0; side < wide; side++) for (int up = 0; up < 2; up++) if (Rock.ground(level, at.relative(dir, -1).relative(dir.getClockWise(), side - i).above(up))) rock++;
            // the middle, if it is all the same
            int bad = rock * 10 + Math.abs(i - (wide - 1) / 2);
            if (bad >= least) continue;
            least = bad;
            best = i;
        }
        return best;
    }

    /** Back to where the rock or the slope begins, if somebody has pointed at a block higher up or further in: they have to stand before it. */
    private static BlockPos face(ServerLevel level, ServerPlayer player, BlockPos at, Direction dir, int wide) {
        for (int i = 0; i < 10; i++) {
            BlockPos before = at.relative(dir, -1);
            boolean rock = false;
            for (int side = 0; side < wide; side++) for (int up = 0; up < 2; up++) {
                BlockPos p = before.relative(dir.getClockWise(), side).above(up);
                rock |= Rock.ground(level, p);
            }
            if (!rock || (before.getX() - player.getBlockX()) * dir.getStepX() + (before.getZ() - player.getBlockZ()) * dir.getStepZ() < 1) break;
            at = before;
        }
        return at;
    }

    /** Whoever has heard it nods, and the player sees what it is about. */
    static void heard(ServerPlayer player, List<Soul> band, Orders what, @Nullable Entity entity, BlockPos at) {
        heard(player, band, what, entity, at, 0);
    }

    /** @param much how wide an area is */
    static void heard(ServerPlayer player, List<Soul> band, Orders what, @Nullable Entity entity, BlockPos at, int much) {
        List<Integer> who = new java.util.ArrayList<>();
        for (Soul soul : band) if (soul.body instanceof Companion c && !c.isRemoved() && c.level() == player.level() && c.distanceToSqr(player) < 64 * 64) {
            // not everybody can do everything: then they say so
            boolean does = switch (what) {
                case ATTACK -> c.battle.on();
                case WOOD, ORE, CROPS, LOOT, COOK, STONE, TUNNEL, MINE -> c.chores.busy();
                default -> true;
            };
            if (!does) continue;
            who.add(c.getId());
            if (!c.battle.on()) c.getLookControl().setLookAt(player, 60, 60);
            if (what == FOLLOW || what == WAIT || what == GUARD || what == HOUSE) Shows.play(c, Shows.What.NOD, who.size() * 3, player, null);
        }
        if (!who.isEmpty()) net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new BondNet.Heard(who, what.ordinal(), entity == null ? -1 : entity.getId(), at, much));
    }

    private static void give(ServerPlayer player, Soul soul, Orders what, @Nullable Entity entity, BlockPos at, boolean on, Soul.Stance stance, boolean speaks) {
        ServerLevel level = player.level();
        Companion body = soul.body instanceof Companion c && !c.isRemoved() && c.level() == level ? c : null;
        String says = what.name().toLowerCase(java.util.Locale.ROOT);
        switch (what) {
            case FOLLOW -> Band.order(player, soul, Soul.Order.FOLLOW, null);
            case WAIT -> Band.order(player, soul, Soul.Order.WAIT, null);
            case ATTACK -> {
                if (body == null) return;
                if (!(entity instanceof LivingEntity target) || !body.battle.allowed(target)) {
                    if (speaks) Said.tell(body, Said.pick("bond.dragon_realms.no.attack", body.getRandom()));
                    return;
                }
                if (soul.stance == Soul.Stance.MEEK) soul.stance = Soul.Stance.WARY;
                body.chores.stop();
                body.battle.order(target);
            }
            case WOOD, ORE, CROPS, LOOT, COOK -> {
                if (body == null) return;
                body.battle.order(null);
                body.chores.begin(Chores.Task.valueOf(what.name()), at);
                return;
            }
            case LIGHT -> soul.lights = on;
            case PICK -> soul.picks = on;
            case STANCE -> {
                soul.stance = stance;
                says = "stance." + stance.name().toLowerCase(java.util.Locale.ROOT);
                if (stance == Soul.Stance.MEEK && body != null) body.battle.stop();
            }
            case HOME -> {
                Band.home(player, soul);
                return;
            }
            default -> {
            }
        }
        Bonds.of(player).setDirty();
        if (what == LIGHT || what == PICK) says += on ? ".on" : ".off";
        if (body != null && speaks) {
            Said.tell(body, Said.pick("bond.dragon_realms.yes." + says, body.getRandom()));
            body.getLookControl().setLookAt(player, 30, 30);
        }
    }
}
