package dragonrealms.bond;

import dragonheroes.Chimes;
import dragonheroes.Growth;
import dragonrealms.people.Age;
import dragonrealms.people.Citizen;
import dragonrealms.people.Deed;
import dragonrealms.people.Folks;
import dragonrealms.people.Minds;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.realm.Job;
import dragonrealms.saga.Mentor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

/** From strangers to friends for life: gifts, what they tell of themselves, what friends do for each other, and the post. */
public final class Friendship {
    public enum Level {
        STRANGER(-101), KNOWN(8), FRIEND(28), CLOSE(52), BEST(78);

        public final int from;

        Level(int from) {
            this.from = from;
        }
    }

    private Friendship() {
    }

    public static Level level(int liking) {
        Level best = Level.STRANGER;
        for (Level l : Level.values()) if (liking >= l.from) best = l;
        return best;
    }

    public static Level level(ServerPlayer player, long soul) {
        return level(Minds.own(player, soul));
    }

    /** What a price is multiplied by, among friends. */
    public static float discount(ServerPlayer player, Citizen who) {
        return switch (level(player, who.soul())) {
            case STRANGER, KNOWN -> 1;
            case FRIEND -> 0.94F;
            case CLOSE -> 0.87F;
            case BEST -> 0.78F;
        };
    }

    static int day(ServerPlayer player) {
        return Minds.day(player.level());
    }

    /** More of one than before: tells the player when it is a new step. */
    static void like(ServerPlayer player, long soul, int points, String why) {
        dragonheroes.Chronicle.learn(player, "friends");
        Level before = level(player, soul);
        Minds.like(player, soul, dragonheroes.Dealings.liking(player, points), why);
        Level after = level(player, soul);
        if (after.ordinal() <= before.ordinal() || after == Level.KNOWN) return;
        Soul s = Bonds.of(player).soul(soul);
        if (s == null) return;
        Band.tell(player, Words.text("news.level." + after.name().toLowerCase(java.util.Locale.ROOT), s.title()));
        Chimes.tell(player, Chimes.BOND);
        if (after == Level.CLOSE) Leader.teach(player, "befriend", 25);
    }

    // ---- gifts

    /** What lies on the belt of the player, with what is known of their taste; first of all a flower, if it may mean something. */
    public static List<Choice> gifts(ServerPlayer player, Citizen who) {
        List<Choice> all = new ArrayList<>();
        Tie tie = Bonds.of(player).tie(player.getUUID(), who.soul());
        if (who.guise().age() == Age.ADULT && Courtship.bar(player, who) == null && (tie.couple() || Minds.own(player, who.soul()) >= 12)) all.addAll(Courtship.flowers(player, who));
        all.add(Words.choice("tell", Words.text("tell"), null, true, () -> tell(player, who)));
        boolean any = false, enough = tie.giftDay == day(player) && tie.gifts >= 2;
        for (int i = 0; i < 9; i++) {
            ItemStack held = player.getInventory().getItem(i);
            if (held.isEmpty()) continue;
            any = true;
            int slot = i, place = Mentor.place(player, who, held);
            boolean dear = dear(held);
            ItemStack meant = held.copy();
            // only what was meant: by the time of the answer something else may lie there
            Supplier<Answer> gives = () -> !ItemStack.isSameItemSameComponents(player.getInventory().getItem(slot), meant) ? Answer.nothing() : place >= 0 ? Mentor.arms(player, who, slot, place) : give(player, who, slot);
            Component hint = place >= 0 ? Component.translatable("mentor.dragon_realms.arms.hint") : tie.known.contains("+" + Tastes.id(held)) ? Words.text("gift.known") : tie.known.contains("-" + Tastes.id(held)) ? Words.text("gift.awful") : enough ? Words.text("gift.full") : null;
            // nobody parts with something precious by a wrong click
            all.add(Words.choice("gift/" + i, held.getHoverName(), hint, place >= 0 || !enough, !dear ? gives : () -> Answer.ask(Words.text("gift.sure", held.getHoverName()), List.of(Words.choice("gift/yes", Words.text("gift.yes"), null, true, gives), Words.choice("gift/no", Words.text("gift.no"), null, true, () -> Answer.say(Component.empty()))))).icon(held.copyWithCount(1)));
        }
        if (!any) all.add(Words.choice("gift/none", Words.text("gift.none"), null, false, Answer::nothing));
        return all;
    }

    /** Something that nobody gives away by mistake. */
    static boolean dear(ItemStack stack) {
        return stack.has(DataComponents.CUSTOM_NAME) || stack.isEnchanted() || dragonrealms.crime.Worth.of(stack.copyWithCount(1)) >= 8;
    }

