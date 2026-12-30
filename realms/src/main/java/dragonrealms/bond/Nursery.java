package dragonrealms.bond;

import dragonheroes.Chimes;
import dragonheroes.Hero;
import dragonheroes.Mix;
import dragonheroes.Race;
import dragonrealms.faith.Devotion;
import dragonrealms.people.Act;
import dragonrealms.people.Age;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Guise;
import dragonrealms.people.Minds;
import dragonrealms.people.Parley;
import dragonrealms.people.Said;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.people.Topic;
import dragonrealms.people.Wares;
import dragonrealms.people.Window;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/** Children: where they come from, how they grow and what one does with them. */
final class Nursery {
    /** children in one house, days of waiting, emeralds for the temple */
    private static final int MOST = 6, GIFT = 10;
    static final String WISH = "expecting:";
    /** the tie of a player to this number is the wish that two players share: there is no soul for a player */
    static final long US = 1;
    static final List<String> LESSONS = List.of("sword", "magic", "craft", "faith", "nature", "bow", "mining", "cooking", "trade", "stealth");
    /** lessons in one day, and how much of what it sees a small one keeps in a day */
    private static final int A_DAY = 3, SEEN = 2;

    private Nursery() {
    }

    // ---- wishing for one

    /** An empty cradle near the hearth, or null. */
    @Nullable
    static BlockPos free(ServerLevel level, BlockPos home) {
        for (BlockPos p : BlockPos.betweenClosed(home.offset(-14, -5, -14), home.offset(14, 6, 14)))
            if (level.isLoaded(p) && level.getBlockState(p).getBlock() instanceof CradleBlock && level.getEntitiesOfClass(Child.class, new AABB(p).inflate(0.4), c -> c.age() == Age.BABY).isEmpty()) return p.immutable();
        return null;
    }

    private static int children(Bonds bonds, UUID player) {
        return (int) bonds.souls().stream().filter(s -> s.birth != null && !s.birth.grown() && s.birth.parents.contains(player)).count();
    }

    /** What is still missing to have a child, or null if nothing is. */
    @Nullable
    static Component missing(ServerPlayer player, boolean cradle) {
        Bonds bonds = Bonds.of(player);
        if (!BondConfig.CHILDREN.get()) return Words.text("baby.never");
        GlobalPos home = bonds.hearth(player.getUUID());
        if (home == null) return Words.text("baby.home");
        ServerLevel level = player.level().getServer().getLevel(home.dimension());
        if (cradle && (level != player.level() || free(level, home.pos()) == null)) return Words.text("baby.cradle");
        return children(bonds, player.getUUID()) >= MOST ? Words.text("baby.many") : null;
    }

    /** Days from the wish to the day. */
    static int waits() {
        return BondConfig.WAITS.get();
    }

    static int expecting(Tie tie) {
        for (String s : tie.past) if (s.startsWith(WISH)) return Integer.parseInt(s.substring(WISH.length()));
        return -1;
    }

    /** Somebody small who sleeps at the temple and would like to go with somebody: another one every two days, and the same for everybody who asks. */
    private static Guise orphan(ServerPlayer player, Citizen priest) {
        var dice = new java.util.Random(priest.soul() * 31 + Friendship.day(player) / 2);
        Race race = dice.nextInt(3) > 0 ? priest.race() : Race.values()[dice.nextInt(Race.values().length)];
        long seed = dice.nextLong() | 1;
        return Guise.born(Job.FARMER, race, priest.faith(), Kind.TOWN, seed, seed).aged(dice.nextBoolean() ? Age.SMALL : Age.CHILD);
    }

    /** Where somebody small could sleep: a bed or a cradle that is free. */
    static boolean bed(ServerPlayer player) {
        GlobalPos home = Bonds.of(player).hearth(player.getUUID());
        ServerLevel level = home == null ? null : player.level().getServer().getLevel(home.dimension());
        if (level == null) return false;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.getChunk((home.pos().getX() >> 4) + x, (home.pos().getZ() >> 4) + z);
        return free(level, home.pos()) != null || House.bed(level, home.pos(), Vec3.atCenterOf(home.pos()), 14, null) != null;
    }

    /** At the temple: a child without parents finds a home, with one or with two of a family. */
    static List<Choice> adoption(ServerPlayer player, Citizen priest) {
        if (priest.job() != Job.PRIEST || priest.bonded() || !BondConfig.CHILDREN.get()) return List.of();
        Component missing = missing(player, false);
        return List.of(Words.choice("adopt", Words.text("adopt"), missing != null ? missing : Words.text("adopt.cost", GIFT), missing == null, () -> {
            Guise g = orphan(player, priest);
            if (Bonds.of(player).soul(g.seed()) != null) return Answer.say(Words.text("adopt.none"));
            Component who = Words.text("adopt.who." + (g.woman() ? "girl" : "boy") + "." + (g.age() == Age.SMALL ? "small" : "child"), g.name().split(" ")[0], g.people()), likes = Words.text("adopt.likes." + Math.floorMod(g.dice(77), 6));
            Component line = Component.empty().append(Words.pick(priest, "adopt.sure")).append("\n").append(Component.empty().append(who).append(" ").append(likes).withColor(0xFFE08A));
            List<Choice> all = new ArrayList<>();
            all.add(Words.choice("adopt/yes", Words.text("adopt.yes"), null, true, () -> {
                Component why = adopt(player, null, g);
                return why == null ? new Answer(null, false) : Answer.say(why);
            }));
            for (ServerPlayer other : player.level().players()) if (other != player && Kinship.family(player, other) && other.distanceToSqr(player) < 24 * 24) all.add(Words.choice("adopt/with/" + other.getGameProfile().name().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", ""), Words.text("adopt.with", other.getDisplayName()), Words.text("adopt.with.hint"), true,
                    () -> {
                        // nobody is asked for something that cannot be
                        Component bar = bar(player, g);
                        if (bar != null) return Answer.say(bar);
                        return Answer.bye(Component.empty().append(dragonrealms.friends.Asks.ask(player, other, "adopt", false, (a, b) -> {
                            Component why = adopt(a, b, g);
                            if (why != null) for (ServerPlayer p : new ServerPlayer[]{a, b}) p.sendOverlayMessage(why.copy().withColor(0xE9D8B0));
                        }, g.name().split(" ")[0]).copy().withColor(0xE9D8B0)));
                    }));
            all.add(Words.choice("adopt/no", Words.text("baby.no"), null, true, () -> Answer.say(Words.pick(priest, "adopt.fine"))));
            return Answer.ask(line, all);
        }));
    }

