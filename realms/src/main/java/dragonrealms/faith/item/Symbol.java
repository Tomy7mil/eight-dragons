package dragonrealms.faith.item;

import dragonrealms.DragonRealms;
import dragonrealms.realm.Faith;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CurioAttributeModifiers;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/** Rosary, inverted pendant or talisman of the old ones: worn at the neck, and put on an altar to be taken in. */
public class Symbol extends Lored implements ICurioItem {
    public final Faith faith;

    public Symbol(Properties properties, Faith faith) {
        super(properties);
        this.faith = faith;
    }

    @Override
    public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
        return true;
    }

    @Override
    public ICurio.SoundInfo getEquipSound(SlotContext context, ItemStack stack) {
        return new ICurio.SoundInfo(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1, 1.2F);
    }

    @Override
    public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
        CurioAttributeModifiers.Builder builder = CurioAttributeModifiers.builder();
        var id = DragonRealms.id("symbol_" + this.faith.id());
        switch (this.faith) {
            case CATHOLIC -> builder.addModifier(Attributes.MAX_HEALTH, new AttributeModifier(id, 4, AttributeModifier.Operation.ADD_VALUE)).addModifier(Attributes.ARMOR, new AttributeModifier(id, 1, AttributeModifier.Operation.ADD_VALUE));
            case SATANIC -> builder.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(id, 0.08, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)).addModifier(Attributes.ATTACK_SPEED, new AttributeModifier(id, 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            case OLD -> builder.addModifier(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, 0.06, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)).addModifier(Attributes.LUCK, new AttributeModifier(id, 1, AttributeModifier.Operation.ADD_VALUE));
        }
        return builder.build();
    }
}
