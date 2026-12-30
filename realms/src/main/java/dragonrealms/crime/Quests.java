package dragonrealms.crime;

import dragonheroes.Chimes;
import dragonrealms.DragonRealms;
import dragonrealms.people.Citizen;
import dragonrealms.people.Deed;
import dragonrealms.people.Guise;
import dragonrealms.people.Minds;
import dragonrealms.people.Roads;
import dragonrealms.people.Talk;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.people.Topic;
import dragonrealms.people.Town;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Those errands in which something happens: somebody to be taken to another place or out of the hands of bandits, a theft to be cleared up, a letter that
 * cannot wait, a night on guard, a beast with a name of its own. Who takes part in them is brought when the player comes near, and is never saved.
 */
public final class Quests {
    /** What is going on around one errand. Forgotten with the server: it is all brought back when it is needed. */
    private static final class Run {
        final List<Mob> foes = new ArrayList<>();
        @Nullable
        Citizen friend;
        boolean met, freed, attacked;
        long next;

        /** Nothing has happened yet. */
        boolean blank() {
            return this.friend == null && this.foes.isEmpty() && !this.met && !this.freed && !this.attacked;
        }
    }

    /** One step of a story: what is asked for, as in the lists of {@link Errands}. */
    private record Step(String kind, String what, int need, int tier) {
    }

    /** Small stories of three errands. Their texts are errand.dragon_realms.chain.[story].[step] */
    static final List<List<Step>> STORIES = List.of(
            List.of(new Step(Errand.BRING, "minecraft:wheat", 24, 1), new Step(Errand.RESCUE, "miller", 1, 1), new Step(Errand.HUNT, "0", 1, 2)),
            List.of(new Step(Errand.SLAY, "vermin", 8, 1), new Step(Errand.HUNT, "1", 1, 2), new Step(Errand.GUARD, "", 3, 2)),
            List.of(new Step(Errand.CASE, "minecraft:gold_ingot", 3, 1), new Step(Errand.ESCORT, "", 1, 2), new Step(Errand.RESCUE, "grandchild", 1, 2)),
            List.of(new Step(Errand.SLAY, "undead", 10, 1), new Step(Errand.MEND, "minecraft:candle", 8, 1), new Step(Errand.HUNT, "2", 1, 3)));

    /** The boards ask the same of everybody: who takes it together with somebody close by has it together, and who is alone has their own. */
    private record Key(long errand, UUID leads) {
    }

    private static final Map<Key, Run> RUNS = new HashMap<>();
    private static final double TOGETHER = 96;
    /** names of beasts that people tell children about */
    static final int NAMES = 9;
    private static final int SEEN = 52;

    private Quests() {
    }

    static void clear() {
        RUNS.clear();
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("quest." + DragonRealms.ID + "." + key, with);
    }

    // ---- what hangs on the board

    /** A place in the open, some way from the centre, on dry land as far as one can tell without going there. */
    private static BlockPos spot(ServerLevel level, Realm realm, RandomSource dice, int least, int most) {
        BlockPos at = realm.centre();
        var source = level.getChunkSource();
        var biomes = source.getGenerator().getBiomeSource().createCachingResolver(source.getGeneratorState().randomState());
        for (int i = 0; i < 12; i++) {
            double turn = dice.nextDouble() * Math.PI * 2, far = realm.kind().radius + least + dice.nextInt(most - least);
            at = realm.centre().offset((int) (Math.cos(turn) * far), 0, (int) (Math.sin(turn) * far));
            var land = biomes.getNoiseBiome(QuartPos.fromBlock(at.getX()), QuartPos.fromBlock(70), QuartPos.fromBlock(at.getZ()));
            if (!land.is(BiomeTags.IS_OCEAN) && !land.is(BiomeTags.IS_RIVER) && !land.is(BiomeTags.IS_DEEP_OCEAN)) break;
        }
        return at;
    }

