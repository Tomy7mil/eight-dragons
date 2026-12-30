package dragonrealms.people;

import dragonheroes.Chimes;
import dragonheroes.Growth;
import dragonrealms.DragonRealms;
import dragonrealms.accord.Accords;
import dragonrealms.accord.Affairs;
import dragonrealms.accord.Fortunes;
import dragonrealms.accord.Links;
import dragonrealms.crime.Law;
import dragonrealms.people.Fates.Fate;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import dragonrealms.roam.Purpose;
import dragonrealms.saga.Craft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everybody has something that they would like more than anything else. It comes closer day by day, faster with a hand from others; and when it comes true their
 * life is another one, and they know who helped.
 */
public final class Dreams {
    static final String MENU = "dream";
    /** days until one who has got what they wanted dreams of something else, and days between two of them in one place */
    private static final int REST = 8, APART = 3;
    /** by place: the day on which the last one came true by itself */
    private static final Map<BlockPos, Integer> LAST = new HashMap<>();

    private Dreams() {
    }

    static void clear() {
        LAST.clear();
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("dream." + DragonRealms.ID + "." + key, with);
    }

    private static Component any(ServerPlayer player, Citizen who, String key, Object... with) {
        return Tales.pick(player, who, "dream." + DragonRealms.ID + "." + key, with);
    }

    // ---- which one

    /** What this one dreams of now, or null if they have got all that they wanted for the time being. */
    @Nullable
    static Dream of(ServerLevel level, Citizen who) {
        Fate f = Fates.known(level, who.soul());
        if (f != null && f.dream != null) return f.dream;
        if (f != null && f.done >= 0 && Minds.day(level) - f.done < REST) return null;
        return choose(level, who, f == null ? List.of() : f.past);
    }

    /** For those who have no town around them: what somebody like this would say if asked. */
    public static Component told(ServerLevel level, Guise who) {
        Fate f = Fates.known(level, who.seed());
        Dream d = f != null && f.dream != null ? f.dream : pick(who, Trait.of(who), true, false, false, List.of());
        return d == null ? text("none") : d.title();
    }

    @Nullable
    private static Dream choose(ServerLevel level, Citizen who, List<String> past) {
        List<Realm> near = who.realm() == null || who.bonded() ? List.of() : Fortunes.neighbours(level, who.realm());
        boolean quarrels = near.stream().anyMatch(r -> Accords.of(level).state(who.realm(), r) == Accords.State.RIVAL || Accords.hostile(level, who.realm(), r));
        return pick(who.guise(), who.mind.traits(), Minds.spouse(who) != 0 || beloved(who) == null, !near.isEmpty(), quarrels, past);
    }

    @Nullable
    private static Dream pick(Guise who, Set<Trait> traits, boolean married, boolean neighbours, boolean quarrels, List<String> past) {
        List<Dream> fit = new ArrayList<>();
        for (Dream d : Dream.values()) if (!past.contains(d.id()) && d.fits(who, traits, married, neighbours, quarrels)) fit.add(d);
        return fit.isEmpty() ? null : fit.get(who.dice(300 + past.size()) % fit.size());
    }

    /** Somebody who is free too and of whom they are fond. */
    @Nullable
    private static Citizen beloved(Citizen who) {
        if (who.town == null || who.spot == null) return null;
        for (Citizen c : who.town.people()) if (c.woman() != who.woman() && c.fair() && !c.guest && c.job() != Job.PRIEST && c.job() != Job.LORD && Kin.friends(who, c) && Minds.spouse(c) == 0) return c;
        return null;
    }

    static int progress(ServerLevel level, Citizen who) {
        Fate f = Fates.known(level, who.soul());
        return f == null || f.dream == null ? who.guise().dice(310) % 35 : f.progress;
    }

