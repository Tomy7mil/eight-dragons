package dragonlegends;

import dragonlegends.fight.Shard;
import dragonlegends.fight.Show;
import dragonlegends.fight.Sky;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import olympus.rig.Rig;

@Mod(DragonLegends.ID)
public final class DragonLegends {
    public static final String ID = "dragon_legends";
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ID);
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(ID);
    /** the phase and the pose of a legend, for whoever sees it */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Show>> SHOW = ATTACHMENTS.register("show", () -> AttachmentType.builder(() -> Show.CALM).sync(Show.CODEC).build());
    public static final DeferredHolder<EntityType<?>, EntityType<Shard>> SHARD = ENTITIES.registerEntityType("eclipse_shard", Shard::new, MobCategory.MISC, b -> b.sized(1.6F, 2.6F).clientTrackingRange(10).updateInterval(4).fireImmune());

    public DragonLegends(IEventBus bus, ModContainer container) {
        ATTACHMENTS.register(bus);
        ENTITIES.register(bus);
        container.registerConfig(ModConfig.Type.LOCAL, Config.SPEC);
        Rig.home(ID, DragonLegends.class);
        // the phases of the dragon have to be known on both sides before the first dragon is
        Sky.touch();
        // what a common blow of theirs is, so that a great one is felt as such
        var usual = dragonheroes.Giants.usual;
        dragonheroes.Giants.usual = e -> {
            var legend = dragonlegends.fight.Legends.of(e);
            return legend == null ? usual.applyAsDouble(e) : legend.strength();
        };
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
