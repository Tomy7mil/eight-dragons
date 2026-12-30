package dragonrelics.gear;

import dragonrelics.DragonRelics;
import dragonrelics.RelicItem;
import dragonrelics.Tier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Weapons, armour and tools of any mod with a temper: found so, taken from monsters or tempered at the relic altar. */
@EventBusSubscriber(modid = DragonRelics.ID)
public final class Gear {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, DragonRelics.ID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Temper>> TEMPER = COMPONENTS.register("temper", () -> DataComponentType.<Temper>builder().persistent(Temper.CODEC).networkSynchronized(Temper.STREAM_CODEC).build());
    /** How many proper names each kind of gear can choose from, in the order of the flags of {@link Vein}. */
    private static final int[] NAMES = {40, 16, 36, 14, 12, 14};
    private static final String[] KINDS = {"weapon", "bow", "armor", "tool", "shield", "focus"};
    /** dust, experience levels and level of the offering at the altar (0: none) to reach each tier */
    private static final int[] DUST = {6, 16, 36, 80}, LEVELS = {1, 4, 8, 15}, OFFERING = {0, 2, 3, 5}, SALVAGE = {3, 9, 22, 50};

    private Gear() {
    }

    // ---- what counts as gear

    /** What a thing is, as flags of {@link Vein}; 0 if it cannot be tempered. */
    public static int flags(ItemStack stack) {
        if (stack.isEmpty() || stack.getMaxStackSize() != 1 || stack.getItem() instanceof RelicItem) return 0;
        Item item = stack.getItem();
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        if (id.getNamespace().equals("dragon_grimoires") && (id.getPath().endsWith("_wand") || id.getPath().endsWith("_grimoire") || id.getPath().endsWith("_codex"))) return Vein.FOCUS;
        if (!stack.has(DataComponents.MAX_DAMAGE)) return 0;
        if (item instanceof ProjectileWeaponItem) return Vein.BOW;
        if (stack.get(DataComponents.EQUIPPABLE) instanceof Equippable e && e.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR) return stack.has(DataComponents.GLIDER) ? 0 : Vein.ARMOR;
        if (stack.has(DataComponents.BLOCKS_ATTACKS)) return Vein.SHIELD;
        boolean tool = stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES);
        if (tool) return Vein.TOOL;
        // not stack.getAttributeModifiers(): that one asks here again
        var plain = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
        boolean hits = (plain.modifiers().isEmpty() ? item.getDefaultAttributeModifiers(stack) : plain).modifiers().stream().anyMatch(m -> m.attribute().equals(Attributes.ATTACK_DAMAGE) && m.modifier().amount() >= 1.5);
        return hits ? stack.is(ItemTags.AXES) ? Vein.WEAPON | Vein.TOOL : Vein.WEAPON : 0;
    }

    @Nullable
    public static Temper of(ItemStack stack) {
        return stack.get(TEMPER);
    }

    static boolean has(ItemStack stack, Legend legend) {
        return of(stack) instanceof Temper t && t.legend().orElse(null) == legend;
    }

    public static boolean wears(Player player, Legend legend) {
        for (EquipmentSlot slot : House.SLOTS) if (has(player.getItemBySlot(slot), legend)) return true;
        return (legend.on & Vein.SHIELD) != 0 && (has(player.getOffhandItem(), legend) || has(player.getMainHandItem(), legend));
    }

    /** What the armour of a player, and the shield they hold, add up to. */
    public static float worn(Player player, Vein.Kind kind) {
        float sum = 0;
        for (EquipmentSlot slot : House.SLOTS) if (of(player.getItemBySlot(slot)) instanceof Temper t) sum += t.sum(kind);
        for (ItemStack held : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) if (of(held) instanceof Temper t && (flags(held) & Vein.SHIELD) != 0) sum += t.sum(kind);
        return sum;
    }

    /** What the wands and books in the hands add up to. */
    public static float focus(Player player, Vein.Kind kind) {
        float sum = 0;
        for (ItemStack held : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) if (of(held) instanceof Temper t && (flags(held) & Vein.FOCUS) != 0) sum += t.sum(kind);
        return sum;
    }

    // ---- making it

    private static List<Vein> veins(int flags, int count, List<Vein> already, RandomSource random) {
        List<Vein.Kind> kinds = new ArrayList<>(Arrays.stream(Vein.Kind.values()).filter(k -> (k.on & flags) != 0 && k.exists()).toList());
        already.forEach(v -> kinds.remove(v.kind()));
        // one element is enough
        if (already.stream().anyMatch(v -> v.kind().element() != null)) kinds.removeIf(k -> k.element() != null);
        List<Vein> veins = new ArrayList<>(already);
        while (veins.size() < count && !kinds.isEmpty()) {
            Vein.Kind kind = kinds.remove(random.nextInt(kinds.size()));
            if (kind.element() != null) kinds.removeIf(k -> k.element() != null);
            veins.add(new Vein(kind, random.nextFloat()));
        }
        return List.copyOf(veins);
    }

    /** Gives a temper to gear, or lifts the one it has; what is no gear stays as it is. */
    public static ItemStack temper(ItemStack stack, Tier tier, RandomSource random) {
        int flags = flags(stack);
        if (flags == 0) return stack;
        Temper old = of(stack);
        Optional<Legend> legend = Optional.empty();
        if (tier == Tier.LEGENDARY) {
            List<Legend> all = Arrays.stream(Legend.values()).filter(l -> (l.on & flags) != 0).toList();
            legend = old != null && old.legend().isPresent() ? old.legend() : all.isEmpty() ? Optional.empty() : Optional.of(all.get(random.nextInt(all.size())));
        }
        Optional<House> house = old != null && old.house().isPresent() ? old.house() : (flags & Vein.ARMOR) != 0 && tier.ordinal() >= Tier.EPIC.ordinal() ? Optional.of(House.values()[random.nextInt(House.values().length)]) : Optional.empty();
        put(stack, new Temper(tier, veins(flags, tier.ordinal() + 1, old == null ? List.of() : old.veins(), random), legend, house, old != null && old.tier().ordinal() >= Tier.EPIC.ordinal() ? old.name() : random.nextInt(1000)));
        return stack;
    }

    public static void put(ItemStack stack, Temper temper) {
        stack.set(TEMPER, temper);
        stack.set(DataComponents.TOOLTIP_STYLE, DragonRelics.id(temper.tier().id()));
    }

    static void reroll(ItemStack stack, RandomSource random) {
        if (of(stack) instanceof Temper t) put(stack, new Temper(t.tier(), veins(flags(stack), t.tier().ordinal() + 1, List.of(), random), t.legend(), t.house(), t.name()));
    }

    /** @param odds of common, rare, epic and legendary, one after the other */
    @Nullable
    public static Tier roll(float[] odds, RandomSource random) {
        float at = random.nextFloat();
        for (int i = 3; i >= 0; i--) {
            at -= odds[i];
            if (at < 0) return Tier.values()[i];
        }
        return null;
    }

    static final TagKey<Item>[] POOLS = pools();

    @SuppressWarnings("unchecked")
    private static TagKey<Item>[] pools() {
        return new TagKey[]{TagKey.create(Registries.ITEM, DragonRelics.id("gear/low")), TagKey.create(Registries.ITEM, DragonRelics.id("gear/middle")), TagKey.create(Registries.ITEM, DragonRelics.id("gear/high"))};
    }

    /** Something new out of a pool, a bit worn. */
    public static ItemStack make(ServerLevel level, int pool, Tier tier) {
        RandomSource random = level.getRandom();
        ItemStack stack = BuiltInRegistries.ITEM.getRandomElementOf(POOLS[pool], random).map(ItemStack::new).orElse(ItemStack.EMPTY);
        if (stack.isDamageableItem()) stack.setDamageValue((int) (stack.getMaxDamage() * random.nextFloat() * 0.5F));
        return stack.isEmpty() ? stack : temper(stack, tier, random);
    }

    // ---- at the altar

    @Nullable
    public static Tier next(ItemStack stack) {
        int at = of(stack) instanceof Temper t ? t.tier().ordinal() + 1 : 0;
        return at > 3 ? null : Tier.values()[at];
    }

    public static int dust(Tier to) {
        return (int) Math.ceil(DUST[to.ordinal()] * dragonrelics.Config.UPGRADE_COST.get());
    }

    public static int levels(Tier to) {
        return LEVELS[to.ordinal()];
    }

    /** Level of the offerings of the altar, 0 for none. */
    public static int offering(Tier to) {
        return OFFERING[to.ordinal()];
    }

    public static int rerollDust(Temper temper) {
        return (int) Math.ceil(DUST[temper.tier().ordinal()] * 0.5 * dragonrelics.Config.UPGRADE_COST.get());
    }

    public static int salvage(Temper temper) {
        return SALVAGE[temper.tier().ordinal()];
    }

    public static ItemStack lift(ItemStack stack, RandomSource random) {
        Tier next = next(stack);
        return next == null ? stack : temper(stack.copy(), next, random);
    }

    public static ItemStack again(ItemStack stack, RandomSource random) {
        ItemStack copy = stack.copy();
        reroll(copy, random);
        return copy;
    }

    // ---- what it gives, and what it is called

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        Temper temper = of(stack);
        if (temper == null) return;
        int flags = flags(stack);
        EquipmentSlotGroup slot = EquipmentSlotGroup.MAINHAND;
        String where = "hand";
        if ((flags & Vein.ARMOR) != 0) {
            EquipmentSlot s = stack.get(DataComponents.EQUIPPABLE).slot();
            slot = EquipmentSlotGroup.bySlot(s);
            where = s.getName();
        } else if ((flags & (Vein.SHIELD | Vein.FOCUS)) != 0) {
            slot = EquipmentSlotGroup.HAND;
            where = (flags & Vein.SHIELD) != 0 ? "shield" : "focus";
        }
        for (int i = 0; i < temper.veins().size(); i++) {
            Vein vein = temper.veins().get(i);
            Identifier id = DragonRelics.id("vein/" + where + "/" + i);
            EquipmentSlotGroup at = slot;
            vein.kind().holder().ifPresent(h -> event.addModifier(h, new AttributeModifier(id, vein.amount(temper.strength()), vein.kind().operation()), at));
        }
        if (temper.legend().orElse(null) == Legend.TITAN) {
            event.addModifier(Attributes.MAX_HEALTH, new AttributeModifier(DragonRelics.id("legend/titan/" + where), 6, AttributeModifier.Operation.ADD_VALUE), slot);
            event.addModifier(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(DragonRelics.id("legend/titan/" + where), 0.5, AttributeModifier.Operation.ADD_VALUE), slot);
        }
    }

    /** "Iron Sword of the Vampire" at first, a name of its own from epic on. */
    public static Component name(ItemStack stack, Component plain) {
        Temper temper = of(stack);
        if (temper == null || temper.veins().isEmpty()) return plain;
        Style style = Style.EMPTY.withColor(temper.tier().color);
        if (temper.tier().ordinal() >= Tier.EPIC.ordinal()) {
            int kind = Integer.numberOfTrailingZeros(Math.max(1, flags(stack)));
            return Component.translatable("gear." + DragonRelics.ID + ".name." + KINDS[kind] + "." + temper.name() % NAMES[kind]).withStyle(style);
        }
        Vein best = temper.veins().getFirst();
        for (Vein vein : temper.veins()) if (vein.roll() > best.roll()) best = vein;
        return Component.translatable("gear." + DragonRelics.ID + ".named", plain, Component.translatable("vein." + DragonRelics.ID + "." + best.kind().id() + ".of")).withStyle(style);
    }
}
