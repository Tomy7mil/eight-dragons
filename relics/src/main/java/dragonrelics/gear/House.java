package dragonrelics.gear;

import dragonrelics.DragonRelics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import java.util.Locale;

/** Old houses of armourers: pieces of the same one know each other, whatever they are made of. Two of them help a little, four a lot. */
public enum House {
    WOLF(0xB8C4D4), PHOENIX(0xFF8A3C), COLOSSUS(0xD8A860), SHADOW(0x9A7CD8), ARCANE(0x5AA8FF), HARVEST(0x8CD85A);

    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    public final int color;

    House(int color) {
        this.color = color;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("house." + DragonRelics.ID + "." + this.id());
    }

    public Component bonus(int pieces) {
        return Component.translatable("house." + DragonRelics.ID + "." + this.id() + "." + pieces);
    }

    public int worn(LivingEntity entity) {
        int n = 0;
        for (EquipmentSlot slot : SLOTS) if (entity.getItemBySlot(slot).get(Gear.TEMPER) instanceof Temper t && t.house().orElse(null) == this) n++;
        return n;
    }
}
