package org.xiyu.spartanweaponryunofficial.util;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Gives freshly spawned mobs a random Spartan weapon; called from the populateDefaultEquipmentSlots mixins. */
public final class MobWeapons {
    private MobWeapons() {
    }

    public static void tryReplaceMainHand(Mob mob, TagKey<Item> weapons, DifficultyInstance difficulty, boolean disabled, float chanceNormal, float chanceHard) {
        if (disabled || mob.getRandom().nextFloat() <= 1 - (difficulty.isHard() ? chanceHard : chanceNormal)) return;
        List<Item> options = new ArrayList<>();
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(weapons)) options.add(holder.value());
        if (!options.isEmpty()) {
            ItemStack weapon = ItemRandomizer.generate(mob.level(), options);
            mob.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        }
    }
}