    /** From now on it is written down. */
    static Fate begin(ServerLevel level, Citizen who, Dream dream) {
        int from = progress(level, who);
        Fate f = Fates.change(level, who.soul());
        if (f.dream != dream) {
            f.dream = dream;
            f.progress = from;
            f.helper = null;
            f.name = "";
            f.about = 0;
            f.pack = who.guise().pack();
        }
        if (f.about == 0) switch (dream) {
            case MARRY -> {
                Citizen c = beloved(who);
                if (c != null) f.about = c.soul();
            }
            case KIN -> {
                List<Realm> near = who.realm() == null ? List.of() : Fortunes.neighbours(level, who.realm());
                if (!near.isEmpty()) f.about = near.get(who.guise().dice(311) % Math.min(3, near.size())).centre().asLong();
            }
            case CAPTAIN -> {
                if (who.realm() != null) f.about = who.realm().centre().asLong();
            }
            default -> {
            }
        }
        return f;
    }

    // ---- by themselves

    /** Once a day in every place where somebody is. */
    static void day(ServerLevel level, Town town) {
        List<Citizen> all = new ArrayList<>(town.people().stream().filter(c -> c.fair() && !c.guest && c.isAlive()).toList());
        int today = Minds.day(level);
        for (int i = 0; i < 4 && !all.isEmpty(); i++) {
            Citizen who = all.remove(level.getRandom().nextInt(all.size()));
            Dream dream = of(level, who);
            if (dream == null) continue;
            Fate f = begin(level, who, dream);
            f.progress += 3 + level.getRandom().nextInt(6) + (all.stream().anyMatch(c -> Kin.friends(who, c) && c.mind.is(Trait.KIND)) ? 4 : 0);
            f.day = today;
            if (f.progress < 100) continue;
            Integer last = LAST.get(town.realm.centre());
            if (last != null && today - last < APART || !able(level, who, dream, f)) {
                f.progress = 96;
                continue;
            }
            LAST.put(town.realm.centre(), today);
            fulfil(level, who, null);
        }
        // whoever was only waiting for the good news
        for (Citizen c : List.copyOf(town.people())) {
            Fate f = Fates.known(level, c.soul());
            if (f != null && f.dream != null && f.helper != null && f.progress >= 100) fulfil(level, c, level.getServer().getPlayerList().getPlayer(f.helper));
        }
    }

    /** Whether it can come true without a player. */
    private static boolean able(ServerLevel level, Citizen who, Dream dream, Fate f) {
        return switch (dream) {
            case DRAGON -> false;
            case MARRY -> f.about != 0 && find(who.town, f.about) != null;
            case CAPTAIN -> who.town.people().stream().noneMatch(c -> c.honour().equals("captain"));
            case PEACE -> who.realm() != null && Fortunes.neighbours(level, who.realm()).stream().noneMatch(r -> Accords.of(level).state(who.realm(), r) == Accords.State.RIVAL || Accords.hostile(level, who.realm(), r));
            default -> true;
        };
    }

    @Nullable
    static Citizen find(@Nullable Town town, long soul) {
        if (town != null) for (Citizen c : town.people()) if (c.soul() == soul && c.isAlive()) return c;
        return null;
    }

    // ---- when it comes true

