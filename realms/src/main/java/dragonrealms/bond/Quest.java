package dragonrealms.bond;

import dragonheroes.Chimes;
import dragonheroes.Growth;
import dragonrealms.people.Deed;
import dragonrealms.people.Minds;
import dragonrealms.people.Said;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** What somebody has had in the heart for years. Who helps them with it has a friend for life, and somebody who fights better for it. */
enum Quest {
    /** those who burnt the village: so many of one kind of monster, together */
    REVENGE(12), PLAGUE(15),
    /** something big, at least once in life */
    GIANT(1),
    /** to see a place that they have only heard of */
    SEA(1), SNOW(1), FIRE(1),
    /** something that was lost, or that somebody at home needs */
    HEIRLOOM(1), CURE(1), WORDS(1);

    final int need;

    Quest(int need) {
        this.need = need;
    }

    static Quest of(Soul soul) {
        return values()[soul.guise.dice(70) % values().length];
    }

    private String key() {
        return "bond.dragon_realms.quest." + this.name().toLowerCase(java.util.Locale.ROOT);
    }

    Component story() {
        return Component.translatable(this.key() + ".story");
    }

    /** how far it is, for a button; nothing for what is done at once */
    @Nullable
    Component count(Soul soul) {
        return this.need == 1 ? null : Component.literal(soul.progress + " / " + this.need);
    }

    Component task(Soul soul) {
        return Component.translatable(this.key() + ".task", soul.progress, this.need);
    }

    /** What they need, for those that are about a thing. */
    @Nullable
    private String thing() {
        return switch (this) {
            case HEIRLOOM -> "diamond*3";
            case CURE -> "golden_apple*2";
            case WORDS -> "enchanted_book|book";
            default -> null;
        };
    }

    /** Whether the player has it in the pockets. */
    boolean ready(ServerPlayer player) {
        ItemStack stack = this.thing() == null ? ItemStack.EMPTY : Growth.thing(this.thing());
        return !stack.isEmpty() && player.getInventory().countItem(stack.getItem()) >= stack.getCount();
    }

    boolean asks() {
        return this.thing() != null;
    }

    void take(ServerPlayer player, Companion who) {
        ItemStack stack = Growth.thing(this.thing());
        player.getInventory().clearOrCountMatchingItems(s -> s.is(stack.getItem()), false, stack.getCount(), player.inventoryMenu.getCraftSlots());
        done(player, who);
    }

    /** The band has brought something down. */
    static void slain(ServerPlayer player, Companion who, LivingEntity dead) {
        Soul soul = who.bond();
        if (soul == null || soul.quest != 1) return;
        EntityType<?> type = dead.getType();
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
        boolean counts = switch (of(soul)) {
            case REVENGE -> id.contains("pillager") || id.contains("vindicator") || id.contains("evoker") || id.contains("witch") || id.contains("skeleton") || id.contains("illusioner");
            case PLAGUE -> dead.is(net.minecraft.tags.EntityTypeTags.UNDEAD);
            case GIANT -> dead.getMaxHealth() >= 150;
            default -> false;
        };
        if (counts) step(player, who);
    }

    /** They stand in a place of some kind. @param kind as {@link Wits} calls it */
    static void seen(ServerPlayer player, Companion who, String kind) {
        Soul soul = who.bond();
        if (soul == null || soul.quest != 1) return;
        Quest quest = of(soul);
        if (quest == SEA && kind.equals("sea") || quest == SNOW && kind.equals("snow") || quest == FIRE && kind.equals("nether")) step(player, who);
    }

    private static void step(ServerPlayer player, Companion who) {
        Soul soul = who.bond();
        soul.progress++;
        Quest quest = of(soul);
        if (soul.progress >= quest.need) done(player, who);
        else player.sendOverlayMessage(Component.empty().append(soul.title()).append(": ").append(quest.task(soul)).withColor(0xE9D8B0));
        Bonds.of(player).setDirty();
    }

    private static void done(ServerPlayer player, Companion who) {
        Soul soul = who.bond();
        soul.quest = 2;
        soul.remember("quest");
        Minds.remember(player, soul.id, Deed.HELPED);
        Minds.like(player, soul.id, 20, "quest");
        Said.tell(who, Component.translatable(of(soul).key() + ".done"));
        Band.tell(player, Component.translatable("bond.dragon_realms.news.perk", soul.title(), Component.translatable("bond.dragon_realms.perk." + who.battle.style().name().toLowerCase(java.util.Locale.ROOT) + ".name").withColor(0xE8C878)));
        Chimes.tell(player, Chimes.PERK);
        Leader.teach(player, "befriend", 40);
        Bonds.of(player).setDirty();
    }
}
