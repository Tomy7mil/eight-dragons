package dragonrealms.bond;

import dragonrealms.people.Citizen;
import dragonrealms.people.Trait;
import dragonrealms.saga.Outfit;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/** Looks after the others as good company does: what the player is short of flies over, what has just been achieved is noticed, and what is thrown over is caught. */
public final class Care {
    /** What is remembered of a player from one look to the next. */
    private static final class Know {
        int armour = -1, food = 20, level = -1;
        float health = -1, fell;
        ItemStack weapon = ItemStack.EMPTY;
        final Map<String, Long> done = new HashMap<>();
        int built, builtSince;
    }

    private static final Map<UUID, Know> ALL = new HashMap<>();

    private Care() {
    }

    static void clear() {
        ALL.clear();
    }

    static void gone(ServerPlayer player) {
        ALL.remove(player.getUUID());
    }

    private static Know know(ServerPlayer p) {
        return ALL.computeIfAbsent(p.getUUID(), _ -> new Know());
    }

    /** Whether it is time for that again. */
    private static boolean due(ServerPlayer p, String what, int again) {
        long now = p.level().getGameTime();
        Long until = know(p).done.get(what);
        if (until != null && until > now && until < now + 200000) return false;
        know(p).done.put(what, now + again);
        return true;
    }

    private static boolean ready(ServerPlayer p, String what) {
        long now = p.level().getGameTime();
        Long until = know(p).done.get(what);
        return until == null || until <= now || until > now + 200000;
    }

    private static int find(Companion c, Predicate<ItemStack> what) {
        var pack = c.bond().pack;
        for (int i = 0; i < pack.getContainerSize(); i++) if (!pack.getItem(i).isEmpty() && what.test(pack.getItem(i))) return i;
        return -1;
    }

    private static final java.util.Set<net.minecraft.world.item.Item> RAW = java.util.Set.of(Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, Items.RABBIT, Items.COD, Items.SALMON, Items.POTATO);

    static boolean raw(ItemStack s) {
        return RAW.contains(s.getItem());
    }

    static boolean food(ItemStack s) {
        return s.has(DataComponents.FOOD) && !Chores.awful(s) && !raw(s);
    }

