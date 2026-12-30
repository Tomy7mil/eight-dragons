package dragonrealms.bond;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.CuriosSlotTypes;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What a companion wears on neck, fingers, wrists, belt and all the rest: the same places as those of a player, for the same things and with the same effects. The body has the slots of Curios
 * like a player ({@code data/dragon_realms/curios/entities/companion.json}), so that others see it on them and whoever asks Curios gets an answer; what is in them always comes from the
 * {@link Soul}. What would do nothing for somebody without keys, mana or a dragon of their own is refused, and the reason is said.
 */
public final class Charms {
    /** in the order of the window: from the head down */
    public enum Place {
        HEAD("head", 0), NECKLACE("necklace", 0), BACK("back", 0), CHARM("charm", 0), BRACELET("bracelet", 0), BRACELET_TWO("bracelet", 1), RING("ring", 0), RING_TWO("ring", 1), HANDS("hands", 0), BELT("belt", 0), FEET("feet", 0);

        /** as Curios calls it, and which one of that kind */
        public final String slot;
        final int index;

        Place(String slot, int index) {
            this.slot = slot;
            this.index = index;
        }

        public MutableComponent title() {
            return Component.translatable("bond.dragon_realms.charm." + this.slot);
        }
    }

    public static final Place[] PLACES = Place.values();
    public static final int SIZE = PLACES.length;

    /** by the name of the thing: why it would be wasted on somebody who is no player. The words are in {@code bond.dragon_realms.charm.no.*} */
    private static final Map<String, String> REFUSED = new HashMap<>();

    static {
        no("mana", "mana_ring", "mana_pendant", "arcane_circlet", "echo_ring");
        no("dragon", "rider_ring", "soul_gem", "dragon_whistle", "dragon_crown");
        no("jump", "amphithere_cape", "goat_sandals");
        no("climb", "spider_cape");
        no("swim", "water_striders");
        no("void", "void_ring");
        no("magnet", "magnet_ring");
        no("treasure", "treasure_necklace");
        no("lamp", "miner_lamp");
        no("quiet", "moss_slippers");
        no("tricks", "hades_helm", "loki_shoes");
    }

    private Charms() {
    }

    private static void no(String why, String... things) {
        for (String thing : things) REFUSED.put(thing, why);
    }

    // ---- what goes where

    /** Why a companion cannot wear it, or null if they can or if it is nothing to be worn at all. */
    @Nullable
    public static Component why(ItemStack stack) {
        if (stack.isEmpty() || CuriosApi.getCurioOrNull(stack) == null) return null;
        String path = Arms.path(stack), why = REFUSED.get(path);
        if (why == null && stack.getItem() instanceof RingItem) why = "wedding";
        if (why == null && path.contains("quiver")) why = "quiver";
        return why == null ? null : Component.translatable("bond.dragon_realms.charm.no." + why);
    }

    private static boolean fits(Place place, ItemStack stack, boolean client) {
        return CuriosApi.getCurioOrNull(stack) != null && CuriosSlotTypes.getItemSlotTypes(stack, client).containsKey(place.slot) && why(stack) == null;
    }

    /** Whether it goes into that place, beside what is worn already: two of the same do not add up. */
    public static boolean fits(int place, ItemStack stack, Container worn, boolean client) {
        if (!fits(PLACES[place], stack, client)) return false;
        for (int i = 0; i < SIZE; i++) if (i != place && worn.getItem(i).is(stack.getItem())) return false;
        return true;
    }

    /** What stood in the only place of before, or has no place for another reason: to where it belongs, else into the pack, else to their feet. Nothing is lost. */
    static void settle(Soul soul, @Nullable Companion body) {
        if (soul.loose.isEmpty()) return;
        List<ItemStack> all = List.copyOf(soul.loose);
        soul.loose.clear();
        for (ItemStack stack : all) {
            for (int i = 0; i < SIZE && !stack.isEmpty(); i++) if (soul.charms.getItem(i).isEmpty() && stack.getCount() == 1 && fits(i, stack, soul.charms, false)) {
                soul.charms.setItem(i, stack);
                stack = ItemStack.EMPTY;
            }
            if (!stack.isEmpty()) stack = soul.pack.addItem(stack);
            if (stack.isEmpty()) continue;
            if (body != null && body.level() instanceof ServerLevel level) body.spawnAtLocation(level, stack);
            else soul.loose.add(stack);
        }
    }

    // ---- on the body

