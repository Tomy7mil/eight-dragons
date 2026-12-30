package org.xiyu.spartanweaponryunofficial.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import org.jetbrains.annotations.NotNull;
import org.xiyu.spartanweaponryunofficial.ModSpartanWeaponry;
import org.xiyu.spartanweaponryunofficial.api.WeaponTraits;
import org.xiyu.spartanweaponryunofficial.api.tags.ModWeaponTraitTags;
import org.xiyu.spartanweaponryunofficial.api.trait.WeaponTrait;

import java.util.concurrent.CompletableFuture;

public class ModWeaponTraitTagsProvider extends TagsProvider<WeaponTrait> {

    public ModWeaponTraitTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registry) {
        super(output, WeaponTraits.REGISTRY_KEY, registry);
    }

    @Override
    public @NotNull String getName() {
        return ModSpartanWeaponry.NAME + " Weapon Trait Tags";
    }

    @Override
    protected void addTags(HolderLookup.@NotNull Provider registry) {
        this.tag(ModWeaponTraitTags.DAGGER).add(WeaponTraits.THROWABLE.key(), WeaponTraits.DAMAGE_BONUS_BACKSTAB.key());
        this.tag(ModWeaponTraitTags.PARRYING_DAGGER).add(WeaponTraits.BLOCK_MELEE.key());
        this.tag(ModWeaponTraitTags.LONGSWORD).add(WeaponTraits.TWO_HANDED_1.key(), WeaponTraits.SWEEP_1.key());
        this.tag(ModWeaponTraitTags.KATANA).add(WeaponTraits.TWO_HANDED_1.key(), WeaponTraits.DAMAGE_BONUS_CHEST.key(), WeaponTraits.SWEEP_1.key());
        this.tag(ModWeaponTraitTags.SABER).add(WeaponTraits.DAMAGE_ABSORB.key(), WeaponTraits.DAMAGE_BONUS_CHEST.key(), WeaponTraits.SWEEP_1.key());
        this.tag(ModWeaponTraitTags.RAPIER).add(WeaponTraits.DAMAGE_ABSORB.key(), WeaponTraits.DAMAGE_BONUS_UNARMORED.key());
        this.tag(ModWeaponTraitTags.GREATSWORD).add(WeaponTraits.TWO_HANDED_2.key(), WeaponTraits.REACH_1.key(), WeaponTraits.SWEEP_3.key());
        this.tag(ModWeaponTraitTags.CLUB).add(WeaponTraits.NAUSEA.key());
        this.tag(ModWeaponTraitTags.CESTUS).add(WeaponTraits.QUICK_STRIKE.key());
        this.tag(ModWeaponTraitTags.BATTLE_HAMMER).add(WeaponTraits.KNOCKBACK.key(), WeaponTraits.NAUSEA.key(), WeaponTraits.HAMMER_SLAM.key());
        this.tag(ModWeaponTraitTags.WARHAMMER).add(WeaponTraits.TWO_HANDED_1.key(), WeaponTraits.ARMOR_PIERCING.key());
        this.tag(ModWeaponTraitTags.SPEAR).add(WeaponTraits.REACH_2.key());
        this.tag(ModWeaponTraitTags.HALBERD).add(WeaponTraits.TWO_HANDED_2.key(), WeaponTraits.REACH_1_5.key(), WeaponTraits.SHIELD_BREACH.key());
        this.tag(ModWeaponTraitTags.PIKE).add(WeaponTraits.TWO_HANDED_1.key(), WeaponTraits.REACH_2_5.key());
        this.tag(ModWeaponTraitTags.LANCE).add(WeaponTraits.REACH_2.key(), WeaponTraits.DAMAGE_BONUS_RIDING.key(), WeaponTraits.SWEEP_1.key());
        this.tag(ModWeaponTraitTags.THROWING_KNIFE).add(WeaponTraits.DAMAGE_BONUS_THROWN_1.key());
        this.tag(ModWeaponTraitTags.TOMAHAWK).add(WeaponTraits.DAMAGE_BONUS_THROWN_1.key());
        this.tag(ModWeaponTraitTags.JAVELIN).add(WeaponTraits.DAMAGE_BONUS_THROWN_2.key());
        this.tag(ModWeaponTraitTags.BOOMERANG);
        this.tag(ModWeaponTraitTags.BATTLEAXE).add(WeaponTraits.TWO_HANDED_1.key(), WeaponTraits.VERSATILE_AXE.key());
        this.tag(ModWeaponTraitTags.FLANGED_MACE).add(WeaponTraits.DAMAGE_BONUS_UNDEAD.key());
        this.tag(ModWeaponTraitTags.GLAIVE).add(WeaponTraits.TWO_HANDED_1.key(), WeaponTraits.REACH_1_5.key(), WeaponTraits.SWEEP_2.key());
        this.tag(ModWeaponTraitTags.QUARTERSTAFF).add(WeaponTraits.TWO_HANDED_1.key(), WeaponTraits.SWEEP_2.key(), WeaponTraits.REACH_1.key());
        this.tag(ModWeaponTraitTags.SCYTHE).add(WeaponTraits.TWO_HANDED_1.key(), WeaponTraits.DAMAGE_BONUS_HEAD.key(), WeaponTraits.DECAPITATE.key(), WeaponTraits.REACH_1.key());

        this.tag(ModWeaponTraitTags.WOOD);
        this.tag(ModWeaponTraitTags.STONE);
        this.tag(ModWeaponTraitTags.LEATHER);
        this.tag(ModWeaponTraitTags.COPPER);
        this.tag(ModWeaponTraitTags.IRON);
        this.tag(ModWeaponTraitTags.GOLD);
        this.tag(ModWeaponTraitTags.DIAMOND);
        this.tag(ModWeaponTraitTags.NETHERITE).add(WeaponTraits.FIREPROOF.key());

        this.tag(ModWeaponTraitTags.TIN);
        this.tag(ModWeaponTraitTags.BRONZE);
        this.tag(ModWeaponTraitTags.STEEL);
        this.tag(ModWeaponTraitTags.SILVER).add(WeaponTraits.DAMAGE_BONUS_UNDEAD.key());
        this.tag(ModWeaponTraitTags.LEAD).add(WeaponTraits.HEAVY_2.key());
        this.tag(ModWeaponTraitTags.ELECTRUM);
        this.tag(ModWeaponTraitTags.NICKEL);
        this.tag(ModWeaponTraitTags.INVAR);
        this.tag(ModWeaponTraitTags.CONSTANTAN);
        this.tag(ModWeaponTraitTags.PLATINUM);
        this.tag(ModWeaponTraitTags.ALUMINUM).add(WeaponTraits.LIGHTWEIGHT_2.key());
    }

}