    @Nullable
    private static Realm elsewhere(ServerLevel level, Realm realm, RandomSource dice, int most) {
        List<Realm> others = Realms.of(level).all().stream().filter(r -> !r.centre().equals(realm.centre()) && !r.faith().hates(realm.faith()) && r.centre().closerThan(realm.centre(), most)).sorted(java.util.Comparator.comparingLong(Realm::seed)).toList();
        return others.isEmpty() ? null : others.get(dice.nextInt(others.size()));
    }

    /** Something out of the ordinary, another one every day. */
    static Errand special(ServerLevel level, Realm realm, RandomSource dice, int tier) {
        String[] kinds = {Errand.ESCORT, Errand.RESCUE, Errand.HUNT, Errand.CASE, Errand.RUSH, Errand.GUARD};
        String kind = kinds[dice.nextInt(kinds.length)];
        if (kind.equals(Errand.RUSH) && elsewhere(level, realm, dice, 3000) == null) kind = Errand.HUNT;
        if (kind.equals(Errand.CASE) && realm.kind().small()) kind = Errand.RESCUE;
        return make(level, realm, dice, new Step(kind, kind.equals(Errand.HUNT) ? "" + dice.nextInt(NAMES) : kind.equals(Errand.CASE) ? new String[]{"minecraft:clock", "minecraft:gold_ingot", "minecraft:spyglass", "minecraft:golden_apple"}[dice.nextInt(4)] : kind.equals(Errand.RESCUE) ? new String[]{"merchant", "farmer", "hunter"}[dice.nextInt(3)] : "",
                kind.equals(Errand.CASE) ? 3 : kind.equals(Errand.GUARD) ? 3 : 1, Math.max(1, tier)), "");
    }

    /** One of a kind, to try it out. */
    static Errand sample(ServerLevel level, Realm realm, String kind, int tier) {
        if (kind.startsWith("story")) {
            int story = Integer.parseInt(kind.substring(5));
            return make(level, realm, level.getRandom(), STORIES.get(story).getFirst(), "chain:" + story + ":0");
        }
        return make(level, realm, level.getRandom(), new Step(kind, kind.equals(Errand.HUNT) ? "" + level.getRandom().nextInt(NAMES) : kind.equals(Errand.CASE) ? "minecraft:clock" : kind.equals(Errand.RESCUE) ? "merchant" : "", kind.equals(Errand.CASE) || kind.equals(Errand.GUARD) ? 3 : 1, tier), "");
    }

    /** The beginning of one of the stories, if there is none going on. */
    static Errand story(ServerLevel level, Realm realm, RandomSource dice) {
        int story = dice.nextInt(STORIES.size());
        if (story == 2 && realm.kind().small()) story = 0;
        return make(level, realm, dice, STORIES.get(story).getFirst(), "chain:" + story + ":0");
    }

    private static Errand make(ServerLevel level, Realm realm, RandomSource dice, Step step, String tag) {
        BlockPos where = BlockPos.ZERO;
        long until = 0;
        String what = step.what;
        switch (step.kind) {
            case Errand.ESCORT, Errand.RUSH -> {
                Realm to = elsewhere(level, realm, dice, step.kind.equals(Errand.RUSH) ? 3000 : 1500);
                where = to == null ? spot(level, realm, dice, 220, 380) : to.centre();
                what = to == null ? "" : to.name();
                // a bit more than somebody on foot needs who does not stop
                if (step.kind.equals(Errand.RUSH)) until = (long) (1800 + Math.sqrt(where.distSqr(realm.centre())) * 7.5);
            }
            case Errand.RESCUE, Errand.HUNT -> where = spot(level, realm, dice, 110, 240);
            default -> {
            }
        }
        return new Errand(dice.nextLong(), step.kind, what, step.need, 0, step.tier, realm.centre(), realm.name(), where, until, tag);
    }

    /** When it is taken: clocks begin to run, and somebody is guilty. */
    static Errand begin(ServerPlayer player, Realm realm, Errand e) {
        if (e.kind().equals(Errand.RUSH)) return e.with(e.where(), player.level().getGameTime() + e.until(), e.tag());
        if (e.kind().equals(Errand.CASE)) {
            long soul = Town.of(player.level(), realm).suspect(e.id());
            return e.with(e.where(), 0, (e.tag().isEmpty() ? "" : e.tag() + "|") + "case:" + soul + ":0:0");
        }
        return e;
    }

