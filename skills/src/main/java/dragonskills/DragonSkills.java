package dragonskills;

import dragonskills.effect.BanquetEffect;
import dragonskills.effect.GrimoireEvents;
import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;

/** A skill tree with nine paths that grows with everything the player does. */
@Mod(DragonSkills.ID)
public final class DragonSkills {
    public static final String ID = "dragon_skills";

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ID);

    /** Level, experience and skills of a player; only that player gets to know them. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SkillData>> DATA = ATTACHMENTS.register("skills",
            () -> AttachmentType.builder(() -> SkillData.EMPTY).serialize(SkillData.CODEC).copyOnDeath().sync((holder, to) -> holder == to, SkillData.STREAM_CODEC).build());
    /** What a player has seen for the first time: lands, places, tastes. Nobody else needs to know. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<String>>> SEEN = ATTACHMENTS.register("seen",
            () -> AttachmentType.<List<String>>builder(() -> List.of()).serialize(Codec.STRING.listOf().fieldOf("seen")).copyOnDeath().build());
    public static final DeferredHolder<MobEffect, BanquetEffect> BANQUET = EFFECTS.register("dragon_banquet", BanquetEffect::new);
    /** An archer after a kill. */
    public static final DeferredHolder<MobEffect, MobEffect> WILD_HUNT = EFFECTS.register("wild_hunt", () -> new MobEffect(net.minecraft.world.effect.MobEffectCategory.BENEFICIAL, 0xF0CC48) {
    });
    /** Who made a piece of gear, if it was a legendary smith. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Component>> FORGED_BY = COMPONENTS.register("forged_by",
            () -> DataComponentType.<Component>builder().persistent(ComponentSerialization.CODEC).networkSynchronized(ComponentSerialization.STREAM_CODEC).build());

    public DragonSkills(IEventBus bus) {
        ATTACHMENTS.register(bus);
        EFFECTS.register(bus);
        COMPONENTS.register(bus);
        if (ModList.get().isLoaded("dragon_grimoires")) GrimoireEvents.register();
    }

    /** One of the soft sounds that all the mods of this world share, which live in Dragon Heroes; an orb without it. */
    public static Holder<SoundEvent> chime(String name) {
        return ModList.get().isLoaded("dragon_heroes") ? Holder.direct(SoundEvent.createVariableRangeEvent(Identifier.parse("dragon_heroes:ui." + name))) : BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.EXPERIENCE_ORB_PICKUP);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
