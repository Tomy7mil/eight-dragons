package olympus.item;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import top.theillusivec4.curios.api.CurioAttributeModifiers;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.function.Consumer;

/** The gifts that are worn. Their powers are in {@link Boons}. */
public class WornItem extends Item implements ICurioItem {
    public final Gift gift;

    public WornItem(Properties properties, Gift gift) {
        super(properties);
        this.gift = gift;
    }

    public static boolean has(LivingEntity who, Gift gift) {
        var inventory = CuriosApi.getCuriosInventoryOrNull(who);
        return inventory != null && inventory.isEquipped(Treasure.GIFTS.get(gift).get());
    }

    @Override
    public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
        return true;
    }

    @Override
    public ICurio.SoundInfo getEquipSound(SlotContext context, ItemStack stack) {
        return new ICurio.SoundInfo(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1, 1);
    }

    @Override
    public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
        CurioAttributeModifiers.Builder builder = CurioAttributeModifiers.builder();
        switch (this.gift) {
            case NEMEAN_PELT -> {
                this.add(builder, Attributes.ARMOR, 5, Operation.ADD_VALUE);
                this.add(builder, Attributes.ARMOR_TOUGHNESS, 2, Operation.ADD_VALUE);
                this.add(builder, Attributes.ATTACK_SPEED, 0.1, Operation.ADD_MULTIPLIED_BASE);
            }
            case GOLDEN_FLEECE -> {
                this.add(builder, Attributes.MAX_HEALTH, 6, Operation.ADD_VALUE);
                this.add(builder, Attributes.LUCK, 1, Operation.ADD_VALUE);
            }
            case HADES_HELM -> this.add(builder, Attributes.ARMOR, 3, Operation.ADD_VALUE);
            case HERMES_SANDALS -> {
                this.add(builder, Attributes.MOVEMENT_SPEED, 0.2, Operation.ADD_MULTIPLIED_BASE);
                this.add(builder, Attributes.STEP_HEIGHT, 0.6, Operation.ADD_VALUE);
            }
            case TYPHON_HEART -> {
                this.add(builder, Attributes.ATTACK_DAMAGE, 0.15, Operation.ADD_MULTIPLIED_BASE);
                this.add(builder, Attributes.MAX_HEALTH, 8, Operation.ADD_VALUE);
            }
            case DRAUPNIR -> {
                this.add(builder, Attributes.LUCK, 2, Operation.ADD_VALUE);
                this.add(builder, Attributes.ARMOR, 2, Operation.ADD_VALUE);
            }
            case LOKI_SHOES -> {
                this.add(builder, Attributes.MOVEMENT_SPEED, 0.12, Operation.ADD_MULTIPLIED_BASE);
                this.add(builder, Attributes.SAFE_FALL_DISTANCE, 5, Operation.ADD_VALUE);
                this.add(builder, Attributes.STEP_HEIGHT, 0.4, Operation.ADD_VALUE);
            }
            default -> {
            }
        }
        return builder.build();
    }

    private void add(CurioAttributeModifiers.Builder builder, Holder<Attribute> attribute, double amount, Operation operation) {
        builder.addModifier(attribute, new AttributeModifier(this.gift.key(), amount, operation));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        Treasure.describe(this.gift, stack, tooltip);
    }
}