    /** @param by the player who is there and has helped, or null */
    static void fulfil(ServerLevel level, Citizen who, @Nullable ServerPlayer by) {
        Dream dream = of(level, who);
        if (dream == null) return;
        Fate f = begin(level, who, dream);
        long about = f.about;
        f.past.add(dream.id());
        if (f.past.size() > 6) f.past.removeFirst();
        f.dream = null;
        f.progress = 0;
        f.about = 0;
        f.done = Minds.day(level);
        if (by != null) {
            f.helper = by.getUUID();
            f.name = by.getGameProfile().name();
        }
        who.mind.touch(60);
        if (!who.isSleeping()) {
            who.routine.leave();
            who.act(Act.CHEER);
            Said.tell(who, Said.pick("dream." + DragonRealms.ID + "." + dream.id() + (dream == Dream.SEA && who.bonded() ? ".seen" : ".true"), who.getRandom()));
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY(1), who.getZ(), 16, 0.5, 0.6, 0.5, 0);
        switch (dream) {
            case SWORD -> {
                Links.earn(who, Craft.BLADE, 60);
                if (by == null) Links.equip(who, Growth.thing("spartan_weaponry_unofficial:iron_longsword|iron_sword"));
            }
            case SHOP -> {
                trade(who, f, Job.MERCHANT);
                Links.earn(who, Craft.TRADE, 60);
            }
            case LEARN -> {
                Job job = craft(who);
                trade(who, f, job);
                Links.earn(who, job == Job.SMITH ? Craft.FORGE : job == Job.MAGE ? Craft.MAGIC : job == Job.HUNTER ? Craft.BOW : Craft.LAND, 60);
            }
            case SEA -> {
                f.owes = "nautilus_shell";
                goes(level, who, f, 2);
            }
            case JOURNEY -> {
                f.owes = "diamond*2";
                Links.earn(who, Craft.ROAD, 120);
                if (!who.bonded() && !Links.leaves(level, who, Purpose.EXPLORE)) goes(level, who, f, 3);
            }
            case CAPTAIN -> {
                f.honour = "captain";
                who.honour("captain");
                Links.earn(who, Craft.SHIELD, 150);
                who.hold(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
            }
            case MARRY -> weds(level, who, f, about);
            case KIN -> {
                BlockPos at = who.town == null ? null : Arrivals.square(level, who.town);
                Citizen kin = at == null ? null : Roads.guest(level, Vec3.atBottomCenterOf(at), "kin", kin(who.guise()), 0, 4);
                if (kin != null) kin.leaves = level.getGameTime() + 18000;
            }
            case SONG -> {
                f.honour = "musician";
                who.honour("musician");
            }
            case BOOK -> f.owes = "book";
            default -> {
            }
        }
        Component told = Component.translatable("dream." + DragonRealms.ID + ".told", who.guise().name(), dream.title());
        if (f.helper == null) {
            if (who.town != null) who.town.tell(Tidings.tell(level, who.town.realm, Tidings.Sort.DREAM, who.soul(), "", told, null), who.position());
            return;
        }
        ServerPlayer player = by != null ? by : level.getServer().getPlayerList().getPlayer(f.helper);
        Minds.remember(level, f.helper, who.soul(), Deed.DREAM);
        if (who.town != null) who.town.tell(Tidings.tell(level, who.town.realm, Tidings.Sort.DREAM, who.soul(), f.name, told, f.helper), who.position());
        if (player == null) return;
        if (who.realm() != null) Law.regard(player, who.realm(), 6, 100);
        player.sendSystemMessage(text("true", Component.literal(who.guise().name()).withColor(0xE8C878), dream.title()).withColor(0xF0E0B0));
        Chimes.tell(player, Chimes.BOND);
        Skill.teach(player, "help", 40);
    }

    private static void weds(ServerLevel level, Citizen who, Fate f, long about) {
        Citizen other = find(who.town, about);
        if (other == null) return;
        f.spouse = about;
        Fate g = Fates.change(level, about);
        g.spouse = who.soul();
        if (g.dream == Dream.MARRY) {
            g.dream = null;
            g.done = f.done;
            g.past.add(Dream.MARRY.id());
        }
        other.mind.touch(60);
        if (!other.isSleeping()) other.act(Act.CHEER);
        who.town.stirred();
        who.town.celebrate(1);
        Tidings.tell(level, who.town.realm, Tidings.Sort.WEDDING, 0, who.guise().name(), Component.literal(other.guise().name()), null);
    }

    private static void trade(Citizen who, Fate f, Job job) {
        f.job = job;
        float share = who.getHealth() / who.getMaxHealth();
        who.become(who.guise().dressed(job));
        who.setHealth(who.getMaxHealth() * share);
        f.pack = who.guise().pack();
        if (who.town != null) who.town.stirred();
    }

    /** The trade that they have always wanted to learn. */
    static Job craft(Citizen who) {
        Job[] all = {Job.SMITH, Job.MAGE, Job.TAMER, Job.HUNTER, Job.COOK};
        for (int i = 0; i < all.length; i++) {
            Job job = all[(who.guise().dice(312) + i) % all.length];
            if (job != who.job()) return job;
        }
        return Job.HUNTER;
    }

    /** Leaves on foot, and nobody lives there for some days. */
    private static void goes(ServerLevel level, Citizen who, Fate f, int days) {
        if (who.town == null || who.bonded()) return;
        f.away = level.getGameTime() + days * 24000L;
        Vec3 centre = Vec3.atCenterOf(who.town.realm.centre()), out = who.position().subtract(centre).multiply(1, 0, 1);
        out = (out.lengthSqr() < 1 ? new Vec3(1, 0, 0) : out.normalize()).scale(who.town.realm.kind().radius + 60).add(centre);
        who.guest = true;
        who.leaves = level.getGameTime() + 2400;
        who.routine.travel(out);
    }

    /** Sister or brother, always the same one. */
    static Guise kin(Guise who) {
        return Guise.born(new Job[]{Job.FARMER, Job.HUNTER, Job.COOK, Job.MINER}[who.dice(313) % 4], who.race(), who.faith(), Kind.TOWN, who.seed(), who.seed() * 31 + 7 | 1);
    }

    // ---- with a player

    private static Identifier id(String path) {
        return DragonRealms.id("dream/" + path);
    }

    static void register() {
        Talk.options(MENU, 0, Dreams::help);
        Talk.menu(Topic.HELP, MENU, 20, text("menu"), (player, who) -> who.town != null && !help(player, who).isEmpty() ? help(player, who).getFirst().open() && help(player, who).getFirst().now() > 0 ? 92 : 40 : -1);
        Talk.menu(Talk.MATE, Topic.HELP, MENU, 20, text("menu"), (_, _) -> 0);
        Talk.opener(4, Dreams::owes);
        Talk.options(Topic.HELP, 11, Dreams::words);
        Talk.options("affairs", 30, Dreams::recommend);
    }

    /** Whether they would tell this player. */
    static boolean open(ServerPlayer player, Citizen who) {
        return who.bonded() || Minds.liking(player, who) >= (who.mind.is(Trait.GOSSIP) || who.mind.is(Trait.CHEERFUL) || who.mind.is(Trait.CURIOUS) ? 0 : who.mind.is(Trait.SHY) || who.mind.is(Trait.SUSPICIOUS) ? 12 : 5);
    }

    /** "What do you dream of?" */
    static Answer ask(ServerPlayer player, Citizen who) {
        ServerLevel level = player.level();
        if (!open(player, who)) return Answer.say(any(player, who, "closed"));
        Dream dream = of(level, who);
        if (dream == null) {
            Fate f = Fates.known(level, who.soul());
            Dream last = f == null || f.past.isEmpty() ? null : Dream.byId(f.past.getLast());
            return Answer.say(last == null ? any(player, who, "content") : any(player, who, last.id() + ".after"));
        }
        Fate f = begin(level, who, dream);
        Minds.tell(player, who, "dream:" + dream.id());
        dragonheroes.Chronicle.learn(player, "dreams");
        return Answer.say(Component.empty().append(any(player, who, dream.id() + ".tell", about(level, who, dream, f))).append(" ").append(any(player, who, "stage." + Math.min(2, f.progress / 34))).append("\n").append(text("where").withColor(0xFFE08A)));
    }

    /** The name of whom or what it is about. */
    private static Component about(ServerLevel level, Citizen who, Dream dream, Fate f) {
        return switch (dream) {
            case LEARN -> Component.translatable("job.dragon_realms." + craft(who).id() + (who.woman() ? ".f" : ""));
            case KIN -> Component.literal(place(level, f.about) instanceof Realm r ? r.name() : "?").withColor(0xFFE0A0);
            case MARRY -> Component.literal(find(who.town, f.about) instanceof Citizen c ? c.guise().name() : "?").withColor(0xE8C878);
            default -> Component.empty();
        };
    }

    @Nullable
    private static Realm place(ServerLevel level, long centre) {
        BlockPos at = BlockPos.of(centre);
        for (Realm known : Realms.of(level).all()) {
            if (known.centre().equals(at)) return known;
            for (Realm r : Fortunes.neighbours(level, known)) if (r.centre().equals(at)) return r;
        }
        return null;
    }

    private static boolean today(ServerPlayer player, Citizen who, String what) {
        return Minds.told(player, who, what + Minds.day(player.level()));
    }

    private static List<Choice> help(ServerPlayer player, Citizen who) {
        List<Choice> all = new ArrayList<>();
        ServerLevel level = player.level();
        Dream dream = of(level, who);
        if (dream == null || !Minds.told(player, who, "dream:" + dream.id())) return all;
        Fate f = begin(level, who, dream);
        ItemStack hand = player.getMainHandItem();
        if (dream.thing != null) {
            boolean fits = dream.thing.test(hand) && hand.getCount() >= dream.many;
            all.add(new Choice(id("give"), fits ? text("give", dream.many, hand.getHoverName()) : text(dream.id() + ".help"), fits ? null : text("hand"), fits, () -> give(player, who, dream, f)).now(90));
        }
        switch (dream) {
            case KIN -> {
                boolean mine = player.getUUID().equals(f.helper);
                Realm r = place(level, f.about);
                if (r != null) all.add(new Choice(id("seek"), text("kin.help", r.name()), mine ? text("kin.on") : Hints.where(who.position(), r.centre()), !mine, () -> {
                    promises(player, f);
                    return Answer.say(any(player, who, "kin.go", kin(who.guise()).name(), r.name()));
                }));
            }
            case MARRY -> {
                Citizen other = find(who.town, f.about);
                if (other != null && !Minds.told(player, who, "word")) all.add(new Choice(id("word"), text("marry.word", other.guise().name()), null, true, () -> {
                    Minds.tell(player, who, "word");
                    promises(player, f);
                    return Answer.say(any(player, who, "marry.please", other.guise().name()));
                }));
            }
            case CAPTAIN -> {
                boolean mine = player.getUUID().equals(f.helper);
                all.add(new Choice(id("recommend"), text("captain.help"), mine ? text("captain.on", Affairs.keeper(who)) : null, !mine, () -> {
                    promises(player, f);
                    return Answer.say(any(player, who, "captain.go", Affairs.keeper(who)));
                }));
            }
            case DRAGON -> {
                LivingEntity pet = Senses.dragon(level, player);
                all.add(new Choice(id("dragon"), text("dragon.help"), pet == null ? text("dragon.none") : null, pet != null, () -> {
                    who.act(Act.GASP);
                    fulfil(level, who, player);
                    return Answer.say(any(player, who, "dragon.thanks", pet.getDisplayName()));
                }));
            }
            case SONG -> {
                boolean again = today(player, who, "song"), busy = who.town != null && who.town.musician() != null;
                all.add(new Choice(id("song"), text("song.help"), again ? text("tomorrow") : busy ? text("song.busy") : null, !again && !busy, () -> {
                    Minds.tell(player, who, "song" + Minds.day(level));
                    if (who.town != null) who.town.plays(who);
                    who.routine.plays(900);
                    more(player, who, f, 34);
                    return Answer.bye(any(player, who, "song.go"));
                }));
            }
            default -> {
            }
        }
        float odds = Math.clamp(Wit.persuade(player, who) + 0.15F, 0.2F, 0.95F);
        boolean again = today(player, who, "cheer");
        all.add(new Choice(id("cheer"), text("cheer"), again ? text("tomorrow") : Wit.odds(odds), !again, () -> {
            Minds.tell(player, who, "cheer" + Minds.day(level));
            if (!Wit.roll(who, odds)) return Answer.say(any(player, who, "cheer.no"));
            who.mind.touch(20);
            return more(player, who, f, 10) ? Answer.say(any(player, who, dream.id() + ".true")) : Answer.say(any(player, who, "cheer.yes"));
        }));
        return all;
    }

    private static void promises(ServerPlayer player, Fate f) {
        f.helper = player.getUUID();
        f.name = player.getGameProfile().name();
    }

    /** A step forward thanks to that player. @return whether that was all that was missing */
    private static boolean more(ServerPlayer player, Citizen who, Fate f, int by) {
        f.progress += by;
        promises(player, f);
        Minds.like(player, who.soul(), Math.clamp(by / 6, 2, 8), "dream");
        if (f.progress < 100) return false;
        fulfil(player.level(), who, player);
        return true;
    }

    private static Answer give(ServerPlayer player, Citizen who, Dream dream, Fate f) {
        ItemStack hand = player.getMainHandItem();
        if (dream.thing == null || !dream.thing.test(hand) || hand.getCount() < dream.many) return Answer.nothing();
        ItemStack gift = hand.copyWithCount(dream.many);
        Component name = gift.getHoverName();
        if (!player.isCreative()) hand.shrink(dream.many);
        // what is really good is worth more
        int by = switch (dream) {
            case SHOP -> 36;
            case MARRY -> 34;
            case SWORD -> gift.isEnchanted() || blow(gift) >= 6 ? 100 : 50;
            case LEARN -> 40;
            default -> 100;
        };
        // what makes a dream come true is remembered as that, and not twice
        if (f.progress + by < 100) Minds.remember(player, who, Deed.HELPED);
        player.level().sendParticles(ParticleTypes.HEART, who.getX(), who.getY(1), who.getZ(), 5, 0.3, 0.3, 0.3, 0);
        if (dream == Dream.SWORD) Links.equip(who, gift);
        boolean last = more(player, who, f, by);
        return Answer.say(last ? any(player, who, dream.id() + ".true") : any(player, who, "thanks", name));
    }

    /** What a blow with it does more than a bare hand. */
    private static double blow(ItemStack stack) {
        double[] most = {0};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (what, by) -> {
            if (what.is(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)) most[0] += by.amount();
        });
        return most[0];
    }

