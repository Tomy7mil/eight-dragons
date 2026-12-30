package dragonheroes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dragonheroes.item.MirrorItem;
import dragonheroes.item.RuneItem;
import dragonheroes.item.TrophyItem;
import dragonheroes.tomb.TombBlock;
import dragonheroes.tomb.TombBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Everything the mod registers. */
public final class Content {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonHeroes.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DragonHeroes.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DragonHeroes.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DragonHeroes.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, DragonHeroes.ID);
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, DragonHeroes.ID);

    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, DragonHeroes.ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Hero>> HERO = ATTACHMENTS.register("hero",
            () -> AttachmentType.builder(() -> Hero.UNBORN).serialize(Hero.CODEC).copyOnDeath().sync(Hero.STREAM_CODEC).build());
    /** A mirror has been used and nothing chosen yet. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> REBIRTH = ATTACHMENTS.register("rebirth",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("value")).copyOnDeath().sync((holder, to) -> holder == to, ByteBufCodecs.BOOL).build());
    /** The things of the vocation are given only once. */
    static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> KIT = ATTACHMENTS.register("kit", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("value")).copyOnDeath().build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Gifts.Wait>> GIFT = ATTACHMENTS.register("gift",
            () -> AttachmentType.builder(() -> Gifts.Wait.NONE).serialize(Gifts.Wait.CODEC).copyOnDeath().sync((holder, to) -> holder == to, Gifts.Wait.STREAM_CODEC).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Runes.Mark>> MARK = ATTACHMENTS.register("mark",
            () -> AttachmentType.builder(() -> Runes.Mark.NONE).serialize(Runes.Mark.CODEC).copyOnDeath().sync((holder, to) -> holder == to, Runes.Mark.STREAM_CODEC).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<String>>> TITLES = ATTACHMENTS.register("titles",
            () -> AttachmentType.<List<String>>builder(() -> List.of()).serialize(Codec.STRING.listOf().fieldOf("titles")).copyOnDeath().sync((holder, to) -> holder == to, ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(256))).build());

    /** Vocation: its ability, and the way that was chosen. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Crafts.Craft>> CRAFT = ATTACHMENTS.register("craft",
            () -> AttachmentType.builder(() -> Crafts.Craft.NEW).serialize(Crafts.Craft.CODEC).copyOnDeath().sync((holder, to) -> holder == to, Crafts.Craft.STREAM_CODEC).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Talents.Chosen>> TALENTS = ATTACHMENTS.register("talents",
            () -> AttachmentType.builder(() -> Talents.Chosen.NONE).serialize(Talents.Chosen.CODEC).copyOnDeath().sync((holder, to) -> holder == to, Talents.Chosen.STREAM_CODEC).build());
    /** Points of damage done with every kind of weapon. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Map<String, Integer>>> MASTERY = ATTACHMENTS.register("mastery",
            () -> AttachmentType.<Map<String, Integer>>builder(() -> Map.of()).serialize(Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("weapons")).copyOnDeath().sync((holder, to) -> holder == to,
                    ByteBufCodecs.map(java.util.HashMap::new, ByteBufCodecs.stringUtf8(32), ByteBufCodecs.VAR_INT, 32)).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Gestas.Log>> GESTAS = ATTACHMENTS.register("gestas",
            () -> AttachmentType.builder(() -> Gestas.Log.NONE).serialize(Gestas.Log.CODEC).copyOnDeath().sync((holder, to) -> holder == to, Gestas.Log.STREAM_CODEC).build());
    /** Nemeses brought down. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> FEUDS = ATTACHMENTS.register("feuds", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("value")).copyOnDeath().build());
    /** When the phoenix can rise again. */
    static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> PHOENIX = ATTACHMENTS.register("phoenix", () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG.fieldOf("value")).copyOnDeath().build());
    public static final DeferredHolder<MobEffect, MobEffect> RESTED = EFFECTS.register("rested", Rest.Rested::new);

    /** @see Chronicle */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Chronicle.Book>> CHRONICLE = ATTACHMENTS.register("chronicle",
            () -> AttachmentType.builder(() -> Chronicle.Book.EMPTY).serialize(Chronicle.Book.CODEC).copyOnDeath().sync((holder, to) -> holder == to, Chronicle.Book.STREAM_CODEC).build());

    /** @see dragonheroes.tale.Tales */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<dragonheroes.tale.Tale>> TALE = ATTACHMENTS.register("tale",
            () -> AttachmentType.builder(() -> dragonheroes.tale.Tale.NONE).serialize(dragonheroes.tale.Tale.CODEC).copyOnDeath().sync((holder, to) -> holder == to, dragonheroes.tale.Tale.STREAM_CODEC).build());

    /** The graves that somebody still has to visit; the number is how many things wait there. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<Runes.Mark>>> TOMBS = ATTACHMENTS.register("tombs",
            () -> AttachmentType.<List<Runes.Mark>>builder(() -> List.of()).serialize(Runes.Mark.CODEC.codec().listOf().fieldOf("tombs")).copyOnDeath().sync((holder, to) -> holder == to, Runes.Mark.STREAM_CODEC.apply(ByteBufCodecs.list(64))).build());
    /** @see Shadows */
    /** of a monster: see {@link Levels} */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> LEVEL = ATTACHMENTS.register("level", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("value")).sync(ByteBufCodecs.VAR_INT).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> HIDDEN = ATTACHMENTS.register("hidden", () -> AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    public static final DeferredBlock<TombBlock> TOMB = BLOCKS.registerBlock("tombstone", TombBlock::new, p -> p.mapColor(MapColor.STONE).strength(-1, 3600000).noLootTable().noOcclusion().lightLevel(_ -> 7).sound(BlockSoundSets.DEEPSLATE_BRICKS));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TombBlockEntity>> TOMB_ENTITY = BLOCK_ENTITIES.register("tombstone", () -> new BlockEntityType<>(TombBlockEntity::new, Set.of(TOMB.get())));

    public static final DeferredItem<MirrorItem> MIRROR = ITEMS.registerItem("fate_mirror", p -> new MirrorItem(p.stacksTo(1).rarity(Rarity.EPIC)));
    /** What is left of a nemesis: its text says who it was. It can be kept, or taken in for a point of the Path. */
    public static final DeferredItem<TrophyItem> TROPHY = ITEMS.registerItem("nemesis_trophy", p -> new TrophyItem(p.stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    /** how many runes each one is */
    private static final int[] WORTH = {60, 250, 900, 3200};
    public static final List<DeferredItem<RuneItem>> RUNES = java.util.stream.IntStream.range(0, WORTH.length).mapToObj(i -> ITEMS.registerItem("golden_rune_" + (i + 1),
            p -> new RuneItem(p.rarity(Rarity.values()[Math.min(3, i)]), WORTH[i]))).toList();

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<RuneLoot>> LOOT = LOOT_MODIFIERS.register("runes", () -> RuneLoot.CODEC);
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<Treasure>> TREASURE = LOOT_MODIFIERS.register("treasure", () -> Treasure.CODEC);

    static {
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + DragonHeroes.ID)).icon(() -> new ItemStack(MIRROR.get())).displayItems((_, output) -> {
            output.accept(MIRROR.get());
            RUNES.forEach(r -> output.accept(r.get()));
        }).withTabsBefore(net.minecraft.resources.Identifier.fromNamespaceAndPath("dragon_packs", "main")).build());
    }

    private Content() {
    }

    static void register(IEventBus bus) {
        for (DeferredRegister<?> register : List.of(BLOCKS, BLOCK_ENTITIES, ITEMS, TABS, ATTACHMENTS, EFFECTS, LOOT_MODIFIERS)) register.register(bus);
    }
}
