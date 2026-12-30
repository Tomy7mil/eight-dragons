package dragonrealms.bond;

import dragonrealms.people.Act;
import dragonrealms.people.Folks;
import dragonrealms.people.Person;
import dragonrealms.people.Said;
import dragonrealms.realm.Job;
import dragonrealms.saga.Arcana;
import dragonrealms.saga.Arm;
import dragonrealms.saga.Blows;
import dragonrealms.saga.Boon;
import dragonrealms.saga.Feats;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.ToDoubleFunction;

/** A head for a fight: whom to go for, from where, when to strike and when to be somewhere else. */
public final class Battle {
    public enum Style {
        /** goes round the enemy between two blows */
        BLADE,
        /** in front, behind a shield, and calls the enemies of the others */
        TANK,
        /** from afar, and backs off */
        ARCHER,
        MAGE,
        /** looks after the others first */
        HEALER,
        /** from behind */
        THIEF;

        boolean far() {
            return this == ARCHER || this == MAGE || this == HEALER;
        }
    }

    private static final int SIGHT = 18;

    private final Companion who;
    private final Perk perk;
    final Feats feats;
    final Repertoire repertoire;
    private Style style = Style.BLADE;
    @Nullable
    private LivingEntity target, ordered;
    private int think, ready, draw, round = 1, mend, taunt, cast, spell, back, shout, use, unseen;
    private boolean active, shoots, eats;
    /** what is being drunk or eaten: place in the pack */
    private int using = -1;
    @Nullable
    private Vec3 refuge;
    private int refugeUntil;
    private List<ToDoubleFunction<Vec3>> dangers = List.of();

    Battle(Companion who) {
        this.who = who;
        this.perk = new Perk(who);
        this.feats = new Feats(who);
        this.repertoire = new Repertoire(who);
    }

    // ---- arms

    Perk perk() {
        return this.perk;
    }

    public Style style() {
        return this.style;
    }

    private ItemStack gear(int slot) {
        return this.who.bond() == null ? ItemStack.EMPTY : this.who.bond().gear.getItem(slot);
    }

    /** Looks at the arms and decides how to fight with them. */
    public void study() {
        ItemStack weapon = this.gear(Soul.WEAPON), side = this.gear(Soul.SIDE), bow = this.gear(Soul.BOW);
        Job job = this.who.guise().job();
        if (job == Job.PRIEST || Arms.holy(weapon) || Arms.holy(side)) this.style = Style.HEALER;
        else if (Arms.magic(weapon) || Arms.magic(side) || job == Job.MAGE && Arms.damage(weapon) < 4) this.style = Style.MAGE;
        else if (!bow.isEmpty() && (job == Job.HUNTER || weapon.isEmpty())) this.style = Style.ARCHER;
        else if (Arms.shield(side)) this.style = Style.TANK;
        else if (Arms.dagger(weapon) || job == Job.BEGGAR) this.style = Style.THIEF;
        else this.style = Style.BLADE;
        if (this.style == Style.ARCHER && this.target == null) this.shoots = true;
    }

    /** What the right hand holds now. */
    ItemStack hand() {
        if (this.using >= 0 || this.who.chores.tool() != null) return this.using >= 0 ? this.who.bond().pack.getItem(this.using) : this.who.chores.tool();
        ItemStack bow = this.gear(Soul.BOW), weapon = this.gear(Soul.WEAPON);
        return this.shoots && !bow.isEmpty() ? bow : weapon.isEmpty() && this.style == Style.ARCHER ? bow : weapon;
    }

    ItemStack other() {
        if (this.shoots && !this.gear(Soul.BOW).isEmpty() || this.using >= 0) return ItemStack.EMPTY;
        if (!this.active && this.who.chores.light() != null) return this.who.chores.light();
        return Arms.two(this.gear(Soul.WEAPON)) ? ItemStack.EMPTY : this.gear(Soul.SIDE);
    }

    /** A blade in each hand. */
    public boolean dual() {
        return Arms.one(this.gear(Soul.WEAPON)) && Arms.one(this.gear(Soul.SIDE));
    }

    /** until when nobody thinks of it again */
    private int sideways;

    /** Whoever has a shield and a second blade takes the one that fits what comes: the shield against bows, a crowd, a boss or with bad wounds, and the blade for all the rest. */
    private void sides(LivingEntity target) {
        int t = this.who.tickCount;
        if (t < this.sideways || this.who.wild() || this.shoots || this.using >= 0 || this.who.isUsingItem() || !Arms.one(this.gear(Soul.WEAPON))) return;
        this.sideways = t + 50;
        ItemStack side = this.gear(Soul.SIDE);
        boolean has = Arms.shield(side);
        if (!has && !side.isEmpty() && !Arms.one(side)) return;
        int foes = 0;
        for (Mob m : this.who.level().getEntitiesOfClass(Mob.class, this.who.getBoundingBox().inflate(9, 4, 9), m -> m.isAlive() && m.getTarget() == this.who)) foes += this.aims(m) ? 2 : 1;
        boolean wants = this.who.saga().arms() == dragonrealms.saga.Craft.SHIELD || this.share(this.who) < 0.45F || foes >= 3 || this.aims(target) || Reflex.boss(target);
        if (wants == has && !side.isEmpty()) return;
        // the best of its kind that is in the pack; an old knife is no reason to let go of a shield
        var pack = this.who.bond().pack;
        int best = -1;
        for (int turn = 0; turn < (side.isEmpty() ? 2 : 1) && best < 0; turn++) for (int i = 0; i < pack.getContainerSize(); i++) {
            ItemStack stack = pack.getItem(i);
            if (stack.getCount() != 1 || (wants == (turn == 0) ? !Arms.shield(stack) : !Arms.one(stack) || dragonrealms.saga.Outfit.worth(stack) < dragonrealms.saga.Outfit.worth(this.gear(Soul.WEAPON)) - 1.2F)) continue;
            if (best < 0 || dragonrealms.saga.Outfit.worth(stack) > dragonrealms.saga.Outfit.worth(pack.getItem(best))) best = i;
        }
        if (best < 0) return;
        ItemStack other = pack.getItem(best);
        pack.setItem(best, side);
        this.who.bond().gear.setItem(Soul.SIDE, other);
        this.study();
        this.who.dress();
    }

    private void take(boolean bow) {
        if (this.shoots == bow) return;
        this.shoots = bow;
        this.draw = 0;
        this.who.stopUsingItem();
        this.who.dress();
    }

    // ---- whom

    public boolean on() {
        return this.target != null;
    }

    @Nullable
    public LivingEntity target() {
        return this.target;
    }

    /** The player has pointed at somebody. */
    public void order(@Nullable LivingEntity target) {
        this.ordered = target;
        if (target != null) this.aim(target);
    }

    private void aim(@Nullable LivingEntity target) {
        if (this.target == target) return;
        this.target = target;
        this.unseen = 0;
        if (target != null && !this.active) {
            this.active = true;
            this.who.setAggressive(true);
            this.who.act(Act.IDLE);
            this.who.stride.stop();
            this.ready = Math.max(this.ready, this.who.tickCount + 5);
            this.who.dress();
        }
    }

    public void stop() {
        this.feats.stop();
        this.repertoire.stop();
        this.target = null;
        this.cast = 0;
        this.draw = 0;
        this.using = -1;
        if (this.active) {
            this.active = false;
            this.who.setAggressive(false);
            this.who.stopUsingItem();
            this.who.stride.stop();
            this.who.act(Act.IDLE);
            this.shoots = this.style == Style.ARCHER;
            this.who.dress();
        }
    }

