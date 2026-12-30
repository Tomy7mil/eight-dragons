package dragondungeons.item;

import dragondungeons.Content;
import dragondungeons.DragonDungeons;
import dragondungeons.world.Dungeon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;

import java.util.Optional;

/** Points to the closest dungeon of the kind that was chosen; crouching chooses the next kind. */
public class SeekerItem extends TipItem {
    public SeekerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        Dungeon[] all = Dungeon.values();
        int kind = Math.floorMod(stack.getOrDefault(Content.SOUGHT, 0), all.length);
        if (player.isSecondaryUseActive()) {
            kind = (kind + 1) % all.length;
            stack.set(Content.SOUGHT, kind);
            stack.remove(DataComponents.LODESTONE_TRACKER);
            player.sendOverlayMessage(Component.translatable("message.dragon_dungeons.seeks", name(all[kind])));
            level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.4F, 1.4F);
            return InteractionResult.SUCCESS;
        }
        player.getCooldowns().addCooldown(stack, 100);
        var structure = server.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(ResourceKey.create(Registries.STRUCTURE, DragonDungeons.id(all[kind].getSerializedName())));
        var found = structure.isEmpty() ? null : server.getChunkSource().getGenerator().findNearestMapStructure(server, HolderSet.direct(structure.get()), player.blockPosition(), 60, false);
        if (found == null) {
            player.sendOverlayMessage(Component.translatable("message.dragon_dungeons.not_found", name(all[kind])));
            level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5F, 1);
            return InteractionResult.SUCCESS;
        }
        BlockPos at = found.getFirst();
        stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(level.dimension(), at)), false));
        player.sendOverlayMessage(Component.translatable("message.dragon_dungeons.found", name(all[kind]), (int) Math.hypot(at.getX() - player.getX(), at.getZ() - player.getZ())));
        level.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1, 1);
        return InteractionResult.SUCCESS;
    }

    private static Component name(Dungeon dungeon) {
        return Component.translatable("structure.dragon_dungeons." + dungeon.getSerializedName());
    }
}
