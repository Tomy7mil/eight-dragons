package olympus.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import olympus.block.AltarBlockEntity;
import olympus.boss.BossKind;
import olympus.client.ClientAccess;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/** The song of a boss, that calls it on the altar, or the book about all of them. */
public class TomeItem extends Item {
    @Nullable
    public final BossKind kind;

    public TomeItem(Properties properties, @Nullable BossKind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) ClientAccess.openBook(this.kind, this.kind == null ? this == Treasure.EDDA.get() : this.kind.north());
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        if (this.kind != null) {
            tooltip.accept(Component.translatable("tooltip.olympus_wrath.tome", this.kind.title()).withStyle(ChatFormatting.GRAY));
            tooltip.accept(Component.translatable("tooltip.olympus_wrath.tome.price", AltarBlockEntity.price(this.kind)).withStyle(ChatFormatting.GOLD));
        }
        Treasure.lore(this, tooltip);
    }
}
