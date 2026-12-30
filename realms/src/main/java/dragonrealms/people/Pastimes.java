package dragonrealms.people;

import dragonrealms.people.Mind.Need;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** What people do besides what they have to. Each one says how much somebody feels like it now, and how it is done. */
enum Pastimes {
    SNACK((_, w, m, _) -> w.job() == Job.COOK ? 0 : m.need(Need.FOOD) * 0.72F, (level, w) -> {
        w.mind.meet(Need.FOOD);
        return w.routine.gather(level, j -> j == Job.COOK, Act.EAT, 420);
    }),
    /** to the stall of somebody who is at it */
    SHOP((_, w, m, hour) -> hour < 1500 || hour > 11200 || w.job() == Job.LORD ? 0 : m.need(Need.GOODS) * (w.town.market() ? 0.95F : 0.68F), (level, w) -> {
        Citizen keeper = w.town.nearest(w, 70, c -> (c.job() == Job.MERCHANT || c.job() == Job.SMITH || c.job() == Job.HUNTER || c.job() == Job.FARMER) && c.spot != null && c.awake() && c.act() != Act.ALARM && c.distanceToSqr(Vec3.atBottomCenterOf(c.spot)) < 6);
        if (keeper == null) return null;
        BlockPos before = before(level, w, keeper);
        if (before == null) return null;
        w.mind.meet(Need.GOODS);
        Routine.Errand e = new Routine.Errand(before).act(w.getRandom().nextInt(3) == 0 ? Act.COUNT : Act.TALK, 180 + w.getRandom().nextInt(200)).facing(keeper.getEyePosition());
        e.trades = keeper;
        return e.aim("shop", Report.name(keeper));
    }),
    CHAT((_, w, m, _) -> m.need(Need.COMPANY) * 0.7F, (level, w) -> {
        Citizen friend = w.town.nearest(w, 26, c -> free(c) && Kin.friends(w, c));
        if (friend == null) friend = w.town.nearest(w, 14, c -> free(c) && !Kin.rivals(w, c));
        return friend == null ? null : w.routine.meet(level, friend);
    }),
    PRAY((_, w, m, _) -> w.job() == Job.PRIEST ? 0 : m.need(Need.FAITH) * 0.6F, (level, w) -> {
        w.mind.meet(Need.FAITH);
        return w.routine.gather(level, j -> j == Job.PRIEST, Act.PRAY, 380);
    }),
    /** one with a lute in the square, never two */
    MUSIC((_, w, m, hour) -> hour < 6000 || hour > 14000 || !(m.is(Trait.CHEERFUL) || w.guise().dice(77) % 9 == 0) || w.town.musician() != null || w.town.wet() ? 0 : m.need(Need.FUN) * 0.85F, (level, w) -> {
        BlockPos at = open(level, w);
        if (at == null) return null;
        w.mind.meet(Need.FUN);
        w.town.plays(w);
        return new Routine.Errand(at).act(Act.LUTE, 1200 + w.getRandom().nextInt(900)).hold(new ItemStack(People.LUTE.get())).aim("lute");
    }),
    /** where there is music others stay */
    LISTEN((_, w, m, _) -> w.town.musician() == null || w.town.musician() == w || w.distanceToSqr(w.town.musician()) > 50 * 50 ? 0 : 30 + m.need(Need.FUN) * 0.5F, (level, w) -> {
        Citizen plays = w.town.musician();
        BlockPos at = plays == null ? null : around(level, w, plays.position(), 3, 5);
        if (at == null) return null;
        w.mind.meet(Need.FUN);
        int d = w.getRandom().nextInt(10);
        return new Routine.Errand(at).act(d < 4 ? Act.DANCE : d < 7 ? Act.CHEER : Act.LISTEN, 260 + w.getRandom().nextInt(400)).facing(plays.getEyePosition()).aim(d < 4 ? "dance" : "music");
    }),
    /** nobody misses a good fight if others give the blows */
    WATCH((_, w, _, _) -> w.town.show() == null || w.position().distanceToSqr(w.town.show()) > 80 * 80 ? 0 : 88, (level, w) -> {
        Vec3 ring = w.town.show();
        BlockPos at = ring == null ? null : around(level, w, ring, 11, 16);
        if (at == null) return null;
        w.mind.meet(Need.FUN);
        return new Routine.Errand(at).act(w.getRandom().nextInt(3) == 0 ? Act.LOOK : Act.CHEER, 240 + w.getRandom().nextInt(300)).facing(ring.add(0, 1, 0)).aim("fights");
    }),
    DICE((_, w, m, hour) -> hour < 9500 || m.is(Trait.PIOUS) ? 0 : m.need(Need.FUN) * 0.66F, (level, w) -> {
        Routine.Errand e = w.routine.gather(level, j -> j == Job.COOK, Act.DRINK, 700);
        if (e.seat != null) {
            w.mind.meet(Need.FUN);
            e.act(Act.DICE, 700).hold(ItemStack.EMPTY).aim("dice");
        }
        return e;
    }),
    READ((_, w, m, _) -> w.town.wet() || !(m.is(Trait.CURIOUS) || w.job() == Job.MAGE || w.job() == Job.PRIEST || w.job() == Job.LORD) ? 0 : 26 + m.need(Need.FUN) * 0.3F, (level, w) -> {
        Room square = w.town.square();
        List<Room.Seat> seats = square.seats.stream().filter(s -> !square.taken.contains(s.at())).toList();
        if (seats.isEmpty()) return null;
        w.mind.meet(Need.FUN);
        return w.routine.sit(level, square, seats.get(w.getRandom().nextInt(seats.size()))).act(Act.READ, 600).hold(new ItemStack(People.OPEN_BOOK.get())).aim("read");
    }),
    FEED((_, w, _, hour) -> hour > 11000 || w.job() != Job.FARMER && w.job() != Job.TAMER ? 0 : 38 + w.guise().dice(78) % 24, (level, w) -> {
        List<Animal> beasts = level.getEntitiesOfClass(Animal.class, w.getBoundingBox().inflate(22, 5, 22), a -> a.isAlive() && a.isFood(new ItemStack(Items.WHEAT)));
        if (beasts.isEmpty()) return null;
        Animal beast = beasts.get(w.getRandom().nextInt(beasts.size()));
        BlockPos at = around(level, w, beast.position(), 2, 3);
        return at == null ? null : new Routine.Errand(at).act(Act.FEED, 220).facing(beast.position()).hold(new ItemStack(Items.WHEAT_SEEDS)).aim("feed");
    }),
    /** there is always something loose in a wall */
    MEND((_, w, _, hour) -> hour > 11000 || w.town.wet() || w.job() != Job.MINER && w.job() != Job.SMITH && w.job() != Job.FARMER && w.job() != Job.HUNTER ? 0 : 30 + w.guise().dice(79) % 26, (level, w) -> {
        Room square = w.town.square();
        for (int i = 0; i < 12 && !square.floor.isEmpty(); i++) {
            BlockPos at = square.floor.get(w.getRandom().nextInt(square.floor.size()));
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos wall = at.relative(d).above();
                if (!level.getBlockState(wall).isSolidRender() || !level.getBlockState(wall.above()).isSolidRender()) continue;
                return new Routine.Errand(at).act(Act.HAMMER, 380 + w.getRandom().nextInt(300)).facing(Vec3.atCenterOf(wall)).hold(new ItemStack(People.HAMMER.get())).aim("mend");
            }
        }
        return null;
    }),
    /** at the door of a friend */
    VISIT((_, w, m, hour) -> hour < 7000 || hour > 12500 ? 0 : m.need(Need.COMPANY) * 0.5F, (level, w) -> {
        Citizen friend = w.town.nearest(w, 90, c -> Kin.friends(w, c) && c.awake() && !c.job().fights && c.spot != null);
        if (friend == null) return null;
        BlockPos at = around(level, w, friend.position(), 1, 3);
        if (at == null) return null;
        w.mind.meet(Need.COMPANY);
        Routine.Errand e = new Routine.Errand(at).act(Act.TALK, 300 + w.getRandom().nextInt(300)).facing(friend.getEyePosition());
        e.trades = friend;
        return e.aim("visit", Report.name(friend));
    }),
    /** a hand for a friend at their work: two do the same, side by side */
    HELP((_, w, m, hour) -> hour < 1500 || hour > 10500 || w.job() == Job.LORD || w.job() == Job.MERCHANT || w.town.wet() ? 0 : (m.is(Trait.KIND) ? 60 : m.is(Trait.LAZY) ? 10 : 34) + w.guise().dice(81) % 24, (level, w) -> {
        Citizen friend = w.town.nearest(w, 40, c -> Kin.friends(w, c) && c.awake() && c.visitor == null && c.routine.works() && c.act().hand());
        if (friend == null) return null;
        BlockPos at = around(level, w, friend.position(), 1, 2);
        if (at == null) return null;
        w.mind.meet(Need.COMPANY);
        friend.mind.touch(8);
        Routine.Errand e = new Routine.Errand(at).act(friend.act(), 420 + w.getRandom().nextInt(300)).facing(friend.routine.looks()).hold(friend.getMainHandItem().copy());
        e.says = "help";
        e.aim("help", Report.name(friend));
        dragonrealms.accord.Links.earn(friend, dragonrealms.saga.Craft.TRADE, 1);
        return e;
    }),
    /** in the evening somebody knows a story, and there are always ears for it */
    STORY((_, w, m, hour) -> hour < 9800 || hour > 14200 || w.town.wet() || w.town.teller() != null || !(m.is(Trait.GOSSIP) || m.is(Trait.CHEERFUL) || w.job() == Job.PRIEST || w.job() == Job.BEGGAR) ? 0 : 52 + w.guise().dice(82) % 30, (level, w) -> {
        BlockPos at = open(level, w);
        if (at == null) return null;
        w.mind.meet(Need.FUN);
        w.mind.meet(Need.COMPANY);
        w.town.tells(w);
        Routine.Errand e = new Routine.Errand(at).act(Act.TALK, 1500);
        e.says = "story";
        return e.aim("story");
    }),
    EARS((_, w, _, _) -> w.town.teller() == null || w.town.teller() == w || w.town.listeners() > 7 || w.distanceToSqr(w.town.teller()) > 45 * 45 || !w.town.teller().act().equals(Act.TALK) ? 0 : 84, (level, w) -> {
        Citizen tells = w.town.teller();
        BlockPos at = tells == null ? null : around(level, w, tells.position(), 2, 4);
        if (at == null) return null;
        w.mind.meet(Need.FUN);
        w.mind.meet(Need.COMPANY);
        return new Routine.Errand(at).act(w.getRandom().nextInt(4) == 0 ? Act.CROUCH : Act.LISTEN, 700 + w.getRandom().nextInt(600)).facing(tells.getEyePosition()).aim("ears", Report.name(tells));
    }),
    /** two who cannot stand each other have met at the wrong moment */
    QUARREL((_, w, m, hour) -> hour < 2000 || hour > 13000 || m.is(Trait.SHY) || w.town.quarrel() != null || !w.town.mayQuarrel() || w.getRandom().nextInt(5) > 0 ? 0 : (m.is(Trait.GRUMPY) ? 90 : 70) - m.mood() * 0.3F, (level, w) -> {
        Citizen rival = w.town.nearest(w, 12, c -> Kin.rivals(w, c) && free(c));
        Routine.Errand e = rival == null ? null : w.routine.meet(level, rival);
        if (e == null) return null;
        e.time = 640;
        e.says = "quarrel";
        e.aim("quarrel", Report.name(rival));
        if (rival.routine.errand() != null) rival.routine.errand().aim("quarrel", Report.name(w));
        w.town.quarrels(w);
        w.mind.touch(-12);
        rival.mind.touch(-12);
        return e;
    }),
    /** and somebody with a cool head gets between them */
    SETTLE((_, w, m, _) -> w.town.quarrel() == null || w.town.quarrel() == w || w.town.settled() || !(m.is(Trait.KIND) || m.is(Trait.HONEST) || w.job() == Job.PRIEST || w.job() == Job.LORD) || w.distanceToSqr(w.town.quarrel()) > 30 * 30 ? 0 : 96, (level, w) -> {
        Citizen loud = w.town.quarrel();
        BlockPos at = loud == null ? null : around(level, w, loud.position(), 1, 2);
        if (at == null) return null;
        w.town.settles();
        Routine.Errand e = new Routine.Errand(at).act(Act.POINT, 260).facing(loud.getEyePosition());
        e.speed = 1.1;
        e.says = "settle";
        return e.aim("settle");
    }),
    /** two who share a house have a moment for each other when the work is done */
    PAIR((_, w, m, hour) -> hour < 9500 || hour > 13800 || w.town.wet() ? 0 : m.need(Need.COMPANY) * 0.5F + 36, (level, w) -> {
        long spouse = Minds.spouse(w);
        Citizen other = spouse == 0 ? null : w.town.nearest(w, 40, c -> c.soul() == spouse && free(c));
        Routine.Errand e = other == null ? null : w.routine.meet(level, other);
        if (e == null) return null;
        e.says = "pair";
        return e.aim("pair", Report.name(other));
    }),
    /** whoever has bread and a heart gives some of it to who has none */
    GIVE((_, w, m, hour) -> hour < 3000 || hour > 11000 || !m.is(Trait.KIND) || w.job() == Job.BEGGAR ? 0 : 36 + (w.town.fortune().step() < 2 ? 24 : 0) + w.guise().dice(83) % 14, (level, w) -> {
        Citizen poor = w.town.nearest(w, 60, c -> c.job() == Job.BEGGAR && c.awake() && c.visitor == null && c.mind.need(Need.FOOD) > 30);
        BlockPos at = poor == null ? null : around(level, w, poor.position(), 1, 2);
        if (at == null) return null;
        poor.mind.meet(Need.FOOD);
        poor.mind.touch(20);
        Routine.Errand e = new Routine.Errand(at).act(Act.PICK_UP, 90).facing(poor.position()).hold(new ItemStack(Items.BREAD));
        e.says = "give";
        e.trades = null;
        return e.aim("give", Report.name(poor));
    }),
    /** children of a player who play around the houses never want for somebody who looks after them */
    KIDS((level, w, m, hour) -> hour > 13000 || !(m.is(Trait.KIND) || m.is(Trait.CHEERFUL)) || w.routine.near > 40 || w.town.kid(level) == null ? 0 : 58, (level, w) -> {
        var kid = w.town.kid(level);
        BlockPos at = kid == null || kid.distanceToSqr(w) > 40 * 40 ? null : around(level, w, kid.position(), 2, 3);
        if (at == null) return null;
        Routine.Errand e = new Routine.Errand(at).act(Act.CROUCH, 260).facing(kid.position());
        e.says = "kids";
        return e.aim("kids");
    }),
    /** one's own work is somebody else's need: see {@link Loads} */
    BRING((_, w, m, hour) -> hour < 700 || hour > 11200 || w.town.wet() || !Loads.brings(w.job()) ? 0 : m.need(Need.HAND) * 0.78F, (level, w) -> Loads.work(level, w)),
    /** whoever cannot leave their work at noon has somebody who thinks of them */
    DINNER((_, w, m, hour) -> hour < 4600 || hour > 7600 || w.town.wet() || m.need(Need.HAND) < 30 || Minds.spouse(w) == 0 ? 0 : 70, (level, w) -> Loads.dinner(level, w)),
    /** the legs of those who stand all day */
    REST((_, w, m, hour) -> hour < 2500 || hour > 13500 ? 0 : m.need(Need.REST) * 0.7F, (level, w) -> {
        w.mind.meet(Need.REST);
        Room room = w.town.square();
        if (w.town.wet() || room.seats.isEmpty() || w.distanceToSqr(Vec3.atCenterOf(w.town.realm.centre())) > 40 * 40) room = w.town.room(w.spot == null ? w.blockPosition() : w.spot, 9);
        Room from = room;
        List<Room.Seat> seats = room.seats.stream().filter(s -> !from.taken.contains(s.at())).toList();
        if (!seats.isEmpty()) return w.routine.sit(level, room, seats.get(w.getRandom().nextInt(seats.size()))).act(Act.SIT, 300 + w.getRandom().nextInt(300)).aim("rest");
        BlockPos wall = wall(level, w, room);
        if (wall == null) return null;
        Routine.Errand e = new Routine.Errand(wall).act(Act.LEAN, 260 + w.getRandom().nextInt(200)).aim("rest");
        for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(wall.above().relative(d)).isSolidRender()) e.yaw = d.getOpposite().toYRot();
        return e;
    }),
    /** at the end of the day those who live together look for each other, and go home side by side */
    SEEK((_, w, _, hour) -> hour < 10800 || hour > 12800 || w.town.alerted() || Minds.spouse(w) == 0 || w.guise().dice(87) % 3 > 0 ? 0 : 66, (level, w) -> {
        long spouse = Minds.spouse(w);
        Citizen other = w.town.nearest(w, 90, c -> c.soul() == spouse && free(c) && c.distanceToSqr(w) > 100);
        BlockPos at = other == null || Math.floorDiv(level.getDefaultClockTime(), 24000L) == w.mind.sought ? null : around(level, w, other.position(), 1, 2);
        if (at == null) return null;
        w.mind.sought = Math.floorDiv(level.getDefaultClockTime(), 24000L);
        w.mind.meet(Need.COMPANY);
        Routine.Errand e = new Routine.Errand(at).act(Act.TALK, 90).aim("seek", Report.name(other));
        e.trades = other;
        e.says = "seek";
        e.then = (world, me) -> {
            if (!other.isAlive() || other.distanceToSqr(me) > 64 || !free(other)) return null;
            other.routine.follow(me, world.getGameTime() + 1200);
            BlockPos home = Room.start(world, me.home);
            return home == null ? null : new Routine.Errand(home).act(Act.IDLE, 100).aim("homeward", Report.name(other));
        };
        return e;
    });

    interface Idea {
        Routine.@Nullable Errand plan(ServerLevel level, Citizen w);
    }

    interface Worth {
        float of(ServerLevel level, Citizen w, Mind m, int hour);
    }

    private final Worth worth;
    final Idea idea;

    Pastimes(Worth worth, Idea idea) {
        this.worth = worth;
        this.idea = idea;
    }

    float worth(ServerLevel level, Citizen w, Mind m, int hour) {
        return this.worth.of(level, w, m, hour);
    }

    /** Has a moment for somebody else. */
    static boolean free(Citizen c) {
        return !c.job().fights && c.awake() && c.fair() && c.visitor == null && !c.fear.on() && c.routine.idle();
    }

    /** Where one stands to speak with somebody over the counter. */
    @Nullable
    private static BlockPos before(ServerLevel level, Citizen w, Citizen keeper) {
        BlockPos at = keeper.blockPosition();
        Direction look = Direction.fromYRot(keeper.yBodyRot);
        for (int far = 2; far <= 3; far++) for (Direction d : new Direction[]{look, look.getClockWise(), look.getCounterClockWise()}) {
            BlockPos p = at.relative(d, far);
            for (int dy : new int[]{0, -1, 1}) if (Room.stands(level, p.above(dy)) && taken(w, p.above(dy))) return p.above(dy);
        }
        return null;
    }

    private static boolean taken(Citizen w, BlockPos p) {
        return w.town.nearest(w, 200, o -> o.distanceToSqr(Vec3.atBottomCenterOf(p)) < 1.2) == null;
    }

    @Nullable
    static BlockPos around(ServerLevel level, Citizen w, Vec3 at, int least, int most) {
        for (int i = 0; i < 10; i++) {
            double turn = w.getRandom().nextDouble() * Math.PI * 2, far = least + w.getRandom().nextDouble() * (most - least);
            BlockPos p = BlockPos.containing(at.x + Math.cos(turn) * far, at.y + 0.2, at.z + Math.sin(turn) * far);
            for (int dy : new int[]{0, -1, 1, -2, -3}) if (Room.open(level, p.above(dy)) && taken(w, p.above(dy))) return p.above(dy);
        }
        return null;
    }

    /** Where one can lean on something. */
    @Nullable
    private static BlockPos wall(ServerLevel level, Citizen w, Room room) {
        for (int i = 0; i < 24 && !room.floor.isEmpty(); i++) {
            BlockPos at = room.floor.get(w.getRandom().nextInt(room.floor.size()));
            for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(at.above().relative(d)).isSolidRender() && level.getBlockState(at.relative(d)).isSolidRender() && Room.stands(level, at.relative(d.getOpposite())) && taken(w, at)) return at;
        }
        return null;
    }

    /** In the square, with room around. */
    @Nullable
    static BlockPos open(ServerLevel level, Citizen w) {
        Room square = w.town.square();
        List<BlockPos> floor = new ArrayList<>(square.floor);
        for (int i = 0; i < 20 && !floor.isEmpty(); i++) {
            BlockPos at = floor.get(w.getRandom().nextInt(floor.size()));
            boolean wide = true;
            for (Direction d : Direction.Plane.HORIZONTAL) wide &= Room.stands(level, at.relative(d, 2)) && Room.stands(level, at.relative(d));
            if (wide) return at;
        }
        return null;
    }
}
