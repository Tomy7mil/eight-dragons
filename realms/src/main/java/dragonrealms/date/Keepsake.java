package dragonrealms.date;

import dragonrealms.bond.BondContent;
import dragonrealms.bond.Dear;
import dragonrealms.bond.Soul;
import dragonrealms.people.Folks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

import java.util.List;

/** A dried flower between two leaves of paper: of an evening that was worth it. Whoever looks at it remembers. */
public final class Keepsake extends Item {
    public Keepsake(Properties properties) {
        super(properties);
    }

    static void give(ServerPlayer player, Soul soul, String kind, String town) {
        ItemStack stack = new ItemStack(BondContent.KEEPSAKE.get());
        Component where = town.isEmpty() ? Story.text("keepsake." + kind, soul.name()) : Story.text("keepsake." + kind + ".in", soul.name(), town);
        stack.set(DataComponents.LORE, new ItemLore(List.of(where.copy().withStyle(s -> s.withColor(0xF0A8B8).withItalic(false)), Story.text("keepsake.day", Dear.day(player)).withStyle(ChatFormatting.GRAY))));
        Folks.give(player, stack);
        Dear.tell(player, Story.text("keepsake.got", soul.title()));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        ItemLore lore = player.getItemInHand(hand).get(DataComponents.LORE);
        if (lore != null && !lore.lines().isEmpty()) player.sendOverlayMessage(Component.empty().append(lore.lines().getFirst()));
        server.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 2, player.getZ(), 2, 0.3, 0.1, 0.3, 0);
        server.playSound(null, player, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.2F);
        player.getCooldowns().addCooldown(player.getItemInHand(hand), 40);
        return InteractionResult.SUCCESS;
    }
}
