package dragongrimoires.item;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.ModContent;
import dragongrimoires.School;
import dragongrimoires.spell.Inscription;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.CurioAttributeModifiers;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/** Worn in the grimoire slot; decides which spells its owner can cast. */
public class GrimoireItem extends Item implements ICurioItem {
    public static final String SLOT = "grimoire";
    /** what each gem adds to the power of its element */
    public static final float GEM_POWER = 0.12F;

    /**
     * @param mana  extra mana
     * @param power extra power of the spells of its school, or of all
     * @param regen extra mana per second
     * @param pages scrolls that can be written into it
     * @param gems  gems that can be set in its cover
     */
    public record Stats(int mana, float power, float regen, int pages, int gems) {
    }

    public final Stats stats;
    public final School school;
    private final List<Inscription> spells;

    public GrimoireItem(Properties properties, Stats stats, School school, List<String> spells) {
        super(properties);
        this.stats = stats;
        this.school = school;
        this.spells = spells.stream().map(Inscription::plain).toList();
    }

    /** what came printed in it */
    public List<Inscription> printed() {
        return this.spells;
    }

    /** what its owner wrote in it */
    public static List<Inscription> written(ItemStack stack) {
        return stack.getOrDefault(ModContent.PAGES.get(), List.<Inscription>of()).stream().filter(i -> i.spell() != null).toList();
    }

    public static List<School> gems(ItemStack stack) {
        return stack.getOrDefault(ModContent.GEMS.get(), List.of());
    }

    /** What is written in it, and what was printed unless there is a better version of it; by element. */
    public List<Inscription> spells(ItemStack stack) {
        List<Inscription> written = written(stack);
        if (written.isEmpty()) return this.spells;
        List<Inscription> all = new ArrayList<>(written);
        for (Inscription printed : this.spells) if (written.stream().noneMatch(i -> i.id().equals(printed.id()))) all.add(printed);
        all.sort(Comparator.comparing(i -> i.spell().school));
        return all;
    }

    /** @return the grimoire the entity is wearing, or an empty stack */
    public static ItemStack equipped(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).flatMap(inv -> inv.findFirstCurio(stack -> stack.getItem() instanceof GrimoireItem))
                .map(result -> result.stack()).orElse(ItemStack.EMPTY);
    }

    public static List<Inscription> knownSpells(LivingEntity entity) {
        ItemStack stack = equipped(entity);
        return stack.getItem() instanceof GrimoireItem grimoire ? grimoire.spells(stack) : List.of();
    }

    @Override
    public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
        return true;
    }

    /** Curios fills an empty slot by itself; with a grimoire already worn, trade it for the one in hand. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        var worn = inventory == null ? null : inventory.findFirstCurio(stack -> stack.getItem() instanceof GrimoireItem, SLOT).orElse(null);
        if (worn == null || worn.stack() == held) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            ItemStack old = worn.stack().copy();
            inventory.setEquippedCurio(SLOT, worn.slotContext().index(), held.copyWithCount(1));
            player.setItemInHand(hand, old);
            level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
        CurioAttributeModifiers.Builder builder = CurioAttributeModifiers.builder();
        var id = DragonGrimoires.id("grimoire");
        if (this.stats.mana > 0) builder.addModifier(ModContent.MAX_MANA, new AttributeModifier(id, this.stats.mana, AttributeModifier.Operation.ADD_VALUE), SLOT);
        if (this.stats.regen > 0) builder.addModifier(ModContent.MANA_REGEN, new AttributeModifier(id, this.stats.regen, AttributeModifier.Operation.ADD_VALUE), SLOT);
        List<School> gems = gems(stack);
        for (School s : School.values()) {
            float power = (this.school == null || this.school == s ? this.stats.power : 0) + GEM_POWER * gems.stream().filter(g -> g == s).count();
            if (power > 0) builder.addModifier(s.power(), new AttributeModifier(id, power, AttributeModifier.Operation.ADD_VALUE), SLOT);
        }
        return builder.build();
    }

    /** One line for all the elements together instead of eight. */
    @Override
    public List<Component> getAttributesTooltip(List<Component> tooltips, TooltipContext context, ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        String t = "tooltip." + DragonGrimoires.ID + ".";
        if (this.stats.mana > 0) lines.add(Component.translatable(t + "set.mana", this.stats.mana));
        if (this.stats.regen > 0) lines.add(Component.translatable(t + "regen", net.minecraft.util.Mth.ceil(this.stats.regen)));
        if (this.stats.power > 0) lines.add(this.school == null ? Component.translatable(t + "all_power", Math.round(this.stats.power * 100)) : Component.translatable(t + "set.power", Math.round(this.stats.power * 100), this.school.title()));
        List<School> gems = gems(stack);
        for (School s : School.values()) {
            long n = gems.stream().filter(g -> g == s).count();
            if (n > 0) lines.add(Component.translatable(t + "set.power", Math.round(GEM_POWER * 100 * n), s.title()));
        }
        if (lines.isEmpty()) return lines;
        lines.replaceAll(line -> line.copy().withStyle(ChatFormatting.BLUE));
        lines.addAll(0, List.of(Component.empty(), Component.translatable("curios.modifiers.grimoire").withStyle(ChatFormatting.GOLD)));
        return lines;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        String t = "tooltip." + DragonGrimoires.ID + ".";
        List<Inscription> written = written(stack);
        if (this.stats.pages > 0) tooltip.accept(Component.translatable(t + "pages", written.size(), this.stats.pages).withStyle(ChatFormatting.GOLD));
        if (this.stats.gems > 0) {
            var line = Component.translatable(t + "gems").withStyle(ChatFormatting.GRAY);
            List<School> gems = gems(stack);
            for (int i = 0; i < this.stats.gems; i++) line.append(i < gems.size() ? Component.literal(" ◆").withColor(gems.get(i).color) : Component.literal(" ◇").withStyle(ChatFormatting.DARK_GRAY));
            tooltip.accept(line);
        }
        List<Inscription> all = this.spells(stack);
        if (!all.isEmpty()) tooltip.accept(Component.translatable(t + "spells").withStyle(ChatFormatting.GRAY));
        int shown = 0;
        for (Inscription spell : all) {
            // the thick ones would not fit in the screen: first what the owner wrote
            if (all.size() > 14 && !written.contains(spell)) continue;
            tooltip.accept(Component.literal(" ✦ ").withStyle(spell.spell().school.format).append(spell.fullTitle()).append(Component.literal("  " + spell.mana()).withStyle(ChatFormatting.BLUE)));
            shown++;
        }
        if (shown < all.size()) tooltip.accept(Component.translatable(t + "more_spells", all.size() - shown).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.translatable(t + "grimoire_hint").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
