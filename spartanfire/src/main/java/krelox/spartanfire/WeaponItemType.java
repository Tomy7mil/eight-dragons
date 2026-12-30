package krelox.spartanfire;

import java.util.Locale;
import net.minecraft.world.item.Item;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;
import org.xiyu.spartanweaponryunofficial.util.WeaponFactory;
import org.xiyu.spartanweaponryunofficial.util.WeaponFactory.WeaponFunction;

/**
 * Every Spartan Weaponry weapon type. SpartanWeaponryAPI.createX() builds items without an id, which 26.x rejects,
 * so the factories are called directly with the properties NeoForge prepared for the registered name.
 */
public enum WeaponItemType {
    DAGGER(WeaponFactory.DAGGER),
    PARRYING_DAGGER(WeaponFactory.PARRYING_DAGGER),
    LONGSWORD(WeaponFactory.LONGSWORD),
    KATANA(WeaponFactory.KATANA),
    SABER(WeaponFactory.SABER),
    RAPIER(WeaponFactory.RAPIER),
    GREATSWORD(WeaponFactory.GREATSWORD),
    BATTLE_HAMMER(WeaponFactory.BATTLE_HAMMER),
    WARHAMMER(WeaponFactory.WARHAMMER),
    SPEAR(WeaponFactory.SPEAR),
    HALBERD(WeaponFactory.HALBERD),
    PIKE(WeaponFactory.PIKE),
    LANCE(WeaponFactory.LANCE),
    LONGBOW(WeaponFactory.LONGBOW),
    HEAVY_CROSSBOW(WeaponFactory.HEAVY_CROSSBOW),
    THROWING_KNIFE(WeaponFactory.THROWING_KNIFE),
    TOMAHAWK(WeaponFactory.TOMAHAWK),
    JAVELIN(WeaponFactory.JAVELIN),
    BOOMERANG(WeaponFactory.BOOMERANG),
    BATTLEAXE(WeaponFactory.BATTLEAXE),
    FLANGED_MACE(WeaponFactory.FLANGED_MACE),
    GLAIVE(WeaponFactory.GLAIVE),
    QUARTERSTAFF(WeaponFactory.QUARTERSTAFF),
    SCYTHE(WeaponFactory.SCYTHE);

    private final WeaponFunction<? extends Item> factory;

    WeaponItemType(WeaponFunction<? extends Item> factory) {
        this.factory = factory;
    }

    public Item create(WeaponMaterial material, Item.Properties properties) {
        return this.factory.create(material, properties);
    }

    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