    private static boolean has(ServerPlayer p, Predicate<ItemStack> what) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (!p.getInventory().getItem(i).isEmpty() && what.test(p.getInventory().getItem(i))) return true;
        return false;
    }

    // ---- now and then

    /** Every two seconds for every player. */
    static void tick(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || dragonrealms.date.Dates.in(p) != null) return;
        List<Companion> mates = Band.near(p, 14);
        if (mates.isEmpty()) return;
        mates = mates.stream().filter(c -> !c.battle.on() && c.awake() && c.drive == null && c.bond() != null).toList();
        Know k = know(p);
        notices(p, k, mates);
        if (mates.isEmpty() || p.isCreative()) return;
        ServerLevel level = p.level();
        if (p.getFoodData().getFoodLevel() <= 9 && ready(p, "food") && !has(p, s -> s.has(DataComponents.FOOD) && !Chores.awful(s))) {
            for (Companion c : mates) {
                int i = find(c, Care::food);
                if (i < 0) continue;
                due(p, "food", 6000);
                toss(c, p, c.bond().pack.getItem(i).split(3), "give.food");
                return;
            }
            due(p, "food", 3000);
            Quips.say(mates.getFirst(), p, "give.food.none", 6000);
            return;
        }
        boolean bow = p.getMainHandItem().getItem() instanceof BowItem || p.getMainHandItem().getItem() instanceof CrossbowItem;
        if (bow && ready(p, "arrows") && !has(p, s -> s.getItem() instanceof ArrowItem)) for (Companion c : mates) {
            int i = find(c, s -> s.is(Items.ARROW));
            if (i < 0) continue;
            due(p, "arrows", 4800);
            toss(c, p, c.bond().pack.getItem(i).split(16), "give.arrows");
            return;
        }
        if (ready(p, "torches") && level.getBrightness(LightLayer.SKY, p.blockPosition()) < 3 && level.getBrightness(LightLayer.BLOCK, p.blockPosition()) < 5 && !p.isUnderWater() && !p.isCrouching() && !has(p, s -> s.is(Items.TORCH) || s.is(Items.LANTERN))) for (Companion c : mates) {
            int i = find(c, s -> s.is(Items.TORCH));
            if (i < 0) continue;
            due(p, "torches", 6000);
            toss(c, p, c.bond().pack.getItem(i).split(8), "give.torches");
            return;
        }
        // now it is their turn to ask
        for (Companion c : mates) if (c.getHealth() < c.getMaxHealth() * 0.55F && find(c, s -> s.has(DataComponents.FOOD) && !Chores.awful(s)) < 0 && has(p, Care::food) && ready(p, "asks")) {
            due(p, "asks", 9000);
            Shows.play(c, Shows.What.WAVE, 4, p, null);
            Quips.say(c, p, "ask.food", 6000);
            return;
        }
    }

    /** New clothes, a new blade, a bad fall, another level. */
    private static void notices(ServerPlayer p, Know k, List<Companion> mates) {
        int armour = p.getArmorValue(), level = p.experienceLevel;
        float health = p.getHealth();
        ItemStack weapon = p.getMainHandItem();
        Companion c = mates.isEmpty() ? null : mates.get(p.getRandom().nextInt(mates.size()));
        if (c != null) {
            if (k.armour >= 0 && armour >= k.armour + 5) {
                Shows.play(c, Shows.What.CHEER, 6, p, null);
                Quips.say(c, p, "see.armour", 6000);
            } else if (k.armour >= 0 && armour == 0 && k.armour >= 6) Quips.say(c, p, "see.bare", 12000);
            else if (Outfit.worth(weapon) >= 5 && !ItemStack.isSameItem(weapon, k.weapon) && weapon.isDamageableItem() && due(p, "weapon:" + weapon.getItem(), 200000)) Quips.say(c, p, "see.weapon", 4000, weapon.getHoverName());
            else if (k.level >= 0 && level >= 30 && k.level < 30) Quips.say(c, p, "see.level", 12000);
            // the right hand is about to have nothing to work with
            else if (weapon.isDamageableItem() && weapon.getMaxDamage() > 60 && weapon.getMaxDamage() - weapon.getDamageValue() < Math.max(8, weapon.getMaxDamage() / 16) && due(p, "worn:" + weapon.getItem(), 9000)) Quips.say(c, p, "see.worn", 600, weapon.getHoverName());
        }
        k.armour = armour;
        k.level = level;
        k.health = health;
        k.weapon = weapon.copy();
    }

    /** Throws it over, as one does. */
    static void toss(Companion c, ServerPlayer p, ItemStack stack, String words) {
        if (stack.isEmpty() || !(c.level() instanceof ServerLevel level)) return;
        Vec3 from = c.getEyePosition().add(0, -0.3, 0), way = p.position().add(p.getDeltaMovement().multiply(8, 0, 8)).add(0, 0.8, 0).subtract(from);
        // in a bow that ends in the hands
        int ticks = (int) Math.clamp(9 + way.horizontalDistance() * 0.9, 9, 24);
        double run = (1 - Math.pow(0.98, ticks)) / 0.02, fall = 0;
        for (int i = 1; i <= ticks; i++) fall += 0.04 * (1 - Math.pow(0.98, i)) / 0.02;
        ItemEntity item = new ItemEntity(level, from.x, from.y, from.z, stack, way.x / run, (way.y + fall) / run, way.z / run);
        item.setPickUpDelay(Math.max(6, ticks - 4));
        // theirs from now on: nobody else picks it up
        item.setThrower(p);
        item.setTarget(p.getUUID());
        level.addFreshEntity(item);
        c.getLookControl().setLookAt(p, 60, 60);
        c.turn(p.position(), 180);
        c.swingForAttack(InteractionHand.MAIN_HAND);
        level.playSound(null, c, SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL, 0.5F, 0.8F);
        Quips.tell(c, words, stack.getHoverName());
        Quips.hush(p, 80);
    }

    // ---- what is thrown to them

    /** A player has thrown something: to somebody whom they looked at? Then it is meant for them. */
    static void thrown(ServerPlayer p, ItemEntity item) {
        Companion to = null;
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(7));
        for (Companion c : Band.near(p, 7)) if (Band.commands(p, c.bond()) && c.getBoundingBox().inflate(0.5).clip(eye, end).isPresent() && (to == null || c.distanceToSqr(p) < to.distanceToSqr(p))) to = c;
        if (to == null || to.battle.on() || to.drive != null) return;
        Companion c = to;
        c.wits.stare(p, 30);
        Shows.after(16, () -> caught(p, c, item));
    }

    private static void caught(ServerPlayer p, Companion c, ItemEntity item) {
        if (item.isRemoved() || c.isRemoved() || c.bond() == null || !c.awake() || c.distanceToSqr(p) > 200) return;
        ItemStack stack = item.getItem().copy();
        String words = take(p, c, stack);
        if (words == null) {
            Quips.tell(c, "caught.full");
            return;
        }
        c.take(item, item.getItem().getCount());
        if (stack.isEmpty()) item.discard();
        else item.setItem(stack);
        c.level().playSound(null, c, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.5F, 1);
        Component name = item.getItem().getHoverName();
        Quips.tell(c, words, name);
        dragonrealms.people.Minds.like(p, c.bond().id, 1, "tossed");
        Bonds.of(p).setDirty();
    }

    /** Puts it on if it is better, eats it if that is what is needed, or keeps it. @return what they say to it, or null if there is no room */
    @Nullable
    private static String take(ServerPlayer p, Companion c, ItemStack stack) {
        Soul soul = c.bond();
        if (stack.getCount() == 1 && stack.isDamageableItem()) for (int place : new int[]{Soul.HEAD, Soul.CHEST, Soul.LEGS, Soul.FEET, Soul.WEAPON, Soul.BOW, Soul.SIDE}) {
            if (!Arms.fits(place, stack)) continue;
            ItemStack had = soul.gear.getItem(place);
            if (!had.isEmpty() && Outfit.worth(stack) <= Outfit.worth(had) + 0.2F) continue;
            if (place == Soul.WEAPON && Arms.shoots(stack)) continue;
            soul.gear.setItem(place, stack.split(1));
            if (!had.isEmpty()) toss(c, p, had, "caught.back");
            c.battle.study();
            c.dress();
            c.strengthen();
            Shows.play(c, Shows.What.CHEER, 14, p, null);
            return "caught.gear";
        }
        boolean eats = food(stack) && c.getHealth() < c.getMaxHealth() * 0.8F;
        ItemStack rest = soul.pack.addItem(stack.copy());
        if (rest.getCount() == stack.getCount()) return null;
        stack.setCount(rest.getCount());
        return eats ? "caught.food" : "caught";
    }

    /** What something that is held out means to them. */
    @Nullable
    static String kind(Citizen c, ItemStack s) {
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        if (s.is(net.minecraft.tags.BlockItemTags.FLOWERS.item())) return "flower";
        if (id.contains("dragon") && id.contains("egg")) return "egg";
        if (s.is(Items.DIAMOND) || s.is(Items.DIAMOND_BLOCK) || s.is(Items.EMERALD_BLOCK) || s.is(Items.NETHERITE_INGOT)) return "treasure";
        if (s.is(Items.ROTTEN_FLESH) || s.is(Items.SPIDER_EYE) || s.is(Items.POISONOUS_POTATO)) return "awful";
        if (food(s)) return c.getHealth() < c.getMaxHealth() * 0.8F ? "food.hungry" : "food";
        if (c instanceof Companion m && m.bond() != null && s.isDamageableItem()) {
            for (int place : new int[]{Soul.WEAPON, Soul.HEAD, Soul.CHEST, Soul.LEGS, Soul.FEET}) if (Arms.fits(place, s)) return Outfit.worth(s) > Outfit.worth(m.bond().gear.getItem(place)) + 0.2F ? "better" : "gear";
        }
        if (Outfit.worth(s) >= 4) return "gear";
        return s.is(Items.MAP) || s.is(Items.FILLED_MAP) ? "map" : null;
    }

    // ---- what has happened

    /** The one who speaks for the others. */
    @Nullable
    private static Companion one(ServerPlayer p) {
        List<Companion> all = Band.near(p, 18).stream().filter(c -> Shows.free(c)).toList();
        return all.isEmpty() ? null : all.get(p.getRandom().nextInt(all.size()));
    }

    /** Something to celebrate: all of them do. */
    static void achieved(ServerPlayer p, AdvancementHolder what) {
        var display = what.value().display().orElse(null);
        if (display == null || !display.announceToChat() || !due(p, "achieved", 100)) return;
        int i = 0;
        for (Companion c : Band.near(p, 18)) {
            if (!Shows.free(c)) continue;
            Shows.play(c, i++ % 2 == 0 ? Shows.What.CHEER : Shows.What.HOP, 14 + i * 5, p, null);
            if (i == 1) Shows.after(22, () -> Quips.say(c, p, "see.done", 40, display.title()));
        }
    }

    static void broke(ServerPlayer p, ItemStack tool) {
        Companion c = one(p);
        if (c == null || !tool.isDamageableItem() || !due(p, "broke", 400)) return;
        Predicate<ItemStack> same = s -> s.isDamageableItem() && (tool.is(ItemTags.PICKAXES) && s.is(ItemTags.PICKAXES) || tool.is(ItemTags.AXES) && s.is(ItemTags.AXES) || tool.is(ItemTags.SWORDS) && s.is(ItemTags.SWORDS) || tool.is(ItemTags.SHOVELS) && s.is(ItemTags.SHOVELS));
        if (!has(p, same)) for (Companion m : Band.near(p, 18)) {
            int i = m.bond() == null || !Shows.free(m) ? -1 : find(m, same);
            if (i < 0) continue;
            Shows.after(24, () -> {
                if (!m.isRemoved() && m.bond() != null && same.test(m.bond().pack.getItem(i))) toss(m, p, m.bond().pack.getItem(i).split(1), "give.tool");
            });
            return;
        }
        Shows.after(18, () -> Quips.say(c, p, "see.broke", 1200, tool.getHoverName()));
    }

    static void hurt(ServerPlayer p, float much, net.minecraft.world.damagesource.DamageSource by) {
        if (much < 5 || !p.isAlive()) return;
        boolean fall = by.is(net.minecraft.world.damagesource.DamageTypes.FALL), burns = by.is(net.minecraft.tags.DamageTypeTags.IS_FIRE);
        if (!fall && !burns || !due(p, fall ? "fell" : "burnt", 900)) return;
        Companion c = one(p);
        if (c != null) Shows.after(14, () -> Quips.say(c, p, fall ? "see.fell" : "see.burnt", 900));
    }

    /** Something precious out of the ground. */
    static void dug(ServerPlayer p, net.minecraft.world.level.block.state.BlockState state) {
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (!id.contains("diamond_ore") && !id.equals("ancient_debris") && !id.contains("emerald_ore") || !due(p, "dug", 2400)) return;
        Companion c = one(p);
        if (c == null) return;
        Shows.play(c, Shows.What.HOP, 8, p, null);
        boolean greedy = c.bond() != null && c.bond().traits().contains(Trait.GREEDY);
        Shows.after(16, () -> Quips.say(c, p, greedy ? "see.ore.greedy" : "see.ore", 1200, state.getBlock().getName()));
    }

    /** They see something grow. */
    static void built(ServerPlayer p) {
        Know k = know(p);
        if (p.tickCount - k.builtSince > 2400 || p.tickCount < k.builtSince) {
            k.built = 0;
            k.builtSince = p.tickCount;
        }
        if (++k.built != 45 && k.built != 160) return;
        Companion c = one(p);
        if (c != null && due(p, "built" + k.built, 14000)) {
            Shows.play(c, Shows.What.POINT, 0, null, p.position().add(p.getLookAngle().scale(4)));
            Quips.say(c, p, k.built == 45 ? "see.builds" : "see.built", 6000);
        }
    }

    static void slew(ServerPlayer p, LivingEntity dead) {
        if (dead.getMaxHealth() < 60 || dead.getMaxHealth() >= 150 || !due(p, "slew", 1500)) return;
        Companion c = one(p);
        if (c != null) Shows.after(20, () -> Quips.say(c, p, "see.slew", 1500, dead.getType().getDescription()));
    }
}