    /** The next step of a story, once this one has been paid. */
    @Nullable
    static Errand next(ServerPlayer player, Realm realm, Errand e) {
        String[] chain = e.part("chain");
        if (chain == null) return null;
        int story = Integer.parseInt(chain[1]), step = Integer.parseInt(chain[2]) + 1;
        if (step >= STORIES.get(story).size()) return null;
        return make(player.level(), realm, RandomSource.create(e.id() * 31 + step), STORIES.get(story).get(step), "chain:" + story + ":" + step);
    }

    /** Whether this was the end of a story. */
    static boolean ends(Errand e) {
        String[] chain = e.part("chain");
        return chain != null && Integer.parseInt(chain[2]) == STORIES.get(Integer.parseInt(chain[1])).size() - 1;
    }

    // ---- every second

    static void tick(ServerPlayer player) {
        List<Errand> all = Errands.of(player).active();
        // given up at the board: whoever came along goes their own way
        if (!RUNS.isEmpty()) RUNS.entrySet().removeIf(entry -> {
            if (!entry.getKey().leads.equals(player.getUUID()) || all.stream().anyMatch(e -> e.id() == entry.getKey().errand && !e.over())) return false;
            Citizen friend = entry.getValue().friend;
            if (friend != null && !friend.isRemoved()) {
                friend.captive(false);
                friend.accompany(player, 0);
            }
            for (Mob foe : entry.getValue().foes) if (!(foe instanceof Citizen)) foe.discard();
            return true;
        });
        if (all.isEmpty() || !player.isAlive() || player.isSpectator()) return;
        ServerLevel level = player.level();
        for (Errand e : List.copyOf(all)) {
            if (e.over()) continue;
            boolean lives = e.kind().equals(Errand.ESCORT) || e.kind().equals(Errand.RESCUE) || e.kind().equals(Errand.HUNT) || e.kind().equals(Errand.GUARD);
            Run run = lives ? run(player, e) : null;
            if (lives && run == null) continue;
            switch (e.kind()) {
                case Errand.ESCORT -> escort(level, player, e, run);
                case Errand.RESCUE -> rescue(level, player, e, run);
                case Errand.HUNT -> hunt(level, player, e, run);
                case Errand.GUARD -> guard(level, player, e, run);
                case Errand.RUSH -> {
                    long left = e.until() - level.getGameTime();
                    if (left <= 0) fail(player, e, "late");
                    else if (left < 1200 && left / 20 % 10 == 0) player.sendOverlayMessage(text("left", left / 20).withColor(0xFFC860));
                }
                default -> {
                }
            }
        }
    }

    /** What this player leads, or null while somebody close by leads the same. */
    @Nullable
    private static Run run(ServerPlayer player, Errand e) {
        Key mine = new Key(e.id(), player.getUUID());
        Run run = RUNS.get(mine);
        if (run != null && !run.blank()) return run;
        for (ServerPlayer other : player.level().players()) if (other != player && other.isAlive() && other.distanceToSqr(player) < TOGETHER * TOGETHER && RUNS.containsKey(new Key(e.id(), other.getUUID())) && has(other, e)) {
            // of two who have not begun yet the first one leads
            if (run != null && RUNS.get(new Key(e.id(), other.getUUID())).blank() && player.getId() < other.getId()) continue;
            RUNS.remove(mine);
            return null;
        }
        if (run == null) RUNS.put(mine, run = new Run());
        return run;
    }

    private static boolean has(ServerPlayer player, Errand e) {
        return Errands.of(player).active().stream().anyMatch(a -> a.id() == e.id() && !a.over());
    }

    /** A step forward for who leads, and for those who are with them. @param last whether that was all */
    private static void done(ServerPlayer player, Errand e, boolean last) {
        for (ServerPlayer other : player.level().players()) if (other != player && other.distanceToSqr(player) < TOGETHER * TOGETHER && has(other, e) && (last && !e.kind().equals(Errand.ESCORT) || !RUNS.containsKey(new Key(e.id(), other.getUUID())))) Errands.done(other, e);
        if (last) RUNS.remove(new Key(e.id(), player.getUUID()));
        Errands.done(player, e);
    }