    /** Somebody carries a message to whom it is meant for. */
    private static List<Choice> words(ServerPlayer player, Citizen who) {
        if (who.town == null || !who.fair() || who.guest) return List.of();
        ServerLevel level = player.level();
        for (Fate f : Fates.of(level).seekers(player.getUUID(), Dream.MARRY)) {
            Citizen c = f.about == who.soul() ? find(who.town, f.soul) : null;
            if (c == null || !Minds.told(player, c, "word") || Minds.told(player, c, "word.said")) continue;
            float odds = Math.clamp(0.6F + Minds.mood(who) * 0.003F + Minds.liking(player, who) * 0.004F, 0.35F, 0.95F);
            return List.of(new Choice(id("carry"), text("marry.carry", c.guise().name()), Wit.odds(odds), true, () -> {
                Minds.tell(player, c, "word.said");
                boolean yes = Wit.roll(who, odds);
                if (yes) f.progress = Math.min(99, f.progress + 45);
                Fates.of(level).setDirty();
                who.act(yes ? Act.LAUGH : Act.IDLE);
                return Answer.say(any(player, who, yes ? "marry.yes" : "marry.no", c.guise().name()));
            }).now(91));
        }
        return List.of();
    }

    /** On the page of whoever rules: a good word for one of the watch. */
    private static List<Choice> recommend(ServerPlayer player, Citizen who) {
        if (who.town == null) return List.of();
        List<Choice> all = new ArrayList<>();
        ServerLevel level = player.level();
        for (Fate f : Fates.of(level).seekers(player.getUUID(), Dream.CAPTAIN)) {
            Citizen c = find(who.town, f.soul);
            if (c == null) continue;
            boolean again = today(player, c, "captain"), low = Realms.of(level).standing(who.town.realm, player).regard() < 15;
            float odds = Math.clamp(Wit.persuade(player, who) + f.progress * 0.003F, 0.1F, 0.95F);
            all.add(new Choice(id("captain/" + Long.toHexString(c.soul())), text("captain.word", c.guise().name()), low ? Component.translatable("affair.dragon_realms.peace.low") : again ? text("tomorrow") : Wit.odds(odds), !again && !low, () -> {
                Minds.tell(player, c, "captain" + Minds.day(level));
                if (!Wit.roll(who, odds)) return Answer.say(any(player, who, "captain.no", c.guise().name()));
                for (Citizen old : who.town.people()) if (old.honour().equals("captain")) {
                    old.honour("");
                    Fates.change(level, old.soul()).honour = "";
                }
                fulfil(level, c, player);
                return Answer.say(any(player, who, "captain.yes", c.guise().name()));
            }));
        }
        return all;
    }