    /** @return why it is not possible, or null if nothing is in the way */
    @Nullable
    private static Component bar(ServerPlayer player, Guise g) {
        Component missing = missing(player, false);
        if (missing != null) return missing;
        if (!bed(player)) return Words.text("adopt.bed");
        if (Bonds.of(player).soul(g.seed()) != null) return Words.text("adopt.none");
        return player.isCreative() || player.getInventory().countItem(net.minecraft.world.item.Items.EMERALD) >= GIFT ? null : Words.text("adopt.poor", GIFT);
    }

    /** @return why it is not possible, or null if they come along */
    @Nullable
    private static Component adopt(ServerPlayer player, @Nullable ServerPlayer other, Guise g) {
        Component bar = bar(player, g);
        if (bar != null) return bar;
        Wares.pay(player, GIFT);
        Soul child = born(player, other == null ? null : other.getUUID(), g, true);
        for (ServerPlayer p : other == null ? new ServerPlayer[]{player} : new ServerPlayer[]{player, other}) {
            BondNet.scene(p, "child", Words.text("scene.adopt"), List.of(Words.text("scene.adopt.0", child.title()), Words.text("scene.adopt.1"), Words.text("scene.adopt.2")), -1);
            Wedding.award(p, "child");
        }
        naming(player, child);
        return null;
    }

    /** A click on a cradle: two players who are partners ask for a child there, each for themselves; others are told what it is for. */
    static void cradle(ServerPlayer player, BlockPos at) {
        for (var e : List.copyOf(player.getPassengers())) if (e instanceof Child c && c.age() == Age.BABY) {
            lay(c, player.level(), at);
            return;
        }
        // out of the basket and into the cradle
        if (Nest.of(player.getMainHandItem()) instanceof Nest.Of in && in.soul() != 0 && Bonds.of(player).soul(in.soul()) instanceof Soul asleep && player.getUUID().equals(asleep.birth.nest) && free(player.level(), at) != null) {
            player.getMainHandItem().shrink(1);
            Nest.out(player, asleep, true);
            if (asleep.body instanceof Child c) lay(c, player.level(), at);
            return;
        }
        for (Child c : player.level().getEntitiesOfClass(Child.class, new AABB(at).inflate(0.2), c -> c.age() == Age.BABY)) {
            open(player, c);
            return;
        }
        Bonds bonds = Bonds.of(player);
        UUID me = player.getUUID(), other = bonds.partner(me);
        if (other == null) {
            player.sendOverlayMessage(Words.text(bonds.spouse(me) != null ? "cradle.spouse" : "cradle.alone").withColor(0xE9D8B0));
            return;
        }
        String name = bonds.crest(other).called();
        if (bonds.wishes.containsKey(me)) {
            Vows.ask(player, "cradle", Words.text(bonds.wishes.containsKey(other) ? "cradle.soon" : "cradle.waits", name), (p, yes) -> {
                if (!yes || bonds.wishes.remove(me) == null) return;
                bonds.setDirty();
                p.sendOverlayMessage(Words.text("cradle.taken").withColor(0xE9D8B0));
            });
            return;
        }
        Component missing = missing(player, true);
        if (missing != null) {
            player.sendOverlayMessage(missing.copy().withColor(0xE9D8B0));
            return;
        }
        Vows.ask(player, "wish", Words.text(bonds.wishes.containsKey(other) ? "cradle.too" : "cradle.ask", name), (p, yes) -> {
            if (!yes || !other.equals(bonds.partner(me))) return;
            bonds.wishes.put(me, Kinship.wish(p));
            bonds.setDirty();
            ServerPlayer mate = p.level().getServer().getPlayerList().getPlayer(other);
            if (!bonds.wishes.containsKey(other)) {
                p.sendOverlayMessage(Words.text("cradle.asked", name).withColor(0xE9D8B0));
                if (mate != null) mate.sendOverlayMessage(Words.text("cradle.told", p.getDisplayName()).withColor(0xE9D8B0));
                return;
            }
            for (ServerPlayer one : mate == null ? new ServerPlayer[]{p} : new ServerPlayer[]{p, mate}) BondNet.scene(one, "child", Words.text("scene.wish"), List.of(Words.text("scene.wish.0"), Words.text("scene.wish.1")), -1);
        });
    }

