package dragonrealms.crime;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonheroes.Chronicle;
import dragonheroes.Growth;
import dragonheroes.Hero;
import dragonheroes.Stat;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Pardon;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** What the places ask for on their boards: it sends people to every corner of this world, and back for their pay. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Errands {
    /** @param active what somebody has taken @param paid ids of the last ones that were paid */
    public record Log(List<Errand> active, List<Long> paid) {
        static final Log EMPTY = new Log(List.of(), List.of());
        static final MapCodec<Log> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Errand.CODEC.listOf().fieldOf("active").forGetter(Log::active), Codec.LONG.listOf().fieldOf("paid").forGetter(Log::paid)).apply(i, Log::new));
        static final StreamCodec<ByteBuf, Log> STREAM_CODEC = StreamCodec.composite(Errand.STREAM_CODEC.apply(ByteBufCodecs.list(16)), Log::active, ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list(64)), Log::paid, Log::new);
    }

    /** @param need the least and the most of them */
    private record Task(int tier, String kind, String what, int least, int most, String mod) {
    }

    public static final int MOST = 3, OFFERS = 4;
    private static final int KEPT = 40, NEAR = 48;
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, DragonRealms.ID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Log>> LOG = ATTACHMENTS.register("errands",
            () -> AttachmentType.builder(() -> Log.EMPTY).serialize(Log.CODEC).copyOnDeath().sync((holder, to) -> holder == to, Log.STREAM_CODEC).build());

    private static final List<Task> TASKS = List.of(
            slay(1, "undead", 8, 14, "minecraft"), slay(1, "vermin", 6, 10, "minecraft"), slay(1, "bandits", 3, 6, "minecraft"), slay(1, "fiends", 4, 8, "minecraft"),
            bring(1, "minecraft:wheat", 24, 40), bring(1, "minecraft:iron_ingot", 12, 20), bring(1, "minecraft:coal", 24, 40), bring(1, "minecraft:leather", 8, 14), bring(1, "minecraft:cooked_beef", 12, 20),
            slay(2, "trolls", 1, 3, "iceandfire"), slay(2, "cyclopes", 1, 1, "iceandfire"), slay(2, "dread", 6, 10, "iceandfire"), slay(2, "beasts", 2, 3, "iceandfire"), slay(2, "myths", 8, 14, "olympus_wrath"), slay(2, "dungeon", 14, 24, "dragon_dungeons"),
            clear(2, "root_warren"), clear(2, "frozen_keep"), clear(2, "buried_pyramid"), clear(2, "cinder_forge"), bring(2, "iceandfire:dragonbone", 8, 14), bring(2, "dragon_relics:relic_dust", 6, 12), bring(2, "minecraft:ender_pearl", 6, 10),
            slay(3, "dragons", 1, 1, "iceandfire"), slay(3, "fire_dragons", 1, 1, "iceandfire"), slay(3, "ice_dragons", 1, 1, "iceandfire"), slay(3, "lightning_dragons", 1, 1, "iceandfire"), slay(3, "water_dragons", 1, 1, "dragon_elements"),
            slay(3, "plant_dragons", 1, 1, "dragon_elements"), slay(3, "earth_dragons", 1, 1, "dragon_elements"), slay(3, "wind_dragons", 1, 1, "dragon_elements"), slay(3, "hydra", 1, 1, "iceandfire"), slay(3, "titans", 1, 1, "olympus_wrath"),
            clear(3, "colossus_tower"), clear(3, "catacombs"), clear(3, "abyssal_sanctuary"),
            slay(3, "echo", 6, 10, "dragon_deep"), bring(3, "dragon_deep:resonant_shard", 8, 14), new Task(3, Errand.CLEAR, "sunken_belfry", 1, 1, "dragon_deep"),
            slay(3, "aether", 6, 10, "dragon_aether"), bring(3, "dragon_aether:sky_basalt", 20, 32), bring(3, "dragon_aether:ice_blaze_rod", 3, 5));

    private Errands() {
    }

    private static Task slay(int tier, String what, int least, int most, String mod) {
        return new Task(tier, Errand.SLAY, what, least, most, mod);
    }

    private static Task bring(int tier, String item, int least, int most) {
        return new Task(tier, Errand.BRING, item, least, most, item.substring(0, item.indexOf(':')));
    }

    private static Task clear(int tier, String dungeon) {
        return new Task(tier, Errand.CLEAR, dungeon, 1, 1, "dragon_dungeons");
    }

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        if (ModList.get().isLoaded("dragon_dungeons")) DungeonLink.listen();
    }

    public static Log of(Player player) {
        return player.getData(LOG);
    }

    // ---- what is asked for

    /** Beginners get no dragons, and heroes no wheat: 1 to 3. */
    private static int tier(ServerPlayer player, int slot) {
        int level = Stat.level(Hero.of(player));
        return Math.clamp(slot < 2 ? 1 + level / 45 : slot < 4 ? 1 + (level + 12) / 28 : 2 + level / 40, 1, 3);
    }

    /** What hangs on the boards of a place today; companions who are as strong read the same. */
    public static List<Errand> offers(ServerPlayer player, Realm realm) {
        long day = player.level().getGameTime() / 24000;
        List<Errand> all = new ArrayList<>();
        if (!Pardon.welcome(Realms.of(player.level()).standing(realm, player))) {
            all.addAll(penances(realm, day));
            Log mine = of(player);
            all.removeIf(e -> mine.paid.contains(e.id()) || mine.active.stream().anyMatch(a -> a.id() == e.id()));
            return all;
        }
        // nobody is sent through a door of which they know nothing
        boolean below = dragonheroes.Chronicle.of(player).known().contains("echo"), beyond = dragonheroes.Chronicle.of(player).known().contains("aether");
        List<Realm> others = Realms.of(player.level()).all().stream().filter(r -> !r.centre().equals(realm.centre()) && !r.faith().hates(realm.faith()) && r.centre().closerThan(realm.centre(), 6000)).sorted(java.util.Comparator.comparingLong(Realm::seed)).toList();
        for (int slot = 0; slot < OFFERS; slot++) {
            int tier = tier(player, slot);
            RandomSource dice = RandomSource.create(realm.seed() * 31 + realm.centre().asLong() + day * 977 + slot * 104729L + tier);
            dice.nextInt();
            long id = dice.nextLong();
            if (slot == 3 && !others.isEmpty() && dice.nextInt(3) > 0) {
                Realm to = others.get(dice.nextInt(others.size()));
                all.add(new Errand(id, Errand.VISIT, to.name(), 1, 0, to.centre().closerThan(realm.centre(), 1200) ? 1 : 2, realm.centre(), realm.name(), to.centre()));
                continue;
            }
            List<Task> fit = TASKS.stream().filter(t -> t.tier == tier && ModList.get().isLoaded(t.mod) && (below || !t.mod.equals("dragon_deep")) && (beyond || !t.mod.equals("dragon_aether")) && !(t.kind.equals(Errand.BRING) && all.stream().filter(e -> e.kind().equals(Errand.BRING)).count() >= 2) && all.stream().noneMatch(e -> e.what().equals(t.what))).toList();
            Task task = fit.get(dice.nextInt(fit.size()));
            all.add(new Errand(id, task.kind, task.what, dice.nextIntBetweenInclusive(task.least, task.most), 0, tier, realm.centre(), realm.name(), BlockPos.ZERO));
        }
        Log log = of(player);
        RandomSource more = RandomSource.create(realm.seed() * 41 + realm.centre().asLong() + day * 1337);
        more.nextInt();
        all.add(Quests.special(player.level(), realm, more, tier(player, 1)));
        all.addAll(dragonrealms.accord.Affairs.errands(player, realm, day));
        if (log.active.stream().noneMatch(a -> a.part("chain") != null)) all.add(Quests.story(player.level(), realm, more));
        all.removeIf(e -> log.paid.contains(e.id()) || log.active.stream().anyMatch(a -> a.id() == e.id()));
        return all;
    }

    /** What somebody who is not wanted can do to be forgiven: other things every day. */
    private static List<Errand> penances(Realm realm, long day) {
        RandomSource dice = RandomSource.create(realm.seed() * 37 + realm.centre().asLong() + day * 881);
        dice.nextInt();
        List<Errand> all = new ArrayList<>();
        String[] mend = {"minecraft:cobblestone*64", "minecraft:oak_planks*48", "minecraft:oak_log*20", "minecraft:iron_ingot*8", "minecraft:brick*24", "minecraft:glass*20"}, bread = {"minecraft:bread*16", "minecraft:cooked_beef*10", "minecraft:potato*32", "minecraft:white_wool*12", "minecraft:candle*8"};
        int m = dice.nextInt(mend.length);
        all.add(penance(dice, realm, Errand.MEND, mend[m]));
        all.add(penance(dice, realm, Errand.MEND, mend[(m + 1 + dice.nextInt(mend.length - 1)) % mend.length]));
        all.add(penance(dice, realm, Errand.BRING, bread[dice.nextInt(bread.length)]));
        all.add(penance(dice, realm, Errand.SLAY, "roads*" + (8 + dice.nextInt(5))));
        return all;
    }

    private static Errand penance(RandomSource dice, Realm realm, String kind, String thing) {
        int star = thing.indexOf('*');
        return new Errand(dice.nextLong(), kind, thing.substring(0, star), Integer.parseInt(thing.substring(star + 1)), 0, 1, realm.centre(), realm.name(), BlockPos.ZERO, 0, Errand.PENANCE);
    }

    /** One of the works of penance, at once. */
    static void serve(ServerPlayer player, Realm realm) {
        Log log = of(player);
        if (log.active.size() >= MOST + 2 || log.active.stream().anyMatch(e -> e.penance() && e.place().equals(realm.centre()))) return;
        for (Errand e : penances(realm, player.level().getGameTime() / 24000)) {
            if (log.paid.contains(e.id())) continue;
            List<Errand> active = new ArrayList<>(log.active);
            active.add(e);
            save(player, active, log.paid);
            PacketDistributor.sendToPlayer(player, new Payloads.Progress(e));
            return;
        }
    }

    private static void save(ServerPlayer player, List<Errand> active, List<Long> paid) {
        player.setData(LOG, new Log(List.copyOf(active), List.copyOf(paid.size() > KEPT ? paid.subList(paid.size() - KEPT, paid.size()) : paid)));
    }

    /** From the board: take it, give it up, or be paid. */
    static void press(ServerPlayer player, Realm realm, long id) {
        Log log = of(player);
        List<Errand> active = new ArrayList<>(log.active);
        for (Errand e : log.active) if (e.id() == id) {
            if (e.place().equals(realm.centre()) && (e.over() || e.things() && give(player, e))) {
                active.remove(e);
                List<Long> paid = new ArrayList<>(log.paid);
                paid.add(id);
                save(player, active, paid);
                pay(player, realm, e);
            } else if (!e.over()) {
                active.remove(e);
                save(player, active, log.paid);
            }
            return;
        }
        for (Errand e : offers(player, realm)) if (e.id() == id) {
            if (!room(active, e)) return;
            active.add(Quests.begin(player, realm, e));
            save(player, active, log.paid);
            player.level().playSound(null, player, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
            return;
        }
    }

    /** Three at a time, and a couple more if they are to be forgiven. */
    public static boolean room(List<Errand> active, Errand e) {
        return active.size() < (e.penance() ? MOST + 2 : MOST);
    }

    private static boolean give(ServerPlayer player, Errand e) {
        if (player.getInventory().countItem(e.item()) < e.need()) return false;
        player.getInventory().clearOrCountMatchingItems(s -> s.is(e.item()), false, e.need(), player.inventoryMenu.getCraftSlots());
        return true;
    }

    private static void pay(ServerPlayer player, Realm realm, Errand e) {
        if (e.penance()) {
            Realms realms = Realms.of(player.level());
            Realms.Standing now = realms.standing(realm, player);
            int less = Errand.relief(now.bounty());
            realms.set(realm, player, now.withBounty(now.bounty() - less).withRegard(Math.max(now.regard(), Math.min(20, now.regard() + e.regard()))));
            now = realms.standing(realm, player);
            if (!Pardon.welcome(now)) Law.tell(player, Law.text("errand.penance", e.regard(), less, Law.days(player, now)), 0xA8E8A0);
            dragonheroes.Chimes.tell(player, dragonheroes.Chimes.TRUST_UP);
            return;
        }
        float wages = dragonheroes.Dealings.wages(player);
        int emeralds = Math.round(e.emeralds() * wages), runes = Math.round(e.runes() * wages);
        dragonheroes.Dealings.errand(player, e.tier());
        hand(player, new ItemStack(Items.EMERALD, emeralds));
        // from the second on, something of the treasure of the place
        if (e.tier() > 1) hand(player, Growth.thing(e.tier() == 2 ? "dragon_dungeons:rare_casket|dragon_heroes:golden_rune_2" : "dragon_dungeons:epic_casket|dragon_heroes:golden_rune_3"));
        Hero hero = Hero.of(player);
        Growth.set(player, hero.withRunes(hero.runes() + runes));
        Law.regard(player, realm, e.regard(), 100);
        dragonrealms.accord.Affairs.paid(player, realm, e);
        Chronicle.learn(player, "errands");
        Law.tell(player, Law.text("errand.paid", emeralds, runes), 0xA8E8A0);
        dragonheroes.Chimes.tell(player, dragonheroes.Chimes.ERRAND);
        Errand next = Quests.next(player, realm, e);
        if (next != null) {      // there is always room for the next step: a story that has begun goes on to its end
            Log log = of(player);
            List<Errand> active = new ArrayList<>(log.active);
            active.add(Quests.begin(player, realm, next));
            save(player, active, log.paid);
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("quest." + DragonRealms.ID + ".continues", next.text()).withColor(0xFFE08A));
        } else if (Quests.ends(e)) {
            // whoever has seen a story to its end is not a stranger any more
            Law.regard(player, realm, 10, 100);
            hand(player, Growth.thing("dragon_dungeons:epic_casket|dragon_heroes:golden_rune_3"));
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("quest." + DragonRealms.ID + ".ends", realm.name()).withColor(0xFFE08A));
        }
    }

    /** For trying things out: takes this one, whatever the day says. */
    static void take(ServerPlayer player, Realm realm, Errand e) {
        Log log = of(player);
        List<Errand> active = new ArrayList<>(log.active);
        while (active.size() >= MOST) active.removeFirst();
        active.add(Quests.begin(player, realm, e));
        save(player, active, log.paid);
    }

    /** Whether there is room for one more. */
    public static boolean free(ServerPlayer player) {
        return of(player).active.size() < MOST;
    }

    /** Somebody has asked for it in person, not on the board; it is paid there all the same. @return false if there is no room */
    public static boolean accept(ServerPlayer player, Realm realm, Errand e) {
        if (!free(player) || of(player).active.stream().anyMatch(a -> a.id() == e.id())) return false;
        List<Errand> active = new ArrayList<>(of(player).active);
        Errand mine = Quests.begin(player, realm, e);
        active.add(mine);
        save(player, active, of(player).paid);
        PacketDistributor.sendToPlayer(player, new Payloads.Progress(mine));
        player.level().playSound(null, player, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
        return true;
    }

    // ---- for those in which something happens

    /** One more of what it asks for. */
    static void done(ServerPlayer player, Errand errand) {
        progress(player, e -> e.id() == errand.id());
    }

    /** It is over, and not well. */
    public static void drop(ServerPlayer player, Errand errand) {
        Log log = of(player);
        List<Long> paid = new ArrayList<>(log.paid);
        paid.add(errand.id());
        save(player, log.active.stream().filter(e -> e.id() != errand.id()).toList(), paid);
    }

    /** The work that the guild has given to this player, or null. */
    @org.jspecify.annotations.Nullable
    public static Errand guild(ServerPlayer player) {
        for (Errand e : of(player).active) if (e.kind().equals(Errand.LIFT)) return e;
        return null;
    }

    /** Some more of it: so many emeralds' worth, out of any pocket or chest, without being seen. Null if there is no room for another errand. */
    @org.jspecify.annotations.Nullable
    public static Errand lift(ServerPlayer player, RandomSource dice, int rank) {
        Log log = of(player);
        if (log.active.size() >= MOST) return null;
        Errand e = new Errand(dice.nextLong(), Errand.LIFT, "", 8 + 8 * rank + dice.nextInt(6), 0, Math.min(3, rank), BlockPos.ZERO, "", BlockPos.ZERO);
        List<Errand> active = new ArrayList<>(log.active);
        active.add(e);
        save(player, active, log.paid);
        return e;
    }

    /** Something has been stolen and nobody knows. @param worth in emeralds */
    public static void stolen(ServerPlayer player, int worth) {
        Errand e = guild(player);
        if (e == null || e.over()) return;
        change(player, e.id(), now -> now.more(worth));
        PacketDistributor.sendToPlayer(player, new Payloads.Progress(guild(player)));
    }

    static void change(ServerPlayer player, long id, java.util.function.UnaryOperator<Errand> how) {
        Log log = of(player);
        save(player, log.active.stream().map(e -> e.id() == id ? how.apply(e) : e).toList(), log.paid);
    }

    private static void hand(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty()) player.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
    }

    // ---- doing it

    /** Adds to all that fit. */
    private static void progress(ServerPlayer player, java.util.function.Predicate<Errand> fits) {
        Log log = of(player);
        List<Errand> next = null;
        for (int i = 0; i < log.active.size(); i++) {
            Errand e = log.active.get(i);
            if (e.over() || !fits.test(e)) continue;
            if (next == null) next = new ArrayList<>(log.active);
            Errand now = e.more(1);
            next.set(i, now);
            PacketDistributor.sendToPlayer(player, new Payloads.Progress(now));
            if (now.over()) player.level().playSound(null, player, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1, 1.2F);
        }
        if (next == null) return;
        save(player, next, log.paid);
        for (Errand e : next) if (e.over() && log.active.stream().anyMatch(a -> a.id() == e.id() && !a.over())) dragonrealms.accord.Affairs.done(player, e);
    }

    /** Companions close by have fought too. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead instanceof Player || !(dead.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        ServerPlayer killer = event.getSource().getEntity() instanceof ServerPlayer p ? p : event.getSource().getEntity() instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer p ? p : dead.getKillCredit() instanceof ServerPlayer p ? p : null;
        if (killer == null) return;
        Quests.killed(killer, dead);
        for (ServerPlayer player : level.players())
            if (player == killer || player.isAlive() && player.distanceToSqr(dead) < NEAR * NEAR) progress(player, e -> e.kind().equals(Errand.SLAY) && (!e.penance() || e.place().closerToCenterThan(dead.position(), 220)) && (dead.is(TagKey.<EntityType<?>>create(Registries.ENTITY_TYPE, DragonRealms.id("errand/" + e.what())))
                    || (e.what().equals("bandits") || e.what().equals("roads")) && dead instanceof dragonrealms.people.Citizen c && c.outlaw()));
    }

    /** One of the soldiers who fight against a place has given up before this player. */
    public static void felled(ServerPlayer player) {
        for (ServerPlayer p : player.level().players()) if (p == player || p.isAlive() && p.distanceToSqr(player) < NEAR * NEAR) progress(p, e -> e.kind().equals(Errand.SLAY) && e.what().equals("soldiers"));
    }

    static void cleared(ServerPlayer player, String dungeon) {
        Chronicle.learn(player, "dungeon." + dungeon);
        progress(player, e -> e.kind().equals(Errand.CLEAR) && e.what().equals(dungeon));
    }

    /** Once a second, wherever there is a place. */
    static void visited(ServerPlayer player, Realm here) {
        if (!player.isSpectator()) {
            Chronicle.learn(player, here.kind() == dragonrealms.realm.Kind.BIG_HAMLET ? "hamlet" : here.kind().id());
            Chronicle.learn(player, switch (here.faith()) {
                case CATHOLIC -> "church";
                case SATANIC -> "abyss";
                case OLD -> "old_ways";
            });
        }
        if (!of(player).active.isEmpty()) progress(player, e -> (e.kind().equals(Errand.VISIT) || e.kind().equals(Errand.RUSH)) && e.where().equals(here.centre()));
    }
}
