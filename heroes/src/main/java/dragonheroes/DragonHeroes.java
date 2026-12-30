package dragonheroes;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/** Lineages that can be seen on the body, vocations, attributes and runes: who the player is. */
@Mod(DragonHeroes.ID)
public final class DragonHeroes {
    public static final String ID = "dragon_heroes";

    public DragonHeroes(IEventBus bus, ModContainer container) {
        Content.register(bus);
        // the game keeps these for the server; the sheet shows them with weapon, skills and everything
        bus.addListener(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent.class, _ -> {
            net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE.value().setSyncable(true);
            net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE.value().setSyncable(true);
        });
        container.registerConfig(ModConfig.Type.LOCAL, Config.SPEC);
        if (Fx.OLYMPUS) OlympusLink.look();
        if (ModList.get().isLoaded("dragon_skills")) SkillLink.register();
        if (ModList.get().isLoaded("dragon_grimoires")) GrimoireLink.register();
        if (ModList.get().isLoaded("dragon_dungeons")) DungeonLink.register();
        if (ModList.get().isLoaded("dragon_packs")) PackLink.register();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