    /** One morning there is somebody in the cradle, who looks a bit like both. @param home the one who is there; one and two: how both looked when they asked for it, that one first */
    static void found(ServerPlayer home, Bonds.Wish one, Bonds.Wish two) {
        Guise a = Guise.unpack(one.guise(), one.seed()), b = Guise.unpack(two.guise(), two.seed());
        Mix blood = Mix.child(a.blood(), b.blood(), 0.36F, home.getRandom());
        Guise g = Guise.child(a, b, blood, home.getRandom().nextBoolean(), Job.FARMER, Age.BABY);
        Soul child = born(home, two.player(), g, false);
        for (ServerPlayer p : parents(home.level().getServer(), child)) {
            BondNet.scene(p, "child", Words.text("scene.found"), List.of(Words.text("scene.found.0"), Words.text(g.woman() ? "scene.found.girl" : "scene.found.boy", g.people()), Words.text(blood.chimera() ? "scene.birth.chimera" : "scene.found.1")), -1);
            Wedding.award(p, "child");
            if (blood.chimera()) Wedding.award(p, "chimera");
            Leader.teach(p, "raise", 40);
        }
        arrives(home, child);
        naming(home, child);
    }

    private static List<ServerPlayer> parents(MinecraftServer server, Soul child) {
        return child.birth.parents.stream().map(id -> server.getPlayerList().getPlayer(id)).filter(Objects::nonNull).toList();
    }

    /** A player as one of the parents. */
    static Guise seen(ServerPlayer player, boolean woman) {
        Hero hero = Hero.of(player);
        Faith faith = Devotion.of(player).faith();
        return Guise.of(hero.born() ? hero.look() : dragonheroes.Look.NONE, woman, faith == null ? Faith.OLD : faith, player.getUUID().getLeastSignificantBits() | 1);
    }

    /** Once a day for every player who is there: how the wait goes on. */
    static void day(ServerPlayer player) {
        Bonds bonds = Bonds.of(player);
        int day = Friendship.day(player);
        if (bonds.hearth(player.getUUID()) == null) return;
        for (var e : List.copyOf(bonds.ties(player.getUUID()).entrySet())) {
            Tie tie = e.getValue();
            int since = expecting(tie);
            if (since < 0) continue;
            // two players who asked for it in a world of before: it will be in the cradle in the morning
            if (e.getKey() == US) {
                Family.born(tie);
                UUID mate = bonds.partner(player.getUUID());
                ServerPlayer other = mate == null ? null : player.level().getServer().getPlayerList().getPlayer(mate);
                if (mate != null) {
                    bonds.wishes.put(player.getUUID(), Kinship.wish(player));
                    Bonds.Wish mine = bonds.wishes.get(player.getUUID());
                    bonds.wishes.put(mate, other != null ? Kinship.wish(other) : new Bonds.Wish(mate, mine.guise(), mate.getLeastSignificantBits() | 1, mine.at()));
                }
                bonds.setDirty();
                continue;
            }
            Soul spouse = bonds.soul(e.getKey());
            if (spouse == null) continue;
            Family.day(player, e.getKey(), tie, spouse);
        }
    }

    /** Everything is ready and somebody has opened the basket: the child of that player and that soul. */
    static void born(ServerPlayer player, long id) {
        Bonds bonds = Bonds.of(player);
        Tie tie = bonds.ties(player.getUUID()).get(id);
        Soul spouse = bonds.soul(id);
        if (tie == null || spouse == null || expecting(tie) < 0) return;
        int joy = Family.joy(tie);
        Family.born(tie);
        Guise one = seen(player, !spouse.guise.woman()), two = spouse.guise;
        Mix blood = Mix.child(one.blood(), two.blood(), 0.36F, player.getRandom());
        Guise g = Guise.child(one, two, blood, player.getRandom().nextBoolean(), Job.FARMER, Age.BABY);
        Soul child = born(player, null, g, false);
        child.birth.kin.add(spouse.id);
        child.birth.joy = joy;
        BondNet.scene(player, "child", Words.text("scene.birth"), List.of(Words.text("scene.birth.0"), Words.text(g.woman() ? "scene.birth.girl" : "scene.birth.boy", g.people()), Words.text(blood.chimera() ? "scene.birth.chimera" : "scene.birth.1")), -1);
        Wedding.award(player, "child");
        if (blood.chimera()) Wedding.award(player, "chimera");
        Leader.teach(player, "raise", 40);
        arrives(player, child);
        naming(player, child);
    }

    /** Into the cradle if one is close, and into the arms of whoever opened the basket otherwise. */
    private static void arrives(ServerPlayer player, Soul soul) {
        GlobalPos home = House.of(player.level().getServer(), soul);
        if (home != null && home.dimension().equals(player.level().dimension()) && home.pos().closerToCenterThan(player.position(), 40) && free(player.level(), home.pos()) != null) appear(player.level(), soul, home.pos());
        if (soul.body == null) Nest.out(player, soul, false);
    }

    /** A body for that soul right beside the player, or null if there is no room. */
    @Nullable
    static Child beside(ServerPlayer player, Soul soul) {
        if (soul.body instanceof Child child) return child;
        Child child = BondContent.CHILD.get().create(player.level(), EntitySpawnReason.EVENT);
        if (child == null) return null;
        Vec3 at = Ground.floor(player.level(), player.position().add(player.getLookAngle().horizontal().normalize()), 1);
        if (at == null) at = player.position();
        child.snapTo(at.x, at.y, at.z, player.getYRot() + 180, 0);
        child.embody(soul);
        if (player.level().addFreshEntity(child)) return child;
        soul.body = null;
        return null;
    }

    private static void naming(ServerPlayer player, Soul soul) {
        PacketDistributor.sendToPlayer(player, new BondNet.Naming(soul.id, soul.name, soul.guise.woman()));
    }

