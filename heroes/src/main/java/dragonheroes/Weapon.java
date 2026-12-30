package dragonheroes;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/** The kinds of weapon that can be mastered. What belongs to each is in the item tags dragon_heroes:mastery/&lt;kind&gt;. */
public enum Weapon {
    SWORD(0xD8DCE8), AXE(0xE88A3A), SPEAR(0x6AB8E8), HAMMER(0xA9BCD8), DAGGER(0x45C98C), BOW(0xF0CC48), STAFF(0x9A86FF), FIST(0xE8A070);

    /** levels there are, and how much each one hurts more */
    public static final int MOST = 20;
    public static final float EACH = 0.01F;
    /** where a blow that strikes true, the final blow and a better one of them are learnt */
    public static final int TRUE = 5, FINAL = 10, BETTER = 15;

    public final int color;
    private final TagKey<Item> tag;

    Weapon(int color) {
        this.color = color;
        this.tag = TagKey.create(Registries.ITEM, DragonHeroes.id("mastery/" + this.id()));
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** What strikes this blow. */
    @Nullable
    static Weapon of(DamageSource source, Player player) {
        if (source.typeHolder().unwrapKey().filter(k -> k.identifier().getNamespace().equals("dragon_grimoires")).isPresent()) return STAFF;
        ItemStack item = source.getWeaponItem();
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            Weapon thrown = item == null ? null : of(item);
            return thrown == null ? item == null ? null : BOW : thrown;
        }
        if (!source.isDirect() || source.getDirectEntity() != player) return null;
        return item == null || item.isEmpty() ? FIST : of(item);
    }

    /** The kind of a thing, or null if it is no weapon. */
    @Nullable
    public static Weapon of(ItemStack stack) {
        // the narrow ones first: many of them are swords for the game too
        for (Weapon weapon : new Weapon[]{DAGGER, SPEAR, HAMMER, STAFF, AXE, SWORD, BOW}) if (stack.is(weapon.tag)) return weapon;
        return stack.getItem() instanceof ProjectileWeaponItem ? BOW : null;
    }

    /** What it takes from a level to the next, in points of damage. */
    public static int price(int level) {
        return 60 + 35 * level;
    }

    public static int level(int xp) {
        int level = 0;
        while (level < MOST && xp >= price(level)) xp -= price(level++);
        return level;
    }

    /** What has been done of the next level, from 0 to 1. */
    public static float share(int xp) {
        int level = 0;
        while (level < MOST && xp >= price(level)) xp -= price(level++);
        return level >= MOST ? 1 : xp / (float) price(level);
    }

    public int xp(Player player) {
        return player.getData(Content.MASTERY).getOrDefault(this.id(), 0);
    }

    public int level(Player player) {
        return level(this.xp(player));
    }

    public MutableComponent title() {
        return Component.translatable("weapon." + DragonHeroes.ID + "." + this.id());
    }

    /** the name of its final blow, and what it does */
    public MutableComponent blow() {
        return Component.translatable("weapon." + DragonHeroes.ID + "." + this.id() + ".blow");
    }

    public MutableComponent blowText() {
        return Component.translatable("weapon." + DragonHeroes.ID + "." + this.id() + ".blow.desc");
    }

    public Identifier icon() {
        return DragonHeroes.id("textures/gui/weapon/" + this.id() + ".png");
    }
}
