package dragonaether.block;

import dragonaether.Content;
import dragonaether.portal.AetherPortalBlock;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Set;
import net.neoforged.neoforge.registries.DeferredItem;

/** Light, fire, the liquid, the portal, and what is made by hand. */
public final class Works {
    public static final DeferredBlock<Block> STARSTONE = Content.block("starstone", Block::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.3F).sound(BlockSoundSets.GLASS).lightLevel(_ -> 15).isRedstoneConductor((_, _, _) -> false));
    /** what a door is built of, as those of the Nether are of obsidian: nine shards of ice that has been broken */
    public static final DeferredBlock<Block> ETERNAL_ICE = Content.block("eternal_ice", Block::new, p -> p.mapColor(MapColor.ICE).requiresCorrectToolForDrops().strength(50, 1200).sound(BlockSoundSets.PACKED_ICE).pushReaction(PushReaction.IMMOVEABLE));
    public static final DeferredItem<Item> ICE_SHARD = Content.ITEMS.registerSimpleItem("ice_shard");
    public static final DeferredBlock<WeepingSnowBlock> WEEPING_SNOW = Content.block("weeping_snow", WeepingSnowBlock::new, p -> p.mapColor(MapColor.SNOW).requiresCorrectToolForDrops().strength(25, 1200).sound(BlockSoundSets.SNOW).lightLevel(_ -> 10));
    public static final DeferredBlock<AetherAnchorBlock> ANCHOR = Content.block("aether_anchor", AetherAnchorBlock::new, p -> p.mapColor(MapColor.SNOW).requiresCorrectToolForDrops().strength(25, 1200).lightLevel(s -> AetherAnchorBlock.getScaledChargeLevel(s, 15)));
    public static final DeferredBlock<WhiteFireBlock> WHITE_FIRE = Content.bare("white_fire", WhiteFireBlock::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).replaceable().noCollision().instabreak().lightLevel(_ -> 13).sound(BlockSoundSets.FIRE).noTerrainParticles().noLootTable().pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<TorchBlock> TORCH = Content.bare("aether_torch", p -> new TorchBlock(Content.WHITE_FLAME.get(), p), p -> p.noCollision().instabreak().lightLevel(_ -> 12).sound(BlockSoundSets.WOOD).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<WallTorchBlock> WALL_TORCH = Content.bare("aether_wall_torch", p -> new WallTorchBlock(Content.WHITE_FLAME.get(), p), p -> p.noCollision().instabreak().lightLevel(_ -> 12).sound(BlockSoundSets.WOOD).pushReaction(PushReaction.POPPED).overrideLootTable(TORCH.get().getLootTable()).overrideDescription(TORCH.get().getDescriptionId()));
    public static final DeferredBlock<LanternBlock> LANTERN = Content.block("aether_lantern", LanternBlock::new, p -> p.mapColor(MapColor.METAL).forceSolidOn().strength(3.5F).sound(BlockSoundSets.LANTERN).lightLevel(_ -> 13).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<DaystarBlock> DAYSTAR = Content.BLOCKS.registerBlock("daystar", DaystarBlock::new, p -> p.mapColor(MapColor.DIAMOND).strength(3).lightLevel(_ -> 15).noOcclusion().isRedstoneConductor((_, _, _) -> false));
    public static final DeferredBlock<AetherPortalBlock> PORTAL = Content.bare("aether_portal", AetherPortalBlock::new, p -> p.mapColor(MapColor.ICE).strength(-1).noCollision().randomTicks().noLootTable().sound(BlockSoundSets.GLASS).lightLevel(_ -> 13).pushReaction(PushReaction.IMMOVEABLE));
    public static final DeferredBlock<LiquidBlock> LIQUID = Content.bare("liquid_aether", p -> new LiquidBlock(LiquidAether.SOURCE.get(), p), p -> p.mapColor(MapColor.ICE).replaceable().noCollision().strength(100).lightLevel(_ -> 15).pushReaction(PushReaction.POPPED).noLootTable().liquid().sound(BlockSoundSets.POWDER_SNOW));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DaystarBlockEntity>> DAYSTAR_ENTITY = Content.ENTITIES.register("daystar", () -> new BlockEntityType<>(DaystarBlockEntity::new, Set.of(DAYSTAR.get())));

    static {
        Content.ITEMS.registerItem("aether_torch", p -> new StandingAndWallBlockItem(TORCH.get(), WALL_TORCH.get(), Direction.DOWN, p.useBlockDescriptionPrefix()));
        Content.ITEMS.registerSimpleBlockItem(DAYSTAR, p -> p.rarity(Rarity.RARE));
    }

    private Works() {
    }

    public static void init() {
        LiquidAether.SOURCE.getId();
    }
}
