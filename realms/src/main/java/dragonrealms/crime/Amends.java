package dragonrealms.crime;

import dragonrealms.DragonRealms;
import dragonrealms.build.Districts;
import dragonrealms.build.Gates;
import dragonrealms.faith.Devotion;
import dragonrealms.people.Citizen;
import dragonrealms.people.People;
import dragonrealms.people.Talk;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.people.Topic;
import dragonrealms.people.Wit;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Pardon;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * How somebody who has lost the trust of a place wins it back. There is always something that can be done: to wait, to pay, to give, to work,
 * to bring a word from elsewhere, or to come in by day under the eye of a guard.
 */
public final class Amends {
    private static final int GIFT = 5, PASS = 6, PASS_HATED = 12, WICKET = 8, LETTER_PRICE = 8, DAY = 24000;
    private static final String MENU = "amends";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonRealms.ID);
    /** A good word about whoever carries it, written in one place to be read in another. */
    public static final DeferredItem<Item> LETTER = ITEMS.registerItem("recommendation_letter", Item::new, p -> p.stacksTo(1));

    /** how often each player has given something on one day */
    private static final Map<UUID, int[]> GIVEN = new HashMap<>();

    private Amends() {
    }

    static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    static void clear() {
        GIVEN.clear();
    }

    private static MutableComponent text(String key, Object... with) {
        return Law.text("amends." + key, with);
    }

    private static Realms.Standing standing(ServerPlayer player, Citizen who) {
        return Realms.of(player.level()).standing(who.realm(), player);
    }

    private static boolean hears(Citizen who) {
        return who.realm() != null && (who.job() == Job.GUARD || who.job() == Job.LORD || who.job() == Job.PRIEST);
    }

    /** Whether the walls are shut for that player now. */
    private static boolean shut(ServerPlayer player, Citizen who, Realms.Standing now) {
        long time = player.level().getGameTime();
        return who.realm().kind().walled() && now.leave() < time && now.pass() < time && !Devotion.of(player).in(who.realm().faith());
    }

    private static boolean needs(ServerPlayer player, Citizen who) {
        if (!hears(who)) return false;
        Realms.Standing now = standing(player, who);
        return now.regard() < 0 || now.bounty() > 0 || refused(player, who, now);
    }

    /** Would be sent away by {@link Law#ask}, for whatever reason. */
    private static boolean refused(ServerPlayer player, Citizen who, Realms.Standing now) {
        Devotion d = Devotion.of(player);
        return shut(player, who, now) && (!Pardon.welcome(now) || d.faith() != null && who.realm().faith().hates(d.faith()) || player.level().isDarkOutside() && now.regard() < 50);
    }

    private static Component emeralds(int n) {
        return Component.translatable("talk." + DragonRealms.ID + ".emeralds", n);
    }

    static void options() {
        Talk.menu(Topic.HELP, MENU, 52, text("menu"), (player, who) -> needs(player, who) ? 85 : -1);
        Talk.options(MENU, 0, (player, who) -> {
            List<Choice> all = new ArrayList<>();
            if (!needs(player, who)) return all;
            Realms.Standing now = standing(player, who);
            Realm realm = who.realm();
            all.add(new Choice(DragonRealms.id("amends/how"), text("how"), null, true, () -> Answer.say(how(player, who))));
            float words = Wit.persuade(player, who);
            if (now.regard() < 0) all.add(new Choice(DragonRealms.id("amends/sorry"), text("sorry"), Wit.odds(words), true, () -> sorry(player, who, words)));
            if (now.bounty() > 0) all.add(new Choice(DragonRealms.id("amends/double"), text("double"), emeralds(now.bounty() * 2), Law.affords(player, now.bounty() * 2), () -> twice(player, who)));
            int price = price(player);
            all.add(new Choice(DragonRealms.id("amends/give"), text("give"), emeralds(price), Law.affords(player, price), () -> give(player, who)));
            ItemStack hand = player.getMainHandItem();
            if (hand.is(LETTER.get())) all.add(new Choice(DragonRealms.id("amends/letter"), text("letter"), null, true, () -> letter(player, who)));
            else if (!hand.isEmpty() && !hand.is(Items.EMERALD) && Worth.of(hand) >= 2) all.add(new Choice(DragonRealms.id("amends/gift"), text("gift", hand.getHoverName()), text("gift.hint", worth(player, hand)), true, () -> gift(player, who)));
            all.add(new Choice(DragonRealms.id("amends/work"), text("work"), text("work.hint"), true, () -> {
                work(player, realm);
                return Answer.say(text("work.said"));
            }));
            if (shut(player, who, now) && who.job() != Job.PRIEST) {
                boolean dark = player.level().isDarkOutside();
                if (dark && Pardon.welcome(now)) all.add(new Choice(DragonRealms.id("amends/wicket"), text("wicket"), emeralds(WICKET), Law.affords(player, WICKET), () -> wicket(player, who)));
                int toll = Pardon.welcome(now) && now.regard() > -10 ? PASS : PASS_HATED;
                all.add(new Choice(DragonRealms.id("amends/pass"), text("pass"), dark ? text("pass.night") : emeralds(toll), !dark && Law.affords(player, toll), () -> pass(player, who, toll)));
            }
            return all;
        });
        // a good word for elsewhere, from those who think well of somebody
        Talk.options(Topic.HELP, 53, (player, who) -> who.realm() == null || who.job() != Job.LORD && who.job() != Job.PRIEST || standing(player, who).regard() < 30 ? List.of() : List.of(new Choice(DragonRealms.id("letter"), text("ask_letter"), emeralds(LETTER_PRICE), Law.affords(player, LETTER_PRICE), () -> {
            if (!Law.pay(player, LETTER_PRICE)) return Answer.say(text("poor"));
            player.getInventory().placeItemBackInInventory(write(who), Prediction.SERVER_ONLY);
            player.level().playSound(null, who, SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 1, 0.9F);
            return Answer.say(text("letter.written"));
        })));
    }

    // ---- words

    private static Component how(ServerPlayer player, Citizen who) {
        Realms.Standing now = standing(player, who);
        if (Pardon.welcome(now)) return text(refused(player, who, now) ? "how.shut" : "how.little");
        return text(now.bounty() > 0 ? "how.bounty" : "how.hated", Law.days(player, now), now.bounty());
    }

    private static Answer sorry(ServerPlayer player, Citizen who, float chance) {
        if (!once(player, "sorry")) return Answer.say(text("sorry.again"));
        if (!Wit.roll(who, chance)) return Answer.say(text("sorry.no"));
        Law.regard(player, who.realm(), 6, 0);
        return Answer.say(text("sorry.yes"));
    }

    private static final Map<String, Integer> ONCE = new HashMap<>();

    /** Whether it has not been done yet today. */
    private static boolean once(ServerPlayer player, String what) {
        int day = (int) (player.level().getGameTime() / DAY);
        Integer last = ONCE.put(player.getUUID() + what, day);
        return last == null || last != day;
    }

    // ---- money and gifts

    private static int times(ServerPlayer player) {
        int[] given = GIVEN.get(player.getUUID());
        return given == null || given[0] != player.level().getGameTime() / DAY ? 0 : given[1];
    }

    private static void given(ServerPlayer player) {
        int n = times(player);
        GIVEN.put(player.getUUID(), new int[]{(int) (player.level().getGameTime() / DAY), n + 1});
    }

    /** Trust is not bought in one day: every time costs twice as much. */
    private static int price(ServerPlayer player) {
        return GIFT << Math.min(4, times(player));
    }

    private static Answer give(ServerPlayer player, Citizen who) {
        if (!Law.pay(player, price(player))) return Answer.say(text("poor"));
        given(player);
        Law.regard(player, who.realm(), 8, 30);
        player.level().playSound(null, player, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1);
        return Answer.say(text("give.said"));
    }

    private static int worth(ServerPlayer player, ItemStack stack) {
        return Math.max(1, (int) Math.min(18, Worth.of(stack) * 1.4F) >> Math.min(3, times(player)));
    }

    private static Answer gift(ServerPlayer player, Citizen who) {
        ItemStack hand = player.getMainHandItem();
        Component name = hand.getHoverName();
        return Answer.ask(text("gift.sure", name), List.of(new Choice(DragonRealms.id("yes"), text("yes"), null, true, () -> {
            ItemStack now = player.getMainHandItem();
            if (now.isEmpty() || !ItemStack.matches(now, hand)) return Answer.nothing();
            int more = worth(player, now);
            given(player);
            if (!player.isCreative()) player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            Law.regard(player, who.realm(), more, 30);
            player.level().playSound(null, who, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.5F, 0.9F);
            return Answer.say(text("gift.said"));
        }), new Choice(DragonRealms.id("no"), text("no"), null, true, Answer::nothing)));
    }

    /** Twice what is asked for: what was done is not spoken of again. */
    private static Answer twice(ServerPlayer player, Citizen who) {
        Realms.Standing now = standing(player, who);
        if (now.bounty() <= 0 || !Law.pay(player, now.bounty() * 2)) return Answer.say(text("poor"));
        Realms.of(player.level()).set(who.realm(), player, now.withBounty(0).withRegard(Math.max(now.regard(), -5)));
        Law.peace(player);
        return Answer.say(text("double.said"));
    }

    // ---- a word from elsewhere

    private static ItemStack write(Citizen who) {
        ItemStack letter = new ItemStack(LETTER.get());
        CompoundTag tag = new CompoundTag();
        tag.putLong("from", who.realm().centre().asLong());
        tag.putString("place", who.realm().name());
        letter.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        letter.set(DataComponents.LORE, new ItemLore(List.of(text("letter.from", who.getDisplayName(), who.realm().name()).withColor(0xC8B890))));
        return letter;
    }

    private static Answer letter(ServerPlayer player, Citizen who) {
        ItemStack hand = player.getMainHandItem();
        if (!hand.is(LETTER.get())) return Answer.nothing();
        CompoundTag tag = hand.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (tag.getLongOr("from", 0) == who.realm().centre().asLong()) return Answer.say(text("letter.own"));
        hand.shrink(1);
        Realms.Standing now = standing(player, who);
        Realms.of(player.level()).set(who.realm(), player, now.withBounty(now.bounty() / 2).withRegard(Math.max(now.regard(), Math.min(20, now.regard() + 35))));
        player.level().playSound(null, who, SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 1, 1);
        return Answer.say(text("letter.read", tag.getStringOr("place", "?")));
    }

    // ---- work

    /** Something to do for the place; until it is done, or a day is over, nobody asks for anything else. */
    static void work(ServerPlayer player, Realm realm) {
        Errands.serve(player, realm);
        Realms realms = Realms.of(player.level());
        Realms.Standing now = realms.standing(realm, player);
        realms.set(realm, player, now.withPass(Math.max(now.pass(), player.level().getGameTime() + DAY)));
        Law.peace(player);
        player.level().playSound(null, player, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
    }

    // ---- through the gate all the same

    /** Until it gets dark, to the streets and the public houses, and never alone. */
    private static Answer pass(ServerPlayer player, Citizen who, int toll) {
        ServerLevel level = player.level();
        int hour = Math.floorMod((int) (level.getDefaultClockTime() % DAY), DAY);
        if (level.isDarkOutside() || !Law.pay(player, toll)) return Answer.say(text("poor"));
        Realms realms = Realms.of(level);
        long until = level.getGameTime() + Math.max(2400, 13000 - hour);
        realms.set(who.realm(), player, standing(player, who).withPass(until));
        Law.peace(player);
        Citizen shadow = People.reinforce(level, who.realm(), Job.GUARD, player.position());
        if (shadow != null) shadow.accompany(player, until);
        return Answer.bye(text("pass.said"));
    }

    /** The small door in the gate, by night. */
    private static Answer wicket(ServerPlayer player, Citizen who) {
        ServerLevel level = player.level();
        if (!Law.pay(player, WICKET)) return Answer.say(text("poor"));
        Realms.of(level).set(who.realm(), player, standing(player, who).withLeave(level.getGameTime() + DAY));
        Law.peace(player);
        if (!Districts.walled(who.realm(), player.position())) {
            // the street is not as high everywhere as the threshold
            BlockPos in = Gates.inside(who.realm());
            level.getChunk(in);
            in = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, in);
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, true, false, false));
            level.playSound(null, player, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 1, 0.8F);
            player.teleportTo(level, in.getX() + 0.5, in.getY(), in.getZ() + 0.5, Set.<Relative>of(), player.getYRot(), 0, true);
            level.playSound(null, player, SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.BLOCKS, 1, 0.8F);
        }
        return Answer.bye(text("wicket.said"));
    }
}
