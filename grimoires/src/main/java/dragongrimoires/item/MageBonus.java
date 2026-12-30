package dragongrimoires.item;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.ModContent;
import dragongrimoires.School;
import dragongrimoires.SpellEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * What a mage gets for a full outfit, on top of what each piece gives.
 *
 * @param mana      extra mana for wearing four pieces of mage clothing, more if all are of the same element
 * @param set       element of the four pieces: its spells are stronger and last longer
 * @param grade     that of the least of the four pieces: 2 the sorcerer, 3 an element, 4 the archmage
 * @param resonance element of both the worn grimoire and the wand in hand: its spells are stronger
 */
@EventBusSubscriber(modid = DragonGrimoires.ID)
public record MageBonus(int mana, @Nullable School set, int grade, @Nullable School resonance) {
    public static final MageBonus NONE = new MageBonus(0, null, 0, null);
    public static final int MIXED_MANA = 50, SORCERER_MANA = 80, SET_MANA = 100, ARCHMAGE_MANA = 180;
    public static final float SORCERER_POWER = 0.08F, SET_POWER = 0.20F, ARCHMAGE_POWER = 0.30F, ARCHMAGE_COST = 0.85F, RESONANCE_POWER = 0.25F, DURATION = 1.5F;
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public static MageBonus of(LivingEntity mage) {
        School set = set(mage);
        int grade = grade(mage);
        return new MageBonus(set != null ? grade == 4 ? ARCHMAGE_MANA : SET_MANA : grade >= 2 ? SORCERER_MANA : grade == 1 ? MIXED_MANA : 0, set, grade, resonance(mage));
    }

    /** The grade of the least of four pieces of mage clothing, or 0 if something else is worn. */
    public static int grade(LivingEntity mage) {
        int least = 4;
        for (EquipmentSlot slot : SLOTS) {
            if (!(mage.getItemBySlot(slot).getItem() instanceof RobeItem robe)) return 0;
            least = Math.min(least, robe.grade);
        }
        return least;
    }

    /** Four pieces of an archmage of one element: its spells cost less. */
    @SubscribeEvent
    public static void onCast(SpellEvent.Prepare event) {
        if (grade(event.caster()) == 4 && set(event.caster()) == event.school()) event.mana *= ARCHMAGE_COST;
    }

    /** Pieces of the clothing of an element (null is that of the apprentice), or of any. */
    private static int pieces(LivingEntity mage, @Nullable School school, boolean any) {
        int n = 0;
        for (EquipmentSlot slot : SLOTS) if (mage.getItemBySlot(slot).getItem() instanceof RobeItem robe && (any || robe.school == school)) n++;
        return n;
    }

    @Nullable
    public static School set(LivingEntity mage) {
        return mage.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof RobeItem hat && hat.school != null && pieces(mage, hat.school, false) == SLOTS.length ? hat.school : null;
    }

    @Nullable
    private static School resonance(LivingEntity mage) {
        School main = mage.getMainHandItem().getItem() instanceof WandItem wand ? wand.school : null;
        School off = mage.getOffhandItem().getItem() instanceof WandItem wand ? wand.school : null;
        if (main == null && off == null) return null;
        return GrimoireItem.equipped(mage).getItem() instanceof GrimoireItem grimoire && grimoire.school != null && (grimoire.school == main || grimoire.school == off) ? grimoire.school : null;
    }

    /** How long something of a spell lasts: more with the full set of its element. */
    public static int lasting(LivingEntity caster, School school, int ticks) {
        return Math.round(ticks * dragongrimoires.spell.Magic.how().duration() * (set(caster) == school ? DURATION : 1));
    }

    public void apply(LivingEntity mage) {
        modify(mage, ModContent.MAX_MANA, "set", this.mana);
        for (School school : School.values()) {
            modify(mage, school.power(), "set", school == this.set ? this.grade == 4 ? ARCHMAGE_POWER : SET_POWER : this.set == null && this.grade >= 2 ? SORCERER_POWER : 0);
            modify(mage, school.power(), "resonance", school == this.resonance ? RESONANCE_POWER : 0);
        }
    }

