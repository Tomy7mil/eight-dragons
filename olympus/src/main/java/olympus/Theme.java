package olympus;

import com.iafenvoy.iceandfire.element.DragonElement;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import org.jspecify.annotations.Nullable;

/** The colours of an effect and the damage that goes with them. The damage types belong to the elements of Ice and Fire through its tags. */
public enum Theme {
    EARTH(0xC98A48, 0xFFE9BE, DragonElement.EARTH), FIRE(0xFF6A18, 0xFFF0B0, DragonElement.FIRE), VENOM(0x6CC828, 0xEAFFA8, DragonElement.PLANT), WATER(0x2C8CF0, 0xCFFBFF, DragonElement.WATER),
    THUNDER(0x7AA8FF, 0xFFFFFF, DragonElement.LIGHTNING), SOUL(0x3FE0D0, 0xE4FFFA, DragonElement.ICE), WIND(0xA8E0DC, 0xFFFFFF, DragonElement.WIND), GOLD(0xFFC23C, 0xFFF8D8, null), BLOOD(0xE02828, 0xFFC8A8, DragonElement.FIRE),
    TIME(0xE8B04A, 0xFFFBE0, DragonElement.EARTH), WEB(0xB88CF0, 0xF6EEFF, DragonElement.PLANT), FROST(0x6CBCFF, 0xF2FCFF, DragonElement.ICE), VOID(0x9A3CF0, 0xF4D8FF, DragonElement.LIGHTNING),
    /** the fire of Loki, which is a trick, and the wisdom of Odin, which has no element */
    GUILE(0xF0783C, 0xFFEBC0, DragonElement.FIRE), WISDOM(0x8FA8E0, 0xFFF1C2, null),
    /** the weather of Thor: the same lightning as that of Zeus, but nothing Greek is drawn with it */
    STORM(0x86B4F4, 0xFFFDF0, DragonElement.LIGHTNING);

    public final int color, core;
    @Nullable
    public final DragonElement element;
    public final ResourceKey<DamageType> damage;

    /** whether only the gods of the North use it */
    public boolean north() {
        return this == GUILE || this == WISDOM || this == STORM;
    }

    Theme(int color, int core, @Nullable DragonElement element) {
        this.color = color;
        this.core = core;
        this.element = element;
        this.damage = ResourceKey.create(Registries.DAMAGE_TYPE, Olympus.id((element == null ? "divine" : element.id()) + "_wrath"));
    }
}
