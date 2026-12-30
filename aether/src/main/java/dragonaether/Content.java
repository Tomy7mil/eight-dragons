package dragonaether;

import com.mojang.serialization.Codec;
import dragonaether.block.Ground;
import dragonaether.block.Groves;
import dragonaether.block.Works;
import dragonaether.effect.Colds;
import dragonaether.item.Carried;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Function;
import java.util.function.UnaryOperator;

/** The registers of this mod, its sounds and small things. What is in the ground, the groves and the works is in the classes of those names. */
public final class Content {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DragonAether.ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonAether.ID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, DragonAether.ID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DragonAether.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, DragonAether.ID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, DragonAether.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, DragonAether.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DragonAether.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, DragonAether.ID);

    // ---- sounds
    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL_HUM = sound("portal.hum"), PORTAL_OPEN = sound("portal.open"), PORTAL_CROSS = sound("portal.cross"), LIGHTER = sound("item.ice_lighter"), WHITE_FIRE = sound("block.white_fire"), LIQUID = sound("block.liquid_aether"), LIQUID_POP = sound("block.liquid_aether.pop"),
            AMBIENCE = sound("ambience.aether"), VOICES = sound("ambience.voices"), GUST = sound("ambience.gust"), MUSIC = sound("music.aether"), MUSIC_BOSS = sound("music.solstice"), DISC_SOUND = sound("music_disc.aether"), CHILL = sound("effect.chill"), DAYSTAR = sound("block.daystar"),
            COWLING_TALK = sound("entity.cowling.ambient"), COWLING_ANGRY = sound("entity.cowling.angry"), COWLING_HURT = sound("entity.cowling.hurt"), COWLING_DEATH = sound("entity.cowling.death"), COWLING_ADMIRE = sound("entity.cowling.admiring_item"), COWLING_CHEER = sound("entity.cowling.celebrate"), COWBELL = sound("entity.cowling.bell"),
            AUROCHS_TALK = sound("entity.aurochs.ambient"), AUROCHS_ANGRY = sound("entity.aurochs.angry"), AUROCHS_HURT = sound("entity.aurochs.hurt"), AUROCHS_DEATH = sound("entity.aurochs.death"), BLAZE_BREATH = sound("entity.ice_blaze.ambient"), BLAZE_HURT = sound("entity.ice_blaze.hurt"), BLAZE_DEATH = sound("entity.ice_blaze.death"), BLAZE_SHOOT = sound("entity.ice_blaze.shoot"),
            SLIME_JUMP = sound("entity.ice_slime.jump"), SLIME_HURT = sound("entity.ice_slime.hurt"), RAY_SONG = sound("entity.skyray.ambient"), RAY_HURT = sound("entity.skyray.hurt"), RAY_DEATH = sound("entity.skyray.death"), RAY_WARN = sound("entity.skyray.warn"), STRIDER_TALK = sound("entity.snowstrider.ambient"), STRIDER_HURT = sound("entity.snowstrider.hurt"),
            STRIDER_HAPPY = sound("entity.snowstrider.happy"), SKELETON_TALK = sound("entity.hoar_skeleton.ambient"), SKELETON_HURT = sound("entity.hoar_skeleton.hurt"), SKELETON_DEATH = sound("entity.hoar_skeleton.death"), SOLSTICE_VOICE = sound("entity.solstice.voice"), SOLSTICE_BELL = sound("entity.solstice.bell"), SOLSTICE_TICK = sound("entity.solstice.tick"),
            SOLSTICE_LIGHT = sound("entity.solstice.light"), SOLSTICE_HURT = sound("entity.solstice.hurt"), SOLSTICE_DEATH = sound("entity.solstice.death"), SOLSTICE_CALL = sound("entity.solstice.call");

    // ---- light and snow in the air
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RISING_SNOW = PARTICLES.register("rising_snow", () -> new SimpleParticleType(false)), DAWN_MOTE = PARTICLES.register("dawn_mote", () -> new SimpleParticleType(false)), DUSK_MOTE = PARTICLES.register("dusk_mote", () -> new SimpleParticleType(false)),
            ANIMA = PARTICLES.register("anima", () -> new SimpleParticleType(false)), WHITE_FLAME = PARTICLES.register("white_flame", () -> new SimpleParticleType(false)), COLD_MIST = PARTICLES.register("cold_mist", () -> new SimpleParticleType(true)), WHIRL = PARTICLES.register("whirl", () -> new SimpleParticleType(false));

    // ---- what is remembered of each player
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Traveller>> TRAVELLER = ATTACHMENTS.register("traveller", () -> AttachmentType.builder(() -> Traveller.NONE).serialize(Traveller.CODEC).copyOnDeath().build());

    /** ticks that somebody goes on burning with frost, below zero while it has not taken hold of a player yet; and for everybody who sees them, whether they do. See {@link dragonaether.effect.Frost} */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> FROST = ATTACHMENTS.register("frost", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("ticks")).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> FROSTED = ATTACHMENTS.register("frosted", () -> AttachmentType.builder(() -> false).sync(net.minecraft.network.codec.ByteBufCodecs.BOOL).build());

    static {
        TABS.register("aether", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + DragonAether.ID)).icon(() -> Works.STARSTONE.get().asItem().getDefaultInstance())
                .displayItems(new com.iafenvoy.iceandfire.registry.TabOrder().shelf("(?!.*_spawn_egg).*").of(DragonAether.ID)).withTabsBefore(net.minecraft.resources.Identifier.fromNamespaceAndPath("olympus_wrath", "main")).build());
    }

    private Content() {
    }

    static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, id -> SoundEvent.createVariableRangeEvent(id));
    }

    /** A block with its item. */
    public static <T extends Block> DeferredBlock<T> block(String name, Function<Properties, T> make, UnaryOperator<Properties> how) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, make, how);
        ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    /** A block that nobody carries. */
    public static <T extends Block> DeferredBlock<T> bare(String name, Function<Properties, T> make, UnaryOperator<Properties> how) {
        return BLOCKS.registerBlock(name, make, how);
    }

    public static DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> number(String name) {
        return COMPONENTS.registerComponentType(name, b -> b.persistent(Codec.INT).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));
    }

    static void register(IEventBus bus) {
        Ground.init();
        Groves.init(bus);
        Works.init();
        dragonaether.block.Skulls.init(bus);
        Carried.init();
        Colds.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FLUIDS.register(bus);
        ENTITIES.register(bus);
        COMPONENTS.register(bus);
        Voices.init();
        SOUNDS.register(bus);
        PARTICLES.register(bus);
        ATTACHMENTS.register(bus);
        TABS.register(bus);
    }
}
