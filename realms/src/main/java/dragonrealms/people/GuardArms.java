package dragonrealms.people;

import dragonrealms.DragonRealms;
import dragonrealms.realm.Faith;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The arms of the guards: every faith has its own, with solid models (tools/realm_art/faith_arms.py), and they are as strong as each other. */
public final class GuardArms {
    public enum Kind {
        SWORD, AXE, SPEAR, HALBERD, BOW;

        String id() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonRealms.ID);
    private static final Map<Faith, Map<Kind, DeferredItem<Item>>> ALL = new EnumMap<>(Faith.class);

    static {
        for (Faith faith : Faith.values()) {
            Map<Kind, DeferredItem<Item>> arms = new EnumMap<>(Kind.class);
            for (Kind kind : Kind.values()) if (kind != Kind.BOW) arms.put(kind, ITEMS.registerItem((faith == Faith.CATHOLIC ? "holy" : faith == Faith.SATANIC ? "black" : "old") + "_guard_" + kind.id(), Item::new, p -> switch (kind) {
                case AXE -> p.axe(ToolMaterial.IRON, 6, -3.1F);
                case SPEAR -> p.spear(ToolMaterial.IRON, 0.95F, 0.95F, 0.6F, 2.5F, 11, 6.75F, 5.1F, 11.25F, 4.6F);
                case HALBERD -> p.sword(ToolMaterial.IRON, 5, -3.1F);
                default -> p.sword(ToolMaterial.IRON, 3, -2.4F);
            }));
            ALL.put(faith, arms);
        }
    }

    private GuardArms() {
    }

    static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    public static ItemStack of(Faith faith, Kind kind) {
        if (kind != Kind.BOW) return new ItemStack(ALL.get(faith).get(kind).get());
        // a long one, if there are any
        Item longbow = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("spartan_weaponry_unofficial", faith == Faith.SATANIC ? "longbow_netherite_strengthened" : "longbow_iron_strengthened"));
        return new ItemStack(longbow == Items.AIR ? Items.BOW : longbow);
    }

    /** All of them, for creative tabs, shops and chests. */
    public static List<Item> all() {
        return ALL.values().stream().flatMap(m -> m.values().stream()).<Item>map(DeferredItem::get).toList();
    }

    /** What a weapon adds to a blow by itself: whoever carries it does so much less, so that only the arm counts. */
    public static double bonus(ItemStack stack) {
        double[] sum = {0};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) sum[0] += modifier.amount();
        });
        return sum[0];
    }
}
