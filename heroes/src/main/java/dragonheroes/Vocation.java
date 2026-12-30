package dragonheroes;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * What the player did before. Each one is a path of the skill tree: its first skill is known from the start and can go on being trained there,
 * and what belongs to the trade teaches more. The trait of the trade is on top of everything the tree gives.
 */
public enum Vocation {
    //        vig mind end str dex int fai arc
    WARRIOR(0xF0523E, "brute", Set.of("kill"), stats(13, 8, 11, 14, 11, 7, 9, 7), kit("iron_sword", "shield", "iron_chestplate", "bread*12"), Boost.total("attack_damage", 0.05)),
    ROGUE(0x45C98C, "light_feet", Set.of("kill"), stats(9, 9, 10, 9, 14, 9, 7, 13), kit("spartan_weaponry_unofficial:iron_dagger|iron_sword", "spartan_weaponry_unofficial:iron_dagger|iron_axe", "leather_boots", "ender_pearl*4", "bread*8"),
            Boost.base("movement_speed", 0.08), Boost.base("sneaking_speed", 0.3)),
    MAGE(0x9A86FF, "mana_well", Set.of("cast"), stats(8, 14, 8, 7, 9, 15, 11, 8), kit("dragon_grimoires:novice_grimoire|book", "dragon_grimoires:apprentice_wand|stick", "dragon_grimoires:apprentice_hat|leather_helmet", "bread*8"),
            Boost.add("dragon_grimoires:mana_regen", 1)),
    ARCHER(0xF0CC48, "steady_hand", Set.of("kill"), stats(10, 9, 11, 9, 15, 8, 8, 10), kit("bow", "arrow*64", "leather_chestplate", "cooked_beef*8")),
    SMITH(0xA9BCD8, "temper", Set.of("smelt", "craft", "dragonsteel"), stats(12, 7, 13, 13, 8, 9, 10, 8), kit("spartan_weaponry_unofficial:iron_warhammer|iron_axe", "iron_ingot*16", "coal*24", "blast_furnace", "bread*8"),
            Boost.add("armor", 1.5), Boost.base("burning_time", -0.25)),
    MINER(0x3FB4E8, "miner_arm", Set.of("mine"), stats(12, 7, 14, 13, 8, 8, 8, 10), kit("iron_pickaxe", "iron_shovel", "torch*48", "lantern", "bread*12"), Boost.base("block_break_speed", 0.12)),
    COOK(0xF79044, "lively_stove", Set.of("cook", "harvest", "fish"), stats(13, 9, 12, 10, 9, 8, 12, 7), kit("spartan_weaponry_unofficial:iron_dagger|iron_hoe", "smoker", "campfire", "cooked_beef*24", "carrot*16")),
    TAMER(0xEC74B8, "bond", Set.of("tame", "breed", "hatch"), stats(10, 10, 10, 9, 10, 8, 14, 9), kit("spartan_weaponry_unofficial:iron_spear|iron_sword", "bone*16", "lead*2", "saddle", "wheat*24", "cooked_beef*8")),
    /** starts with nothing at all, and learns faster than anybody */
    WANDERER(0xB8B0A0, null, Set.of(), stats(10, 10, 10, 10, 10, 10, 10, 10), kit("stick", "apple*4"), Boost.add("step_height", 0.4));

    /** what is learnt more from the own trade, and the runes that the wanderer gets on top */
    public static final float TRADE = 0.25F, WANDER = 0.2F;

    public final int color;
    /** the first skill of the path, known from the start */
    @Nullable
    public final String skill;
    final Set<String> trade;
    public final int[] start;
    /** alternatives apart by |, and how many after a star */
    public final List<String> kit;
    final List<Boost> boosts;

    Vocation(int color, @Nullable String skill, Set<String> trade, int[] start, List<String> kit, Boost... boosts) {
        this.color = color;
        this.skill = skill;
        this.trade = trade;
        this.start = start;
        this.kit = kit;
        this.boosts = List.of(boosts);
    }

    private static int[] stats(int... points) {
        return points;
    }

    private static List<String> kit(String... things) {
        return List.of(things);
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static Vocation byId(String id) {
        for (Vocation vocation : values()) if (vocation.id().equals(id)) return vocation;
        return null;
    }

    public MutableComponent title() {
        return Component.translatable("vocation." + DragonHeroes.ID + "." + this.id());
    }

    public Identifier icon() {
        return DragonHeroes.id("textures/gui/vocation/" + this.id() + ".png");
    }
}
