package dragongrimoires.item;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.ModContent;
import dragongrimoires.spell.CastManager;
import dragongrimoires.spell.Inscription;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/** One spell, ready to be written into a grimoire at the sorcery table; read aloud, it is cast once and burns away. */
public class ScrollItem extends Item {
    private static final ChatFormatting[] TIERS = {ChatFormatting.WHITE, ChatFormatting.AQUA, ChatFormatting.LIGHT_PURPLE, ChatFormatting.GOLD};

    public ScrollItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Inscription inscription) {
        ItemStack stack = new ItemStack(ModContent.SPELL_SCROLL.get());
        stack.set(ModContent.INSCRIPTION.get(), inscription);
        return stack;
    }

    /** null for blank paper, or for a spell that no longer exists */
    @Nullable
    public static Inscription read(ItemStack stack) {
        Inscription inscription = stack.get(ModContent.INSCRIPTION.get());
        return inscription == null || inscription.spell() == null ? null : inscription;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Inscription inscription = read(stack);
        // sneaking, so that nobody burns a treasure by accident
        if (inscription == null || !player.isSecondaryUseActive()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server && CastManager.force(server, inscription)) {
            stack.consume(1, player);
            level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 0.7F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public Component getName(ItemStack stack) {
        Inscription inscription = read(stack);
        return inscription == null ? super.getName(stack)
                : Component.translatable("item." + DragonGrimoires.ID + ".spell_scroll.named", inscription.title().withStyle(TIERS[inscription.tier()])).withStyle(TIERS[inscription.tier()]);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        Inscription inscription = read(stack);
        return inscription != null && inscription.tier() == 3;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        Inscription inscription = read(stack);
        if (inscription == null) return;
        String t = "tooltip." + DragonGrimoires.ID + ".";
        tooltip.accept(Component.translatable(t + "scroll_tier." + inscription.tier(), inscription.spell().school.title()).withStyle(TIERS[inscription.tier()]));
        inscription.describe(tooltip);
        tooltip.accept(Component.translatable(t + "scroll_hint").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