    /** A new soul in the house. */
    private static Soul born(ServerPlayer player, @Nullable UUID other, Guise guise, boolean adopted) {
        Bonds bonds = Bonds.of(player);
        Soul soul = new Soul(guise.seed(), guise.aged(Age.ADULT));
        List<UUID> parents = new ArrayList<>(List.of(player.getUUID()));
        if (other != null) parents.add(other);
        int each = BondConfig.AGE.get(), old = guise.age() == Age.SMALL ? each : guise.age() == Age.CHILD ? each * 2 : 0;
        soul.birth = new Birth(Friendship.day(player) - old, parents, List.of(), guise.age(), adopted);
        Soul spouse = bonds.spouse(player.getUUID());
        if (adopted && spouse != null) soul.birth.kin.add(spouse.id);
        soul.name = guise.name().split(" ")[0];
        soul.owner = player.getUUID();
        soul.life = Soul.Life.HOME;
        bonds.add(soul);
        for (UUID id : parents) if (player.level().getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer p) {
            Chimes.tell(p, Chimes.BOND);
            dragonheroes.Chronicle.learn(p, "children");
            Minds.like(p, soul.id, adopted ? 40 : 70, "born");
        }
        return soul;
    }

    static void name(ServerPlayer player, long id, String name) {
        Soul soul = Bonds.of(player).soul(id);
        name = name.replaceAll("[^\\p{L}\\p{M} '\\-]", "").strip();
        if (soul == null || soul.birth == null || !soul.birth.parents.contains(player.getUUID()) || name.isEmpty()) return;
        soul.name = name.length() > 20 ? name.substring(0, 20) : name;
        if (soul.body instanceof Child child) child.embody(soul);
        Bonds.of(player).setDirty();
        if (soul.birth.named) return;
        soul.birth.named = true;
        var all = player.level().getServer().getPlayerList();
        for (UUID other : soul.birth.parents) if (!other.equals(player.getUUID()) && all.getPlayer(other) instanceof ServerPlayer p) {
            // both of them already know: the news is for the others
            for (ServerPlayer one : all.getPlayers()) if (!soul.birth.parents.contains(one.getUUID())) one.sendSystemMessage(Words.text("news.ours", player.getDisplayName(), p.getDisplayName(), soul.title()).withColor(0xF8D8A8));
            Dear.tell(p, Words.text("news.named", player.getDisplayName(), soul.title()));
            return;
        }
        all.broadcastSystemMessage(Words.text(soul.birth.adopted ? "news.adopted" : "news.born", player.getDisplayName(), soul.title()).withColor(0xF8D8A8), false);
    }

    // ---- being there

    static void appear(ServerLevel level, Soul soul, BlockPos home) {
        Vec3 at;
        BlockPos cradle = soul.birth.age == Age.BABY ? free(level, home) : null;
        if (cradle != null) at = Vec3.atBottomCenterOf(cradle).add(0, CradleBlock.HIGH, 0);
        else {
            List<BlockPos> floor = Ground.around(level, home, 5, 50);
            for (Direction d : Direction.Plane.HORIZONTAL) if (floor.isEmpty()) floor = Ground.around(level, home.relative(d), 5, 50);
            if (floor.isEmpty()) return;
            at = Vec3.atBottomCenterOf(floor.get(level.getRandom().nextInt(floor.size())));
        }
        Child child = BondContent.CHILD.get().create(level, EntitySpawnReason.EVENT);
        if (child == null) return;
        child.snapTo(at.x, at.y, at.z, level.getRandom().nextFloat() * 360, 0);
        child.embody(soul);
        if (!level.addFreshEntity(child)) soul.body = null;
        else if (cradle != null) lay(child, level, cradle);
    }

    static void lay(Child baby, ServerLevel level, BlockPos cradle) {
        baby.stopRiding();
        var state = level.getBlockState(cradle);
        Direction foot = state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.getValue(HorizontalDirectionalBlock.FACING) : Direction.SOUTH;
        float yaw = foot.toYRot();
        // where the feet are is where somebody is: the head lies at the other end
        baby.snapTo(cradle.getX() + 0.5 + foot.getStepX() * 0.24, cradle.getY() + CradleBlock.HIGH, cradle.getZ() + 0.5 + foot.getStepZ() * 0.24, yaw, 0);
        baby.setYBodyRot(yaw);
        baby.setYHeadRot(yaw);
        baby.needsSync = true;
    }

    /** Who may be taken up: a baby in the arms, a small one and a child on the shoulders. */
    static boolean light(Age age) {
        return age == Age.BABY || age == Age.SMALL || age == Age.CHILD;
    }

    static boolean lifts(ServerPlayer player, Child who) {
        Soul soul = who.bond();
        return soul != null && soul.birth != null && light(who.age()) && (own(player, soul) || kin(player, soul));
    }

    /** Up it goes. */
    static void lift(ServerPlayer player, Child who) {
        Soul soul = who.bond();
        if (!lifts(player, who)) return;
        for (var e : List.copyOf(player.getPassengers())) if (e instanceof Child other) down(player, other, null);
        if (who.isSleeping()) who.stopSleeping();
        if (who.visitor != null) shut(who.visitor, who);
        who.games.walk(0);
        if (!who.startRiding(player, true, true)) return;
        joy(who, 2);
        player.sendOverlayMessage(Words.text(who.age() == Age.BABY ? "child.up.baby" : "child.up", soul.name()).withColor(0xE9D8B0));
    }

