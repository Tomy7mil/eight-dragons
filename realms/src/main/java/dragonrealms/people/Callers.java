package dragonrealms.people;

import dragonheroes.Chimes;
import dragonheroes.Growth;
import dragonrealms.DragonRealms;
import dragonrealms.accord.AccordConfig;
import dragonrealms.accord.Affairs;
import dragonrealms.accord.Courts;
import dragonrealms.accord.Wars;
import dragonrealms.bond.Friendship;
import dragonrealms.bond.Willing;
import dragonrealms.crime.Errand;
import dragonrealms.crime.Errands;
import dragonrealms.crime.Law;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * People who come up to a player on their own because they have something to say. They call out, wait a moment with a hand in the air, and go away again if nobody
 * listens. A few times a day and no more; and "not now" is a word that they understand.
 */
final class Callers {
    enum Why {WAR, THIEF, DEBT, LACK, ASK, JOB, INVITE, BRING, MEET, FEAT, DREAM, JOIN, HELLO}

    static final class Call {
        final ServerPlayer to;
        final Why why;
        /** the tick of who calls from which on it is over; and since when they stand before the player */
        final int until;
        int there = -1;
        /** who or what it is about */
        final @Nullable Object about;

        Call(ServerPlayer to, Why why, int until, @Nullable Object about) {
            this.to = to;
            this.why = why;
            this.until = until;
            this.about = about;
        }
    }

    /** ticks between two of them at least, and after somebody has said that it is not the moment */
    private static final int PAUSE = 3600, LATER = 12000;
    private static final Map<UUID, Long> NEXT = new HashMap<>();
    private static final Map<UUID, int[]> TODAY = new HashMap<>();
    /** what each player was told last, so that it is something else the next time */
    private static final Map<UUID, Why> LAST = new HashMap<>();

    private Callers() {
    }

    static void clear() {
        NEXT.clear();
        TODAY.clear();
        LAST.clear();
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("call." + DragonRealms.ID + "." + key, with);
    }

    private static Component any(ServerPlayer player, Citizen who, String key, Object... with) {
        return Tales.pick(player, who, "call." + DragonRealms.ID + "." + key, with);
    }

    private static Identifier id(String path) {
        return DragonRealms.id("call/" + path);
    }

    // ---- when