    /** Called away from a fight: for so many ticks they only turn on what is right at them. */
    void calm(int ticks) {
        this.calm = this.who.tickCount + ticks;
    }

    private int calm;

    /** How wide the area is that they keep, 0 if there is none; and whether they only defend the place where they wait. */
    private int zone() {
        Soul s = this.who.bond();
        return s == null || s.life != Soul.Life.BAND || s.order != Soul.Order.GUARD || s.post == null ? 0 : s.zone > 0 ? s.zone : 8;
    }

    private boolean waits() {
        return this.who.stride.post() != null;
    }

    /** how far beyond their area, or from where they wait, they go for somebody who shoots at them from there */
    private static final double SALLY = 14;

    /** Shoots at them, or at whom they look after. Nobody keeps a place by standing still under arrows. */
    private boolean snipes(LivingEntity e, @Nullable Vec3 centre, int zone) {
        return e instanceof Mob m && this.aims(e) && m.getTarget() != null && (this.ours(m.getTarget()) || zone > 0 && centre != null && threatens(m.getTarget(), centre, zone));
    }

    /** Whether somebody who waits is after such a one now: they are back as soon as it is over. */
    boolean sallies() {
        return this.target != null && this.target.isAlive() && this.snipes(this.target, null, 0);
    }

    private static double flat(Vec3 a, Vec3 b) {
        return a.subtract(b).horizontalDistance();
    }

    /** Whether it is after somebody who is under their care in there: people, animals, golems. */
    private static boolean threatens(@Nullable LivingEntity after, Vec3 centre, int zone) {
        return after != null && after.isAlive() && (after instanceof net.minecraft.world.entity.player.Player || after instanceof net.minecraft.world.entity.animal.Animal || after instanceof net.minecraft.world.entity.npc.villager.AbstractVillager || after instanceof dragonrealms.people.Citizen) && flat(after.position(), centre) < zone + 2;
    }

    /** Somebody has hit this one. */
    void struck(LivingEntity by) {
        if (this.target == null && this.who.tickCount >= this.calm && this.fair(by) && this.stance() != Soul.Stance.MEEK) this.aim(by);
        this.think = Math.min(this.think, this.who.tickCount + 2);
    }

    /** Whether there is something that cannot wait until the end of a conversation. */
    public boolean pressed(ServerLevel level) {
        return this.target != null && this.target.distanceToSqr(this.who) < 100;
    }

    private Soul.Stance stance() {
        return this.who.bond() == null || Family.expects(this.who.bond(), this.who.level().getServer()) ? Soul.Stance.MEEK : this.who.bond().stance;
    }

    /** One of those who go with the same player, the player, or their beasts. */
    private boolean ours(@Nullable LivingEntity e) {
        return e != null && Companion.ally(this.who, e);
    }

    /** by number of the enemy: until when it counts as out of reach */
    private final it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap beyond = new it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap();

    /** Whether it may be hit at all, whatever it does. */
    private boolean fair(LivingEntity e) {
        if (e == this.who || !e.isAlive() || e.isRemoved() || e.level() != this.who.level() || e.isInvulnerable() || e instanceof ArmorStand || this.ours(e)) return false;
        if (e instanceof dragonrealms.people.Citizen c && c.outlaw()) return true;
        // whoever of the road is not on the same side is at blows with it
        if (e instanceof dragonrealms.roam.Wanderer) return true;
        // the people of a place are not to be touched: a band is no reason for a war
        if (e instanceof Person person) return person.realm() == null && e instanceof Mob mob && this.ours(mob.getTarget());
        return !(e instanceof net.minecraft.world.entity.npc.villager.AbstractVillager);
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> LEFT_ALONE = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, dragonrealms.DragonRealms.id("left_alone"));

    /** Those who do nothing to people who leave them alone, or with whom one trades: they are no enemies until they strike, or until the player does. */
    public static boolean peaceful(net.minecraft.world.entity.Entity e) {
        return e instanceof NeutralMob || e.is(LEFT_ALONE);
    }

    /** Whether a blow that goes all around may hit this one: an enemy, not only somebody who could be one. */
    boolean foe(LivingEntity e) {
        if (e == this.target || e == this.ordered) return e.isAlive();
        if (!this.fair(e)) return false;
        return e instanceof Mob mob && (this.ours(mob.getTarget()) || e instanceof Enemy && !peaceful(e));
    }

    /** Whether the player may set them on somebody. */
    boolean allowed(LivingEntity e) {
        return this.fair(e);
    }

    /** What the player has hit lately. */
    @Nullable
    private static LivingEntity prey(@Nullable ServerPlayer lead) {
        LivingEntity e = lead == null ? null : lead.getLastHurtMob();
        return e != null && lead.tickCount - lead.getLastHurtMobTimestamp() < 120 ? e : null;
    }

    /** How much it matters to go for it, or less than 0 to leave it alone. */
    private double worth(LivingEntity e, @Nullable ServerPlayer lead, @Nullable LivingEntity prey, boolean quiet) {
        if (!this.fair(e)) return -1;
        Mob mob = e instanceof Mob m ? m : null;
        LivingEntity after = mob == null ? null : mob.getTarget();
        int zone = this.zone();
        Vec3 centre = zone > 0 ? this.centre(lead) : null;
        boolean attacks = this.ours(after) || zone > 0 && threatens(after, centre, zone), hunted = e == prey, sees = this.who.hasLineOfSight(e);
        // whoever could not be got at is left alone until it shows itself
        if (!sees && this.who.tickCount < this.beyond.get(e.getId())) return -1;
        if (!attacks && !hunted) {
            // what nobody sees, in a cave under their feet or behind a wall, is no matter of theirs
            if (!sees && e != this.target) return -1;
            // what does nothing to nobody, what sleeps, and what is too big to wake it up
            if (this.stance() == Soul.Stance.WARY && zone == 0 || quiet || !(e instanceof Enemy || e instanceof dragonrealms.people.Citizen c && c.outlaw()) || peaceful(e) || e.getMaxHealth() >= 100) return -1;
            if (mob == null || mob.isNoAi() || zone == 0 && lead != null && e.distanceToSqr(lead) > 13 * 13 && e.distanceToSqr(this.who) > 8 * 8) return -1;
        }
        double far = Math.sqrt(e.distanceToSqr(this.who)), score = 100 - far * 3;
        if (hunted) score += 45;
        if (after == lead && lead != null) score += lead.getHealth() < lead.getMaxHealth() * 0.4F ? 70 : 30;
        else if (after == this.who) score += 28 + (far < 3.8 && !this.aims(e) ? 30 : 0);
        else if (attacks) score += this.share(after) < 0.35F ? 46 : 18;
        if (e == this.target) score += 16;
        score += 22 * (1 - e.getHealth() / Math.max(1, e.getMaxHealth()));
        if (e instanceof Creeper) score += this.style.far() || this.shootable() ? 35 : -30;
        if (!sees) score -= 40;
        return score;
    }

    private boolean shootable() {
        return !this.gear(Soul.BOW).isEmpty();
    }

