package olympus.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ItemLike;
import olympus.Olympus;
import olympus.block.AltarBlockEntity;
import olympus.block.Masonry;
import olympus.boss.BossKind;
import olympus.item.Gift;
import olympus.item.Treasure;
import olympus.mob.Guardian;

import java.util.Map;

/** Who has each thing, and how the altar works. */
@JeiPlugin
public class OlympusJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return Olympus.id("jei");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (Gift gift : Gift.values()) if (gift.boss != null) registration.addIngredientInfo(Treasure.GIFTS.get(gift).get(), text("gift", gift.boss.title(), where(gift.boss)));
        for (BossKind kind : BossKind.values()) {
            registration.addIngredientInfo(Masonry.TROPHIES.get(kind).get(), text("gift", kind.title(), where(kind)));
            registration.addIngredientInfo(Treasure.TOMES.get(kind).get(), text("song", kind.title(), AltarBlockEntity.price(kind)));
        }
        Map<ItemLike, Guardian.Kind> from = Map.of(Treasure.HORN, Guardian.Kind.SATYR, Treasure.SHARD, Guardian.Kind.HOPLITE, Treasure.FEATHER, Guardian.Kind.HARPY, Treasure.ESSENCE, Guardian.Kind.SHADE,
                Treasure.EMBER, Guardian.Kind.EMPUSA, Treasure.CORE, Guardian.Kind.AUTOMATON, Treasure.SILK, Guardian.Kind.SPIDERLING);
        from.forEach((item, kind) -> registration.addIngredientInfo(item, text("material", kind.type.get().getDescription())));
        registration.addIngredientInfo(Treasure.RIME.get(), text("material", Guardian.Kind.HEL_DRAUGR.type.get().getDescription()));
        registration.addIngredientInfo(Treasure.ARM_RING.get(), text("arm_ring", Guardian.Kind.EINHERI.type.get().getDescription()));
        registration.addIngredientInfo(Treasure.EDDA.get(), text("edda"));
        registration.addIngredientInfo(Treasure.OBOL.get(), text("obol"));
        registration.addIngredientInfo(Treasure.FRAGMENT.get(), text("fragment"));
        registration.addIngredientInfo(Treasure.ICHOR.get(), text("ichor"));
        registration.addIngredientInfo(Masonry.ALTAR.get(), text("altar"));
        registration.addIngredientInfo(Masonry.AMPHORA.get(), text("amphora"));
    }

    private static Component where(BossKind kind) {
        return Component.translatable("book.olympus_wrath." + kind.id() + ".where");
    }

    private static Component text(String key, Object... values) {
        return Component.translatable("jei.olympus_wrath." + key, values);
    }
}