    /** Down again: where the player says, or into a cradle that is close, or in front of the feet. */
    static void down(ServerPlayer player, Child who, @Nullable BlockPos to) {
        BlockPos cradle = who.age() == Age.BABY ? free(player.level(), to == null ? player.blockPosition() : to) : null;
        who.stopRiding();
        if (cradle != null && cradle.closerToCenterThan(to == null ? player.position() : Vec3.atCenterOf(to), to == null ? 4 : 2)) {
            lay(who, player.level(), cradle);
            return;
        }
        Vec3 at = Ground.floor(player.level(), to == null ? player.position().add(player.getLookAngle().horizontal().normalize()) : Vec3.atBottomCenterOf(to), 1);
        if (at == null) at = player.position();
        who.snapTo(at.x, at.y, at.z, player.getYRot() + 180, 0);
        // a baby does not stay by itself somewhere in the wild
        GlobalPos home = House.of(player.level().getServer(), who.bond());
        if (who.age() == Age.BABY && (home == null || !home.dimension().equals(player.level().dimension()) || !home.pos().closerToCenterThan(player.position(), 48))) {
            Nest.in(player, who);
            player.sendOverlayMessage(Words.text("child.nest.far", who.bond().name()).withColor(0xE9D8B0));
        }
    }

    /** Its parent leaves the game with it: a baby goes on in the basket, the others are at home. */
    static void away(ServerPlayer player, Child who) {
        who.stopRiding();
        if (who.age() == Age.BABY && who.bond() != null && own(player, who.bond())) Nest.in(player, who);
        else who.home(player.level());
    }

    static void joy(Child who, int more) {
        Soul soul = who.bond();
        if (soul != null) soul.birth.joy = Math.clamp(soul.birth.joy + more, 0, 100);
    }

    // ---- speaking with them

    private static boolean own(ServerPlayer player, Soul soul) {
        return soul.birth.parents.contains(player.getUUID());
    }

    /** Whether one of its parents is family of that player. */
    private static boolean kin(ServerPlayer player, Soul soul) {
        Bonds bonds = Bonds.of(player);
        return soul.birth.parents.stream().anyMatch(id -> bonds.family(id, player.getUUID()));
    }

    private static boolean toy(ItemStack stack) {
        return stack.is(BondContent.BALL.get()) || stack.is(BondContent.HORSE.get()) || stack.is(BondContent.DOLL.get());
    }

    private static boolean likes(ItemStack stack) {
        return toy(stack) || stack.is(Items.COOKIE) || stack.is(Items.CAKE) || stack.is(Items.HONEY_BOTTLE) || stack.is(Items.SWEET_BERRIES) || stack.is(Items.APPLE) || stack.is(Items.PUMPKIN_PIE) || stack.is(BlockItemTags.FLOWERS.item()) || stack.is(Items.BOOK) || stack.is(Items.MILK_BUCKET);
    }

    private static Choice choice(String id, Component label, @Nullable Component hint, boolean open, Supplier<Answer> action) {
        return Words.choice("child/" + id, label, hint, open, action);
    }

    /** A child and somebody grown who speaks with it: the same window as with everybody, with less in it. */
    private record With(ServerPlayer player, Child who) implements Parley.Host {
        @Override
        public List<Choice> page(String page) {
            return Nursery.page(this.player, this.who, page);
        }

        @Override
        public Component none(Topic topic) {
            return Words.text("child.none." + (topic == Topic.GIVE || topic == Topic.LEARN ? topic.id : "grown"));
        }

        @Override
        public Window.Head head() {
            Soul soul = this.who.bond();
            return new Window.Head(Component.empty().append(Words.text("age." + this.who.age().id())).append(" · ").append(soul.guise.people()), future(soul), soul.birth.joy, LESSONS.stream().map(soul.birth::lesson).toList());
        }
    }

    private static final String TEACH = "teach";