    private void choose(ServerLevel level, @Nullable ServerPlayer lead) {
        if (this.ordered != null) {
            if (this.ordered.isAlive() && !this.ordered.isRemoved() && this.ordered.level() == level && this.ordered.distanceToSqr(this.who) < 48 * 48) {
                this.aim(this.ordered);
                return;
            }
            this.ordered = null;
        }
        if (this.stance() == Soul.Stance.MEEK) {
            this.aim(null);
            return;
        }
        LivingEntity prey = prey(lead), best = null;
        // on tiptoe behind the player: nobody strikes before they do
        boolean quiet = lead != null && lead.isCrouching() && this.who.bond().order == Soul.Order.FOLLOW;
        double most = 0;
        Vec3 centre = this.centre(lead);
        int zone = this.zone();
        boolean waits = this.waits(), calm = this.who.tickCount < this.calm, bow = this.style.far() || this.shootable();
        var around = this.who.getBoundingBox().inflate(SIGHT + (this.style.far() ? 5 : 0), 9, SIGHT + (this.style.far() ? 5 : 0));
        if (zone > 0 && flat(this.who.position(), centre) < zone + 12) around = around.minmax(net.minecraft.world.phys.AABB.ofSize(centre, (zone + SALLY) * 2, 16, (zone + SALLY) * 2));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, around)) {
            if (centre != null && e.position().distanceToSqr(centre) > 24 * 24 && zone == 0) continue;
            // an area ends where it ends; and who waits only fights what comes to them, unless there is a bow at hand
            if (zone > 0 && flat(e.position(), centre) > zone + (this.snipes(e, centre, zone) ? SALLY : 3)) continue;
            if (waits && (!bow || !this.who.hasLineOfSight(e)) && flat(e.position(), centre) > (this.snipes(e, centre, 0) ? SALLY : 4.6)) continue;
            if (calm && !(e instanceof Mob m && m.getTarget() == this.who && e.distanceToSqr(this.who) < 12)) continue;
            double score = this.worth(e, lead, prey, quiet);
            if (score > most) {
                most = score;
                best = e;
            }
        }
        if (best == null && prey != null && !waits && zone == 0 && !calm && this.fair(prey) && prey.distanceToSqr(this.who) < 32 * 32) best = prey;
        this.aim(best);
    }

    /** What they do not go far away from: the player, or the post. */
    @Nullable
    private Vec3 centre(@Nullable ServerPlayer lead) {
        Soul s = this.who.bond();
        if (s.order != Soul.Order.FOLLOW && s.post != null) return Vec3.atBottomCenterOf(s.post.pos());
        if (s.life == Soul.Life.HOME && s.house != null && s.house.dimension().equals(this.who.level().dimension())) return Vec3.atBottomCenterOf(s.house.pos());
        return lead == null ? null : lead.position();
    }

    // ---- how

    /** @return whether there is no time for anything else */
    boolean tick(ServerLevel level, @Nullable ServerPlayer lead) {
        int t = this.who.tickCount;
        this.feats.linger(level);
        if (!this.busy() && this.dodge(level)) return true;
        if (t >= this.think) {
            this.think = t + (this.target == null ? 9 : 7) + this.who.getId() % 3;
            this.choose(level, lead);
        }
        if (this.target != null && (!this.fair(this.target) && this.target != this.ordered || !this.target.isAlive() || this.target.isRemoved())) {
            LivingEntity gone = this.target;
            this.aim(null);
            this.choose(level, lead);
            if (this.target == null && !gone.isAlive()) this.who.wits.won(gone);
        }
        if (!this.busy() && this.consume(level, lead)) return true;
        if (this.style == Style.HEALER && (this.perk.miracle(level, lead) || this.tend(level, lead))) return true;
        LivingEntity target = this.target;
        if (target == null) {
            if (this.active) this.stop();
            if (t % 20 == 0) this.repertoire.rest(level, lead);
            return this.aid(level);
        }
        boolean seen = this.who.hasLineOfSight(target);
        this.unseen = seen ? 0 : this.unseen + 1;
        Vec3 centre = this.centre(lead);
        if (this.unseen > 140 && target != this.ordered) {
            if (this.beyond.size() > 40) this.beyond.clear();
            this.beyond.put(target.getId(), t + 900);
        }
        int zone = this.zone();
        double over = zone > 0 && centre != null && this.snipes(target, centre, zone) ? SALLY : 3;
        boolean left = zone > 0 && centre != null && (flat(target.position(), centre) > zone + over + 2 || flat(this.who.position(), centre) > zone + over + 3) || this.waits() && centre != null && flat(target.position(), centre) > (this.style.far() || this.shootable() ? 18 : 6);
        if (this.unseen > 140 || left && target != this.ordered || centre != null && target != this.ordered && this.who.position().distanceToSqr(centre) > (zone > 0 ? 46 * 46 : 26 * 26)) {
            this.aim(null);
            this.think = t + 30;
            return false;
        }
        this.who.getLookControl().setLookAt(target, 40, 40);
        if (!this.busy() && this.breathes(level, target, lead)) return true;
        if (this.weak() && target != this.ordered) {
            this.retreat(level, lead, target);
            return true;
        }
        this.calls(level, target, lead);
        this.sides(target);
        if (!this.busy() && this.yields(target, this.who.tickCount)) {
            // arms down, eyes on it, and out of the way
            this.who.stopUsingItem();
            this.draw = this.cast = 0;
            this.face(target);
            Vec3 off = this.who.position().subtract(target.position()).horizontal();
            if (off.horizontalDistance() < target.getBbWidth() / 2 + 3.4) this.step(level, off, Stride.WALK);
            return true;
        }
        if (!this.busy() && this.perk.tick(level, target, lead)) return true;
        double gap = Math.sqrt(this.who.getBoundingBox().distanceToSqr(target.getBoundingBox().getCenter())) - target.getBbWidth() / 2;
        // whoever waits does not leap at anybody
        boolean leaps = this.draw == 0 && this.cast == 0 && (!this.waits() || this.style.far());
        if (leaps && !this.feats.busy() && this.repertoire.tick(level, target, gap, seen)) return true;
        if (leaps && this.feats.tick(level, target, gap, seen)) return true;
        switch (this.style) {
            case MAGE, HEALER -> this.cast(level, target, gap, seen);
            case ARCHER -> {
                if (gap < 3 && !this.gear(Soul.WEAPON).isEmpty() && !(target instanceof Creeper)) this.take(false);
                else if (gap > 5) this.take(true);
                if (this.shoots) this.shoot(level, target, gap, seen);
                else this.strike(level, target, gap, seen);
            }
            default -> {
                // with a bow on the back: for what flies, for creepers and for those who are far
                if (this.shootable()) {
                    boolean high = target.getY() - this.who.getY() > 4, wants = high || target instanceof Creeper && gap > 4 || gap > 11 && this.style != Style.TANK;
                    if (wants && gap > 4) this.take(true);
                    else if (gap < 6 && !high) this.take(false);
                }
                if (this.shoots) this.shoot(level, target, gap, seen);
                else this.strike(level, target, gap, seen);
            }
        }
        return true;
    }

    /** In the middle of something that everybody sees coming. */
    boolean busy() {
        return this.feats.busy() || this.repertoire.busy();
    }

    /** Out of what is about to burst. */
    private boolean dodge(ServerLevel level) {
        int t = this.who.tickCount;
        if (this.refuge == null) this.arrows(level, t);
        if (this.refuge != null) {
            if (t > this.refugeUntil || this.who.position().distanceToSqr(this.refuge) < 0.4) {
                this.refuge = null;
                this.who.stride.stop();
            } else {
                Vec3 way = this.refuge.subtract(this.who.position());
                // a step aside keeps the eyes on the enemy, a run does not
                if (this.target != null && way.horizontalDistance() < 1.7) this.face(this.target);
                else this.who.setYRot(this.who.yawTo(this.refuge));
                this.who.feet.step(way, Stride.DASH);
                return true;
            }
        }
        if (t % 3 != 0) return false;
        this.dangers = Dangers.near(level, this.who);
        if (this.target instanceof com.iafenvoy.iceandfire.entity.DragonBaseEntity) Reflex.breath(level, this.who, this.dangers, this::friend);
        if (this.dangers.isEmpty()) return false;
        Vec3 out = Dangers.escape(level, this.who, this.dangers);
        if (out == null) return false;
        this.refuge = out;
        this.refugeUntil = t + (int) (out.distanceTo(this.who.position()) / Stride.DASH * 1.4) + 4;
        this.who.getNavigation().stop();
        this.who.stopUsingItem();
        this.draw = this.cast = 0;
        return true;
    }

    /** arrows that have been thought about already, and until when the shield stays up for one */
    private final java.util.ArrayDeque<Integer> flown = new java.util.ArrayDeque<>();
    private int braced;

    /** Against a player strangers do not use every trick that they know: whoever is met on the road can be beaten. */
    private boolean sporting() {
        return this.target instanceof ServerPlayer || this.who.wild() && this.target instanceof Companion c && !c.wild();
    }

    private boolean friend(@Nullable Entity e) {
        return e != null && Companion.ally(this.who, e);
    }

    /** Sees an arrow come: behind the shield, or a step to the side. Not every time, but the better they are the more often. */
    private void arrows(ServerLevel level, int t) {
        if (t % 2 != 0 || this.target == null && this.who.tickCount - this.who.getLastHurtByMobTimestamp() > 100 || this.who.isInWater() || !this.who.onGround()) return;
        Reflex.Shot shot = Reflex.coming(level, this.who, this::friend);
        if (shot == null || shot.ticks() > 11 || this.flown.contains(shot.what().getId())) return;
        this.flown.add(shot.what().getId());
        while (this.flown.size() > 12) this.flown.poll();
        if (this.who.getRandom().nextFloat() > (0.42F + this.who.bond().level * 0.011F) * (this.sporting() ? 0.4F : 1)) return;
        if (Arms.shield(this.who.getOffhandItem()) && !Arms.two(this.who.getMainHandItem())) {
            Vec3 from = shot.what().position();
            this.who.setYRot(this.who.yawTo(from));
            this.who.setYBodyRot(this.who.getYRot());
            this.who.setYHeadRot(this.who.getYRot());
            this.who.startUsingItem(InteractionHand.OFF_HAND);
            this.braced = t + (int) shot.ticks() + 5;
            return;
        }
        if (this.who.saga().on(Repertoire.ROLL)) for (Vec3 side : new Vec3[]{shot.side(), shot.side().reverse()}) {
            Vec3 to = Ground.floor(level, this.who.position().add(side.scale(1.5)), 1);
            if (to == null || !Ground.clear(level, this.who, to)) continue;
            this.refuge = to;
            this.refugeUntil = t + 6;
            this.who.getNavigation().stop();
            if (this.draw > 0) this.who.stopUsingItem();
            this.draw = 0;
            return;
        }
    }

    /** To any side while looking at the enemy, but not into the void, fire, or what is about to burst. */
    private boolean step(ServerLevel level, Vec3 direction, double fast) {
        Vec3 to = this.who.position().add(direction.horizontal().normalize().scale(1.1));
        if (Ground.floor(level, to, 1) == null || !this.dangers.isEmpty() && Dangers.depth(this.dangers, to) > 0) return false;
        this.who.getNavigation().stop();
        this.who.feet.step(direction, fast);
        return true;
    }

    private void face(LivingEntity target) {
        this.who.turn(target.position(), 40);
    }

    private double reach() {
        return Math.clamp(this.who.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE), 2.4, 5) - 0.4;
    }

    private int pause() {
        if (this.who.wild()) return Math.max(9, Math.round(Arm.of(this.who.getMainHandItem()).ticks * (1 - this.who.saga().boon(Boon.HASTE))));
        double speed = this.who.getAttributeValue(Attributes.ATTACK_SPEED);
        if (this.two()) {
            // the rest is the one of the weapon that has just struck, and longer after both of them
            double other = Twin.pace(this.who.getOffhandItem()) - Twin.pace(this.who.getMainHandItem());
            boolean both = Twin.both(this.turn);
            speed = (speed + (both ? Math.min(0, other) : Twin.off(this.turn) ? other : 0)) * Twin.haste() / (both ? Twin.BOTH : 1);
        }
        return (int) Math.clamp(20 / Math.max(0.4, speed), this.two() ? 5 : 6, 40);
    }

    /** whose turn it is of two blades, how the next blow of a strike with both of them comes, and whom it is meant for */
    private int turn, second;

    /** What is in the hands now, not only what they own. */
    private boolean two() {
        return Arms.one(this.who.getMainHandItem()) && Arms.one(this.who.getOffhandItem());
    }

    /** One blow with one of the hands. @return whether it has done anything */
    private boolean blow(ServerLevel level, LivingEntity target, boolean off, boolean quick) {
        // side by side no blow is lost, neither theirs nor that of the player: a monster gets both. Bosses and people keep their moment of rest
        int rests = target.damageCooldownTime;
        boolean both = target instanceof Enemy && !Reflex.boss(target) && !(target instanceof dragonrealms.people.Citizen);
        if (both) target.damageCooldownTime = 0;
        // the two hands are quicker than that: what the other one adds counts, as with a player
        else if (quick) target.damageCooldownTime = Math.min(rests, 10);
        ItemStack with = off ? this.who.getOffhandItem() : this.who.getMainHandItem();
        Arm arm = Arm.of(with);
        boolean hit = off ? this.who.second(level, target) : this.who.doHurtTarget(level, target);
        if (both && target.isAlive()) target.damageCooldownTime = rests;
        if (!hit) return false;
        Blows.after(level, this.who, target, arm);
        this.repertoire.struck(level, target);
        if (this.heavy) {
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 14, 0.35, 0.4, 0.35, 0.25);
            level.playSound(null, target, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.NEUTRAL, 0.9F, 1);
        }
        return true;
    }

    private void strike(ServerLevel level, LivingEntity target, double gap, boolean seen) {
        int t = this.who.tickCount;
        double reach = this.reach();
        if (this.second > 0 && t >= this.second) {
            this.second = 0;
            if (this.two() && gap <= reach + 0.6 && seen) {
                this.face(target);
                this.blow(level, target, true, true);
            }
        }
        boolean ready = t >= this.ready, creeper = target instanceof Creeper;
        Vec3 way = target.position().subtract(this.who.position()).horizontal();
        this.guard(target, gap, ready);
        if (creeper && t < this.back && gap < 5) {
            this.face(target);
            if (!this.step(level, way.reverse(), Stride.RUN)) this.step(level, way.yRot(1.6F), Stride.RUN);
            return;
        }
        if (t < this.braced) {
            this.face(target);
            return;
        }
        // from above: up while the arm rests, and down with all the weight
        if (this.vault > 0) {
            this.face(target);
            double down = this.who.getDeltaMovement().y;
            if (this.who.onGround() && t - this.vault > 2 || t - this.vault > 14) this.vault = 0;
            else if (down < -0.05 && gap <= reach + 0.2 && seen) {
                this.vault = 0;
                this.heavy = true;
                ready = true;
            } else return;
        } else if (!creeper && gap <= reach + 0.3 && seen && t >= this.ready - 6 && t < this.ready && this.vaults(level)) {
            this.who.stopUsingItem();
            this.face(target);
            Vec3 on = gap > 1.2 ? way.normalize().scale(0.13) : Vec3.ZERO;
            this.who.setOnGround(false);
            this.who.setDeltaMovement(on.x, 0.42, on.z);
            this.who.syncVelocity = true;
            this.who.getMoveControl().setWait();
            this.vault = t;
            return;
        }
        if (ready && gap <= reach + (this.heavy ? 0.2 : 0) && seen) {
            this.who.stopUsingItem();
            this.face(target);
            boolean two = this.two(), off = two && Twin.off(this.turn);
            if (two) this.who.strikes(this.turn);
            this.who.swingForAttack(off ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            this.blow(level, target, off, two);
            this.heavy = false;
            this.ready = t + this.pause() + this.who.getRandom().nextInt(two ? 3 : 4);
            if (two) {
                if (Twin.both(this.turn)) this.second = t + Twin.SECOND;
                this.turn++;
            }
            // dodging a creeper is a matter of not being there afterwards
            if (creeper) this.back = t + 22;
            if (this.who.getRandom().nextInt(3) == 0) this.round = -this.round;
            if (this.who.getRandom().nextInt(6) == 0) Folks.shout(this.who);
            return;
        }
        if (gap > reach * 0.85) {
            // straight at it from close, along the way from afar
            if (gap < (this.aims(target) ? 14 : 5) && seen && this.level(target) && Ground.clear(level, this.who, target.position())) {
                this.face(target);
                Vec3 to = way;
                // never in a straight line at whoever has a bow
                if (gap > 2.6 && this.aims(target)) {
                    if (t % 11 == 0) this.round = -this.round;
                    to = way.normalize().add(way.normalize().yRot((float) (Math.PI / 2) * this.round).scale(0.75));
                }
                if (this.style == Style.THIEF && target instanceof Mob mob && mob.getTarget() != this.who) to = target.position().subtract(Vec3.directionFromRotation(0, target.getYRot()).scale(1.6)).subtract(this.who.position());
                if (this.step(level, to, Stride.RUN * 1.08)) return;
            }
            this.who.stride.go(target.position(), Stride.RUN * 1.12, 1);
            return;
        }
        // waiting for the next blow: round it, and never quite within reach
        this.face(target);
        Vec3 aside = way.normalize().yRot((float) (Math.PI / 2) * this.round);
        // with several of them around: out of the middle, so that they all come from one side
        if (t % 5 == 0) this.crowd = Reflex.crowd(level, this.who, e -> e instanceof Mob m && m.getTarget() == this.who && this.fair(e) && !this.aims(e), 3.6);
        if (this.crowd != null) {
            Vec3 out = this.who.position().subtract(this.crowd).horizontal();
            if (out.lengthSqr() > 0.01 && this.step(level, out.normalize().add(aside.scale(0.45)), Stride.WALK * 1.2)) return;
        }
        // a blow, and out of the reach of the other one until the arm is ready again
        boolean presses = target instanceof Mob m && m.getTarget() == this.who && !this.aims(target) && target.getMaxHealth() < 150 && !this.sporting();
        if (presses && gap < Math.min(2.1, reach * 0.85) && this.ready - t > 3) {
            boolean shielded = this.style == Style.TANK;
            if (this.step(level, way.normalize().scale(-1).add(aside.scale(shielded ? 0.2 : 0.5)), shielded ? Stride.WALK : Stride.WALK * 1.25)) return;
        }
        if (this.style == Style.TANK) {
            if (gap < 1.1) this.step(level, way.reverse(), Stride.WALK * 0.7);
            return;
        }
        Arm arm = Arm.of(this.who.getMainHandItem());
        // whoever has the longer arm keeps the other one at the end of it
        if (arm.shy() && gap < reach * 0.62) aside = way.normalize().scale(-1).add(aside.scale(0.4));
        else if (gap < reach * 0.5) aside = aside.add(way.normalize().scale(-0.8));
        if (!this.step(level, aside, Stride.WALK * 0.8)) this.round = -this.round;
    }

    /** since when they are in the air for a blow from above, and whether this one is it */
    private int vault;
    private boolean heavy;
    @Nullable
    private Vec3 crowd;

    /** Whoever fights with one blade knows how to use the weight. */
    private boolean vaults(ServerLevel level) {
        if (this.sporting() || !this.who.saga().on(Repertoire.LEAP)) return false;
        if (this.style == Style.TANK || !this.who.onGround() || this.who.isInWater() || this.who.onClimbable() || this.who.isUsingItem()) return false;
        if ((this.who.getId() * 31 + this.ready * 17 & 1) != 0) return false;
        BlockPos over = this.who.blockPosition().above(2);
        return level.getBlockState(over).getCollisionShape(level, over).isEmpty() && level.getBlockState(over.above()).getCollisionShape(level, over.above()).isEmpty();
    }

    private boolean aims(LivingEntity e) {
        return e instanceof net.minecraft.world.entity.monster.RangedAttackMob && (Arms.shoots(e.getMainHandItem()) || !(e.getMainHandItem().getItem() instanceof net.minecraft.world.item.TridentItem) && e.getMainHandItem().isEmpty());
    }

    private int yielding;

    /** Mobs are for whoever gets them. Only the last blow to a boss is for the player, who is right there and has been at it: unless somebody is in danger, and not for long. */
    private boolean yields(LivingEntity target, int t) {
        if (!Reflex.boss(target)) return false;
        ServerPlayer lead = this.who.lead();
        if (lead == null || target != prey(lead) || lead.tickCount - lead.getLastHurtMobTimestamp() > 45 || lead.distanceToSqr(target) > 36 || this.share(lead) < 0.45F || this.share(this.who) < 0.4F) return false;
        if (target.getHealth() > this.who.getAttributeValue(Attributes.ATTACK_DAMAGE) * 2.6 + 10) return false;
        if (t - this.yielding > 260) {
            this.yielding = t;
            Quips.say(this.who, "fight.boss", 900);
        }
        return t - this.yielding < 120;
    }

    private boolean level(LivingEntity target) {
        return Math.abs(target.getY() - this.who.getY()) < 1.2;
    }

    /** The shield is up while the arm rests. */
    private void guard(LivingEntity target, double gap, boolean ready) {
        if (!Arms.shield(this.who.getOffhandItem())) return;
        if (this.who.tickCount < this.braced) return;
        int left = this.ready - this.who.tickCount;
        boolean aimed = target instanceof Mob mob && mob.getTarget() == this.who;
        boolean up = gap < 9 && (aimed || this.style == Style.TANK) && (left > 4 || gap > this.reach() + 1.5 && gap < 9);
        if (up && !this.who.isUsingItem()) this.who.startUsingItem(InteractionHand.OFF_HAND);
        else if (!up && this.who.isUsingItem() && this.who.getUsedItemHand() == InteractionHand.OFF_HAND) this.who.stopUsingItem();
        if (this.style != Style.TANK || this.who.tickCount < this.taunt) return;
        // "over here!": whoever is after the others comes to the one with the shield
        int n = 0;
        for (Mob mob : this.who.level().getEntitiesOfClass(Mob.class, this.who.getBoundingBox().inflate(9, 4, 9), m -> m.getTarget() != this.who && this.ours(m.getTarget()) && m.getMaxHealth() < 300 && this.fair(m))) {
            mob.setTarget(this.who);
            n++;
        }
        if (n == 0) {
            this.taunt = this.who.tickCount + 20;
            return;
        }
        this.taunt = this.who.tickCount + 160;
        Folks.shout(this.who);
        this.who.playSound(SoundEvents.SHIELD_BLOCK.value(), 1, 0.7F);
        ((ServerLevel) this.who.level()).sendParticles(ParticleTypes.ANGRY_VILLAGER, this.who.getX(), this.who.getY() + 2.1, this.who.getZ(), 3, 0.3, 0.1, 0.3, 0);
        if (this.who.getRandom().nextInt(3) == 0) Said.tell(this.who, Said.pick("bond.dragon_realms.taunt", this.who.getRandom()));
    }

    // ---- from afar

    /** Whether a friend stands where the shot would go. */
    private boolean blocked(ServerLevel level, LivingEntity target) {
        Vec3 from = this.who.getEyePosition(), to = target.getBoundingBox().getCenter();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1), e -> e != this.who && e != target && this.ours(e))) if (e.getBoundingBox().inflate(0.35).clip(from, to).isPresent()) return true;
        return false;
    }

    /** Keeps a good distance, with a clear view. @return whether from here it can be hit */
    private boolean stand(ServerLevel level, LivingEntity target, double gap, boolean seen, double least, double most) {
        Vec3 way = target.position().subtract(this.who.position()).horizontal();
        boolean free = seen && (this.who.tickCount % 4 != 0 && this.draw + this.cast > 0 || this.barred > 8 || !this.blocked(level, target));
        if (!seen || gap > most) {
            this.who.stride.go(target.position(), Stride.RUN, 2);
            return false;
        }
        this.face(target);
        if (gap < least) {
            // back, but not away from the player
            Vec3 back = way.normalize().reverse();
            Vec3 centre = this.centre(this.who.lead());
            if (centre != null && centre.distanceToSqr(this.who.position()) > 49) back = back.add(centre.subtract(this.who.position()).horizontal().normalize().scale(1.1));
            if (!this.step(level, back, Stride.WALK * 1.15) && !this.step(level, way.yRot(2.2F * this.round), Stride.WALK * 1.15)) {
                this.round = -this.round;
                this.step(level, way.yRot(1.6F * this.round), Stride.WALK);
            }
        } else if (!free) {
            // a friend stands before the arrow: round them, quickly
            this.barred++;
            if (!this.step(level, way.yRot((gap > 12 ? 0.8F : 1.35F) * this.round), Stride.RUN)) this.round = -this.round;
        } else {
            if (this.draw + this.cast == 0 && this.who.tickCount < this.ready) this.barred = 0;
            this.who.getNavigation().stop();
            // whoever stands still is easy to hit
            if (this.cast == 0 && this.who.onGround()) {
                if (this.who.tickCount >= this.turns) {
                    this.turns = this.who.tickCount + 16 + this.who.getRandom().nextInt(30);
                    this.round = -this.round;
                }
                Vec3 aside = way.normalize().yRot((float) (Math.PI / 2) * this.round);
                // not left behind when the others drive it before them
                if (gap > 12) aside = aside.scale(0.6).add(way.normalize());
                Vec3 centre = this.centre(this.who.lead());
                if (centre != null && centre.distanceToSqr(this.who.position()) > 100) aside = aside.add(centre.subtract(this.who.position()).horizontal().normalize().scale(0.8));
                if (!this.step(level, aside, Stride.WALK * (this.draw > 0 ? 0.5 : 0.8))) this.round = -this.round;
            }
        }
        return free;
    }

    private int turns;
    /** for how long somebody of their own has been in the way of the shot: some steps to the side, and then it flies past them all the same */
    private int barred;

    private static final java.util.Optional<net.minecraft.core.Holder.Reference<net.minecraft.world.entity.ai.attributes.Attribute>> DRAW = net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.get(net.minecraft.resources.Identifier.parse("dragon_arsenal:draw_speed"));

    private void shoot(ServerLevel level, LivingEntity target, double gap, boolean seen) {
        boolean free = this.stand(level, target, gap, seen, target instanceof Creeper ? 7.5 : 6, 24);
        ItemStack bow = this.who.getMainHandItem();
        Arm arm = Arm.of(bow);
        if (arm.thrown()) {
            if (!free || this.who.tickCount < this.ready) return;
            this.who.swingForAttack(InteractionHand.MAIN_HAND);
            this.who.hurl(level, target, arm, 1);
            this.ready = this.who.tickCount + arm.ticks + this.who.getRandom().nextInt(10);
            return;
        }
        if (!Arms.shoots(bow)) {
            this.who.dress();
            return;
        }
        if (!free) {
            if (this.draw > 0 && !seen) {
                this.who.stopUsingItem();
                this.draw = 0;
            }
            return;
        }
        if (this.draw == 0) {
            if (this.who.tickCount < this.ready) return;
            this.who.startUsingItem(InteractionHand.MAIN_HAND);
        }
        boolean cross = arm == Arm.CROSSBOW;
        // the clothes of an archer, and what it is made of, are worth as much to them as to a player
        double quick = DRAW.map(a -> this.who.getAttributes().hasAttribute(a) ? Math.max(1, this.who.getAttributeValue(a)) : 1.0).orElse(1.0);
        if (++this.draw < (cross ? 25 : 20) / quick) return;
        this.who.stopUsingItem();
        this.draw = 0;
        this.ready = this.who.tickCount + (cross ? 14 : 8) + this.who.getRandom().nextInt(6);
        double speed = cross ? 3.1 : 2.7;
        AbstractArrow shot = ProjectileUtil.getMobArrow(this.who, this.who.chores.arrow(target), 1, bow);
        shot.pickup = AbstractArrow.Pickup.DISALLOWED;
        shot.setBaseDamage(this.who.might() / 3.4 * (cross ? 1.15 : 1) * (1 + Math.max(0, dragonrealms.saga.Outfit.worth(bow) - 2) * 0.09) * this.who.seasoned(target));
        // where it will be when the arrow gets there
        Vec3 to = target.position().add(target.getDeltaMovement().multiply(1, 0, 1).scale(gap / speed)), from = shot.position();
        double x = to.x - from.x, z = to.z - from.z, flat = Math.sqrt(x * x + z * z), y = target.getY(0.55) - from.y;
        shot.shoot(x, y + flat * flat * 0.05 / (2 * speed * speed) * 1.25, z, (float) speed, 1.2F);
        level.addFreshEntity(shot);
        this.who.playSound(cross ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.ARROW_SHOOT, 0.8F, 1 / (this.who.getRandom().nextFloat() * 0.4F + 0.8F));
    }

    /** Magic of the books if there is any, and else a plain spark. */
    private void cast(ServerLevel level, LivingEntity target, double gap, boolean seen) {
        boolean holy = this.style == Style.HEALER;
        if (gap < 2.4 && this.cast == 0 && Arms.damage(this.gear(Soul.WEAPON)) > 3 && !(target instanceof Creeper)) {
            this.strike(level, target, gap, seen);
            return;
        }
        boolean free = this.stand(level, target, gap, seen, 6, 17);
        if (this.cast > 0) {
            this.who.act(Act.CAST);
            if (level.getRandom().nextInt(2) == 0) level.sendParticles(holy ? ParticleTypes.END_ROD : ParticleTypes.ENCHANT, this.who.getX(), this.who.getY(0.8), this.who.getZ(), 2, 0.4, 0.4, 0.4, 0.02);
            if (--this.cast > 0) return;
            this.who.act(Act.IDLE);
            this.who.swingForAttack(InteractionHand.MAIN_HAND);
            this.who.lookAt(target, 180, 90);
            int rest = Arms.MAGIC ? Arcana.cast(level, this.who, target, holy, this.spell, this.who.spellForce() * (float) this.who.seasoned(target)) : Blows.spark(level, this.who, target);
            this.ready = this.who.tickCount + rest;
            this.spell++;
            return;
        }
        if (free && this.who.tickCount >= this.ready) this.cast = 12;
    }

    // ---- wounds of one's own and of others

    private float share(LivingEntity e) {
        return e.getHealth() / Math.max(1, e.getMaxHealth());
    }

    private boolean weak() {
        float share = this.share(this.who);
        return share < (this.style == Style.TANK ? 0.16F : 0.22F);
    }

    /** Behind the player, or away from everybody. */
    private void retreat(ServerLevel level, @Nullable ServerPlayer lead, LivingEntity target) {
        if (this.who.getRandom().nextInt(160) == 0) Said.tell(this.who, Said.pick("bond.dragon_realms.weak", this.who.getRandom()));
        Vec3 from = target.position(), away = this.who.position().subtract(from).horizontal().normalize();
        if (lead != null && lead.distanceToSqr(this.who) > 9) {
            Vec3 behind = lead.position().subtract(from).horizontal().normalize().scale(3.5).add(lead.position()), floor = Ground.floor(level, behind, 2);
            this.who.stride.go(floor == null ? lead.position() : floor, Stride.DASH, 1);
            return;
        }
        if (target.distanceToSqr(this.who) > 64) return;
        Vec3 floor = Ground.floor(level, this.who.position().add(away.scale(6)), 3);
        if (floor != null) this.who.stride.go(floor, Stride.DASH, 1);
        else {
            double gap = Math.sqrt(this.who.getBoundingBox().distanceToSqr(target.getBoundingBox().getCenter())) - target.getBbWidth() / 2;
            if (!this.shoots) this.strike(level, target, gap, this.who.hasLineOfSight(target));
        }
    }

    private int find(java.util.function.Predicate<ItemStack> what) {
        var pack = this.who.bond().pack;
        for (int i = 0; i < pack.getContainerSize(); i++) if (!pack.getItem(i).isEmpty() && what.test(pack.getItem(i))) return i;
        return -1;
    }

    private static boolean cures(ItemStack stack) {
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null || !stack.is(Items.POTION) && !stack.is(Items.SPLASH_POTION)) return false;
        for (var e : contents.getAllEffects()) if (e.is(MobEffects.INSTANT_HEALTH) || e.is(MobEffects.REGENERATION)) return true;
        return false;
    }

    /** Potions in need, food in peace. */
    private boolean consume(ServerLevel level, @Nullable ServerPlayer lead) {
        int t = this.who.tickCount;
        if (this.using >= 0) {
            this.who.stride.stop();
            ItemStack stack = this.who.bond().pack.getItem(this.using);
            this.who.act(this.eats ? Act.EAT : Act.DRINK);
            if (t % 5 == 0) this.who.playSound(this.eats ? SoundEvents.GENERIC_EAT.value() : SoundEvents.GENERIC_DRINK.value(), 0.5F, 1);
            if (t < this.use && !stack.isEmpty()) return true;
            if (!stack.isEmpty()) {
                if (this.eats) {
                    var food = stack.get(DataComponents.FOOD);
                    this.who.heal(food == null ? 2 : food.nutrition() * 1.6F);
                    Charms.eaten(this.who);
                } else {
                    stack.get(DataComponents.POTION_CONTENTS).applyToLivingEntity(this.who, 1);
                    this.who.chores.keep(new ItemStack(Items.GLASS_BOTTLE));
                }
                stack.shrink(1);
            }
            this.using = -1;
            this.who.act(Act.IDLE);
            this.who.dress();
            return false;
        }
        if (t < this.mend || t % 5 != 0) return false;
        // to the player first, who may be about to die
        if (lead != null && this.share(lead) < 0.35F && lead.distanceToSqr(this.who) < 36 && this.who.hasLineOfSight(lead)) {
            int i = this.find(Battle::cures);
            if (i >= 0) {
                ItemStack stack = this.who.bond().pack.getItem(i);
                stack.get(DataComponents.POTION_CONTENTS).applyToLivingEntity(lead, 1);
                stack.shrink(1);
                this.who.swingForAttack(InteractionHand.MAIN_HAND);
                level.playSound(null, lead, SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 0.8F, 1.1F);
                level.sendParticles(ParticleTypes.HEART, lead.getX(), lead.getY(1.1), lead.getZ(), 5, 0.4, 0.3, 0.4, 0);
                Said.tell(this.who, Said.pick("bond.dragon_realms.potion", this.who.getRandom()));
                this.mend = t + 160;
                return false;
            }
        }
        float share = this.share(this.who);
        boolean near = this.target != null && this.target.distanceToSqr(this.who) < 20;
        if (share < 0.4F && !near) {
            int i = this.find(Battle::cures);
            if (i >= 0) return this.begin(i, false, 26);
        }
        if (share < 0.5F && this.target != null && !near && this.who.hurtTime == 0 && this.alone(level, 5)) {
            int i = this.find(s -> s.has(DataComponents.FOOD) && !Chores.awful(s));
            if (i >= 0) {
                Quips.say(this.who, "fight.eat", 500);
                return this.begin(i, true, 30);
            }
        }
        if (share < 0.75F && this.target == null) {
            int i = this.find(s -> s.has(DataComponents.FOOD) && !Chores.awful(s));
            if (i >= 0) return this.begin(i, true, 30);
        }
        this.mend = t + 10;
        return false;
    }

    /** Nobody with a blade is as near as that. */
    private boolean alone(ServerLevel level, double range) {
        return level.getEntitiesOfClass(Mob.class, this.who.getBoundingBox().inflate(range, 3, range), m -> m.isAlive() && m.getTarget() == this.who && !this.aims(m)).isEmpty();
    }

    /** until when they get their breath back, when that is allowed again, and where */
    private int breather, breathes;
    @Nullable
    private Vec3 cover;

    /** Half dead already and with something against it in the bag: out of reach, behind a tree if there is one, and only then on. */
    private boolean breathes(ServerLevel level, LivingEntity target, @Nullable ServerPlayer lead) {
        int t = this.who.tickCount;
        if (t >= this.breather) {
            this.cover = null;
            if (t < this.breathes || this.sporting() || this.share(this.who) > 0.42F || target == this.ordered && this.share(this.who) > 0.25F || this.find(s -> cures(s) || s.has(DataComponents.FOOD) && !Chores.awful(s)) < 0) return false;
            this.breather = t + 110;
            this.breathes = t + 420;
            this.cover = this.cover(level, target);
            this.who.stopUsingItem();
            Quips.say(this.who, lead != null && this.who.getRandom().nextBoolean() ? "fight.cover" : "fight.back", 300);
            if (lead != null) for (Companion c : level.getEntitiesOfClass(Companion.class, this.who.getBoundingBox().inflate(16), c -> c != this.who && c.awake() && this.ours(c))) c.battle.think = 0;
        }
        if (this.share(this.who) > 0.75F) {
            this.breather = 0;
            return false;
        }
        Vec3 from = target.position();
        if (this.cover != null && this.cover.distanceToSqr(this.who.position()) > 0.7 && from.distanceToSqr(this.cover) > 9) {
            this.who.stride.go(this.cover, Stride.DASH, 0);
            return true;
        }
        this.cover = null;
        double far = this.who.distanceToSqr(target);
        if (far > 64) {
            this.who.stride.stop();
            return true;
        }
        Vec3 away = this.who.position().subtract(from).horizontal().normalize();
        for (int i = 0; i < 5; i++) {
            Vec3 to = Ground.floor(level, this.who.position().add(away.yRot((i + 1) / 2 * (i % 2 == 0 ? 0.6F : -0.6F)).scale(7)), 3);
            if (to == null) continue;
            this.who.stride.go(to, Stride.DASH * 1.05, 1);
            return true;
        }
        this.breather = 0;
        return false;
    }

    /** Somewhere close that the enemy does not see. */
    @Nullable
    private Vec3 cover(ServerLevel level, LivingEntity from) {
        if (!this.aims(from)) return null;
        Vec3 best = null;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 6, r = i < 12 ? 3 : 6;
            Vec3 to = Ground.floor(level, this.who.position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1);
            if (to == null || to.distanceToSqr(from.position()) < 16) continue;
            double far = to.distanceToSqr(this.who.position());
            if (far >= least || level.clip(new net.minecraft.world.level.ClipContext(from.getEyePosition(), to.add(0, 1.4, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, from)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) continue;
            least = far;
            best = to;
        }
        return best;
    }

    private boolean begin(int slot, boolean eats, int ticks) {
        this.using = slot;
        this.eats = eats;
        this.use = this.who.tickCount + ticks;
        this.mend = this.use + 30;
        this.who.stopUsingItem();
        this.who.dress();
        return true;
    }

    private int heal, tending;
    @Nullable
    private LivingEntity patient;

    /** Hands that heal: of a priest always, and of whoever has learnt it. */
    private boolean tend(ServerLevel level, @Nullable ServerPlayer lead) {
        int t = this.who.tickCount;
        boolean priest = this.style == Style.HEALER;
        if (this.tending > 0) {
            if (this.patient == null || !this.patient.isAlive() || this.patient.distanceToSqr(this.who) > 256) {
                this.tending = 0;
                return false;
            }
            this.who.getNavigation().stop();
            this.face(this.patient);
            this.who.getLookControl().setLookAt(this.patient, 40, 40);
            this.who.act(Act.CAST);
            if (--this.tending > 0) return true;
            this.who.act(Act.IDLE);
            this.heal = t + (priest ? 66 : 240);
            for (LivingEntity e : priest ? level.getEntitiesOfClass(LivingEntity.class, this.patient.getBoundingBox().inflate(3), e -> this.ours(e) && e.isAlive()) : List.of(this.patient)) {
                e.heal((4 + this.who.bond().level * 0.13F) * (1 + this.who.saga().boon(Boon.HEAL)));
                for (var bad : List.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.SLOWNESS, MobEffects.WEAKNESS)) e.removeEffect(bad);
                level.sendParticles(ParticleTypes.HEART, e.getX(), e.getY(1.1), e.getZ(), 4, 0.4, 0.3, 0.4, 0);
                if (Arms.MAGIC) Arcana.light(level, e);
            }
            level.playSound(null, this.patient, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.2F, 0.9F);
            return false;
        }
        if (t < this.heal || t % 6 != 0) return false;
        float worst = this.target != null ? 0.72F : 0.86F;
        LivingEntity patient = null;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.who.getBoundingBox().inflate(14, 6, 14), e -> e.isAlive() && this.ours(e) && !(e instanceof Companion c && c.down()) && !e.isSpectator())) {
            float share = this.share(e) - (e == lead ? 0.12F : 0);
            if (share < worst) {
                worst = share;
                patient = e;
            }
        }
        // somebody on the floor comes before everything
        if (this.aid(level)) return true;
        if (patient == null) return false;
        if (!this.who.hasLineOfSight(patient) || patient.distanceToSqr(this.who) > 144) {
            this.who.stride.go(patient.position(), Stride.RUN, 2);
            return worst < 0.5F;
        }
        this.patient = patient;
        this.tending = 12;
        return true;
    }

    /** Helps up whoever of the band lies on the floor. */
    private boolean aid(ServerLevel level) {
        if (this.target != null && this.target.distanceToSqr(this.who) < 16) return false;
        for (Companion c : level.getEntitiesOfClass(Companion.class, this.who.getBoundingBox().inflate(16, 6, 16), Companion::down)) {
            if (c.distanceToSqr(this.who) > 4) this.who.stride.go(c.position(), Stride.RUN, 1);
            else {
                if (!this.who.stride.idle()) this.who.stride.stop();
                this.face(c);
                this.who.act(Act.KNEEL_AID);
                c.help(this.who, 1);
                if (!c.down()) this.who.act(Act.IDLE);
            }
            return true;
        }
        if (this.who.act() == Act.KNEEL_AID) this.who.act(Act.IDLE);
        return false;
    }

    /** The blow itself: from behind, by surprise, lucky. */
    float power(LivingEntity target, DamageSource source) {
        // bosses are for the player to bring down: there they only help. Everything else gets all they have
        float power = Reflex.boss(target) ? 0.62F : 1;
        // what a relic does by itself is no blow of the arm
        boolean own = source.getDirectEntity() == this.who && source.is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK);
        if (own && this.style == Style.THIEF) {
            boolean behind = Vec3.directionFromRotation(0, target.getYRot()).dot(this.who.position().subtract(target.position()).horizontal().normalize()) < -0.1;
            if (behind) power += 0.4F;
        }
        if (own && this.heavy) power += 0.3F + Charms.critical(this.who);
        if (own && this.who.lent()) power *= Twin.share();
        return power * (own ? this.repertoire.power(target) : 1) * Blows.power(this.who, target, own) * this.perk.power();
    }

    /** whom they have already spoken of */
    @Nullable
    private LivingEntity called;
    private int calling;

    /** In few words, as people do who fight side by side: whom I take, where they come from, who needs a hand. */
    private void calls(ServerLevel level, LivingEntity target, @Nullable ServerPlayer lead) {
        int t = this.who.tickCount;
        if (t % 10 != 0) return;
        if (lead != null && t >= this.calling && this.share(lead) < 0.35F && target instanceof Mob mob && mob.getTarget() == lead && this.who.distanceToSqr(lead) < 200) {
            this.calling = t + 260;
            Quips.say(this.who, "fight.lead", 400, lead.getGameProfile().name());
            return;
        }
        // of game and of people there is nothing to call out
        if (this.called == target || t < this.calling || !(target instanceof Enemy)) return;
        this.called = target;
        this.calling = t + 120;
        if (this.who.getRandom().nextInt(3) == 0) return;
        Component name = target.getType().getDescription();
        if (target instanceof com.iafenvoy.iceandfire.entity.DragonBaseEntity d) {
            if (Quips.has("dragon." + d.dragonType.name())) Quips.say(this.who, "dragon." + d.dragonType.name(), 4000);
            return;
        }
        if (target.getMaxHealth() >= 150) {
            if (t >= this.shout) Said.tell(this.who, Said.pick("bond.dragon_realms.big", this.who.getRandom()));
            this.shout = t + 900;
            return;
        }
        int n = 0;
        for (Mob m : level.getEntitiesOfClass(Mob.class, this.who.getBoundingBox().inflate(12, 5, 12), m -> m.isAlive() && this.ours(m.getTarget()))) if (m.getTarget() == this.who || lead != null) n++;
        String key = target instanceof Creeper ? "fight.creeper" : n >= 4 ? "fight.many" : target.getY() - this.who.getY() > 4 ? "fight.high" : this.aims(target) ? "fight.archer" : n >= 2 ? "fight.mine" : "fight.one";
        Quips.say(this.who, key, key.equals("fight.one") ? 700 : 260, key.equals("fight.many") ? n : name);
    }
}
