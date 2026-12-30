package dragonrealms.people;

import dragonheroes.Chimes;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One theft, from the moment when somebody makes up their mind until they are safe, or in the hands of somebody. */
final class Heist {
    private enum Step {GO, TAKE, FLEE, CAUGHT}

    private static final double SAFE = 34;

    private final Citizen thief;
    /** whose things they are: a player, or one of the neighbours */
    @Nullable
    private final ServerPlayer mark;
    @Nullable
    private final Citizen owner;
    private final Vec3 place;
    /** the chest, if it is one */
    @Nullable
    private final BlockPos box;
    private Step step = Step.GO;
    private int since, next, tries, watched;
    private ItemStack loot = ItemStack.EMPTY;
    /** a player has seen it happen */
    private boolean seen;

    private Heist(Citizen thief, @Nullable ServerPlayer mark, @Nullable Citizen owner, Vec3 place, @Nullable BlockPos box) {
        this.thief = thief;
        this.mark = mark;
        this.owner = owner;
        this.place = place;
        this.box = box;
        this.since = thief.tickCount;
    }

    /** Looks for something worth the risk, now. Null if there is nothing. */
    @Nullable
    static Heist plan(ServerLevel level, Citizen thief) {
        var dice = thief.getRandom();
        if (PeopleConfig.THIEVES.get() && dice.nextInt(3) > 0) for (ServerPlayer player : level.players()) {
            if (player.isCreative() && !Town.TRIES || player.isSpectator() || !player.isAlive() || player.distanceToSqr(thief) > 45 * 45 || !Thieves.robs(player) || purse(player).isEmpty()) continue;
            return new Heist(thief, player, null, player.position(), null);
        }
        Town town = thief.town;
        if (town == null) return null;
        Citizen owner = town.nearest(thief, 60, c -> c.fair() && !c.job().fights && c.job() != Job.BEGGAR && c.isSleeping());
        if (owner == null) owner = town.nearest(thief, 60, c -> c.fair() && c.job() == Job.MERCHANT && c.awake());
        if (owner == null) return null;
        BlockPos box = null;
        for (BlockPos p : BlockPos.betweenClosed(owner.home.offset(-5, -1, -5), owner.home.offset(5, 2, 5))) {
            BlockState state = level.isLoaded(p) ? level.getBlockState(p) : null;
            if (state != null && (state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock)) {
                box = p.immutable();
                break;
            }
        }
        BlockPos to = Room.start(level, owner.isSleeping() || box == null ? owner.blockPosition() : box);
        return to == null ? null : new Heist(thief, null, owner, Vec3.atBottomCenterOf(to), owner.isSleeping() ? null : box);
    }

    /** Runs with what is not theirs. */
    boolean flees() {
        return this.step == Step.FLEE;
    }

    /** Is at it right now, or still running. */
    boolean guilty() {
        return this.step == Step.TAKE || this.step == Step.FLEE;
    }

    @Nullable
    ServerPlayer mark() {
        return this.mark;
    }

    private void to(Step step) {
        this.step = step;
        this.since = this.thief.tickCount;
        this.next = 0;
    }

    /** @return whether it goes on */
    boolean tick(ServerLevel level) {
        Citizen w = this.thief;
        int t = w.tickCount - this.since;
        w.routine.doors(level);
        if (this.mark != null && (this.mark.isRemoved() || !this.mark.isAlive() || this.mark.level() != level)) return this.over();
        return switch (this.step) {
            case GO -> this.go(level, t);
            case TAKE -> this.take(level, t);
            case FLEE -> this.flee(level, t);
            case CAUGHT -> {
                w.getNavigation().stop();
                w.act(Act.HANDS_UP);
                if (this.mark != null) w.getLookControl().setLookAt(this.mark, 30, 30);
                yield t < 160 || w.visitor != null || this.over();
            }
        };
    }

    private boolean over() {
        this.thief.act(Act.IDLE);
        this.thief.getNavigation().stop();
        return false;
    }

    // ---- getting there

    private static boolean looks(ServerPlayer player, LivingEntity at, double wide) {
        Vec3 way = at.getEyePosition().subtract(player.getEyePosition());
        return way.normalize().dot(player.getLookAngle()) > wide && player.hasLineOfSight(at);
    }