    private static List<Choice> page(ServerPlayer player, Child who, String page) {
        List<Choice> all = new ArrayList<>();
        Soul soul = who.bond();
        Age age = who.age();
        boolean own = own(player, soul), baby = age == Age.BABY;
        if (page.equals(TEACH)) {
            String shows = shows(player.getMainHandItem());
            for (String lesson : LESSONS) all.add(choice("lesson/" + lesson, Words.text("lesson." + lesson), lesson.equals(shows) ? Words.text("lesson.rank.double", soul.birth.lesson(lesson)) : Words.text("lesson.rank", soul.birth.lesson(lesson)), true, () -> lesson(player, who, lesson)));
            return all;
        }
        switch (Topic.of(page)) {
            case TALK -> {
                if (!baby) all.add(choice("talk", Words.text("child.talk"), null, true, () -> talk(who)).now(60));
            }
            case GIVE -> {
                for (int i = 0; i < 9; i++) {
                    ItemStack held = player.getInventory().getItem(i);
                    int slot = i;
                    if (likes(held)) all.add(choice("gift/" + i, held.getHoverName(), toy(held) ? Words.text("child.toy") : null, true, () -> gift(player, who, slot)).icon(held.copyWithCount(1)));
                }
            }
            case US -> {
                if (light(age) && (own || kin(player, soul))) all.add(choice("carry", Words.text(who.getVehicle() == player ? "child.down" : baby ? "child.carry" : "child.shoulders"), Words.text("child.carry.hint"), true, () -> {
                    if (who.getVehicle() == player) down(player, who, null);
                    else lift(player, who);
                    return new Answer(null, false);
                }).now(61));
                if (baby && own) all.add(choice("nest", Words.text("child.nest"), Words.text("child.nest.hint"), player.getInventory().getFreeSlot() >= 0, () -> {
                    Nest.in(player, who);
                    return new Answer(null, false);
                }).now(59));
                if (baby) all.add(choice("rock", Words.text("child.rock"), null, true, () -> {
                    joy(who, 3);
                    player.level().sendParticles(ParticleTypes.NOTE, who.getX(), who.getY() + 0.8, who.getZ(), 3, 0.2, 0.1, 0.2, 0.5);
                    return Answer.say(Said.pick("bond.dragon_realms.child.rocked", who.getRandom()));
                }).now(58));
                else all.add(choice("play", Words.text("child.play"), null, true, () -> {
                    joy(who, 5);
                    who.games.learn("", Act.PLAY);
                    return Answer.bye(Said.pick("bond.dragon_realms.child.plays", who.getRandom()));
                }).now(58));
                // uncles and aunts too, or whatever one calls them
                if (own || kin(player, soul)) all.add(choice("hug", Words.text("child.hug"), null, true, () -> {
                    joy(who, 4);
                    player.level().sendParticles(ParticleTypes.HEART, who.getX(), who.getY(1.1), who.getZ(), 4, 0.3, 0.2, 0.3, 0);
                    return Answer.say(Said.pick("bond.dragon_realms.child.hugged", who.getRandom()));
                }).now(56));
                if (own && (age == Age.CHILD || age == Age.TEEN)) all.add(choice("walk", Words.text(who.games.walks() ? "child.back" : "child.walk"), null, true, () -> {
                    who.games.walk(who.games.walks() ? 0 : 6000);
                    return Answer.bye(Words.text(who.games.walks() ? "child.walk.yes" : "child.walk.back"));
                }).now(who.games.walks() ? 62 : 40));
                if (own) for (ServerPlayer other : player.level().players()) if (other != player && soul.birth.parents.size() < 4 && !own(other, soul) && Kinship.family(player, other) && other.distanceToSqr(player) < 16 * 16) all.add(choice("raise/" + other.getUUID(), Words.text("child.raise", other.getDisplayName()), Words.text("child.raise.hint"), true, () -> raise(player, who, other)));
            }
            case LEARN -> {
                int more = A_DAY - today(player, soul);
                if (own && !baby) all.add(choice("lesson", Words.text("child.lesson"), more > 0 ? Words.text("child.lesson.more", more) : Words.text("child.lesson.done"), more > 0, () -> {
                    who.parley.turn(TEACH);
                    return Answer.say(Words.text("lesson.which"));
                }).door());
            }
            case MORE -> {
                if (own) all.add(choice("rename", Words.text("child.rename"), null, true, () -> {
                    naming(player, soul);
                    return new Answer(null, false);
                }));
            }
            case null, default -> {
            }
        }
        return all;
    }

    private static Answer talk(Child who) {
        String age = who.age().id();
        int n = Said.count("bond.dragon_realms.child.ask." + age + ".q");
        if (n == 0 || who.getRandom().nextInt(3) == 0) {
            joy(who, 1);
            return Answer.say(Said.pick("bond.dragon_realms.child." + age, who.getRandom()));
        }
        int q = who.getRandom().nextInt(n);
        List<Choice> answers = new ArrayList<>();
        // all of them are good, each in its way
        for (int i = 0; i < 3; i++) {
            int worth = i == 0 ? 4 : 3;
            answers.add(choice("say/" + q + "/" + i, Words.text("child.ask." + age + ".a" + q + "." + i), null, true, () -> {
                joy(who, worth);
                return Answer.say(Said.pick("bond.dragon_realms.child.answered", who.getRandom()));
            }));
        }
        return Answer.ask(Words.text("child.ask." + age + ".q." + q), answers);
    }

    private static Answer gift(ServerPlayer player, Child who, int slot) {
        ItemStack held = player.getInventory().getItem(slot);
        if (!likes(held)) return Answer.nothing();
        boolean toy = toy(held);
        joy(who, toy ? 14 : 7);
        if (!player.isCreative()) held.shrink(1);
        return Answer.say(Said.pick("bond.dragon_realms.child." + (toy ? "toy" : "sweet"), who.getRandom()));
    }

    /** Somebody else of the family looks after it from now on, if they want to. */
    private static Answer raise(ServerPlayer player, Child who, ServerPlayer other) {
        Soul soul = who.bond();
        player.sendOverlayMessage(dragonrealms.friends.Asks.ask(player, other, "raise", false, (a, b) -> {
            if (soul.birth.parents.contains(b.getUUID())) return;
            soul.birth.parents.add(b.getUUID());
            Minds.like(b, soul.id, 60, "raise");
            Bonds.of(b).setDirty();
            for (ServerPlayer p : new ServerPlayer[]{a, b}) {
                p.sendOverlayMessage(Words.text("child.raised", soul.title()).withColor(0xF8D8A8));
                Chimes.tell(p, Chimes.BOND);
            }
        }, soul.title()).copy().withColor(0xE9D8B0));
        return new Answer(null, false);
    }

