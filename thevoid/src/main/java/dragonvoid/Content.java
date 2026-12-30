package dragonvoid;

import dragonvoid.mob.Crawler;
import dragonvoid.mob.Husk;
import dragonvoid.mob.Shade;
import dragonvoid.mob.TheVoid;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class Content {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DragonVoid.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonVoid.ID);
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, DragonVoid.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, DragonVoid.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, DragonVoid.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DragonVoid.ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> OMEN = sound("omen"), HEART = sound("heart"), TAKE = sound("take"), WORDS = sound("words"), RISE = sound("rise"), SCREAM = sound("scream"), GROAN = sound("groan"), STRIKE = sound("strike"),
            STARE = sound("stare"), TIDE = sound("tide"), WHISPER = sound("whisper"), PULL = sound("pull"), DEATH = sound("death"), DAWN = sound("music.dawn"), MUSIC = sound("music.void"), HUNT = sound("music.shadow"), LAUGH = sound("laugh"), TEAR = sound("tear"), SKITTER = sound("skitter"), HOWL = sound("howl"), DRONE = sound("drone");

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Fate>> FATE = ATTACHMENTS.register("fate", () -> AttachmentType.builder(() -> Fate.NONE).serialize(Fate.CODEC).copyOnDeath().build());

    /** nothing of the place can be broken: it was there before there were hands */
    public static final DeferredBlock<Block> FLOOR = BLOCKS.registerBlock("void_stone", Block::new, p -> p.mapColor(MapColor.COLOR_BLACK).strength(-1, 3600000).noLootTable().isValidSpawn((_, _, _, _) -> false)),
            VEIN = BLOCKS.registerBlock("void_vein", Block::new, p -> p.mapColor(MapColor.COLOR_RED).strength(-1, 3600000).noLootTable().lightLevel(_ -> 7).isValidSpawn((_, _, _, _) -> false));
    public static final DeferredBlock<LastLamp> LAMP = BLOCKS.registerBlock("last_lamp", LastLamp::new, p -> p.mapColor(MapColor.COLOR_BLACK).strength(-1, 3600000).noLootTable().noOcclusion().lightLevel(s -> s.getValue(LastLamp.LIT) ? 15 : 3).pushReaction(PushReaction.IMMOVEABLE));

    public static final DeferredItem<ShardItem> SHARD = ITEMS.registerItem("void_shard", p -> new ShardItem(p.stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredItem<LastStar> STAR = ITEMS.registerItem("last_star", p -> new LastStar(p.stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredHolder<EntityType<?>, EntityType<TheVoid>> THE_VOID = TYPES.register("the_void", id -> EntityType.Builder.<TheVoid>of(TheVoid::new, MobCategory.MONSTER).sized(5.4F, 11.6F).eyeHeight(10.8F).clientTrackingRange(12).updateInterval(1).fireImmune().noSave()
            .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<Shade>> SHADE = TYPES.register("shade", id -> EntityType.Builder.<Shade>of(Shade::new, MobCategory.MISC).sized(1.8F, 5.6F).clientTrackingRange(12).updateInterval(1).fireImmune().noSave()
            .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<EntityType<?>, EntityType<Husk>> HUSK = TYPES.register("husk", id -> EntityType.Builder.<Husk>of(Husk::new, MobCategory.MISC).sized(5.4F, 4).clientTrackingRange(12).updateInterval(4).fireImmune().noSave()
            .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<Crawler>> CRAWLER = TYPES.register("crawler", id -> EntityType.Builder.<Crawler>of(Crawler::new, MobCategory.MONSTER).sized(1.3F, 0.95F).eyeHeight(0.6F).clientTrackingRange(8).updateInterval(2).fireImmune().noSave()
            .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    static {
        TABS.register("void", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + DragonVoid.ID)).icon(() -> STAR.get().getDefaultInstance()).displayItems((_, out) -> {
            out.accept(SHARD.get());
            out.accept(STAR.get());
        }).build());
    }

    private Content() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, id -> SoundEvent.createVariableRangeEvent(id));
    }

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        SOUNDS.register(bus);
        ATTACHMENTS.register(bus);
        TABS.register(bus);
        bus.addListener(EntityAttributeCreationEvent.class, event -> {
            event.put(THE_VOID.get(), TheVoid.attributes().build());
            event.put(SHADE.get(), Shade.attributes().build());
            event.put(HUSK.get(), Husk.attributes().build());
            event.put(CRAWLER.get(), Crawler.attributes().build());
        });
    }
}