    /** Every other second. */
    static void tick(ServerLevel level) {
        long now = level.getGameTime();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive()) continue;
            Realm here = Realms.of(level).at(player.position());
            if (now % 200 < 40) {
                for (Citizen mate : level.getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(16), Citizen::bonded)) Dreams.sees(level, mate, player);
                if (here != null) Dreams.seek(level, player, Town.of(level, here));
            }
            if (here == null || player.isCreative() && !Town.TRIES || player.containerMenu != player.inventoryMenu || player.isSleeping() || player.isPassenger()) continue;
            Long at = NEXT.get(player.getUUID());
            if (at == null || at > now + 24000) {
                // first let them look around: whoever has only just come into this world is left alone for a good while
                boolean fresh = player.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.PLAY_TIME)) < 20 * 60 * 10;
                NEXT.put(player.getUUID(), now + (Town.TRIES ? 100 : (fresh ? 7200 : 1200) + level.getRandom().nextInt(1800)));
                continue;
            }
            if (now < at) continue;
            int day = Minds.day(level);
            int[] today = TODAY.computeIfAbsent(player.getUUID(), _ -> new int[]{day, 0});
            if (today[0] != day) {
                today[0] = day;
                today[1] = 0;
            }
            if (today[1] >= AccordConfig.VISITS.get() && !Town.TRIES || player.getLastHurtByMob() != null && player.tickCount - player.getLastHurtByMobTimestamp() < 300) {
                NEXT.put(player.getUUID(), now + 600);
                continue;
            }
            boolean one = call(level, player, Town.of(level, here), null);
            if (one) today[1]++;
            NEXT.put(player.getUUID(), now + (one ? Town.TRIES ? 400 : PAUSE + level.getRandom().nextInt(PAUSE) : 400));
        }
    }

    /** Somebody who has something to say goes to this player. @param wanted only this, to try it out */
    static boolean call(ServerLevel level, ServerPlayer player, Town town, @Nullable Why wanted) {
        int day = Minds.day(level);
        List<Citizen> close = new ArrayList<>(town.people().stream().filter(c -> c.distanceToSqr(player) < 34 * 34 && Math.abs(c.getY() - player.getY()) < 8 && c.role().isEmpty() && !c.guest && c.call == null && (Pastimes.free(c) || c.job() == Job.GUARD && c.awake() && !c.fight.on() && !c.fight.seeks() && c.visitor == null)
                && Minds.liking(player, c) > -15 && !Minds.told(player, c, "later" + day) && !Minds.told(player, c, "later" + (day - 1))).toList());
        java.util.Collections.shuffle(close, new Random(level.getRandom().nextLong()));
        Citizen best = null;
        Why why = null;
        Object about = null;
        float most = 0;
        for (Citizen c : close.size() > 14 ? close.subList(0, 14) : close) for (Why w : Why.values()) {
            if (wanted != null && w != wanted) continue;
            float value = worth(w) * (w == LAST.get(player.getUUID()) ? 0.2F : 1) * (0.6F + level.getRandom().nextFloat() * 0.8F);
            if (value <= most) continue;
            Object of = reason(level, player, town, c, w);
            if (of == null) continue;
            most = value;
            best = c;
            why = w;
            about = of;
        }
        if (best == null) return false;
        LAST.put(player.getUUID(), why);
        best.routine.leave();
        best.call = new Call(player, why, best.tickCount + 900, about);
        return true;
    }

    private static float worth(Why why) {
        return switch (why) {
            case WAR -> 9;
            case HELLO -> 8;
            case DEBT -> 4;
            case THIEF, JOIN -> 3;
            case BRING, FEAT, INVITE, JOB -> 2;
            case ASK, LACK, MEET, DREAM -> 1.6F;
        };
    }

    /** Whether this one has that to say, and about what; null if not. */
    @Nullable
    private static Object reason(ServerLevel level, ServerPlayer player, Town town, Citizen c, Why why) {
        int like = Minds.liking(player, c), own = Minds.own(player, c.soul()), day = Minds.day(level);
        Minds.Bond bond = Minds.known(player, c.soul());
        return switch (why) {
            case WAR -> {
                Realm enemy = Courts.coming(level, town.realm);
                yield enemy == null || Minds.told(player, c, "war" + day) || Wars.against(player, enemy) != null ? null : enemy;
            }
            case THIEF -> {
                if (Thieves.is(c) || like < 5 || !c.mind.is(Trait.HONEST) && !c.mind.is(Trait.KIND) && !c.mind.is(Trait.GOSSIP)) yield null;
                String name = Thieves.whispers(player, c);
                yield name.isEmpty() ? null : name;
            }
            case DEBT -> bond != null && bond.debt > 0 && day > bond.by ? (Object) bond.debt : null;
            case LACK -> {
                var f = town.fortune();
                yield f.stock(f.want()) < 26 && !Minds.told(player, c, "lack" + day / 3) ? f.want() : null;
            }
            case ASK -> c.job().fights || bond != null && (!bond.favour.isEmpty() || bond.told.contains("ask" + day / 2)) || c.job() == Job.LORD ? null : wish(c, day);
            case JOB -> {
                if (!Errands.free(player) || like < 0) yield null;
                List<Errand> all = Errands.offers(player, town.realm).stream().filter(e -> !e.kind().equals(Errand.VISIT)).toList();
                yield all.isEmpty() ? null : all.get(level.getRandom().nextInt(all.size()));
            }
            case INVITE -> {
                int hour = Routine.hour(level);
                if (like < 10 || hour <= 4500 || hour >= 13000 || Minds.told(player, c, "invite" + day / 2)) yield null;
                yield dragonrealms.date.Invites.wishes(player, c);
            }
            case BRING -> own >= 28 && !Minds.told(player, c, "gift" + day / 4) ? gift(player, c, day) : null;
            case MEET -> {
                if (own < 8) yield null;
                for (Citizen f : town.people()) if (Kin.friends(c, f) && Pastimes.free(f) && f.distanceToSqr(c) < 26 * 26 && Minds.own(player, f.soul()) < 8 && Minds.liking(player, f) > -10) yield f;
                yield null;
            }
            case FEAT -> {
                Tidings.News feat = Tidings.of(level).feat(level, player.getUUID());
                yield feat == null || Minds.told(player, c, "feat" + feat.id()) ? null : feat;
            }
            case DREAM -> {
                Dream dream = own >= 8 ? Dreams.of(level, c) : null;
                yield dream == null || Minds.told(player, c, "dream:" + dream.id()) ? null : dream;
            }
            case HELLO -> dragonrealms.date.Whims.greets(player, c) ? c : null;
            case JOIN -> own >= 15 && Willing.comes(player, c) && Willing.room(player) && !Minds.told(player, c, "join" + day / 3) ? c : null;
        };
    }

    /** Something for every day that a player has or finds soon. */
    private static String wish(Citizen c, int day) {
        String[] all = switch (c.job()) {
            case FARMER -> new String[]{"bone_meal*8", "wheat_seeds*12", "string*4", "bucket"};
            case COOK -> new String[]{"egg*4", "sugar*6", "apple*4", "brown_mushroom*3", "beef*4"};
            case MERCHANT -> new String[]{"paper*6", "gold_ingot", "feather*6", "lapis_lazuli*5"};
            case SMITH -> new String[]{"coal*12", "iron_ingot*3", "flint*6", "leather*2"};
            case MINER -> new String[]{"torch*16", "bread*4", "ladder*6"};
            case MAGE -> new String[]{"amethyst_shard*3", "redstone*8", "glass_bottle*3", "spider_eye*2"};
            case TAMER -> new String[]{"bone*6", "wheat*8", "lead", "carrot*6"};
            case HUNTER -> new String[]{"feather*8", "flint*6", "string*5"};
            case PRIEST -> new String[]{"candle*3", "book", "honeycomb*3"};
            default -> new String[]{"bread*3", "apple*3", "poppy*3"};
        };
        return all[Math.floorMod(c.guise().dice(330) + day, all.length)];
    }

    private static ItemStack gift(ServerPlayer player, Citizen c, int day) {
        // somebody has heard what the player is looking for
        for (Errand e : Errands.of(player).active()) if (e.kind().equals(Errand.BRING) && !e.penance()) return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(e.what())), Math.clamp(e.need() / 3, 1, 16));
        return Friendship.present(c, new Random(c.soul() + day));
    }

    // ---- on the way and there

    /** While somebody wants to say something. @return false if they have given it up */
    static boolean goes(ServerLevel level, Citizen c, Call call) {
        ServerPlayer to = call.to;
        if (c.visitor != null) return c.visitor == to;
        if (c.tickCount > call.until || to.isRemoved() || !to.isAlive() || to.level() != level || c.fear.on() || c.fight.on() || c.isSleeping() || c.distanceToSqr(to) > 45 * 45) return false;
        if (c.tickCount % 5 != 0) return true;
        double far = c.distanceToSqr(to);
        if (far > 13 || !c.hasLineOfSight(to)) {
            // who walks away does not want to
            if (call.there >= 0 && far > 100) {
                Said.tell(c, Said.pick("call." + DragonRealms.ID + ".bye", c.getRandom()));
                return false;
            }
            if (c.tickCount % 20 == 0) c.routine.visit(to);
            return true;
        }
        c.routine.waits(to, 24);
        if (call.why == Why.HELLO) {
            dragonrealms.date.Whims.greet(to, c);
            return false;
        }
        if (call.there < 0) {
            call.there = c.tickCount;
            c.act(Act.WAVE);
            Voices.murmur(c);
            Said.tell(c, Component.translatable("call." + DragonRealms.ID + ".hey." + call.why.name().toLowerCase(java.util.Locale.ROOT) + "." + c.getRandom().nextInt(2), to.getGameProfile().name()));
            to.sendOverlayMessage(text("hint", Component.literal(c.guise().name()).withColor(0xE8C878)).withColor(0xE9E0CE));
        } else if (c.tickCount - call.there == 60) c.act(Act.IDLE);
        else if (c.tickCount - call.there > 500) {
            Said.tell(c, Said.pick("call." + DragonRealms.ID + ".bye", c.getRandom()));
            return false;
        }
        return true;
    }

    static void register() {
        Talk.opener(-1, (player, who) -> {
            Call call = who.call;
            if (call == null || call.to != player) return null;
            who.call = null;
            return says(player, who, call);
        });
    }

    private static Choice choice(String what, Component label, Supplier<Answer> action) {
        return new Choice(id(what), label, null, true, action);
    }

    /** "Not now": nobody comes for half a day, and this one for two. */
    private static Choice later(ServerPlayer player, Citizen who) {
        return choice("later", text("later"), () -> {
            Minds.tell(player, who, "later" + Minds.day(player.level()));
            NEXT.put(player.getUUID(), player.level().getGameTime() + LATER);
            return Answer.bye(any(player, who, "later.said"));
        });
    }

    private static Answer says(ServerPlayer player, Citizen who, Call call) {
        ServerLevel level = player.level();
        int day = Minds.day(level);
        Choice later = later(player, who);
        return switch (call.why) {
            case WAR -> {
                Realm enemy = (Realm) call.about;
                Minds.tell(player, who, "war" + day);
                yield Answer.ask(any(player, who, "war", enemy.name()), List.of(choice("war/yes", text("war.yes"), () -> {
                    Wars.side(player, who.realm(), enemy);
                    return Answer.bye(any(player, who, "war.good"));
                }), choice("war/thanks", text("war.thanks"), () -> Answer.bye(any(player, who, "war.careful"))), later));
            }
            case THIEF -> Answer.ask(any(player, who, "thief", call.about), List.of(choice("thief/thanks", text("thief.thanks"), () -> {
                Minds.like(player, who, 3, "warned");
                return Answer.bye(any(player, who, "thief.good"));
            }), choice("thief/sure", text("thief.sure"), () -> {
                Component secret = Thieves.secret(player, who);
                return Answer.say(secret == null ? any(player, who, "thief.good") : secret);
            }), later));
            case DEBT -> Answer.say(any(player, who, "debt", call.about));
            case LACK -> {
                Minds.tell(player, who, "lack" + day / 3);
                yield Answer.ask(any(player, who, "lack", who.town.fortune().want().goods()), List.of(choice("lack/yes", text("lack.yes"), () -> {
                    Minds.like(player, who, 2, "lack");
                    return Answer.say(any(player, who, "lack.good", Affairs.keeper(who)));
                }), later));
            }
            case ASK -> {
                ItemStack thing = Growth.thing((String) call.about);
                Minds.tell(player, who, "ask" + day / 2);
                yield Answer.ask(any(player, who, "ask", thing.getCount(), thing.getHoverName()), List.of(choice("ask/yes", text("ask.yes"), () -> {
                    Minds.Bond bond = Minds.bond(player, who.soul());
                    bond.favour = (String) call.about;
                    bond.by = day + 3;
                    return Answer.say(any(player, who, "ask.good"));
                }), later));
            }
            case JOB -> {
                Errand e = (Errand) call.about;
                yield Answer.ask(Component.empty().append(any(player, who, "job")).append(" ").append(Component.empty().append(e.text()).withColor(0xFFE08A)), List.of(new Choice(id("job/yes"), text("job.yes"), text("job.pay", e.emeralds()), Errands.free(player), () -> Answer.bye(any(player, who, Errands.accept(player, who.realm(), e) ? "job.good" : "job.full"))),
                        choice("job/why", text("job.why"), () -> Answer.ask(e.story(), List.of(new Choice(id("job/yes"), text("job.yes"), text("job.pay", e.emeralds()), Errands.free(player), () -> Answer.bye(any(player, who, Errands.accept(player, who.realm(), e) ? "job.good" : "job.full"))), later))), later));
            }
            case INVITE -> {
                Minds.tell(player, who, "invite" + day / 2);
                yield dragonrealms.date.Invites.asks(player, who, (String) call.about);
            }
            case BRING -> {
                Minds.tell(player, who, "gift" + day / 4);
                ItemStack gift = (ItemStack) call.about;
                Component name = gift.getHoverName();
                int n = gift.getCount();
                Wares.give(player, gift.copy());
                Chimes.tell(player, Chimes.TRUST_UP);
                yield Answer.ask(any(player, who, "bring", n, name), List.of(choice("bring/thanks", text("bring.thanks"), () -> {
                    Minds.like(player, who, 2, "thanked");
                    return Answer.bye(any(player, who, "bring.good"));
                })));
            }
            case MEET -> meets(player, who, (Citizen) call.about);
            case FEAT -> {
                Tidings.News feat = (Tidings.News) call.about;
                Minds.tell(player, who, "feat" + feat.id());
                List<Choice> all = new ArrayList<>();
                Trait[][] likes = {{Trait.PIOUS, Trait.HONEST, Trait.SHY}, {Trait.BRAVE, Trait.CURIOUS, Trait.GOSSIP}, {Trait.CHEERFUL, Trait.LAZY}}, minds = {{Trait.GOSSIP}, {Trait.SUSPICIOUS, Trait.HONEST}, {Trait.GRUMPY, Trait.PIOUS}};
                for (int i = 0; i < 3; i++) {
                    int n = i;
                    all.add(choice("feat/" + i, text("feat.say." + i), () -> {
                        int taste = 2;
                        for (Trait t : likes[n]) if (who.mind.is(t)) taste += 3;
                        for (Trait t : minds[n]) if (who.mind.is(t)) taste -= 4;
                        Minds.like(player, who, taste, "feat");
                        return Answer.say(any(player, who, taste >= 3 ? "feat.good" : taste < 0 ? "feat.bad" : "feat.so"));
                    }));
                }
                yield Answer.ask(any(player, who, "feat", feat.what()), all);
            }
            case DREAM -> Answer.ask(any(player, who, "dream"), List.of(choice("dream/yes", text("dream.yes"), () -> Dreams.ask(player, who)), later));
            case HELLO -> Answer.nothing();
            case JOIN -> {
                Minds.tell(player, who, "join" + day / 3);
                yield Answer.ask(any(player, who, "join"), List.of(choice("join/yes", text("join.yes"), () -> Willing.join(player, who) ? new Answer(null, false) : Answer.bye(any(player, who, "later.said"))), later));
            }
        };
    }

    /** "This is my friend..." and the friend comes. */
    private static Answer meets(ServerPlayer player, Citizen who, Citizen friend) {
        if (!friend.isAlive() || friend.isRemoved()) return Answer.say(any(player, who, "bye"));
        friend.routine.visit(player);
        Component trait = friend.mind.traits().isEmpty() ? friend.guise().title() : friend.mind.traits().iterator().next().title(friend.woman());
        return Answer.ask(any(player, who, "meet", friend.guise().name(), friend.guise().title(), trait), List.of(choice("meet/yes", text("meet.yes"), () -> {
            Minds.like(player, friend, 9, "introduced");
            Minds.like(player, who, 3, "introduced");
            friend.act(Act.BOW);
            Said.tell(friend, Said.pick("call." + DragonRealms.ID + ".meet.friend", friend.getRandom()));
            return Answer.bye(any(player, who, "meet.good", friend.guise().name()));
        }), later(player, who)));
    }

    /** What somebody has asked for is here. */
    static Answer brought(ServerPlayer player, Citizen who, Minds.Bond bond, ItemStack thing) {
        if (player.getInventory().countItem(thing.getItem()) < thing.getCount()) return Answer.nothing();
        player.getInventory().clearOrCountMatchingItems(s -> s.is(thing.getItem()), false, thing.getCount(), player.inventoryMenu.getCraftSlots());
        bond.favour = "";
        Minds.remember(player, who, Deed.HELPED);
        if (who.realm() != null) Law.regard(player, who.realm(), 3, 70);
        ItemStack back = who.mind.is(Trait.GREEDY) ? new ItemStack(Items.EMERALD) : new ItemStack(Items.EMERALD, 3 + who.getRandom().nextInt(3));
        Wares.give(player, back);
        Chimes.tell(player, Chimes.TRUST_UP);
        Skill.teach(player, "help", 10);
        return Answer.say(any(player, who, "ask.thanks", thing.getHoverName()));
    }
}