    private boolean go(ServerLevel level, int t) {
        Citizen w = this.thief;
        if (t > 1200) return this.over();
        if (this.mark == null) {
            double far = w.position().distanceToSqr(this.place);
            if (far < 4.5) {
                this.to(Step.TAKE);
                return true;
            }
            if (w.getNavigation().isDone()) {
                if (++this.tries > 6) return this.over();
                w.getNavigation().moveTo(this.place.x, this.place.y, this.place.z, 0, 0.9);
            }
            w.act(far < 60 ? Act.SNEAK : Act.IDLE);
            return true;
        }
        ServerPlayer p = this.mark;
        double far = w.distanceToSqr(p);
        if (far > 60 * 60) return this.over();
        boolean watched = far < 144 && looks(p, w, 0.55);
        if (watched) this.watched++;
        else if (this.watched > 0 && t % 3 == 0) this.watched--;
        // eyes on them: looks at the sky, whistles, and thinks better of it after a while
        if (this.watched > 30) {
            w.getNavigation().stop();
            w.act(this.watched % 80 < 40 ? Act.IDLE : Act.LOOK);
            if (this.watched > 160) return this.over();
            return true;
        }
        if (far < 3.2 && !watched) {
            this.to(Step.TAKE);
            return true;
        }
        if (w.tickCount >= this.next) {
            this.next = w.tickCount + 10;
            // round to the back, never past the eyes
            Vec3 back = far < 100 ? p.position().subtract(Vec3.directionFromRotation(0, p.getYRot()).scale(1.1)) : p.position();
            w.getNavigation().moveTo(back.x, back.y, back.z, 0, far > 200 ? 1.05 : p.isSprinting() ? 1.3 : 0.92);
        }
        w.act(far < 49 && !watched ? Act.SNEAK : Act.IDLE);
        return true;
    }

    // ---- the hand in the bag

