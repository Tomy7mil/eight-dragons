package dragonrealms.saga;

import dragonheroes.Chimes;
import dragonheroes.Hero;
import dragonheroes.Stat;
import dragonrealms.DragonRealms;
import dragonrealms.bond.Arms;
import dragonrealms.bond.Companion;
import dragonrealms.bond.Soul;
import dragonrealms.crime.Law;
import dragonrealms.people.Act;
import dragonrealms.people.Age;
import dragonrealms.people.Citizen;
import dragonrealms.people.Deed;
import dragonrealms.people.Folks;
import dragonrealms.people.Minds;
import dragonrealms.people.Said;
import dragonrealms.people.Skill;
import dragonrealms.people.Talk;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.people.Topic;
import dragonrealms.people.Wares;
import dragonrealms.realm.Job;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** What a player and the people learn from each other: lessons, friendly bouts, good advice and good arms. */
public final class Mentor {
    /** a page of the window */
    /** somebody of this level has something to teach */
    private static final int MASTER = 14, LESSONS = 2, TAUGHT = 3;
    /** those who like a player that much take nothing for it */
    private static final int FREE = 45;

    /** One that goes on now. */
    private record Lesson(ServerPlayer player, Citizen who, Craft craft, long until) {
    }

    private static final List<Lesson> NOW = new ArrayList<>();

    private Mentor() {
    }

    public static void clear() {
        NOW.clear();
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("mentor.dragon_realms." + key, with);
    }

    // ---- once a day

    private static String key(String kind) {
        return "dragon_realms." + kind;
    }

    /** How often a player has done something of that kind today. */
    static int done(ServerPlayer player, String kind) {
        long v = player.getPersistentData().getLongOr(key(kind), -1);
        return v >= 0 && v / 1000 == Minds.day(player.level()) ? (int) (v % 1000) : 0;
    }

    /** Counts it. @return whether it was not too often */
    static boolean may(ServerPlayer player, String kind, int most) {
        int n = done(player, kind);
        if (n >= most) return false;
        CompoundTag tag = player.getPersistentData();
        tag.putLong(key(kind), Minds.day(player.level()) * 1000L + n + 1);
        return true;
    }

    // ---- what one can ask for

    public static void register() {
        for (String kind : new String[]{Talk.FOLK, Talk.MATE, Talk.PARTY}) Talk.options(kind, Topic.LEARN, 10, (player, who) -> {
            if (who.guise().age() != Age.ADULT || who.outlaw() || who.isCaptive() || who.role().equals("ward")) return List.of();
            List<Choice> all = new ArrayList<>();
            all.add(new Choice(DragonRealms.id("saga/sheet"), text("sheet"), null, true, () -> {
                dragonheroes.Chronicle.learn(player, "masters");
                SagaNet.show(player, who);
                return Answer.nothing();
            }));
            all.addAll(lessons(player, who));
            all.addAll(bouts(player, who));
            all.addAll(advice(player, who));
            return all;
        });
    }

    /** Goes with this player: takes nothing for a lesson, and gets arms out of the own pack. */
    private static boolean mine(ServerPlayer player, Citizen who) {
        return who instanceof Companion mate && mate.obeys(player);
    }

    private static int price(Citizen who) {
        return 3 + who.saga().level() / 6;
    }

    private static List<Choice> lessons(ServerPlayer player, Citizen who) {
        Saga s = who.saga();
        Craft craft = s.calling();
        if (s.skill(craft) < MASTER || who.role().equals("wounded")) return List.of();
        boolean mate = mine(player, who), free = mate || Minds.liking(player, who) >= FREE;
        int price = free ? 0 : price(who), left = LESSONS - done(player, "lesson"), much = worth(s);
        boolean again = done(player, "lesson" + who.soul()) > 0, open = left > 0 && !again && (free || Law.affords(player, price));
        Component hint = again ? text("lesson.again") : left <= 0 ? text("lesson.enough") : free ? text("lesson.free", much) : text("lesson.price", price, much);
        return List.of(new Choice(DragonRealms.id("saga/lesson"), text("lesson", craft.title()), hint, open, () -> {
            if (!free && !Wares.pay(player, price)) return Answer.say(text("poor"));
            if (!may(player, "lesson", LESSONS)) return Answer.nothing();
            may(player, "lesson" + who.soul(), 1);
            NOW.add(new Lesson(player, who, craft, player.level().getGameTime() + 160));
            if (!(who instanceof Companion)) Folks.poses(who, act(craft), 170);
            player.sendOverlayMessage(text("lesson.stay").withColor(0xE8C878));
            return Answer.bye(Said.pick("mentor.dragon_realms.lesson.begin", who.getRandom()));
        }));
    }

    /** Points of the own Path that a lesson is worth. */
    private static int worth(Saga s) {
        return 24 + Math.round(s.level() * 1.3F);
    }