    static void open(ServerPlayer player, Child who) {
        Soul soul = who.bond();
        if (who.visitor != null && who.visitor != player) {
            player.sendOverlayMessage(Component.translatable("talk.dragon_realms.busy.other", soul.title(), who.visitor.getDisplayName()).withColor(0xE9E0CE));
            return;
        }
        if (who.isSleeping()) {
            player.sendOverlayMessage(Words.text("child.sleeps", soul.title()).withColor(0xE9D8B0));
            return;
        }
        who.visitor = player;
        who.parley.begin("");
        int day = Friendship.day(player);
        Component line = !own(player, soul) && who.age() != Age.BABY && kin(player, soul) ? Said.pick("bond.dragon_realms.child.hello.kin", who.getRandom(), player.getDisplayName()) : Said.pick("bond.dragon_realms.child.hello." + who.age().id(), who.getRandom());
        // now and then they have something for their parents
        if (own(player, soul) && (who.age() == Age.CHILD || who.age() == Age.SMALL) && day - soul.birth.told >= 2 && who.getRandom().nextInt(3) == 0) {
            soul.birth.told = day;
            ItemStack drawing = new ItemStack(BondContent.DRAWING.get());
            drawing.set(DataComponents.CUSTOM_NAME, Component.translatable("bond.dragon_realms.drawing." + who.getRandom().nextInt(6), soul.shortName()).withStyle(s -> s.withItalic(false)));
            Folks.give(player, drawing);
            line = Words.text("child.drawing");
        }
        who.parley.send(player, who.getId(), new With(player, who), line);
    }

    static void bye(ServerPlayer player, Child who) {
        if (who.visitor == player) who.visitor = null;
    }

    private static void shut(ServerPlayer player, Child who) {
        who.visitor = null;
        PacketDistributor.sendToPlayer(player, new Window.Shut(who.getId()));
    }

    static void choose(ServerPlayer player, Child who, Identifier id) {
        Soul soul = who.bond();
        if (who.visitor != player || soul == null || player.distanceToSqr(who) > 64) {
            shut(player, who);
            return;
        }
        With with = new With(player, who);
        if (who.parley.moves(id)) {
            who.parley.send(player, who.getId(), with, who.parley.dropped(who.getRandom()));
            return;
        }
        Choice choice = who.parley.find(with, id);
        Answer answer = choice == null ? Answer.nothing() : choice.action().get();
        Bonds.of(player).setDirty();
        who.parley.hears(answer, false);
        if (answer.stays()) who.parley.send(player, who.getId(), with, answer.line());
        else {
            shut(player, who);
            if (answer.line() != null) Said.tell(who, answer.line());
        }
    }

    // ---- lessons

    private static int today(ServerPlayer player, Soul soul) {
        return soul.birth.taught == Friendship.day(player) ? soul.birth.times : 0;
    }

    private static Answer lesson(ServerPlayer player, Child who, String lesson) {
        Soul soul = who.bond();
        int day = Friendship.day(player), today = today(player, soul);
        if (!LESSONS.contains(lesson) || !own(player, soul) || today >= A_DAY || who.age() == Age.BABY || who.games.lesson != null) return Answer.nothing();
        if (soul.birth.taught != day) soul.birth.watched = 0;
        soul.birth.taught = day;
        soul.birth.times = today + 1;
        // with the thing itself in the hand it understands it twice as well
        who.games.learn(lesson.equals(shows(player.getMainHandItem())) ? lesson + "+" : lesson, switch (lesson) {
            case "sword", "bow", "stealth" -> Act.PLAY;
            case "magic" -> Act.CAST;
            case "craft", "mining" -> Act.HAMMER;
            case "faith" -> Act.PRAY;
            case "trade" -> Act.READ;
            default -> Act.CROUCH;
        });
        return Answer.bye(Words.text("lesson." + lesson + ".begin"));
    }

    /** What somebody teaches with that in the hand, or nothing. */
    static String shows(ItemStack held) {
        if (held.isEmpty()) return "";
        if (held.getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem || held.is(ItemTags.ARROWS)) return "bow";
        if (Arms.holy(held) || held.is(ItemTags.CANDLES)) return "faith";
        if (Arms.magic(held) || held.is(Items.ENCHANTED_BOOK)) return "magic";
        if (held.is(ItemTags.PICKAXES) || held.is(ItemTags.STONE_CRAFTING_MATERIALS)) return "mining";
        if (held.is(ItemTags.HOES) || held.is(Items.SHEARS) || held.is(BlockItemTags.FLOWERS.item()) || held.is(ItemTags.SAPLINGS) || held.is(Items.WHEAT_SEEDS) || held.is(Items.BONE_MEAL) || held.is(Items.WHEAT)) return "nature";
        if (held.is(Items.EMERALD) || held.is(Items.GOLD_INGOT) || held.is(Items.GOLD_NUGGET)) return "trade";
        if (held.is(Items.IRON_INGOT) || held.is(Items.COPPER_INGOT) || held.is(ItemTags.PLANKS) || held.is(Items.ANVIL)) return "craft";
        if (held.has(DataComponents.FOOD) || held.is(Items.BOWL) || held.is(Items.SUGAR)) return "cooking";
        if (held.is(Items.FEATHER) || held.is(Items.TRIPWIRE_HOOK) || held.is(Items.LEATHER) || Arms.damage(held) > 0 && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(held.getItem()).getPath().contains("dagger")) return "stealth";
        return Arms.damage(held) > 0 || held.is(Items.STICK) ? "sword" : "";
    }

    /** It has seen that long enough. */
    static void saw(ServerLevel level, Child who, String lesson, ServerPlayer parent) {
        Soul soul = who.bond();
        if (soul == null || !own(parent, soul)) return;
        int day = Friendship.day(parent);
        if (soul.birth.taught != day) {
            soul.birth.taught = day;
            soul.birth.times = soul.birth.watched = 0;
        }
        if (soul.birth.watched >= SEEN) return;
        soul.birth.watched++;
        parent.sendOverlayMessage(Words.text("lesson.saw", soul.name(), Words.text("lesson." + lesson)).withColor(0xBFE0A8));
        learnt(level, who, lesson, parent);
    }