    /** Puts it on, the very same things and no copies. Whoever lies on the floor or sits at a table has none of it: it would go on fighting for them. */
    static void adorn(Companion who, Soul soul) {
        var worn = CuriosApi.getCuriosInventoryOrNull(who);
        if (worn == null) return;
        boolean off = who.down() || who.drive != null;
        for (int i = 0; i < SIZE; i++) {
            Place place = PLACES[i];
            var handler = worn.getStacksHandler(place.slot).orElse(null);
            if (handler == null || handler.getSlots() <= place.index) continue;
            ItemStack stack = off ? ItemStack.EMPTY : soul.charms.getItem(i), had = handler.getStacks().getStackInSlot(place.index);
            if (had == stack || had.isEmpty() && stack.isEmpty()) continue;
            if (Arms.RELICS && !stack.isEmpty()) Relics.wake(who, stack);
            handler.getStacks().setStackInSlot(place.index, stack);
            // Curios does the same a tick later: the life of a new body must not be cut to what it is without
            if (!stack.isEmpty()) ICurioItem.forEachModifier(stack, new SlotContext(place.slot, who, place.index, false, true), (attribute, modifier) -> give(who, attribute, modifier));
        }
    }

    private static void give(LivingEntity who, Holder<Attribute> attribute, AttributeModifier modifier) {
        AttributeInstance instance = who.getAttribute(attribute);
        if (instance != null) instance.addOrUpdateTransientModifier(modifier);
    }

    static boolean wears(Companion who, String thing) {
        if (who.bond() == null) return false;
        for (int i = 0; i < SIZE; i++) if (!who.bond().charms.getItem(i).isEmpty() && Arms.path(who.bond().charms.getItem(i)).equals(thing)) return true;
        return false;
    }

    /** Once a second: what is done elsewhere only for players. */
    static void tick(Companion who) {
        if (who.bond().charms.isEmpty() || who.getHealth() >= who.getMaxHealth() || !wears(who, "hydra_heart")) return;
        float share = who.getHealth() / who.getMaxHealth();
        int strong = share < 0.25F ? 2 : share < 0.5F ? 1 : 0;
        if (share < 0.75F && !who.hasEffect(MobEffects.REGENERATION)) who.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, strong, true, false));
    }

    // ---- what the relics do in hands that work in a way of their own. Only with Dragon Relics

    /** What a blow with all the weight is worth on top. */
    static float critical(Companion who) {
        return Arms.RELICS ? Relics.critical(who) : 0;
    }

    /** Whether something brings them back on their feet instead of falling. */
    static boolean rises(Companion who) {
        return Arms.RELICS && Relics.rises(who);
    }

    static void eaten(Companion who) {
        if (Arms.RELICS) Relics.eaten(who);
    }

    /** What comes out of a block in these gloves. */
    static ItemStack forged(ServerLevel level, Companion who, BlockState state, ItemStack raw) {
        return Arms.RELICS ? Relics.forged(level, who, state, raw) : raw;
    }

    /** How much more they learn. */
    static float learns(Companion who) {
        return Arms.RELICS ? 1 + Relics.learns(who) : 1;
    }

    static void listen() {
        if (Arms.RELICS) Relics.listen();
    }

    /** Only loaded with that mod. */
    private static final class Relics {
        static void listen() {
            dragonrelics.Guests.welcome(Companion.class, (who, other) -> who instanceof Companion c && !Companion.ally(c, other) && c.battle.foe(other), (who, other) -> who instanceof Companion c && Companion.ally(c, other));
        }

        /** The bonuses of a relic are drawn when somebody gets hold of it, also if that is one of them. */
        static void wake(Companion who, ItemStack stack) {
            if (stack.getItem() instanceof dragonrelics.RelicItem relic && who.level() instanceof ServerLevel level) relic.inventoryTick(stack, level, who, null);
        }

        static float critical(Companion who) {
            return dragonrelics.effect.Combat.critical(who);
        }

        static boolean rises(Companion who) {
            return dragonrelics.effect.Combat.rises(who);
        }

        static void eaten(Companion who) {
            dragonrelics.effect.Bounty.eaten(who);
        }

        static ItemStack forged(ServerLevel level, Companion who, BlockState state, ItemStack raw) {
            return dragonrelics.effect.Bounty.forged(level, who, state, raw);
        }

        static float learns(Companion who) {
            return dragonrelics.Relic.LAUREL_CROWN.a(who) + dragonrelics.Relic.GREED_RING.b(who);
        }
    }

    /** For the trials: every name that is refused. */
    static Map<String, String> refused() {
        return Map.copyOf(REFUSED);
    }

    static String name(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().toLowerCase(Locale.ROOT);
    }
}