    private static void modify(LivingEntity mage, Holder<Attribute> attribute, String name, double amount) {
        AttributeInstance instance = mage.getAttribute(attribute);
        if (instance == null) return;
        if (amount == 0) instance.removeModifier(DragonGrimoires.id(name));
        else instance.addOrUpdateTransientModifier(new AttributeModifier(DragonGrimoires.id(name), amount, AttributeModifier.Operation.ADD_VALUE));
    }

    // ---- texts

    private static MutableComponent text(String key, Object... values) {
        return Component.translatable("tooltip." + DragonGrimoires.ID + "." + key, values);
    }

    private static void line(Consumer<Component> tooltip, boolean active, MutableComponent text) {
        tooltip.accept(Component.literal(" ").append(text).withStyle(active ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onTooltip(ItemTooltipEvent event) {
        List<Component> lines = new ArrayList<>();
        LivingEntity mage = event.getEntity();
        switch (event.getItemStack().getItem()) {
            case RobeItem robe -> describeRobe(mage, robe, lines::add);
            case WandItem wand when wand.school != null -> describeResonance(mage, wand.school, "grimoire", lines::add);
            case GrimoireItem grimoire when grimoire.school != null -> describeResonance(mage, grimoire.school, "wand", lines::add);
            default -> {
                return;
            }
        }
        // after the name, and the element of wands and grimoires
        event.getToolTip().addAll(Math.min(event.getItemStack().getItem() instanceof RobeItem ? 1 : 2, event.getToolTip().size()), lines);
    }

    private static void describeRobe(@Nullable LivingEntity mage, RobeItem robe, Consumer<Component> tooltip) {
        if (robe.school == null) {
            // whatever a mage wears counts, and from the sorcerer on it is worth more
            int any = mage == null ? 0 : (int) java.util.Arrays.stream(SLOTS).filter(slot -> mage.getItemBySlot(slot).getItem() instanceof RobeItem r && r.grade >= robe.grade).count();
            boolean full = any == SLOTS.length;
            tooltip.accept(text(robe.grade == 2 ? "set.sorcerer" : "set.apprentice", any, SLOTS.length).withStyle(full ? ChatFormatting.WHITE : ChatFormatting.GRAY));
            line(tooltip, full, text("set.mana", robe.grade == 2 ? SORCERER_MANA : MIXED_MANA));
            if (robe.grade == 2) line(tooltip, full && set(mage) == null, text("set.power_all", percent(SORCERER_POWER)));
            return;
        }
        boolean arch = robe.grade == 4;
        int same = mage == null ? 0 : (int) java.util.Arrays.stream(SLOTS).filter(slot -> mage.getItemBySlot(slot).getItem() instanceof RobeItem r && r.school == robe.school && r.grade >= robe.grade).count();
        boolean full = same == SLOTS.length;
        tooltip.accept(text(arch ? "set.archmage" : "set", robe.school.title(), same, SLOTS.length).withStyle(full ? ChatFormatting.WHITE : ChatFormatting.GRAY));
        line(tooltip, full, text("set.mana", arch ? ARCHMAGE_MANA : SET_MANA));
        String school = "school." + DragonGrimoires.ID + "." + robe.school.id;
        line(tooltip, full, text("set.power", percent(arch ? ARCHMAGE_POWER : SET_POWER), Component.translatable(school)));
        line(tooltip, full, text("set.duration", percent(DURATION - 1), Component.translatable(school)));
        if (arch) line(tooltip, full, text("set.cost", percent(1 - ARCHMAGE_COST), Component.translatable(school)));
    }

    private static void describeResonance(@Nullable LivingEntity mage, School school, String partner, Consumer<Component> tooltip) {
        line(tooltip, mage != null && resonance(mage) == school, text("resonance", Component.translatable("item." + DragonGrimoires.ID + "." + school.id + "_" + partner),
                percent(RESONANCE_POWER), Component.translatable("school." + DragonGrimoires.ID + "." + school.id)));
    }

    private static int percent(float amount) {
        return Math.round(amount * 100);
    }
}
