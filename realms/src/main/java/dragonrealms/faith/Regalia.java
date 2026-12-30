package dragonrealms.faith;

import dragonrealms.faith.item.Garment;
import dragonrealms.realm.Faith;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.ArmorType;

/** What the clergy wears. The garments are armour with a model of their own, so any renderer that draws humanoid armour shows them. */
public final class Regalia {
    private Regalia() {
    }

    /** Dresses a priest, a cultist or a druid: head, robe and what they hold. Nothing of it is dropped. */
    public static void dress(Mob who, Faith faith) {
        put(who, EquipmentSlot.HEAD, piece(faith, ArmorType.HELMET));
        put(who, EquipmentSlot.CHEST, piece(faith, ArmorType.CHESTPLATE));
        put(who, EquipmentSlot.MAINHAND, book(faith));
    }

    private static void put(Mob who, EquipmentSlot slot, ItemStack stack) {
        who.setItemSlot(slot, stack);
        who.setDropChance(slot, 0);
    }

    /** @param type the head or the chest: that is all there is of a robe */
    public static ItemStack piece(Faith faith, ArmorType type) {
        Garment.Suit suit = faith == Faith.CATHOLIC ? Garment.Suit.PRIEST : faith == Faith.SATANIC ? Garment.Suit.CULTIST : Garment.Suit.DRUID;
        return type == ArmorType.HELMET || type == ArmorType.CHESTPLATE ? new ItemStack(FaithContent.GARMENTS.get(suit).get(type).get()) : ItemStack.EMPTY;
    }

    public static ItemStack book(Faith faith) {
        return new ItemStack(FaithContent.BOOKS.get(faith).get());
    }

    /** Whole armour of the soldiers of a faith, for guards or for chests. The old faith has none. */
    public static ItemStack plate(Faith faith, ArmorType type) {
        return faith == Faith.OLD ? new ItemStack(Items.AIR) : new ItemStack(FaithContent.GARMENTS.get(faith == Faith.CATHOLIC ? Garment.Suit.TEMPLAR : Garment.Suit.INFERNAL).get(type).get());
    }
}
