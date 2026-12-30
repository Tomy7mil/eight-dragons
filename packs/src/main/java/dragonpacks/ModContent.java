package dragonpacks;

import com.mojang.serialization.MapCodec;
import dragonpacks.loot.PackLootModifier;
import dragonpacks.menu.PackMenu;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemAccessItemHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Everything the mod registers. */
public final class ModContent {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonPacks.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, DragonPacks.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DragonPacks.ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, DragonPacks.ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_SERIALIZER, DragonPacks.ID);
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, DragonPacks.ID);

    public static final TagKey<Item> NOT_IN_PACKS = tag("not_in_packs"), TORCHES = tag("torches"), HERBS = tag("herbs"), ARROWS = tag("arrows");

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> CONTENTS = COMPONENTS.register("contents",
            () -> DataComponentType.<ItemContainerContents>builder().persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).cacheEncoding().build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> UPGRADES = COMPONENTS.register("upgrades",
            () -> DataComponentType.<ItemContainerContents>builder().persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).cacheEncoding().build());
    /** on an upgrade that is turned off */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> OFF = COMPONENTS.register("off",
            () -> DataComponentType.<Unit>builder().persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)).build());

    public static final DeferredHolder<MenuType<?>, MenuType<PackMenu>> MENU = MENUS.register("pack", () -> IMenuTypeExtension.create(PackMenu::new));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<UpgradeRecipe>> UPGRADE_RECIPE = RECIPES.register("pack_upgrade", () -> UpgradeRecipe.SERIALIZER);
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<PackLootModifier>> LOOT = LOOT_MODIFIERS.register("packs", () -> PackLootModifier.CODEC);

    private static final Map<Pack, DeferredItem<PackItem>> PACKS = new IdentityHashMap<>();
    private static final Map<Upgrade, DeferredItem<UpgradeItem>> ADDONS = new EnumMap<>(Upgrade.class);

    static {
        for (Pack pack : Pack.ALL)
            PACKS.put(pack, ITEMS.registerItem(pack.id(), p -> new PackItem((pack.fireproof() ? p.fireResistant() : p).stacksTo(1).rarity(pack.rarity()), pack)));
        for (Upgrade upgrade : Upgrade.values())
            ADDONS.put(upgrade, ITEMS.registerItem(upgrade.id(), p -> new UpgradeItem(p.stacksTo(1).rarity(upgrade == Upgrade.SOUL_CHARM ? Rarity.RARE : Rarity.COMMON), upgrade)));
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + DragonPacks.ID)).icon(() -> new ItemStack(item(Pack.DRAGON.getFirst())))
                .displayItems((parameters, output) -> {
                    Pack.ALL.forEach(p -> output.accept(p == Pack.TITAN ? titan(null) : new ItemStack(item(p))));
                    for (Upgrade upgrade : Upgrade.values()) output.accept(item(upgrade));
                }).withTabsBefore(net.minecraft.resources.Identifier.fromNamespaceAndPath("dragon_relics", "main")).build());
    }

    private ModContent() {
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, DragonPacks.id(name));
    }

    public static PackItem item(Pack pack) {
        return PACKS.get(pack).get();
    }

    public static UpgradeItem item(Upgrade upgrade) {
        return ADDONS.get(upgrade).get();
    }

    /** The pack of the titans with the runes of an element. */
    public static ItemStack titan(String element) {
        ItemStack stack = new ItemStack(item(Pack.TITAN));
        if (element != null) stack.set(DataComponents.DYED_COLOR, new DyedItemColor(Pack.GLOWS[Pack.ELEMENTS.indexOf(element)]));
        return stack;
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        for (Pack pack : Pack.ALL) event.registerItem(Capabilities.Item.ITEM, (_, access) -> new Handler(access, pack.slots()), item(pack));
    }

    /** What other mods may put in or take out: the same things that a player could. */
    private static final class Handler extends ItemAccessItemHandler {
        Handler(ItemAccess access, int slots) {
            super(access, CONTENTS.get(), slots);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return super.isValid(index, resource) && Packs.fits(resource.toStack());
        }
    }

    static void register(IEventBus bus) {
        for (DeferredRegister<?> register : List.of(ITEMS, MENUS, TABS, COMPONENTS, RECIPES, LOOT_MODIFIERS)) register.register(bus);
        bus.addListener(ModContent::capabilities);
    }
}