    public static Act act(Craft craft) {
        return switch (craft) {
            case BLADE, SHIELD -> Act.POINT;
            case BOW, WOOD -> Act.CARVE;
            case MAGIC -> Act.CAST;
            case FAITH -> Act.PREACH;
            case SHADOW -> Act.SNEAK;
            case MINING -> Act.MINE;
            case LAND -> Act.HOE;
            case FORGE -> Act.HAMMER;
            case TRADE -> Act.COUNT;
            case ROAD -> Act.POINT;
        };
    }

    private static SoundEvent named(String name) {
        return SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.withDefaultNamespace(name));
    }

    public static SoundEvent sound(Craft craft) {
        return switch (craft) {
            case BLADE -> SoundEvents.PLAYER_ATTACK_SWEEP;
            case SHIELD -> SoundEvents.SHIELD_BLOCK.value();
            case BOW -> SoundEvents.ARROW_SHOOT;
            case MAGIC -> SoundEvents.ENCHANTMENT_TABLE_USE;
            case FAITH -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case SHADOW -> SoundEvents.PLAYER_ATTACK_NODAMAGE;
            case MINING -> named("block.stone.break");
            case WOOD -> named("block.wood.hit");
            case LAND -> named("item.hoe.till");
            case FORGE -> named("block.anvil.place");
            case TRADE -> named("block.amethyst_block.hit");
            case ROAD -> named("item.book.page_turn");
        };
    }

    private static List<Choice> bouts(ServerPlayer player, Citizen who) {
        if (who instanceof Companion || who.job() == Job.PRIEST || who.job() == Job.LORD || who.role().equals("wounded") || !who.job().fights && who.saga().level() < 5) return List.of();
        boolean well = who.getHealth() > who.getMaxHealth() * 0.6F;
        return List.of(new Choice(DragonRealms.id("saga/bout"), text("bout"), text(well ? "bout.hint" : "bout.hurt", Bouts.POINTS), well && !Bouts.on(who) && !Bouts.on(player), () -> {
            Talk.shut(who);
            if (Bouts.begin(who, player)) Said.tell(who, Said.pick("mentor.dragon_realms.bout.yes", who.getRandom()));
            return new Answer(null, false);
        }));
    }

    /** What a player knows best, by their vocation. */
    private static Craft best(ServerPlayer player) {
        return switch (Hero.of(player).vocation()) {
            case "warrior" -> Craft.BLADE;
            case "rogue" -> Craft.SHADOW;
            case "mage" -> Craft.MAGIC;
            case "archer" -> Craft.BOW;
            case "smith" -> Craft.FORGE;
            case "miner" -> Craft.MINING;
            case "cook", "tamer" -> Craft.LAND;
            default -> Craft.ROAD;
        };
    }

    private static List<Choice> advice(ServerPlayer player, Citizen who) {
        Craft craft = best(player);
        int level = Stat.level(Hero.of(player));
        if (level < 5 || who.saga().skill(craft) >= level) return List.of();
        boolean again = done(player, "advice" + who.soul()) > 0, open = !again && done(player, "advice") < TAUGHT;
        return List.of(new Choice(DragonRealms.id("saga/advice"), text("advice", craft.title()), again ? text("advice.again") : open ? text("advice.hint") : text("lesson.enough"), open, () -> {
            if (!may(player, "advice", TAUGHT)) return Answer.nothing();
            may(player, "advice" + who.soul(), 1);
            Sagas.earn(who, craft, 55 + Math.min(60, level));
            Minds.like(player, who, 5, "advice");
            Skill.teach(player, "advice", 8);
            ((ServerLevel) who.level()).sendParticles(ParticleTypes.ENCHANT, who.getX(), who.getY(1.1), who.getZ(), 24, 0.4, 0.4, 0.4, 0.3);
            Chimes.tell(player, Chimes.TRUST_UP);
            return Answer.say(Said.pick("mentor.dragon_realms.advice.thanks", who.getRandom()));
        }));
    }

    /** Where they would put it if it is better than what they have, or -1. */
    static int place(Saga s, ItemStack stack) {
        if (stack.isEmpty()) return -1;
        for (int place : new int[]{Soul.WEAPON, Soul.BOW, Soul.HEAD, Soul.CHEST, Soul.LEGS, Soul.FEET}) if (Arms.fits(place, stack)) return Outfit.worth(stack) > Outfit.worth(s.gear(place)) + 0.15F ? place : -1;
        return -1;
    }

    /** The same, for a present: those who go with the player get theirs out of the own pack. */
    public static int place(ServerPlayer player, Citizen who, ItemStack stack) {
        return mine(player, who) ? -1 : place(who.saga(), stack);
    }

    /** They get something to fight with that is better than what they have, and use it from now on. @param slot of the belt */
    public static Answer arms(ServerPlayer player, Citizen who, int slot, int place) {
        ItemStack gift = player.getInventory().getItem(slot);
        if (place(who.saga(), gift) != place) return Answer.nothing();
        float worth = Outfit.worth(gift);
        Saga s = who.saga();
        boolean had = s.gift(place);
        ItemStack before = had ? s.gear(place).copy() : ItemStack.EMPTY;
        Sagas.of(player.level().getServer()).equip(who.soul(), who.guise(), place, gift.copyWithCount(1), true);
        gift.shrink(1);
        // one present after the other: the old one goes back to whom it came from
        if (had) Folks.give(player, before);
        if (who instanceof Companion one && one.bond() != null) {
            one.bond().gear.setItem(place, s.gear(place).copy());
            one.battle().study();
            one.dress();
        } else Folks.arm(who);
        Minds.like(player, who, Math.min(16, 4 + Math.round(worth * 2)), "arms");
        Minds.remember(player, who, Deed.GIFT);
        player.level().playSound(null, who, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1, 1);
        Chimes.tell(player, Chimes.TRUST_UP);
        return Answer.say(Said.pick("mentor.dragon_realms.arms.thanks", who.getRandom()));
    }

    // ---- while a lesson goes on

    static void tick(ServerLevel level) {
        if (NOW.isEmpty()) return;
        NOW.removeIf(l -> {
            if (l.player.level() != level && !l.player.hasDisconnected()) return l.who.level() != l.player.level();
            if (l.player.hasDisconnected() || !l.player.isAlive() || !l.who.isAlive() || l.who.isRemoved() || l.who.distanceToSqr(l.player) > 100) {
                if (!l.player.hasDisconnected()) l.player.sendOverlayMessage(text("lesson.gone").withColor(0xF0B0A0));
                return true;
            }
            level.sendParticles(ParticleTypes.ENCHANT, l.player.getX(), l.player.getY(1.1), l.player.getZ(), 6, 0.4, 0.4, 0.4, 0.2);
            level.playSound(null, l.who, sound(l.craft), SoundSource.NEUTRAL, 0.5F, 1.1F);
            if (level.getGameTime() < l.until) return false;
            Skill.teach(l.player, "lesson", worth(l.who.saga()));
            Sagas.earn(l.who, l.craft, 12);
            Minds.like(l.player, l.who, 2, "lesson");
            Component tip = Said.pick("mentor.dragon_realms.tip." + l.craft.id(), l.who.getRandom());
            Said.tell(l.who, tip);
            l.player.sendSystemMessage(text("lesson.done", l.who.getDisplayName(), l.craft.title(), tip).withColor(0xE8D8A8));
            dragonheroes.Chronicle.learn(l.player, "masters");
            Chimes.tell(l.player, Chimes.LEARN);
            return true;
        });
    }

    // ---- the sheet

    /** What one sees of somebody: 0 a stranger, 1 somebody one knows, 2 a friend, 3 somebody without secrets. */
    static int trust(ServerPlayer player, Citizen who) {
        if (who instanceof Companion mate && mate.obeys(player) || player.isCreative()) return 3;
        int like = Minds.own(player, who.soul());
        return like >= 60 ? 3 : like >= 30 ? 2 : like >= 8 ? 1 : 0;
    }

    /** What there is to tell about them, as far as the player knows it. */
    static List<Component> story(ServerPlayer player, Citizen who, int trust, @Nullable Soul soul) {
        Saga s = who.saga();
        List<Component> all = new ArrayList<>();
        String f = who.woman() ? ".f" : "";
        var realm = soul != null && soul.realm != null ? soul.realm : who.realm();
        if (realm != null) all.add(text("story.home" + f, realm.name(), dragonrealms.realm.Livelihood.of(realm).title()));
        else all.add(text("story.road" + f));
        all.add(text("story.level" + f, s.title(), s.calling().title()));
        if (trust < 1) {
            all.add(text("story.stranger"));
            return all;
        }
        Craft second = null;
        for (Craft c : Craft.values()) if (c != s.calling() && s.learnt(c) > 0 && (second == null || s.learnt(c) > s.learnt(second))) second = c;
        if (second != null) all.add(text("story.second", second.title()));
        var traits = dragonrealms.people.Trait.of(who.guise());
        if (!traits.isEmpty()) {
            MutableComponent list = Component.empty();
            int i = 0;
            for (var t : traits) list.append(i++ == 0 ? "" : ", ").append(t.title(who.woman()));
            all.add(text("story.like", list));
        }
        for (int i = 0; i < Saga.GEAR; i++) if (s.gift(i)) {
            all.add(text("story.gift", s.gear(i).getHoverName()));
            break;
        }
        if (trust >= 2) {
            int far = s.ceiling() - s.level();
            all.add(text(far <= 0 ? "story.top" + f : far < 10 ? "story.near" + f : s.ceiling() >= 48 ? "story.legend" + f : "story.far" + f));
        }
        return all;
    }
}
