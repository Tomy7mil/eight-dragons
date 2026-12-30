package dragonrelics;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dragonrelics.altar.AltarBlock;
import dragonrelics.altar.AltarBlockEntity;
import dragonrelics.altar.AltarMenu;
import dragonrelics.loot.RelicLootModifier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Everything the mod registers. */
public final class ModContent {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonRelics.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DragonRelics.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DragonRelics.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, DragonRelics.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DragonRelics.ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, DragonRelics.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, DragonRelics.ID);
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, DragonRelics.ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> LEVEL = COMPONENTS.register("level",
            () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(1, Relic.MAX_LEVEL)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    /** Made at a table and not found: it gives back little dust. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> CRAFTED = COMPONENTS.register("crafted",
            () -> DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<Affix>>> AFFIXES = COMPONENTS.register("bonuses",
            () -> DataComponentType.<List<Affix>>builder().persistent(Affix.CODEC.listOf()).networkSynchronized(Affix.STREAM_CODEC.apply(ByteBufCodecs.list(8))).build());
    /** Only the player gets to know when their relics are ready. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Cooldowns>> COOLDOWNS = ATTACHMENTS.register("cooldowns",
            () -> AttachmentType.builder(() -> Cooldowns.NONE).serialize(Cooldowns.CODEC).copyOnDeath().sync((holder, to) -> holder == to, Cooldowns.STREAM_CODEC).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Aura>> AURA = ATTACHMENTS.register("aura", () -> AttachmentType.builder(() -> Aura.NONE).sync(Aura.STREAM_CODEC).build());

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<RelicLootModifier>> LOOT = LOOT_MODIFIERS.register("relics", () -> RelicLootModifier.CODEC);
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<dragonrelics.loot.GearLoot>> GEAR_LOOT = LOOT_MODIFIERS.register("gear", () -> dragonrelics.loot.GearLoot.CODEC);

    public static final DeferredBlock<AltarBlock> ALTAR = BLOCKS.registerBlock("relic_altar", AltarBlock::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(4, 600).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 9).sound(BlockSoundSets.DEEPSLATE_BRICKS));
    public static final DeferredItem<BlockItem> ALTAR_ITEM = ITEMS.registerSimpleBlockItem(ALTAR, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<Item> DUST = ITEMS.registerSimpleItem("relic_dust", p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AltarBlockEntity>> ALTAR_ENTITY = BLOCK_ENTITIES.register("relic_altar",
            () -> new BlockEntityType<>(AltarBlockEntity::new, Set.of(ALTAR.get())));
    public static final DeferredHolder<MenuType<?>, MenuType<AltarMenu>> ALTAR_MENU = MENUS.register("relic_altar", () -> IMenuTypeExtension.create((id, inventory, _) -> new AltarMenu(id, inventory)));

    private static final Map<Relic, DeferredItem<RelicItem>> RELICS = new IdentityHashMap<>();

    static {
        for (Relic relic : Relic.ALL)
            RELICS.put(relic, ITEMS.registerItem(relic.id, p -> new RelicItem(p.stacksTo(1).fireResistant().rarity(relic.tier.rarity), relic)));
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + DragonRelics.ID)).icon(() -> new ItemStack(item(Relic.DRAGON_CROWN)))
                .displayItems((parameters, output) -> {
                    output.accept(ALTAR_ITEM.get());
                    output.accept(DUST.get());
                    Relic.ALL.forEach(r -> output.accept(item(r)));
                }).withTabsBefore(net.minecraft.resources.Identifier.fromNamespaceAndPath("dragon_grimoires", "main")).build());
    }

    private ModContent() {
    }

    public static RelicItem item(Relic relic) {
        return RELICS.get(relic).get();
    }

    static void register(IEventBus bus) {
        for (DeferredRegister<?> register : List.of(BLOCKS, ITEMS, BLOCK_ENTITIES, MENUS, TABS, COMPONENTS, dragonrelics.gear.Gear.COMPONENTS, ATTACHMENTS, LOOT_MODIFIERS)) register.register(bus);
    }
}
