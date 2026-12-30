package dragonrealms.people;

import dragonheroes.Chimes;
import dragonheroes.Hero;
import dragonheroes.Stat;
import dragonrealms.DragonRealms;
import dragonrealms.crime.Law;
import dragonrealms.faith.Devotions;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Life on the roads and in the squares: from time to time, never often, something happens near a player. They are told once and in a few words;
 * nothing of it has to be done, and nothing is left behind.
 */
public final class Happenings {
    /** What can happen; the first ones in the open, the others in a place. */
    enum Sort {CARAVAN, PEDDLER, PILGRIMS, BARD, AMBUSH, WOUNDED, WOLVES, RAID, FIRE, COLLECTOR, SHOW}

    /** Those who have come to attack a place, until the last one is gone. */
    private static final class Raid {
        final Town town;
        final List<Mob> foes;
        final long until;
        final Map<UUID, Integer> helped = new HashMap<>();
        final int many;
        final boolean wolves;

        Raid(Town town, List<Mob> foes, long until, boolean wolves) {
            this.town = town;
            this.foes = foes;
            this.until = until;
            this.many = foes.size();
            this.wolves = wolves;
        }
    }

    private static final Map<UUID, Long> NEXT = new HashMap<>();
    private static final Map<UUID, Sort> LAST = new HashMap<>();
    private static final List<Raid> RAIDS = new ArrayList<>();
    /** a burning cart: what has been put there, to be taken away again */
    private static final Map<BlockPos, Long> CARTS = new HashMap<>();
    private static ServerLevel cartsIn;

    private Happenings() {
    }

    static void clear() {
        NEXT.clear();
        LAST.clear();
        RAIDS.clear();
        CARTS.clear();
        cartsIn = null;
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("road." + DragonRealms.ID + "." + key, with);
    }

    private static Component any(Citizen who, String key, Object... with) {
        String k = "road." + DragonRealms.ID + "." + key;
        int n = Said.count(k);
        return Component.translatable(n == 0 ? k : k + "." + who.getRandom().nextInt(n), with);
    }

    private static void tell(ServerPlayer player, int color, String key, Object... with) {
        player.sendOverlayMessage(text(key, with).withColor(color));
    }

    // ---- when