    /** One of what lies at that place of the belt goes to them. */
    public static Answer give(ServerPlayer player, Citizen who, int slot) {
        ItemStack held = player.getInventory().getItem(slot);
        if (held.isEmpty()) return Answer.nothing();
        Bonds bonds = Bonds.of(player);
        Soul soul = bonds.meet(who);
        Tie tie = bonds.bind(player.getUUID(), soul.id);
        int day = day(player);
        if (tie.giftDay == day && tie.gifts >= 2) return Answer.say(Words.pick(who, "gift.enough"));
        if (tie.giftDay != day) tie.gifts = 0;
        tie.giftDay = day;
        tie.gifts++;
        ItemStack gift = held.copyWithCount(1);
        Tastes.Verdict verdict = Tastes.of(soul.guise, gift);
        String id = Tastes.id(gift);
        if (verdict == Tastes.Verdict.LOVES) tie.known.add("+" + id);
        if (verdict == Tastes.Verdict.HATES) {
            tie.known.add("-" + id);
            like(player, soul.id, -5, "bad gift");
            return Answer.say(Words.pick(who, "gift.hates"));
        }
        if (!player.isCreative()) held.shrink(1);
        float worth = dragonrealms.crime.Worth.of(gift);
        int points = verdict == Tastes.Verdict.LOVES ? 12 : verdict == Tastes.Verdict.LIKES ? 5 + Math.min(4, Math.round(worth / 4)) : 2;
        like(player, soul.id, points, "gift" + tie.gifts);
        if (points >= 5) Minds.remember(player, soul.id, Deed.GIFT);
        if (tie.couple()) Courtship.warm(player, soul, tie, points / 2, Dear.Way.GIFTS);
        // what can be used is used
        if (who instanceof Companion mate) mate.chores.keep(gift);
        if (verdict == Tastes.Verdict.LOVES) soul.remember("gift");
        ((ServerLevel) who.level()).sendParticles(verdict == Tastes.Verdict.LOVES ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY(1), who.getZ(), 6, 0.35, 0.3, 0.35, 0);
        return Answer.say(Words.pick(who, "gift." + verdict.name().toLowerCase(java.util.Locale.ROOT)));
    }

    /** Something that they like and the player does not know yet. */
    public static Answer tell(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Soul soul = bonds.meet(who);
        Tie tie = bonds.bind(player.getUUID(), soul.id);
        int day = day(player);
        List<String> left = new ArrayList<>();
        for (String id : Tastes.loved(soul.guise)) if (!tie.known.contains("+" + id)) left.add("+" + id);
        for (String id : Tastes.hated(soul.guise)) if (!tie.known.contains("-" + id)) left.add("-" + id);
        if (left.isEmpty() || tie.seen == day) return Answer.say(Words.pick(who, left.isEmpty() ? "tell.all" : "tell.later"));
        tie.seen = day;
        String one = left.get(new Random(soul.id + day).nextInt(left.size()));
        tie.known.add(one);
        like(player, soul.id, 2, "talk");
        return Answer.say(Words.text("tell." + (one.charAt(0) == '+' ? "likes." : "hates.") + who.getRandom().nextInt(3), name(one.substring(1))));
    }

    static Component name(String id) {
        return BuiltInRegistries.ITEM.get(Identifier.parse(id)).map(h -> (Component) new ItemStack(h.value()).getHoverName().copy().withColor(0xE8C878)).orElse(Component.literal(id));
    }

    // ---- what friends do

