package dragonrelics.altar;

import dragonrelics.Affix;
import dragonrelics.Config;
import dragonrelics.DragonRelics;
import dragonrelics.ModContent;
import dragonrelics.Relic;
import dragonrelics.RelicItem;
import dragonrelics.Tier;
import dragonrelics.effect.Power;
import dragonrelics.gear.Gear;
import dragonrelics.network.FxKind;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Upgrades relics, rolls their bonuses again and breaks them into dust. */
public class AltarMenu extends AbstractContainerMenu {
    public static final int RELIC = 0, DUST = 1, OFFERING = 2, SLOTS = 3;
    public static final int UPGRADE = 0, REROLL = 1, BREAK = 2;
    /** experience levels to reach each level of a relic, and to roll the bonuses again */
    private static final int[] LEVELS = {0, 0, 3, 6, 10, 15};
    public static final int REROLL_LEVELS = 2;

    private final Container container;

    public AltarMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SLOTS));
    }

    public AltarMenu(int id, Inventory inventory, Container container) {
        super(ModContent.ALTAR_MENU.get(), id);
        this.container = container;
        this.addSlot(new Slot(container, RELIC, 44, 45, Slot.Section.CONTAINER) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof RelicItem || Gear.flags(stack) != 0;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        this.addSlot(new Slot(container, DUST, 17, 90, Slot.Section.CONTAINER) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModContent.DUST);
            }
        });
        this.addSlot(new Slot(container, OFFERING, 71, 90, Slot.Section.CONTAINER) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isOffering(stack);
            }
        });
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) this.addSlot(new Slot(inventory, column + row * 9 + 9, 30 + column * 18, 127 + row * 18, Slot.Section.INVENTORY));
        for (int column = 0; column < 9; column++) this.addSlot(new Slot(inventory, column, 30 + column * 18, 185, Slot.Section.HOTBAR));
    }

    /** What has to be offered to reach a level. */
    public static TagKey<Item> offering(int level) {
        return TagKey.create(Registries.ITEM, DragonRelics.id("altar/level_" + level));
    }

    private static boolean isOffering(ItemStack stack) {
        for (int level = 2; level <= Relic.MAX_LEVEL; level++) if (stack.is(offering(level))) return true;
        return false;
    }

    public static int levels(int level) {
        return LEVELS[level];
    }

    public static int upgradeCost(Relic relic, int level) {
        return (int) Math.ceil(relic.tier.upgradeCost(level) * Config.UPGRADE_COST.get());
    }

    public static int rerollCost(Relic relic) {
        return (int) Math.ceil(relic.tier.rerollCost() * Config.UPGRADE_COST.get());
    }

    public ItemStack relic() {
        return this.container.getItem(RELIC);
    }

    /** What lies on the altar and what the player carries: the great steps take more than one stack. */
    public int dust(Player player) {
        int count = this.container.getItem(DUST).getCount();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (player.getInventory().getItem(i).is(ModContent.DUST)) count += player.getInventory().getItem(i).getCount();
        return count;
    }

    private void payDust(Player player, int amount) {
        amount -= this.container.removeItem(DUST, Math.min(amount, this.container.getItem(DUST).getCount())).getCount();
        for (int i = 0; i < player.getInventory().getContainerSize() && amount > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.is(ModContent.DUST)) continue;
            int take = Math.min(amount, stack.getCount());
            stack.shrink(take);
            amount -= take;
        }
    }

    /** Whether the player has all it takes; the screen asks the same. */
    public boolean can(Player player, int action) {
        ItemStack stack = this.relic();
        boolean free = player.isCreative();
        if (Gear.flags(stack) != 0) {
            Tier next = Gear.next(stack);
            return switch (action) {
                case UPGRADE -> next != null && this.dust(player) >= Gear.dust(next) && (Gear.offering(next) == 0 || this.container.getItem(OFFERING).is(offering(Gear.offering(next)))) && (free || player.experienceLevel >= Gear.levels(next));
                case REROLL -> Gear.of(stack) != null && this.dust(player) >= Gear.rerollDust(Gear.of(stack)) && (free || player.experienceLevel >= REROLL_LEVELS);
                case BREAK -> Gear.of(stack) != null;
                default -> false;
            };
        }
        if (!(stack.getItem() instanceof RelicItem item)) return false;
        int level = RelicItem.level(stack);
        return switch (action) {
            case UPGRADE -> level < Relic.MAX_LEVEL && this.dust(player) >= upgradeCost(item.relic, level) && this.container.getItem(OFFERING).is(offering(level + 1)) && (free || player.experienceLevel >= levels(level + 1));
            case REROLL -> this.dust(player) >= rerollCost(item.relic) && (free || player.experienceLevel >= REROLL_LEVELS);
            case BREAK -> true;
            default -> false;
        };
    }

    @Override
    public boolean clickMenuButton(Player player, int action) {
        if (!this.can(player, action)) return false;
        if (!(player.level() instanceof ServerLevel level)) return true;
        ItemStack stack = this.relic();
        if (!(stack.getItem() instanceof RelicItem item)) {
            this.gear(level, player, stack, action);
            return true;
        }
        Relic relic = item.relic;
        int now = RelicItem.level(stack);
        if (action == UPGRADE) {
            this.payDust(player, upgradeCost(relic, now));
            this.container.removeItem(OFFERING, 1);
            if (!player.isCreative()) player.giveExperienceLevels(-levels(now + 1));
            stack = stack.copy();
            stack.set(ModContent.LEVEL, now + 1);
            if (!stack.has(ModContent.AFFIXES)) stack.set(ModContent.AFFIXES, Affix.roll(relic, level.getRandom()));
            this.container.setItem(RELIC, stack);
            if (player instanceof net.minecraft.server.level.ServerPlayer server) dragonrelics.Goals.upgraded(server, now + 1);
        } else if (action == REROLL) {
            this.payDust(player, rerollCost(relic));
            if (!player.isCreative()) player.giveExperienceLevels(-REROLL_LEVELS);
            stack = stack.copy();
            stack.set(ModContent.AFFIXES, Affix.roll(relic, level.getRandom()));
            this.container.setItem(RELIC, stack);
        } else {
            this.container.setItem(RELIC, ItemStack.EMPTY);
            this.giveDust(player, RelicItem.salvage(stack, relic.tier));
        }
        this.container.setChanged();
        this.show(level, player, relic.tier, action);
        return true;
    }

    /** Weapons, armour and tools: a better temper, other veins, or dust. */
    private void gear(ServerLevel level, Player player, ItemStack stack, int action) {
        Tier tier = action == UPGRADE ? Gear.next(stack) : Gear.of(stack).tier();
        if (action == UPGRADE) {
            this.payDust(player, Gear.dust(tier));
            if (Gear.offering(tier) > 0) this.container.removeItem(OFFERING, 1);
            if (!player.isCreative()) player.giveExperienceLevels(-Gear.levels(tier));
            this.container.setItem(RELIC, Gear.lift(stack, level.getRandom()));
            if (player instanceof net.minecraft.server.level.ServerPlayer server) dragonrelics.Goals.tempered(server, tier);
        } else if (action == REROLL) {
            this.payDust(player, Gear.rerollDust(Gear.of(stack)));
            if (!player.isCreative()) player.giveExperienceLevels(-REROLL_LEVELS);
            this.container.setItem(RELIC, Gear.again(stack, level.getRandom()));
        } else {
            int dust = Gear.salvage(Gear.of(stack));
            this.container.setItem(RELIC, ItemStack.EMPTY);
            this.giveDust(player, dust);
        }
        this.container.setChanged();
        this.show(level, player, tier, action);
    }

    /** Into the slot of the altar as far as it fits, the rest to the player. */
    private void giveDust(Player player, int amount) {
        ItemStack here = this.container.getItem(DUST);
        int fits = here.isEmpty() ? Math.min(64, amount) : Math.min(64 - here.getCount(), amount);
        if (fits > 0) this.container.setItem(DUST, new ItemStack(ModContent.DUST.get(), here.getCount() + fits));
        for (int left = amount - fits; left > 0; left -= 64) player.getInventory().placeItemBackInInventory(new ItemStack(ModContent.DUST.get(), Math.min(64, left)), Prediction.SERVER_ONLY);
    }

    private void show(ServerLevel level, Player player, Tier tier, int action) {
        if (!(this.container instanceof AltarBlockEntity altar)) return;
        Vec3 at = Vec3.atCenterOf(altar.getBlockPos()).add(0, 0.95, 0);
        int color = action == BREAK ? 0x9C6BFF : tier.color;
        Power.fx(level, FxKind.BURST, color, 0xFFFFFF, null, at, at, action == UPGRADE ? 1.8F : 1.2F, 22, null);
        if (action == UPGRADE) Power.fx(level, FxKind.SHOCKWAVE, color, 0xFFFFFF, null, at.add(0, -1.4, 0), at, 3, 22, null);
        level.playSound(null, altar.getBlockPos(), action == UPGRADE ? SoundEvents.BEACON_POWER_SELECT : action == REROLL ? SoundEvents.ENCHANTMENT_TABLE_USE : Power.breaking(SoundEvents.AMETHYST_CLUSTER), SoundSource.BLOCKS, 1, 1.2F);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (index < SLOTS ? !this.moveItemStackTo(stack, SLOTS, this.slots.size(), true) : !this.moveItemStackTo(stack, 0, SLOTS, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    /** All the bonuses of what lies on the altar. */
    public List<Affix> affixes() {
        return RelicItem.affixes(this.relic());
    }
}