    private static boolean near(ServerPlayer player, BlockPos at, double range) {
        double x = player.getX() - at.getX(), z = player.getZ() - at.getZ();
        return x * x + z * z < range * range;
    }

    /** On the ground, wherever that is now. */
    @Nullable
    private static Vec3 ground(ServerLevel level, BlockPos at) {
        if (!level.isLoaded(at)) return null;
        return Vec3.atBottomCenterOf(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at));
    }

    static void fail(ServerPlayer player, Errand e, String why) {
        Errands.drop(player, e);
        RUNS.remove(new Key(e.id(), player.getUUID()));
        Realms.of(player.level()).all().stream().filter(r -> r.centre().equals(e.place())).findFirst().ifPresent(r -> Law.regard(player, r, -3, 100));
        player.sendSystemMessage(text("failed." + why, e.name()).withColor(0xFF8A70));
        Chimes.tell(player, Chimes.TRUST_DOWN);
    }

    private static void escort(ServerLevel level, ServerPlayer player, Errand e, Run run) {
        if (run.friend != null && !run.friend.isAlive()) {
            fail(player, e, "dead");
            return;
        }
        if (run.friend == null || run.friend.isRemoved()) {
            run.friend = Roads.guest(level, player.position(), "ward", (int) Math.floorMod(e.id(), 1000L), 4, 9);
            if (run.friend == null) return;
            run.friend.accompany(player, Long.MAX_VALUE);
            if (!run.met) run.friend.say("quest." + DragonRealms.ID + ".ward.hello");
            run.met = true;
        }
        if (!keeps(level, player, run)) return;
        double from = Math.sqrt(player.blockPosition().distSqr(e.place()));
        if (!run.attacked && from > 130 && !near(player, e.where(), 90) && level.getRandom().nextInt(14) == 0) {
            run.attacked = true;
            attack(level, player, run, 1 + e.tier());
        }
        if (near(player, e.where(), 26) && run.friend.distanceToSqr(player) < 24 * 24) {
            Citizen friend = run.friend;
            friend.accompany(player, 0);
            friend.say("quest." + DragonRealms.ID + ".ward.bye");
            Minds.remember(player, friend, Deed.HELPED);
            done(player, e, true);
        }
    }

    /** Whoever goes with a player finds them again after a death or a long way. @return whether they are here */
    private static boolean keeps(ServerLevel level, ServerPlayer player, Run run) {
        Citizen friend = run.friend;
        if (friend.level() == level && friend.distanceToSqr(player) < 72 * 72) {
            if (!friend.follows(player)) friend.accompany(player, Long.MAX_VALUE);
            return true;
        }
        friend.discard();
        run.friend = null;
        return false;
    }

    private static void attack(ServerLevel level, ServerPlayer player, Run run, int many) {
        List<Citizen> band = Roads.bandits(level, player.position(), Math.min(4, many), 14, 22);
        if (band.isEmpty()) return;
        run.foes.addAll(band);
        for (Citizen b : band) b.chase(player);
        player.sendOverlayMessage(text("ambush").withColor(0xFF6048));
        Chimes.tell(player, Chimes.WHISTLE);
    }

    private static void rescue(ServerLevel level, ServerPlayer player, Errand e, Run run) {
        if (run.friend != null && !run.friend.isAlive()) {
            fail(player, e, "dead");
            return;
        }
        if (run.freed) {
            if (run.friend == null || run.friend.isRemoved()) {
                // left behind, but knows the way
                run.friend = Roads.guest(level, player.position(), "ward", (int) Math.floorMod(e.id(), 1000L), 4, 9);
                if (run.friend != null) run.friend.accompany(player, Long.MAX_VALUE);
                return;
            }
            if (!keeps(level, player, run)) return;
            Realm here = Realms.of(level).at(player.position());
            if (here != null && here.centre().equals(e.place()) && run.friend.distanceToSqr(player) < 24 * 24) {
                run.friend.accompany(player, 0);
                run.friend.say("quest." + DragonRealms.ID + ".captive.home");
                Minds.remember(player, run.friend, Deed.SAVED);
                done(player, e, true);
            }
            return;
        }
        if (!near(player, e.where(), SEEN)) return;
        if (run.friend == null || run.friend.isRemoved()) {
            Vec3 at = ground(level, e.where());
            if (at == null) return;
            run.friend = Roads.guest(level, at, "captive", (int) Math.floorMod(e.id(), 1000L), 0, 2);
            if (run.friend == null) return;
            run.friend.captive(true);
            run.foes.clear();
            run.foes.addAll(Roads.bandits(level, at, 2 + e.tier(), 3, 8));
            player.sendOverlayMessage(text("camp").withColor(0xFFC860));
        }
    }

    /** One more word with whoever has been tied up all this time. */
    private static Answer free(ServerPlayer player, Citizen who) {
        for (Map.Entry<Key, Run> entry : List.copyOf(RUNS.entrySet())) {
            Run run = entry.getValue();
            // whoever leads takes them home, whoever has untied them
            ServerPlayer leads = player.level().getServer().getPlayerList().getPlayer(entry.getKey().leads);
            if (run.friend != who || run.freed || leads == null) continue;
            if (run.foes.stream().anyMatch(m -> m.isAlive() && m.distanceToSqr(who) < 30 * 30)) return Answer.bye(text("captive.careful"));
            String home = Errands.of(leads).active().stream().filter(e -> e.id() == entry.getKey().errand).map(Errand::name).findFirst().orElse("");
            run.freed = true;
            who.captive(false);
            who.accompany(leads.level() == player.level() ? leads : player, Long.MAX_VALUE);
            Minds.remember(player, who, Deed.SAVED);
            Chimes.tell(player, Chimes.TRUST_UP);
            return Answer.bye(text("captive.free", home));
        }
        return Answer.bye(null);
    }

    private static void hunt(ServerLevel level, ServerPlayer player, Errand e, Run run) {
        run.foes.removeIf(net.minecraft.world.entity.Entity::isRemoved);
        if (!run.foes.isEmpty() || !near(player, e.where(), SEEN)) return;
        Vec3 at = ground(level, e.where());
        if (at == null) return;
        Mob beast = beast(level, e);
        if (beast == null) return;
        beast.snapTo(at.x, at.y + 0.2, at.z, level.getRandom().nextFloat() * 360, 0);
        if (!level.addFreshEntity(beast)) return;
        run.foes.add(beast);
        player.sendOverlayMessage(text("beast", beast.getDisplayName()).withColor(0xFF8A70));
        Chimes.tell(player, Chimes.NEMESIS, 0.7F, 1);
    }

    static Component beastName(Errand e) {
        return Component.translatable("quest." + DragonRealms.ID + ".beast." + e.what());
    }

    @Nullable
    private static Mob beast(ServerLevel level, Errand e) {
        int n = Integer.parseInt(e.what());
        List<EntityType<? extends Mob>> kinds = List.of(EntityTypes.VINDICATOR, EntityTypes.CAVE_SPIDER, EntityTypes.WITHER_SKELETON, EntityTypes.SPIDER, EntityTypes.HUSK, EntityTypes.STRAY, EntityTypes.RAVAGER, EntityTypes.VINDICATOR, EntityTypes.WITCH);
        Mob beast = kinds.get(n % kinds.size()).create(level, EntitySpawnReason.EVENT);
        if (beast == null) return null;
        beast.finalizeSpawn(level, level.getCurrentDifficultyAt(e.where()), EntitySpawnReason.EVENT, null);
        int level_ = e.tier();
        double health = Math.max(60, beast.getMaxHealth() * 1.5) * (0.6 + level_ * 0.7);
        set(beast.getAttribute(Attributes.MAX_HEALTH), health);
        beast.setHealth(beast.getMaxHealth());
        AttributeInstance blow = beast.getAttribute(Attributes.ATTACK_DAMAGE);
        if (blow != null) set(blow, Math.max(4, blow.getBaseValue()) * (0.9 + level_ * 0.25));
        AttributeInstance pace = beast.getAttribute(Attributes.MOVEMENT_SPEED);
        if (pace != null) set(pace, pace.getBaseValue() * 1.08);
        set(beast.getAttribute(Attributes.SCALE), n % 3 == 1 ? 1.7 : 1.3);
        set(beast.getAttribute(Attributes.KNOCKBACK_RESISTANCE), 0.5);
        beast.setCustomName(Component.translatable("quest." + DragonRealms.ID + ".beast." + e.what() + ".name").withColor(0xFF8A70));
        beast.setCustomNameVisible(true);
        beast.setPersistenceRequired();
        // neither the sun nor a wall of doors ends the story
        beast.addTag("dragon_realms_quest");
        if (beast instanceof net.minecraft.world.entity.monster.zombie.Zombie || beast instanceof net.minecraft.world.entity.monster.skeleton.AbstractSkeleton) beast.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, -1, 0, false, false));
        return beast;
    }

    private static void set(@Nullable AttributeInstance attribute, double value) {
        if (attribute != null) attribute.setBaseValue(value);
    }

    /** Somebody has killed something: perhaps the one that was asked for, of them or of whom they are with. */
    static void killed(ServerPlayer player, LivingEntity dead) {
        if (!(dead instanceof Mob mob)) return;
        for (Map.Entry<Key, Run> entry : List.copyOf(RUNS.entrySet())) {
            Run run = entry.getValue();
            if (!run.foes.remove(mob) || !(player.level().getServer().getPlayerList().getPlayer(entry.getKey().leads) instanceof ServerPlayer leads)) continue;
            Errand e = Errands.of(leads).active().stream().filter(a -> a.id() == entry.getKey().errand && !a.over()).findFirst().orElse(null);
            if (e == null) continue;
            if (e.kind().equals(Errand.HUNT)) done(leads, e, true);
            else if (e.kind().equals(Errand.RESCUE) && run.foes.stream().noneMatch(LivingEntity::isAlive)) player.sendOverlayMessage(text("cleared").withColor(0xA8E8A0));
        }
    }

    /** Three times something comes out of the dark for what others have. */
    private static void guard(ServerLevel level, ServerPlayer player, Errand e, Run run) {
        if (!level.isDarkOutside() || !near(player, e.place(), 30)) return;
        run.foes.removeIf(m -> !m.isAlive() || m.isRemoved());
        long now = level.getGameTime();
        if (!run.met) {
            run.met = true;
            run.next = now + 300;
            player.sendOverlayMessage(text("guard.begin").withColor(0xFFE08A));
            return;
        }
        if (run.attacked && run.foes.isEmpty()) {
            run.attacked = false;
            run.next = now + 400;
            done(player, e, e.done() + 1 >= e.need());
            return;
        }
        if (!run.attacked && now >= run.next) {
            List<Citizen> band = Roads.bandits(level, Vec3.atBottomCenterOf(e.place()), Math.min(4, 1 + e.done() + (e.tier() > 1 ? 1 : 0)), 18, 28);
            if (band.isEmpty()) return;
            run.attacked = true;
            run.foes.addAll(band);
            for (Citizen b : band) b.chase(player);
            player.sendOverlayMessage(text("guard.wave", e.done() + 1, e.need()).withColor(0xFF8A70));
            Chimes.tell(player, Chimes.WHISTLE);
        }
    }

    // ---- a theft to be cleared up

    @Nullable
    private static Errand caseOf(ServerPlayer player, Citizen who) {
        if (who.realm() == null) return null;
        for (Errand e : Errands.of(player).active()) if (e.kind().equals(Errand.CASE) && !e.over() && e.place().equals(who.realm().centre()) && e.part("case") != null) return e;
        return null;
    }

    /** Whether somebody is looking for this one now: then they do not leave. */
    public static boolean sought(ServerLevel level, long soul) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) for (Errand e : Errands.of(player).active()) {
            String[] part = e.kind().equals(Errand.CASE) && !e.over() ? e.part("case") : null;
            if (part != null && Long.parseLong(part[1]) == soul) return true;
        }
        return false;
    }

    /** Somebody will not be seen again: if it was who had done it, the thing is found among what they have left. */
    public static void gone(ServerLevel level, long soul) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) for (Errand e : List.copyOf(Errands.of(player).active())) {
            String[] part = e.kind().equals(Errand.CASE) && !e.over() ? e.part("case") : null;
            if (part == null || Long.parseLong(part[1]) != soul) continue;
            Errands.change(player, e.id(), now -> now.with(now.need()));
            player.sendSystemMessage(text("case.gone", e.item().getDefaultInstance().getHoverName()).withColor(0xA8E8A0));
            Chimes.tell(player, Chimes.ERRAND, 0.8F, 1);
        }
    }

    static void options() {
        Talk.opener(1, (player, who) -> who.isCaptive() && who.role().equals("captive") ? free(player, who) : null);
        Talk.options(Topic.HELP, 5, (player, who) -> {
            Errand e = caseOf(player, who);
            return e == null || !who.fair() ? List.of() : List.of(new Choice(DragonRealms.id("case/ask"), text("case.ask"), null, true, () -> clue(player, who, e)).now(82));
        });
        Talk.options(Topic.MORE, 0, (player, who) -> {
            Errand e = caseOf(player, who);
            if (e == null || !who.fair() || who.job().fights || who.town() == null) return List.of();
            return List.of(new Choice(DragonRealms.id("case/accuse"), text("case.accuse"), null, true, () -> Answer.ask(text("case.sure"), List.of(new Choice(DragonRealms.id("yes"), text("case.yes"), null, true, () -> accuse(player, who, e)).unkind(), new Choice(DragonRealms.id("no"), text("case.no"), null, true, Answer::nothing)))).unkind());
        });
    }

    /** Some have seen nothing. The others have seen one thing each, and it is always true. */
    private static Answer clue(ServerPlayer player, Citizen who, Errand e) {
        String[] part = e.part("case");
        long soul = Long.parseLong(part[1]);
        int found = Integer.parseInt(part[2]);
        if (who.soul() == soul) return Answer.say(text("case.nervous." + who.getRandom().nextInt(2)));
        Town town = who.town();
        Guise guilty = town == null ? null : town.guise(soul);
        int d = (int) Math.floorMod(who.soul() * 31 + e.id(), 5L);
        if (guilty == null || d == 4) return Answer.say(text("case.nothing." + who.getRandom().nextInt(3)));
        Component line = switch (d) {
            case 0 -> text("case.clue.job", guilty.title());
            case 1 -> text(guilty.woman() ? "case.clue.woman" : "case.clue.man", guilty.people());
            case 2 -> text("case.clue.home", town.whereabouts(who, soul));
            default -> text("case.clue.like", town.character(soul));
        };
        if ((found >> d & 1) == 0) {
            Errands.change(player, e.id(), now -> now.retag("case", soul + ":" + (found | 1 << d) + ":" + part[3]).with(Math.min(now.need() - 1, now.done() + 1)));
            Chimes.tell(player, Chimes.LEARN, 0.7F, 1);
        }
        return Answer.say(line);
    }

    private static Answer accuse(ServerPlayer player, Citizen who, Errand e) {
        String[] part = e.part("case");
        if (Long.parseLong(part[1]) == who.soul()) {
            Errands.change(player, e.id(), now -> now.with(now.need()));
            player.sendOverlayMessage(Law.text("errand.over", e.name()).withColor(0x8AD87A));
            Chimes.tell(player, Chimes.ERRAND, 0.8F, 1);
            Town.confess(player, who);
            // others who were after the same one have nobody to look for any more
            gone(player.level(), who.soul());
            return Answer.bye(text("case.confess." + who.getRandom().nextInt(2)));
        }
        int wrong = Integer.parseInt(part[3]) + 1;
        Minds.remember(player, who, Deed.INSULT);
        if (wrong >= 3) {
            fail(player, e, "blind");
            return Answer.bye(text("case.wrong"));
        }
        Errands.change(player, e.id(), now -> now.retag("case", part[1] + ":" + part[2] + ":" + wrong));
        return Answer.bye(text("case.wrong"));
    }
}