    static void learnt(ServerLevel level, Child who, String lesson, @Nullable ServerPlayer parent) {
        Soul soul = who.bond();
        if (lesson.isEmpty() || soul == null) return;
        boolean well = lesson.endsWith("+");
        if (well) lesson = lesson.substring(0, lesson.length() - 1);
        int before = soul.birth.lesson(lesson), now = soul.birth.lessons.merge(lesson, well ? 2 : 1, Integer::sum);
        joy(who, 3);
        Said.tell(who, Words.text("lesson." + lesson + ".end"));
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY(1), who.getZ(), 10, 0.3, 0.4, 0.3, 0);
        if (parent != null) {
            Chimes.tell(parent, Chimes.LEARN);
            Leader.teach(parent, "raise", 15);
            for (int step : new int[]{4, 9, 15}) if (before < step && now >= step) Band.tell(parent, Words.text("lesson.step." + step, soul.name(), Words.text("lesson." + lesson), soul.guise.dressed(calling(soul)).title()));
        }
        Bonds.of(level.getServer()).setDirty();
    }

    /** What it is good at and what it will be, for the window. */
    private static List<Component> future(Soul soul) {
        String best = best(soul);
        return best.isEmpty() ? List.of() : List.of(Words.text("child.future", Words.text("lesson." + best), soul.guise.dressed(calling(soul)).title()));
    }

    // ---- growing up

    private static Age age(int days) {
        int each = BondConfig.AGE.get();
        return days < each ? Age.BABY : days < each * 2 ? Age.SMALL : days < each * 3 ? Age.CHILD : days < each * 4 ? Age.TEEN : Age.ADULT;
    }

    /** What it has learnt best, or nothing if it has hardly learnt anything. */
    private static String best(Soul soul) {
        String best = "";
        int most = 1;
        for (String lesson : LESSONS) if (soul.birth.lesson(lesson) > most) {
            most = soul.birth.lesson(lesson);
            best = lesson;
        }
        return best;
    }

    /** What it will be, as it was brought up. */
    private static Job calling(Soul soul) {
        return switch (best(soul)) {
            case "sword" -> Job.GUARD;
            case "magic" -> Job.MAGE;
            case "craft" -> Job.SMITH;
            case "faith" -> Job.PRIEST;
            case "nature" -> Job.TAMER;
            case "bow", "stealth" -> Job.HUNTER;
            case "mining" -> Job.MINER;
            case "cooking" -> Job.COOK;
            case "trade" -> Job.MERCHANT;
            default -> List.of(Job.FARMER, Job.COOK, Job.MINER, Job.TAMER).get(soul.guise.dice(90) % 4);
        };
    }

    private static dragonrealms.saga.Craft craft(String lesson) {
        return switch (lesson) {
            case "sword" -> dragonrealms.saga.Craft.BLADE;
            case "bow" -> dragonrealms.saga.Craft.BOW;
            case "stealth" -> dragonrealms.saga.Craft.SHADOW;
            case "magic" -> dragonrealms.saga.Craft.MAGIC;
            case "faith" -> dragonrealms.saga.Craft.FAITH;
            case "craft" -> dragonrealms.saga.Craft.FORGE;
            case "mining" -> dragonrealms.saga.Craft.MINING;
            case "trade" -> dragonrealms.saga.Craft.TRADE;
            default -> dragonrealms.saga.Craft.LAND;
        };
    }

    /** Birthdays, for all children of this world. */
    static void grow(MinecraftServer server) {
        Bonds bonds = Bonds.of(server);
        int day = Minds.day(server.overworld());
        for (Soul soul : List.copyOf(bonds.souls())) {
            if (soul.birth == null || soul.birth.grown() || soul.life != Soul.Life.HOME || age(day - soul.birth.day).ordinal() >= soul.birth.age.ordinal()) continue;
            // not while everybody is away: they do not want to miss it
            List<ServerPlayer> parents = soul.birth.parents.stream().map(id -> server.getPlayerList().getPlayer(id)).filter(Objects::nonNull).toList();
            if (parents.isEmpty()) continue;
            // one step at a time, however long nobody was here
            soul.birth.age = Age.values()[soul.birth.age.ordinal() - 1];
            boolean grown = soul.birth.grown();
            if (grown) {
                soul.guise = soul.guise.dressed(calling(soul));
                // what they were taught as children is what they are good at now
                var sagas = dragonrealms.saga.Sagas.of(server);
                soul.told = true;
                sagas.raise(soul.id, soul.guise, Math.min(30, 6 + soul.birth.lessons.values().stream().mapToInt(Integer::intValue).sum() + soul.birth.joy / 20), 0);
                soul.birth.lessons.forEach((lesson, times) -> sagas.earn(soul.id, soul.guise, craft(lesson), 45 * times));
                soul.birth.nest = null;
                soul.level = sagas.of(soul.id, soul.guise).level();
                soul.health = -1;
            }
            int face = soul.body == null ? -1 : soul.body.entity().getId();
            if (soul.body instanceof Child child) {
                if (grown) child.discard();
                else child.embody(soul);
            }
            String key = "scene.grow." + soul.birth.age.name().toLowerCase(Locale.ROOT);
            for (ServerPlayer p : parents) {
                BondNet.scene(p, "grow", Words.text("scene.grow", soul.title()), List.of(Words.text(key + ".0", soul.title()), Words.text(key + ".1", soul.guise.title()), Words.text(key + ".2")), grown ? -1 : face);
                Chimes.tell(p, Chimes.BOND);
                Leader.teach(p, "raise", 40);
                if (grown) Wedding.award(p, "grown");
            }
            bonds.setDirty();
        }
    }
}