    /** Something that they have kept for who helped them; and the good news that a player brings. */
    @Nullable
    private static Answer owes(ServerPlayer player, Citizen who) {
        ServerLevel level = player.level();
        if (who.role().equals("kin")) return found(player, who);
        Fate f = Fates.known(level, who.soul());
        if (f == null || !player.getUUID().equals(f.helper)) return null;
        if (f.dream != null && f.progress >= 100) {
            Dream dream = f.dream;
            fulfil(level, who, player);
            return Answer.say(any(player, who, dream.id() + ".true"));
        }
        if (f.owes.isEmpty() || f.away > level.getGameTime() || who.guest) return null;
        ItemStack gift = f.owes.equals("book") ? book(who, player) : Growth.thing(f.owes);
        f.owes = "";
        Fates.of(level).setDirty();
        if (gift.isEmpty()) return null;
        Component name = gift.getHoverName();
        Wares.give(player, gift);
        Chimes.tell(player, Chimes.TRUST_UP);
        return Answer.say(any(player, who, "owes." + (f.past.isEmpty() ? "sea" : f.past.getLast()), name));
    }

    // ---- lost family

    /** Whom somebody looks for is there when the one who looks for them comes to that place. Asked now and then for every player in a place. */
    static void seek(ServerLevel level, ServerPlayer player, Town town) {
        if (town.people().size() < 4) return;
        for (Fate f : Fates.of(level).seekers(player.getUUID(), Dream.KIN)) {
            if (f.about != town.realm.centre().asLong() || f.progress >= 100 || !level.getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(90), c -> c.role().equals("kin")).isEmpty()) continue;
            Guise other = Guise.unpack(f.pack, f.soul);
            BlockPos at = Arrivals.square(level, town);
            Citizen kin = at == null ? null : Roads.guest(level, Vec3.atBottomCenterOf(at), "kin", kin(other), 0, 3);
            if (kin == null) return;
            kin.leaves = level.getGameTime() + 9000;
            player.sendSystemMessage(text("kin.near", other.name()).withColor(0xFFE08A));
            return;
        }
    }

    private static Answer found(ServerPlayer player, Citizen who) {
        ServerLevel level = player.level();
        for (Fate f : Fates.of(level).seekers(player.getUUID(), Dream.KIN)) {
            Guise other = Guise.unpack(f.pack, f.soul);
            if (kin(other).seed() != who.soul() || f.progress >= 100) continue;
            f.progress = 100;
            Fates.of(level).setDirty();
            who.act(Act.GASP);
            Minds.remember(player, who, Deed.HELPED);
            Chimes.tell(player, Chimes.TRUST_UP);
            return Answer.say(any(player, who, "kin.found", other.name()));
        }
        return Answer.say(any(player, who, "kin.visit"));
    }

    /** What somebody has written about the place where they live. */
    private static ItemStack book(Citizen who, ServerPlayer player) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        String place = who.realm() == null ? who.guise().name() : who.realm().name(), key = "dream." + DragonRealms.ID + ".book.page";
        List<Filterable<Component>> pages = new ArrayList<>();
        for (int i = 0; i < Said.count(key); i++) pages.add(Filterable.passThrough(Component.translatable(key + "." + i, place, player.getGameProfile().name(), who.guise().name())));
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(place.length() > 32 ? place.substring(0, 32) : place), who.guise().name(), 0, pages, true));
        return book;
    }

    /** Those who go with a player see things that they had only dreamt of. Asked every few seconds. */
    static void sees(ServerLevel level, Citizen mate, ServerPlayer player) {
        Dream dream = of(level, mate);
        if (dream != Dream.SEA && dream != Dream.DRAGON) return;
        var land = level.getBiome(mate.blockPosition());
        if (dream == Dream.SEA && (land.is(BiomeTags.IS_OCEAN) || land.is(BiomeTags.IS_BEACH)) || dream == Dream.DRAGON && Senses.dragon(level, player) != null) fulfil(level, mate, player);
    }
}