    /** A fire, a plate of soup and a good chair, once in a day. */
    static Answer rest(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Tie tie = bonds.bind(player.getUUID(), who.soul());
        String key = "rest:" + day(player);
        if (tie.past.contains(key)) return Answer.say(Words.pick(who, "rest.again"));
        tie.past.removeIf(s -> s.startsWith("rest:"));
        tie.past.add(key);
        BondNet.scene(player, "rest", Words.text("scene.rest"), List.of(Words.text("scene.rest.0", who.getDisplayName()), Words.text("scene.rest.1"), Words.text("scene.rest.2")), who.getId());
        player.heal(player.getMaxHealth());
        player.getFoodData().eat(14, 0.8F);
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 6000, 1));
        return new Answer(null, false);
    }

    /** What only friends are told: where something is worth the walk. */
    static Answer secret(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Tie tie = bonds.bind(player.getUUID(), who.soul());
        int day = day(player);
        String mark = "secret:" + day / 2;
        if (tie.past.contains(mark)) return Answer.say(Words.pick(who, "secret.none"));
        Component hint = Folks.hint(player, who);
        if (hint == null) return Answer.say(Words.pick(who, "secret.none"));
        tie.past.removeIf(s -> s.startsWith("secret:"));
        tie.past.add(mark);
        Band.tell(player, Component.empty().append(who.getDisplayName().copy().withColor(0xE8C878)).append(": ").append(hint));
        return Answer.say(Component.empty().append(Words.pick(who, "secret")).append(" ").append(hint));
    }

    /** Something out of their own work, for somebody who is always welcome. */
    public static ItemStack present(Citizen who, Random dice) {
        return present(who.guise().job(), dice);
    }

    static ItemStack present(Job job, Random dice) {
        String[] things = switch (job) {
            case FARMER -> new String[]{"golden_carrot*4", "pumpkin_pie*4", "honey_bottle*3", "bread*12"};
            case COOK -> new String[]{"cake", "cooked_beef*10", "dragon_realms:mug*4", "golden_apple"};
            case MERCHANT -> new String[]{"ender_pearl*4", "emerald*6", "iceandfire:sapphire_gem*2", "dragon_dungeons:escape_rope*2"};
            case SMITH -> new String[]{"iron_ingot*12", "iceandfire:silver_ingot*5", "diamond*2", "shield"};
            case MINER -> new String[]{"diamond*2", "gold_ingot*5", "torch*48", "iceandfire:amethyst_gem*2"};
            case MAGE -> new String[]{"dragon_grimoires:arcane_ink*4", "experience_bottle*6", "amethyst_shard*10", "dragon_grimoires:blank_scroll*4"};
            case TAMER -> new String[]{"iceandfire:dragon_meal*3", "name_tag", "saddle", "bone*24"};
            case HUNTER -> new String[]{"spectral_arrow*12", "arrow*48", "leather*8", "rabbit_foot"};
            case PRIEST -> new String[]{"golden_apple*2", "candle*8", "honey_bottle*4"};
            case LORD -> new String[]{"diamond*3", "golden_apple*2", "emerald*10"};
            case BEGGAR -> new String[]{"dragon_dungeons:escape_rope", "ender_pearl*2", "lapis_lazuli*9"};
            case GUARD, KNIGHT -> new String[]{"iron_ingot*8", "dragon_realms:mug*4", "cooked_beef*8", "arrow*32"};
        };
        return Growth.thing(things[dice.nextInt(things.length)]);
    }

    // ---- the post

    /** Once a day in the morning: whoever misses the player writes. */
    static void post(ServerPlayer player) {
        Bonds bonds = Bonds.of(player);
        int day = day(player);
        Random dice = new Random(player.getUUID().getLeastSignificantBits() ^ day * 0x9E3779B97F4A7C15L);
        for (Map.Entry<Long, Tie> entry : bonds.ties(player.getUUID()).entrySet()) {
            Soul soul = bonds.soul(entry.getKey());
            Tie tie = entry.getValue();
            if (soul == null || soul.life == Soul.Life.BAND || soul.life == Soul.Life.DEAD || !soul.grown() && soul.birth.age != dragonrealms.people.Age.TEEN) continue;
            boolean dear = tie.couple() || soul.birth != null;
            if (!dear && level(player, soul.id).ordinal() < Level.CLOSE.ordinal() || day - Math.max(tie.letter, tie.seen) < (dear ? 3 : 6) || dice.nextInt(3) > 0) continue;
            // not to somebody who stands before the door
            if (soul.at != null && soul.in(player.level()) && soul.at.pos().closerToCenterThan(player.position(), 160)) continue;
            tie.letter = day;
            bonds.setDirty();
            String kind = tie.married() ? "wife" : tie.couple() ? "love" : soul.birth != null ? "child" : "friend";
            letter(player, soul, kind, dice);
            ItemStack more = dice.nextInt(3) == 0 ? present(soul.guise.job(), dice) : ItemStack.EMPTY;
            if (!more.isEmpty()) Folks.give(player, more);
            return;
        }
    }

    static void letter(ServerPlayer player, Soul soul, String kind, Random dice) {
        String key = "bond.dragon_realms.letter." + kind;
        int n = Math.max(1, dragonrealms.people.Said.count(key));
        Component page = Component.translatable("bond.dragon_realms.letter.dear", player.getGameProfile().name()).append("\n\n").append(Component.translatable(key + "." + dice.nextInt(n))).append("\n\n").append(Component.translatable("bond.dragon_realms.letter.sign", soul.shortName()));
        letter(player, soul, page);
    }

    static void letter(ServerPlayer player, Soul soul, Component page) {
        ItemStack letter = new ItemStack(BondContent.LETTER.get());
        letter.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(soul.shortName()), soul.name(), 0, List.of(Filterable.passThrough(page)), true));
        Folks.give(player, letter);
        Band.tell(player, Words.text("news.letter", soul.title()));
        Chimes.tell(player, Chimes.LETTER);
    }
}
