package dragonrealms.bond;

import dragonrealms.DragonRealms;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/** What friends, companions and families add to the game. */
public final class BondContent {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, DragonRealms.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, DragonRealms.ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Companion>> COMPANION = TYPES.register("companion",
            id -> EntityType.Builder.<Companion>of(Companion::new, MobCategory.MISC).sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(10).updateInterval(2).noSave().noSummon().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<MenuType<?>, MenuType<PackMenu>> PACK = MENUS.register("companion_pack", () -> IMenuTypeExtension.create(PackMenu::new));

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DragonRealms.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonRealms.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DragonRealms.ID);

    /** noSave: the souls in {@link Bonds} bring them back */
    public static final DeferredHolder<EntityType<?>, EntityType<Child>> CHILD = TYPES.register("child",
            id -> EntityType.Builder.<Child>of(Child::new, MobCategory.MISC).sized(0.5F, 1.8F).eyeHeight(1.62F).clientTrackingRange(8).updateInterval(3).noSave().noSummon().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredBlock<HearthBlock> HEARTH = BLOCKS.registerBlock("hearth", HearthBlock::new, p -> p.mapColor(MapColor.STONE).strength(2.5F, 6).lightLevel(_ -> 14).noOcclusion().sound(BlockSoundSets.STONE));
    public static final DeferredBlock<CradleBlock> CRADLE = BLOCKS.registerBlock("cradle", CradleBlock::new, p -> p.mapColor(MapColor.WOOD).strength(1.2F).noOcclusion().sound(BlockSoundSets.WOOD));
    public static final DeferredItem<BlockItem> HEARTH_ITEM = ITEMS.registerSimpleBlockItem(HEARTH), CRADLE_ITEM = ITEMS.registerSimpleBlockItem(CRADLE);
    /** given to somebody to ask them, and worn by those who are married */
    public static final DeferredItem<RingItem> PROMISE = ITEMS.registerItem("promise_ring", p -> new RingItem(p.stacksTo(1).rarity(Rarity.RARE), false)), RING = ITEMS.registerItem("wedding_ring", p -> new RingItem(p.stacksTo(1).rarity(Rarity.EPIC), true));
    public static final DeferredItem<Item> BOUQUET = ITEMS.registerSimpleItem("bouquet"), DRAWING = ITEMS.registerItem("drawing", p -> new Item(p.stacksTo(1)));
    public static final DeferredItem<Item> BALL = ITEMS.registerItem("toy_ball", p -> new Item(p.stacksTo(1))), HORSE = ITEMS.registerItem("toy_horse", p -> new Item(p.stacksTo(1))), DOLL = ITEMS.registerItem("toy_bear", p -> new Item(p.stacksTo(1)));
    /** of an evening that was worth it */
    public static final DeferredItem<dragonrealms.date.Keepsake> KEEPSAKE = ITEMS.registerItem("keepsake", p -> new dragonrealms.date.Keepsake(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<WrittenBookItem> LETTER = ITEMS.registerItem("letter", p -> new WrittenBookItem(p.stacksTo(1)));

    private static final DeferredRegister.DataComponents DATA = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, DragonRealms.ID);
    public static final DeferredHolder<net.minecraft.core.component.DataComponentType<?>, net.minecraft.core.component.DataComponentType<Nest.Of>> NEST_OF = DATA.registerComponentType("nest", b -> b.persistent(Nest.Of.CODEC).networkSynchronized(Nest.Of.STREAM));
    /** who is on the way, or sleeps on a journey */
    public static final DeferredItem<Nest> NEST = ITEMS.registerItem("moses_basket", p -> new Nest(p.stacksTo(1).fireResistant().rarity(Rarity.UNCOMMON)));

    static {
        TABS.register("bonds", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + DragonRealms.ID + ".bonds")).icon(() -> new ItemStack(RING.get())).displayItems((_, out) -> {
            for (DeferredItem<?> item : List.of(HEARTH_ITEM, CRADLE_ITEM, PROMISE, RING, BOUQUET, BALL, HORSE, DOLL, DRAWING)) out.accept(item.get());
        }).withTabsBefore(net.minecraft.resources.Identifier.fromNamespaceAndPath("dragon_heroes", "main")).build());
    }

    private BondContent() {
    }

    public static void register(IEventBus bus) {
        for (DeferredRegister<?> register : List.of(TYPES, MENUS, BLOCKS, DATA, ITEMS, TABS)) register.register(bus);
        ModLoadingContext.get().getActiveContainer().registerConfig(ModConfig.Type.LOCAL, BondConfig.SPEC, "dragon_realms-bonds.toml");
        bus.addListener(EntityAttributeCreationEvent.class, event -> {
            event.put(COMPANION.get(), Companion.traits().build());
            event.put(CHILD.get(), Child.traits().build());
        });
        Dangers.listen();
        Charms.listen();
        if (Arms.MAGIC) dragonrealms.saga.Arcana.listen();
        dragonheroes.Allies.companion = (player, e) -> e instanceof Child || e instanceof Companion c && c.getOwnerReference() != null && (c.getOwnerReference().getUUID().equals(player.getUUID()) || Bonds.of(player).family(player.getUUID(), c.getOwnerReference().getUUID()));
        Words.register();
    }
}