    static void tick(ServerLevel level) {
        if (!RAIDS.isEmpty()) raids(level);
        if (!CARTS.isEmpty() && cartsIn == level) carts(level, false);
        if (!PeopleConfig.EVENTS.get() || level.dimension() != Level.OVERWORLD) return;
        long now = level.getGameTime();
        int pause = PeopleConfig.EVENT_MINUTES.get() * 1200;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive() || player.isCreative() && !Town.TRIES) continue;
            Long at = NEXT.get(player.getUUID());
            if (at == null || at > now + pause * 3L) {
                NEXT.put(player.getUUID(), now + pause / 2 + level.getRandom().nextInt(pause));
                continue;
            }
            if (now < at) continue;
            // companions have it together
            boolean done = begin(level, player, null);
            for (ServerPlayer other : level.players()) if (other == player || other.distanceToSqr(player) < 96 * 96) NEXT.put(other.getUUID(), now + (done ? pause * 2 / 3 + level.getRandom().nextInt(pause) : 1200));
        }
    }

    /** Something that fits where and when the player is. @return whether something has begun */
    static boolean begin(ServerLevel level, ServerPlayer player, @Nullable Sort wanted) {
        var dice = level.getRandom();
        Realm here = Realms.of(level).at(player.position());
        boolean dark = level.isDarkOutside(), open = level.canSeeSky(player.blockPosition());
        List<Sort> fit = new ArrayList<>();
        if (here == null) {
            if (!open || player.getY() < level.getSeaLevel() - 6 || player.isPassenger() || player.isFallFlying()) return false;
            if (!dark) fit.addAll(List.of(Sort.CARAVAN, Sort.PEDDLER, Sort.PILGRIMS, Sort.BARD, Sort.WOUNDED));
            fit.add(Sort.AMBUSH);
            if (dark) fit.add(Sort.WOUNDED);
        } else {
            Town town = Town.of(level, here);
            if (town.people().size() < 4) return false;
            if (dark && !here.kind().walled()) fit.addAll(List.of(Sort.RAID, Sort.WOLVES));
            if (!dark) fit.addAll(List.of(Sort.FIRE, Sort.PEDDLER, Sort.SHOW));
            if (!dark && here.kind().small()) fit.add(Sort.COLLECTOR);
        }
        // bands and wolves are for those who can stand up to them
        if (wanted == null && level.players().stream().anyMatch(p -> p.distanceToSqr(player) < 96 * 96 && Folks.green(p))) fit.removeAll(List.of(Sort.AMBUSH, Sort.RAID, Sort.WOLVES));
        if (fit.isEmpty()) return false;
        // not the same thing twice
        if (fit.size() > 1) fit.remove(LAST.get(player.getUUID()));
        Sort sort = wanted != null ? wanted : fit.get(dice.nextInt(fit.size()));
        LAST.put(player.getUUID(), sort);
        return switch (sort) {
            case CARAVAN -> caravan(level, player);
            case PEDDLER -> here == null ? travels(level, player, "peddler", "peddler") : stays(level, player, here, "peddler", "peddler.town");
            case BARD -> travels(level, player, "bard", "bard");
            case SHOW -> here != null && stays(level, player, here, "bard", "bard.town");
            case PILGRIMS -> pilgrims(level, player);
            case AMBUSH -> ambush(level, player);
            case WOUNDED -> wounded(level, player);
            case RAID, WOLVES -> here != null && raid(level, player, Town.of(level, here), sort == Sort.WOLVES);
            case FIRE -> here != null && fire(level, player, Town.of(level, here));
            case COLLECTOR -> here != null && collector(level, player, here);
        };
    }

    // ---- on the road

    /** Comes from some forty steps away and passes by the player on the way to the other side. */
    @Nullable
    private static Citizen comes(ServerLevel level, ServerPlayer player, String role) {
        BlockPos from = Roads.place(level, player.position(), 30, 42);
        Citizen who = from == null ? null : Roads.guest(level, Vec3.atBottomCenterOf(from), role, level.getRandom().nextInt(100000), 0, 1);
        if (who == null) return null;
        Vec3 way = player.position().subtract(who.position()).multiply(1, 0, 1).normalize();
        Vec3 past = player.position().add(way.yRot(0.6F).scale(2.5));
        who.routine.travel(past, past.add(way.scale(110)));
        return who;
    }

    private static boolean travels(ServerLevel level, ServerPlayer player, String role, String key) {
        Citizen who = comes(level, player, role);
        if (who == null) return false;
        tell(player, 0xFFE08A, key);
        return true;
    }

    private static boolean caravan(ServerLevel level, ServerPlayer player) {
        Citizen first = comes(level, player, "caravan");
        if (first == null) return false;
        for (int i = 0; i < 2; i++) {
            Citizen guard = Roads.guest(level, first.position(), "guard", level.getRandom().nextInt(100000), 1, 4);
            if (guard != null) guard.accompany(first, level.getGameTime() + 24000);
        }
        var mule = EntityTypes.MULE.create(level, EntitySpawnReason.EVENT);
        if (mule != null) {
            mule.snapTo(first.getX(), first.getY(), first.getZ() + 1, first.getYRot(), 0);
            mule.setTamed(true);
            mule.setChest(true);
            mule.addTag(BEAST);
            level.addFreshEntity(mule);
            mule.setLeashedTo(first, true);
            first.beast = mule;
        }
        tell(player, 0xFFE08A, "caravan");
        return true;
    }

    /** beasts that came with somebody and go with them */
    static final String BEAST = "dragon_realms_road";

    private static boolean pilgrims(ServerLevel level, ServerPlayer player) {
        Citizen first = comes(level, player, "priest");
        if (first == null) return false;
        Faith faith = Faith.values()[level.getRandom().nextInt(3)];
        Guise g = first.guise();
        first.become(new Guise(Job.PRIEST, g.race(), faith, Kind.TOWN, g.woman(), g.shape(), g.main(), g.accent(), g.livery(), g.seed()));
        for (int i = 0; i < 2 + level.getRandom().nextInt(2); i++) {
            Citizen one = Roads.guest(level, first.position(), "pilgrim", level.getRandom().nextInt(100000), 1, 5);
            if (one != null) one.accompany(first, level.getGameTime() + 24000);
        }
        tell(player, 0xFFE08A, "pilgrims");
        return true;
    }

    private static boolean wounded(ServerLevel level, ServerPlayer player) {
        BlockPos at = Roads.place(level, player.position(), 22, 34);
        Citizen who = at == null ? null : Roads.guest(level, Vec3.atBottomCenterOf(at), "wounded", level.getRandom().nextInt(100000), 0, 1);
        if (who == null) return false;
        who.setHealth(who.getMaxHealth() * 0.3F);
        who.captive(true);
        who.leaves = level.getGameTime() + 7200;
        tell(player, 0xFFC860, "wounded", Hints.steps(player.position(), at));
        level.playSound(null, at, SoundEvents.PILLAGER_HURT, SoundSource.NEUTRAL, 1.6F, 1.1F);
        return true;
    }

    /** Either somebody else is being robbed, or it is the turn of the player. */
    private static boolean ambush(ServerLevel level, ServerPlayer player) {
        int strength = Stat.level(Hero.of(player)), many = Math.min(4, 2 + strength / 30);
        if (level.getRandom().nextBoolean() || strength < 6) {
            Citizen victim = comes(level, player, "peddler");
            if (victim == null) return false;
            victim.role("robbed");
            List<Citizen> band = Roads.bandits(level, victim.position(), many, 4, 8);
            for (Citizen b : band) b.fight.provoked(victim);
            victim.fear.of(band.isEmpty() ? victim : band.getFirst(), 200);
            tell(player, 0xFF8A70, "robbed", Hints.steps(player.position(), victim.blockPosition()));
        } else {
            List<Citizen> band = Roads.bandits(level, player.position(), many, 16, 24);
            if (band.isEmpty()) return false;
            band.getFirst().say("road." + DragonRealms.ID + ".purse");
            for (Citizen b : band) b.fight.chase(player);
            tell(player, 0xFF6048, "ambush");
        }
        Chimes.tell(player, Chimes.WHISTLE);
        return true;
    }

    // ---- in a place

    private static boolean stays(ServerLevel level, ServerPlayer player, Realm here, String role, String key) {
        Town town = Town.of(level, here);
        if (role.equals("bard") && town.musician() != null) return false;
        Room square = town.square();
        if (square.floor.isEmpty()) return false;
        BlockPos at = square.floor.get(level.getRandom().nextInt(square.floor.size()));
        Citizen who = Roads.guest(level, Vec3.atBottomCenterOf(at), role, level.getRandom().nextInt(100000), 0, 3);
        if (who == null) return false;
        who.leaves = level.getGameTime() + 6000;
        if (role.equals("bard")) {
            town.plays(who);
            who.routine.plays(5000);
        }
        tell(player, 0xFFE08A, key);
        return true;
    }

    private static boolean collector(ServerLevel level, ServerPlayer player, Realm here) {
        Citizen who = Roads.guest(level, player.position(), "collector", level.getRandom().nextInt(100000), 10, 18);
        if (who == null) return false;
        who.leaves = level.getGameTime() + 2400;
        Citizen guard = Roads.guest(level, who.position(), "guard", level.getRandom().nextInt(100000), 1, 3);
        if (guard != null) guard.accompany(who, level.getGameTime() + 2400);
        who.errandTo = player;
        tell(player, 0xFFC860, "collector");
        return true;
    }

    /** A cart of hay in the middle of the street. It burns by itself and nothing else does; those who live there see to it. */
    private static boolean fire(ServerLevel level, ServerPlayer player, Town town) {
        if (!CARTS.isEmpty() || town.fire() != null) return false;
        Room square = town.square();
        for (int i = 0; i < 30 && !square.floor.isEmpty(); i++) {
            BlockPos at = square.floor.get(level.getRandom().nextInt(square.floor.size()));
            if (at.distToCenterSqr(player.position()) < 36) continue;
            boolean wide = true;
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 3, 1))) wide &= level.getBlockState(p).isAir();
            if (!wide) continue;
            cartsIn = level;
            long until = level.getGameTime() + 2400;
            for (BlockPos p : new BlockPos[]{at, at.east(), at.above()}) {
                level.setBlock(p, Blocks.HAY_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
                CARTS.put(p.immutable(), until);
            }
            // laid there without its first tick a flame never spreads nor dies
            for (BlockPos p : new BlockPos[]{at.above(2), at.east().above(), at.north(), at.east().south(), at.west()}) if (level.getBlockState(p).isAir()) {
                level.setBlock(p, Blocks.FIRE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE);
                CARTS.put(p.immutable(), until);
            }
            town.burn(at.above(2));
            town.tell(Tidings.tell(level, town.realm, Tidings.Sort.FIRE, 0, "", Component.empty(), null), Vec3.atCenterOf(at));
            tell(player, 0xFF8A50, "fire");
            return true;
        }
        return false;
    }

    /** What is left of the cart is taken away. */
    static void carts(ServerLevel level, boolean now) {
        CARTS.entrySet().removeIf(e -> {
            if (!now && e.getValue() > level.getGameTime() || !level.isLoaded(e.getKey())) return false;
            var state = level.getBlockState(e.getKey());
            if (state.is(Blocks.HAY_BLOCK) || state.is(Blocks.FIRE)) level.removeBlock(e.getKey(), false);
            return true;
        });
    }

    static void stopping() {
        if (cartsIn != null) carts(cartsIn, true);
    }

    // ---- attacks

    private static boolean raid(ServerLevel level, ServerPlayer player, Town town, boolean wolves) {
        if (RAIDS.stream().anyMatch(r -> r.town == town)) return false;
        int strength = Stat.level(Hero.of(player)), many = (wolves ? 3 : 4) + Math.min(5, strength / 14) + (town.realm.kind().small() ? 0 : 2);
        double turn = level.getRandom().nextDouble() * Math.PI * 2;
        Vec3 centre = Vec3.atBottomCenterOf(town.realm.centre()), from = centre.add(Math.cos(turn) * town.realm.kind().radius * 0.62, 0, Math.sin(turn) * town.realm.kind().radius * 0.62);
        List<Mob> foes = new ArrayList<>();
        boolean people = !wolves && level.getRandom().nextInt(3) == 0;
        if (people) foes.addAll(Roads.bandits(level, from, Math.min(6, many), 0, 6));
        else for (int i = 0; i < many; i++) {
            BlockPos at = Roads.place(level, from, 0, 7);
            if (at == null) continue;
            EntityType<? extends Mob> kind = wolves ? EntityTypes.WOLF : switch (level.getRandom().nextInt(strength > 25 ? 7 : 5)) {
                case 0, 1 -> EntityTypes.ZOMBIE;
                case 2 -> EntityTypes.SKELETON;
                case 3 -> EntityTypes.SPIDER;
                case 5 -> EntityTypes.VINDICATOR;
                case 6 -> EntityTypes.WITCH;
                default -> EntityTypes.HUSK;
            };
            Mob mob = kind.create(level, EntitySpawnReason.EVENT);
            if (mob == null) continue;
            mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            if (mob.isBaby()) mob.setBaby(false);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.EVENT, null);
            if (mob.isBaby()) mob.setBaby(false);
            mob.addTag(BEAST);
            if (wolves) {
                mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(18 + strength / 3.0);
                mob.setHealth(mob.getMaxHealth());
            }
            if (level.addFreshEntity(mob)) foes.add(mob);
        }
        if (foes.size() < 2) return false;
        RAIDS.add(new Raid(town, foes, level.getGameTime() + 5000, wolves));
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 3, 0.8F);
        for (ServerPlayer p : level.players()) if (town.realm.contains(p.position())) tell(p, 0xFF6048, wolves ? "wolves" : "raid", town.realm.name());
        town.search(from, 6, 1200);
        return true;
    }

    private static void raids(ServerLevel level) {
        for (Raid raid : List.copyOf(RAIDS)) {
            if (raid.town.level != level) continue;
            raid.foes.removeIf(m -> !m.isAlive() || m.isRemoved());
            // they go for whoever lives there, and for who stands in their way
            for (Mob mob : raid.foes) if ((mob.getTarget() == null || !mob.getTarget().isAlive()) && !(mob instanceof Citizen)) {
                Citizen prey = raid.town.people().stream().filter(c -> c.isAlive() && !c.isSleeping()).min(java.util.Comparator.comparingDouble(c -> c.distanceToSqr(mob))).orElse(null);
                if (prey != null && prey.distanceToSqr(mob) < 20 * 20) mob.setTarget(prey);
                else if (mob.getNavigation().isDone()) {
                    Vec3 to = Vec3.atBottomCenterOf(raid.town.realm.centre()), way = to.subtract(mob.position());
                    Vec3 next = way.length() < 14 ? to : mob.position().add(way.normalize().scale(14));
                    BlockPos at = Roads.surface(level, next.x, next.z);
                    if (at != null) mob.getNavigation().moveTo(at.getX(), at.getY(), at.getZ(), 1.05);
                }
            }
            boolean over = raid.foes.isEmpty();
            if (!over && level.getGameTime() < raid.until) continue;
            RAIDS.remove(raid);
            for (Mob mob : raid.foes) mob.discard();
            dragonrealms.accord.Courts.raided(level, raid.town.realm, over);
            if (over) saved(level, raid);
        }
    }

    /** The last one has fallen: whoever has helped is thanked. */
    private static void saved(ServerLevel level, Raid raid) {
        ServerPlayer best = null;
        for (ServerPlayer player : level.players()) {
            Integer n = raid.helped.get(player.getUUID());
            if (n == null) continue;
            int pay = 4 + 3 * n;
            Wares.give(player, new ItemStack(Items.EMERALD, Math.min(30, pay)));
            Law.regard(player, raid.town.realm, 6 + 2 * Math.min(4, n), 100);
            tell(player, 0xA8E8A0, "raid.won", raid.town.realm.name(), Math.min(30, pay));
            Chimes.tell(player, Chimes.CONQUEST, 0.7F, 1);
            Skill.teach(player, "defend", 30);
            if (best == null || n > raid.helped.get(best.getUUID())) best = player;
        }
        Vec3 at = Vec3.atCenterOf(raid.town.realm.centre());
        if (best != null) raid.town.tell(Tidings.tell(level, raid.town.realm, Tidings.Sort.DEFENDED, 0, best.getGameProfile().name(), Component.empty(), best.getUUID()), at);
        else raid.town.tell(Tidings.tell(level, raid.town.realm, Tidings.Sort.RAID, 0, "", Component.empty(), null), at);
        for (Citizen c : raid.town.people()) if (c.awake() && c.getRandom().nextInt(4) == 0) {
            c.act(Act.CHEER);
            if (best != null) Minds.remember(best, c, Deed.HELPED);
        }
    }

    /** Somebody has killed one of those who attack. */
    static void killed(ServerPlayer player, Entity dead) {
        for (Raid raid : RAIDS) if (dead instanceof Mob mob && raid.foes.remove(mob)) {
            raid.helped.merge(player.getUUID(), 1, Integer::sum);
            if (!raid.foes.isEmpty()) tell(player, 0xFFC860, "raid.left", raid.foes.size());
        }
    }

    // ---- talking with those who come and go

    static void register() {
        Talk.opener(2, (player, who) -> switch (who.role()) {
            case "wounded" -> who.isCaptive() ? Answer.ask(any(who, "wounded.ask"), aid(player, who)) : null;
            case "robbed" -> Answer.say(any(who, "robbed.thanks"));
            case "caravan" -> Answer.say(any(who, "caravan.hello"));
            case "peddler" -> Answer.say(any(who, "peddler.hello"));
            case "bard" -> Answer.say(song(player, who));
            case "priest" -> Answer.say(any(who, "pilgrims.hello"));
            case "collector" -> toll(player, who);
            case "ward" -> Answer.say(any(who, "ward.hello"));
            default -> null;
        });
        Talk.options(Topic.WORK, 6, (player, who) -> {
            if (!who.role().equals("priest") || !who.guest) return List.of();
            return List.of(new Choice(id("bless"), text("bless"), Component.translatable("talk." + DragonRealms.ID + ".emerald"), Law.affords(player, 1), () -> {
                if (!Wares.pay(player, 1)) return Answer.nothing();
                Devotions.bless(player, who.faith(), Devotions.BLESSING / 3);
                return Answer.bye(any(who, "bless.said"));
            }).now(62));
        });
        Talk.options(Topic.WORK, 6, (player, who) -> !who.role().equals("bard") ? List.of() : List.of(new Choice(id("song"), text("song"), Component.translatable("talk." + DragonRealms.ID + ".emerald"), Law.affords(player, 1), () -> {
            if (!Wares.pay(player, 1)) return Answer.nothing();
            who.routine.plays(700);
            Minds.remember(player, who, Deed.PAID);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 200));
            return Answer.bye(any(who, "song.said"));
        }).now(62)));
    }

    private static Identifier id(String path) {
        return DragonRealms.id("road/" + path);
    }

    /** They sing about those who listen, if there is something to sing about. */
    private static Component song(ServerPlayer player, Citizen who) {
        Tidings.News feat = Tidings.of(player.level()).feat(player.level(), player.getUUID());
        return feat != null ? any(who, "bard.feat", player.getGameProfile().name(), feat.what()) : any(who, "bard.hello");
    }

    private static List<Choice> aid(ServerPlayer player, Citizen who) {
        List<Choice> all = new ArrayList<>();
        ItemStack hand = player.getMainHandItem();
        boolean food = hand.has(DataComponents.FOOD) || hand.is(Items.POTION);
        all.add(new Choice(id("aid"), food ? text("aid.give", hand.getHoverName()) : text("aid.none"), food ? null : text("aid.hint"), food, () -> {
            hand.shrink(1);
            return helped(player, who);
        }));
        all.add(new Choice(id("bandage"), text("aid.bandage"), text("aid.bandage.hint"), true, () -> {
            // out of one's own shirt
            player.causeFoodExhaustion(6);
            return helped(player, who);
        }));
        all.add(new Choice(id("rob"), text("aid.rob"), null, true, () -> {
            int coins = 0;
            for (ItemStack s : who.pockets()) if (s.is(Items.EMERALD)) {
                coins += s.getCount();
                s.setCount(0);
            }
            if (coins > 0) Wares.give(player, new ItemStack(Items.EMERALD, coins));
            Minds.remember(player, who, Deed.ROBBED);
            // word gets around, also of this
            for (Realm realm : Realms.of(player.level()).all()) if (realm.centre().closerToCenterThan(player.position(), 1500)) Law.regard(player, realm, -4, 100);
            Chimes.tell(player, Chimes.CUT_PURSE);
            return Answer.bye(any(who, "aid.robbed"));
        }).unkind());
        return all;
    }

    private static Answer helped(ServerPlayer player, Citizen who) {
        who.captive(false);
        who.setHealth(who.getMaxHealth());
        who.role("traveller");
        who.leaves = player.level().getGameTime() + 1200;
        Minds.remember(player, who, Deed.SAVED);
        player.level().playSound(null, who, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 0.8F, 1);
        Wares.give(player, new ItemStack(Items.EMERALD, 3 + who.getRandom().nextInt(4)));
        for (Realm realm : Realms.of(player.level()).all()) if (realm.centre().closerToCenterThan(player.position(), 1500)) Law.regard(player, realm, 3, 60);
        Chimes.tell(player, Chimes.TRUST_UP);
        Skill.teach(player, "help", 15);
        return Answer.say(any(who, "aid.thanks"));
    }

    /** "The road is not free" */
    private static Answer toll(ServerPlayer player, Citizen who) {
        int sum = 4;
        Realm here = Realms.of(player.level()).at(player.position());
        List<Choice> all = new ArrayList<>();
        all.add(new Choice(id("toll/pay"), text("toll.pay"), Component.translatable("talk." + DragonRealms.ID + ".emeralds", sum), Law.affords(player, sum), () -> {
            if (!Wares.pay(player, sum)) return Answer.nothing();
            who.leaves = player.level().getGameTime() + 200;
            who.errandTo = null;
            return Answer.bye(any(who, "toll.paid"));
        }));
        float words = Wit.persuade(player, who), looks = Wit.scare(player, who);
        all.add(new Choice(id("toll/words"), text("toll.words"), Wit.odds(words), true, () -> drives(player, who, here, Wit.roll(who, words))));
        all.add(new Choice(id("toll/looks"), text("toll.looks"), Wit.odds(looks), true, () -> drives(player, who, here, Wit.roll(who, looks))).unkind());
        return Answer.ask(any(who, "toll.ask"), all);
    }

    private static Answer drives(ServerPlayer player, Citizen who, @Nullable Realm here, boolean away) {
        who.errandTo = null;
        who.leaves = player.level().getGameTime() + 300;
        if (!away) return Answer.bye(any(who, "toll.no"));
        if (here != null) {
            Law.regard(player, here, 6, 80);
            for (Citizen c : Town.of(player.level(), here).people()) if (c.distanceToSqr(player) < 400 && c.awake()) c.act(Act.CHEER);
        }
        Skill.teach(player, "talk", 8);
        return Answer.bye(any(who, "toll.gone"));
    }
}
