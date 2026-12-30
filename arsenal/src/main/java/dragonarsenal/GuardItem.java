package dragonarsenal;

import dragongrimoires.ModContent;
import dragongrimoires.School;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.List;
import java.util.Optional;

/** What it does when it stops a blow is in {@link Blows}. */
public class GuardItem extends ShieldItem {
    public final Guard guard;

    public GuardItem(Properties properties, Guard guard) {
        super(properties.attributes(attributes(guard)));
        this.guard = guard;
    }

    /** a shield of the game is called after its colour; ours have one name */
    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(this.getDescriptionId());
    }

    static BlocksAttacks blocks(Guard guard, HolderLookup.Provider context) {
        return new BlocksAttacks(guard.kind().delay, guard.kind().stunned, List.of(new BlocksAttacks.DamageReduction(guard.kind().angle, Optional.empty(), 0, 1)), new BlocksAttacks.ItemDamageFunction(3, 1, 1),
                Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)), Optional.of(SoundEvents.SHIELD_BLOCK), Optional.of(SoundEvents.SHIELD_BREAK));
    }

    private static ItemAttributeModifiers attributes(Guard guard) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        EquipmentSlotGroup slot = EquipmentSlotGroup.OFFHAND;
        var id = DragonArsenal.id("guard");
        Guard.Grade grade = guard.grade();
        switch (guard.kind()) {
            case TOWER -> {
                builder.add(Attributes.ARMOR, new AttributeModifier(id, grade.armor, AttributeModifier.Operation.ADD_VALUE), slot);
                builder.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, grade.firm, AttributeModifier.Operation.ADD_VALUE), slot);
                builder.add(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, Guard.BURDEN, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
            }
            case BUCKLER -> {
                builder.add(Attributes.ATTACK_SPEED, new AttributeModifier(id, grade.haste, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
                builder.add(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, grade.pace, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
            }
            case WARD -> {
                builder.add(ModContent.MAX_MANA, new AttributeModifier(id, grade.mana, AttributeModifier.Operation.ADD_VALUE), slot);
                builder.add(ModContent.MANA_REGEN, new AttributeModifier(id, grade.flow, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
                if (guard.element() != null) for (School school : School.values())
                    if (school.id.equals(guard.element().id())) builder.add(school.power(), new AttributeModifier(id, grade.power, AttributeModifier.Operation.ADD_VALUE), slot);
            }
        }
        return builder.build();
    }
}
