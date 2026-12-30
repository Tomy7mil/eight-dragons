package dragondungeons.wild;

import dragondungeons.DragonDungeons;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/** A rolled map. Unrolled, it shows a stretch of land not far from here with a cross on it; under the cross lies a chest. */
public class TreasureMapItem extends Item {
    /** names of those who hid something */
    static final int OWNERS = 16;
    private final int tier;

    public TreasureMapItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (server.dimension() != Level.OVERWORLD) {
            player.sendOverlayMessage(Component.translatable("message." + DragonDungeons.ID + ".map_elsewhere").withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        BlockPos cross = this.choose(server, player.blockPosition());
        if (cross == null) {
            player.sendOverlayMessage(Component.translatable("message." + DragonDungeons.ID + ".map_water").withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        RandomSource random = server.getRandom();
        Treasures.of(server).add(cross, this.tier);
        // maps of one size share a grid, so the cross may be anywhere on it but never off its edge
        ItemStack map = MapItem.create(server, cross.getX(), cross.getZ(), (byte) 1, true, true);
        MapItem.renderBiomePreviewMap(server, map);
        MapItemSavedData.addTargetDecoration(map, cross, "+", MapDecorationTypes.RED_X);
        map.set(DataComponents.ITEM_NAME, Component.translatable("map." + DragonDungeons.ID + ".name", Component.translatable("map." + DragonDungeons.ID + ".owner." + random.nextInt(OWNERS))).withStyle(ChatFormatting.GOLD));
        map.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("map." + DragonDungeons.ID + ".hint." + random.nextInt(8)).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC),
                Component.translatable("map." + DragonDungeons.ID + ".dig").withStyle(ChatFormatting.DARK_GRAY))));
        ItemStack held = player.getItemInHand(hand);
        held.consume(1, player);
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 0.7F);
        if (held.isEmpty()) player.setItemInHand(hand, map);
        else player.getInventory().placeItemBackInInventory(map, Prediction.SERVER_ONLY);
        return InteractionResult.SUCCESS;
    }

    /** Dry land between 160 and 460 blocks away, asked from the shape of the world without making it. */
    @Nullable
    private BlockPos choose(ServerLevel level, BlockPos from) {
        RandomSource random = level.getRandom();
        var generator = level.getChunkSource().getGenerator();
        var state = level.getChunkSource().randomState();
        for (int i = 0; i < 40; i++) {
            double angle = random.nextDouble() * Math.PI * 2, far = 160 + random.nextDouble() * (140 + 80 * this.tier) + i * 4;
            int x = from.getX() + (int) (Math.cos(angle) * far), z = from.getZ() + (int) (Math.sin(angle) * far);
            int y = generator.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, state), top = generator.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, state);
            if (y < top || y <= level.getSeaLevel() + 1 || y > 170) continue;
            BlockPos at = new BlockPos(x, y, z);
            var biome = level.getUncachedBiome(x >> 2, y >> 2, z >> 2);
            if (!biome.is(BiomeTags.IS_RIVER) && !biome.is(BiomeTags.IS_OCEAN) && level.getWorldBorder().isWithinBounds(at)) return at;
        }
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item." + DragonDungeons.ID + ".treasure_map.use").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("item." + DragonDungeons.ID + ".treasure_map.worth", "★".repeat(this.tier)).withStyle(ChatFormatting.GOLD));
    }
}
