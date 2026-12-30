package dragonrelics;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Rarity;

import java.util.Locale;

/** How rare a relic is: its colour, how many random bonuses it carries and what it is worth in dust. */
public enum Tier {
    COMMON(0xC9D3DE, 1, 4, 8, Rarity.COMMON),
    RARE(0x5AB4FF, 1, 10, 14, Rarity.UNCOMMON),
    EPIC(0xC77DFF, 2, 24, 24, Rarity.RARE),
    LEGENDARY(0xFFB33C, 3, 60, 40, Rarity.EPIC);

    public final int color, affixes, dust;
    /** dust for level II; every further level takes as much again, and a bit */
    public final int upgrade;
    public final Rarity rarity;

    Tier(int color, int affixes, int dust, int upgrade, Rarity rarity) {
        this.color = color;
        this.affixes = affixes;
        this.dust = dust;
        this.upgrade = upgrade;
        this.rarity = rarity;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("tier." + DragonRelics.ID + "." + this.id()).withStyle(Style.EMPTY.withColor(this.color));
    }

    /** Dust to go from a level to the next. */
    public int upgradeCost(int level) {
        return Math.round(this.upgrade * (1 + (level - 1) * 0.75F));
    }

    /** Dust that comes out of a broken relic: what it is worth and half of what was put into it. */
    public int salvage(int level) {
        int spent = 0;
        for (int i = 1; i < level; i++) spent += this.upgradeCost(i);
        return this.dust + spent / 2;
    }

    /** Dust to roll the random bonuses again. */
    public int rerollCost() {
        return this.dust;
    }
}