    /** What they would take from a player: a purse, or a handful of something common. Never what is worn, held, named, enchanted or in the bar at hand. */
    static ItemStack purse(ServerPlayer player) {
        Inventory all = player.getInventory();
        int emeralds = all.countItem(Items.EMERALD);
        if (emeralds >= 4) return new ItemStack(Items.EMERALD, Math.min(14, Math.max(2, emeralds / 5)));
        ItemStack best = ItemStack.EMPTY;
        float most = 0;
        for (int i = 9; i < Inventory.INVENTORY_SIZE; i++) {
            ItemStack s = all.getItem(i);
            if (s.isEmpty() || !s.isStackable() || s.isEnchanted() || s.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) || s.getRarity() != net.minecraft.world.item.Rarity.COMMON) continue;
            ItemStack some = s.copyWithCount(Math.min(s.getCount(), Math.max(1, Math.min(8, s.getCount() / 2))));
            float worth = dragonrealms.crime.Worth.of(some);
            if (worth > most && worth < 30) {
                most = worth;
                best = some;
            }
        }
        return most < 0.6F ? ItemStack.EMPTY : best;
    }

    private boolean take(ServerLevel level, int t) {
        Citizen w = this.thief;
        if (this.mark != null) {
            if (w.distanceToSqr(this.mark) > 6) {
                this.to(Step.GO);
                return true;
            }
            w.act(Act.PICK_UP);
            w.setYBodyRot(w.yawTo(this.mark.position()));
            if (t < 8) return true;
            ItemStack wanted = purse(this.mark);
            if (wanted.isEmpty()) return this.over();
            this.mark.getInventory().clearOrCountMatchingItems(s -> ItemStack.isSameItemSameComponents(s, wanted), false, wanted.getCount(), this.mark.inventoryMenu.getCraftSlots());
            this.loot = wanted;
            Thieves.took(level, w, wanted, this.mark, null);
            Chimes.tell(this.mark, Chimes.CUT_PURSE);
            this.mark.sendOverlayMessage(Component.translatable("thief.dragon_realms.robbed", wanted.getCount(), wanted.getHoverName()).withColor(0xFF8A70));
            Thieves.mark(this.mark, w, 700);
            this.to(Step.FLEE);
            return true;
        }
        w.getNavigation().stop();
        Vec3 look = this.box != null ? Vec3.atCenterOf(this.box) : this.owner != null ? this.owner.position() : this.place;
        w.setYBodyRot(w.yawTo(look));
        w.getLookControl().setLookAt(look.x, look.y, look.z, 30, 40);
        w.act(Act.PICK_UP);
        if (t == 6 && this.box != null) this.lid(level, true);
        if (t % 10 == 0) this.witnessed(level);
        if (t < 50) return true;
        if (this.box != null) this.lid(level, false);
        this.loot = Thieves.lift(level, w, this.owner);
        if (this.loot.isEmpty()) return this.over();
        Thieves.took(level, w, this.loot, null, this.owner);
        level.playSound(null, w, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F, 0.8F);
        if (this.seen) this.to(Step.FLEE);
        else return this.over();
        return true;
    }

    /** The lid of a chest for all to see. */
    private void lid(ServerLevel level, boolean open) {
        BlockState state = level.getBlockState(this.box);
        if (state.getBlock() instanceof ChestBlock) level.blockEvent(this.box, state.getBlock(), 1, open ? 1 : 0);
        else if (state.getBlock() instanceof BarrelBlock) level.setBlock(this.box, state.setValue(BarrelBlock.OPEN, open), 3);
        level.playSound(null, this.box, open ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.35F, 1.1F);
    }

    /** Players who have it before their eyes know from now on; guards do something about it. */
    private void witnessed(ServerLevel level) {
        Citizen w = this.thief;
        for (ServerPlayer p : level.players()) if (p.distanceToSqr(w) < 20 * 20 && !p.isSpectator() && looks(p, w, 0.75) && Thieves.catches(p, w, 3)) {
            this.seen = true;
            p.sendOverlayMessage(Component.translatable("thief.dragon_realms.seen", w.getDisplayName()).withColor(0xFFC860));
            Chimes.tell(p, Chimes.READY);
            Thieves.mark(p, w, 300);
        }
        Citizen guard = w.town == null ? null : w.town.nearest(w, 24, c -> c.job().fights && c.awake() && c.sees(w));
        if (guard != null) {
            this.seen = true;
            Thieves.arrest(level, w, guard);
        }
    }

    // ---- away

    private boolean flee(ServerLevel level, int t) {
        Citizen w = this.thief;
        LivingEntity from = this.mark != null ? this.mark : level.getNearestPlayer(w, 30);
        if (t > 700 || from == null && t > 100 || from != null && w.distanceToSqr(from) > SAFE * SAFE && t > 200) {
            if (this.mark != null && this.step == Step.FLEE) this.mark.sendOverlayMessage(Component.translatable("thief.dragon_realms.gone", w.getDisplayName()).withColor(0xC8D8E8));
            return this.over();
        }
        w.act(Act.IDLE);
        if (t % 20 == 10) {
            Citizen guard = w.town == null ? null : w.town.nearest(w, 22, c -> c.job().fights && c.awake() && !c.fight.on() && c.sees(w));
            if (guard != null) Thieves.arrest(level, w, guard);
        }
        if (w.getNavigation().isDone() || w.tickCount >= this.next) {
            this.next = w.tickCount + 40;
            Vec3 away = from == null ? null : DefaultRandomPos.getPosAway(w, 18, 6, from.position());
            if (away == null) away = Vec3.atBottomCenterOf(w.home);
            w.getNavigation().moveTo(away.x, away.y, away.z, 1, 1.42);
        }
        return true;
    }

    /** The victim gets back what was taken a moment ago, once. */
    void restore(ServerPlayer to) {
        if (to != this.mark || this.loot.isEmpty()) return;
        ItemStack back = this.loot;
        this.loot = ItemStack.EMPTY;
        Thieves.giveBack(to.level(), this.thief, back, to);
    }

    /** A hand on the shoulder, or a blow: there is no more running. */
    void caught() {
        this.to(Step.CAUGHT);
        this.thief.getNavigation().stop();
        this.thief.act(Act.HANDS_UP);
        this.thief.hold(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }
}
