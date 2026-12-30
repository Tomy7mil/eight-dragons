package dragonrelics;

import com.google.common.collect.MapMaker;
import com.iafenvoy.iceandfire.element.DragonElement;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** The relics somebody wears right now, looked up once per tick: every ability asks for them many times. Works on both sides. */
@EventBusSubscriber(modid = DragonRelics.ID)
public final class Worn {
    private static final Worn NOTHING = new Worn();
    /** by identity: the player of the client and that of the server are equal to each other */
    private static final Map<LivingEntity, Worn> ALL = new MapMaker().weakKeys().makeMap();

    private final Map<Relic, ItemStack> relics = new IdentityHashMap<>();
    /** those whose slot is set to be shown */
    private final java.util.Set<Relic> visible = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
    private final int[] pieces = new int[DragonElement.values().length];
    private final float[] affixes = new float[Affix.Kind.values().length];

    private Worn() {
    }

    public static Worn of(LivingEntity player) {
        return ALL.getOrDefault(player, NOTHING);
    }

    public int level(Relic relic) {
        ItemStack stack = this.relics.get(relic);
        return stack == null ? 0 : RelicItem.level(stack);
    }

    public Iterable<Relic> relics() {
        return this.relics.keySet();
    }

    public boolean isEmpty() {
        return this.relics.isEmpty();
    }

    /** The relics that are used with the key, always in the same order. */
    public List<Relic> actives() {
        return this.relics.isEmpty() ? List.of() : Relic.ALL.stream().filter(r -> r.active && this.relics.containsKey(r)).toList();
    }

    /** Whether others may see it: every slot has a switch for that. */
    public boolean shows(Relic relic) {
        return this.visible.contains(relic);
    }

    /** Pieces of the set of an element. */
    public int pieces(DragonElement element) {
        return this.pieces[element.ordinal()];
    }

    /** Sum of a random bonus that is not an attribute. */
    public float affix(Affix.Kind kind) {
        return this.affixes[kind.ordinal()];
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTick(PlayerTickEvent.Pre event) {
        keep(event.getEntity());
    }

    /** The others look as often, but not when there is nobody of them. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof LivingEntity who && Guests.of(who) != null) keep(who);
    }

    private static void keep(LivingEntity player) {
        Worn worn = look(player);
        if (worn == NOTHING) ALL.remove(player);
        else ALL.put(player, worn);
    }

    private static Worn look(LivingEntity player) {
        var inventory = CuriosApi.getCuriosInventoryOrNull(player);
        if (inventory == null || player.isSpectator()) return NOTHING;
        Worn worn = null;
        for (ICurioStacksHandler handler : inventory.getCurios().values())
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack stack = handler.getStacks().getStackInSlot(i);
                if (!(stack.getItem() instanceof RelicItem item)) continue;
                if (worn == null) worn = new Worn();
                if (worn.relics.putIfAbsent(item.relic, stack) != null) continue;
                if (i >= handler.getRenders().size() || handler.getRenders().get(i)) worn.visible.add(item.relic);
                if (item.relic.element != null) worn.pieces[item.relic.element.ordinal()]++;
                for (Affix affix : RelicItem.affixes(stack)) worn.affixes[affix.kind().ordinal()] += affix.amount(RelicItem.level(stack));
            }
        return worn == null ? NOTHING : worn;
    }
}
