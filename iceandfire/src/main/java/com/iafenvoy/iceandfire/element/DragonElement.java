package com.iafenvoy.iceandfire.element;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The wheel of seven elements: every element beats two others and is beaten by two others. The eighth, the arcane one, stands in the
 * middle of it and is neutral towards all. New elements go at the end: their order is saved and sent.
 * Weapons, spells, dragons and creatures belong to an element through the tags <code>iceandfire:element/&lt;name&gt;</code>.
 */
public enum DragonElement {
    FIRE(ChatFormatting.RED),
    ICE(ChatFormatting.AQUA),
    LIGHTNING(ChatFormatting.LIGHT_PURPLE),
    WATER(ChatFormatting.BLUE),
    PLANT(ChatFormatting.GREEN),
    EARTH(ChatFormatting.GOLD),
    WIND(ChatFormatting.WHITE),
    /** outside the wheel: it neither beats nor loses to anybody */
    ARCANE(ChatFormatting.DARK_PURPLE);

    public static final float ADVANTAGE = 1.5F, DISADVANTAGE = 0.65F;
    private static final List<DragonElement> ALL = List.of(values());

    static {
        FIRE.beats(ICE, PLANT);
        WATER.beats(FIRE, EARTH);
        ICE.beats(WATER, PLANT);
        LIGHTNING.beats(WATER, WIND);
        PLANT.beats(EARTH, LIGHTNING);
        EARTH.beats(LIGHTNING, WIND);
        WIND.beats(FIRE, ICE);
    }

    private final String id = this.name().toLowerCase(Locale.ROOT);
    private final ChatFormatting color;
    private final TagKey<DamageType> damageTag = TagKey.create(Registries.DAMAGE_TYPE, this.tagId());
    private final TagKey<Item> itemTag = TagKey.create(Registries.ITEM, this.tagId());
    private final TagKey<EntityType<?>> entityTag = TagKey.create(Registries.ENTITY_TYPE, this.tagId());
    private List<DragonElement> strongAgainst = List.of();

    DragonElement(ChatFormatting color) {
        this.color = color;
    }

    private void beats(DragonElement... others) {
        this.strongAgainst = List.of(others);
    }

    private Identifier tagId() {
        return Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "element/" + this.id);
    }

    public String id() {
        return this.id;
    }

    public ChatFormatting color() {
        return this.color;
    }

    public MutableComponent displayName() {
        return Component.translatable("element.iceandfire." + this.id).withStyle(this.color);
    }

    public boolean beats(DragonElement other) {
        return this.strongAgainst.contains(other);
    }

    /** Whether the dragons of this element are in the game: the last ones come from add-on mods. */
    public boolean exists() {
        return IafRegistries.DRAGON_TYPE.containsKey(IceAndFire.id(this.id));
    }

    /** Whether it stands outside the wheel. */
    public boolean neutral() {
        return this.strongAgainst.isEmpty();
    }

    public List<DragonElement> strengths() {
        return this.strongAgainst.stream().filter(DragonElement::exists).toList();
    }

    public List<DragonElement> weaknesses() {
        return ALL.stream().filter(e -> e.beats(this) && e.exists()).toList();
    }

    /** Damage factor when this element attacks the other one. */
    public float against(DragonElement defender) {
        return this.beats(defender) ? ADVANTAGE : defender.beats(this) ? DISADVANTAGE : 1.0F;
    }

    @Nullable
    public static DragonElement byName(String name) {
        return Arrays.stream(values()).filter(e -> e.id.equals(name)).findFirst().orElse(null);
    }

    @Nullable
    public static DragonElement of(DragonType type) {
        return byName(type.name());
    }

    @Nullable
    public static DragonElement of(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        for (DragonElement element : ALL) if (stack.is(element.itemTag)) return element;
        return null;
    }

    @Nullable
    public static DragonElement of(Entity entity) {
        if (entity instanceof DragonBaseEntity dragon) return of(dragon.dragonType);
        for (DragonElement element : ALL) if (entity.getType().builtInRegistryHolder().is(element.entityTag)) return element;
        return null;
    }

    /** The element of an attack: that of its damage type, of the dragon that bites, or of the weapon used. */
    @Nullable
    public static DragonElement of(DamageSource source) {
        if (source.is(IafDamageTypes.BONUS)) return null;
        for (DragonElement element : ALL) if (source.is(element.damageTag)) return element;
        if (source.getEntity() instanceof DragonBaseEntity dragon && source.isDirect()) return of(dragon.dragonType);
        return of(source.getWeaponItem());
    }
}
