package dragonrealms.people;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import dragonheroes.Race;
import dragonrealms.bond.Arms;
import dragonrealms.bond.Soul;
import dragonrealms.faith.Crusades;
import dragonrealms.faith.Regalia;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.saga.Arcana;
import dragonrealms.saga.Arm;
import dragonrealms.saga.Blows;
import dragonrealms.saga.Boon;
import dragonrealms.saga.Craft;
import dragonrealms.saga.Feats;
import dragonrealms.saga.Outfit;
import dragonrealms.saga.Saga;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Arms and how they are used: monsters that come close, whoever the law points at, and whoever strikes first. How strong somebody is, what they fight with and what they can do
 * with it comes out of their {@link Saga}. Those who live from their work take up arms as well, if they dare: {@link #defend}.
 */
final class Fight {
    /** so many at once go for the same one, the others wait for their turn */
    private static final int ATTACK = 3;

    private final Citizen who;
    /** what is in the hand for those who are close, and for those who are not */
    private Arm arm = Arm.SWORD, far = Arm.FISTS;
    private ItemStack weapon = ItemStack.EMPTY, distant = ItemStack.EMPTY;
    /** fights from afar if there is room for it */
    private boolean shooter;
    private boolean afar;
    final Feats feats;
    private int spells;
    /** has taken up arms for once, until this tick; 0 if not */
    private int armed;
    /** only for practice: nobody gets hurt */
    private boolean friendly;
    /** the hands hold something for a lesson or a drill, and keep it until it is over */
    boolean lesson;
    private int side = 1;
    @Nullable
    private LivingEntity target;
    /** the one that the law wants: until calmed */
    @Nullable
    private ServerPlayer wanted;
    private int next, look, lost, draw, until;
    @Nullable
    private Vec3 last, heading, stuckAt;
    private int stuck, hunts, place = -1;
    /** gets its breath back until then; 0 if it has not done so in this fight */
    private int backUntil;
    private boolean blocked;
    /** looks for somebody around there */
    @Nullable
    private Vec3 seek;
    private int seekUntil, seekNext, seekStep;
    private float seekYaw;
    private boolean active;

    Fight(Citizen who) {
        this.who = who;
        this.feats = new Feats(who);
    }

    // ---- arms

    /** Strength and weapon, when somebody is born and whenever they have learnt something. */
    void arm() {
        this.lesson = false;
        Guise g = this.who.guise();
        Saga s = this.who.saga();
        double health, armor = 0, weight = 0;
        if (g.job().fights) {
            boolean knight = g.job() == Job.KNIGHT;
            health = (knight ? 130 : g.kind().walled() ? 80 : g.kind() == Kind.TOWN ? 55 : 40) * this.rise(s);
            armor = (knight ? 18 : g.kind().walled() ? 15 : g.kind() == Kind.TOWN ? 11 : 8) + Math.max(0, s.level() - 24) * 0.1;
            weight = knight ? 0.6 : 0.3;
        } else {
            health = (g.job() == Job.LORD ? 40 : 20) + (s.level() - 1) * 1.1;
            armor = (s.level() - 1) * 0.18;
        }
        if (g.race() == Race.ORC || g.race() == Race.STONEKIN || g.race() == Race.DRAGONBORN) health *= 1.15;
        this.who.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health * (1 + s.boon(Boon.HEALTH)));
        this.who.getAttribute(Attributes.ARMOR).setBaseValue(armor * (1 + s.boon(Boon.ARMOR)));
        this.who.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(weight);
        this.who.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.25 * (1 + s.boon(Boon.SPEED)));
        this.stand();
    }

    /** What years of service make of a guard: 1 for one who has served as long as most. */
    private double rise(Saga s) {
        return Math.clamp(1 + 0.02 * (s.level() - Saga.common(this.who.guise()) - 3), 0.8, 1.85);
    }

    /** What a blow is worth without the weapon; arrows count on it too. */
    private double strength() {
        Guise g = this.who.guise();
        Saga s = this.who.saga();
        double damage = !g.job().fights ? Outfit.blow(s.level()) - 0.6 : (g.job() == Job.KNIGHT ? 7 : g.kind().walled() ? 4.5 : g.kind() == Kind.TOWN ? 3.5 : 2.5) * this.rise(s);
        return g.race() == Race.ORC || g.race() == Race.STONEKIN || g.race() == Race.DRAGONBORN ? damage * 1.08 : damage;
    }

    /** a blow of a champion of a tournament, or 0 */
    private double fixed;

    void fixed(double blow) {
        this.fixed = blow;
        this.weigh(this.who.getMainHandItem());
    }

    /** The same blow whatever it is that the hands hold: only how it is done differs, and what it is made of. */
    private void weigh(ItemStack weapon) {
        this.who.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(this.worth(weapon) - GuardArms.bonus(weapon));
    }

    double blow() {
        return this.worth(this.weapon.isEmpty() ? this.who.saga().gear(Soul.WEAPON) : this.weapon);
    }

    private double worth(ItemStack weapon) {
        Saga s = this.who.saga();
        Arm arm = Arm.of(weapon);
        boolean trained = this.who.job().fights;
        double blow = (this.strength() + (trained ? 5 : 0)) * (trained ? 0.88 : 1) * arm.force * (1 + s.boon(Boon.DAMAGE)) + (Outfit.worth(weapon) - 2) * (trained ? 0.45 : 0.35);
        // the armour of one of the churches strikes harder, that of the other one lasts longer: here they are equals
        blow /= 1 + 0.028 * dragonrealms.faith.item.Garment.worn(this.who, dragonrealms.faith.item.Garment.Suit.INFERNAL);
        if (this.fixed > 0) blow = this.fixed * arm.force;
        if (this.who.outlaw()) blow = (7.5 + s.level() * 0.06) * arm.force;
        return blow;
    }

    /** What an arrow or a spell of this one is worth. */
    double might() {
        return this.who.outlaw() ? 2.5 : this.strength() * (1 + this.who.saga().boon(Boon.SHOT));
    }

    /** Takes the weapon of this one in the hand. */
    void stand() {
        Guise g = this.who.guise();
        Saga s = this.who.saga();
        if (this.who.outlaw()) {
            ItemStack held = this.who.getMainHandItem();
            this.shooter = Arm.of(held).shoots();
            if (this.shooter) this.distant = held.copy();
            if (this.weapon.isEmpty()) this.weapon = this.shooter ? Outfit.common(Arm.DAGGER) : held.copy();
            this.arm = Arm.of(this.weapon);
            this.far = Arm.of(this.distant);
            this.weigh(held);
            return;
        }
        this.weapon = this.distant = ItemStack.EMPTY;
        if (!g.job().fights) return;
        GuardArms.Kind livery = this.livery(s);
        if (livery == GuardArms.Kind.BOW) {
            this.distant = GuardArms.of(g.faith(), livery);
            this.weapon = GuardArms.of(g.faith(), GuardArms.Kind.SWORD);
            this.shooter = true;
        } else {
            this.weapon = livery != null ? GuardArms.of(g.faith(), livery) : s.gear(Soul.WEAPON).copy();
            if (livery == null) this.distant = s.gear(Soul.BOW).copy();
            this.shooter = livery == null && !this.distant.isEmpty() && s.arms() == Craft.BOW;
            if (Arm.of(this.weapon).casts()) this.shooter = true;
        }
        this.arm = Arm.of(this.weapon);
        this.far = Arm.of(this.distant);
        this.stance(false);
        this.weigh(this.who.getMainHandItem());
        // the best of a city of one of the two churches wear its plate
        if (g.faith() != Faith.OLD && (g.job() == Job.KNIGHT || g.kind().walled() && g.dice(33) % 3 == 0))
            for (ArmorType type : new ArmorType[]{ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS}) this.who.hold(type.getSlot(), Regalia.plate(g.faith(), type));
    }

    /** The arms that the place gives to its guards; null for those who have earned or got some of their own. */
    private GuardArms.@Nullable Kind livery(Saga s) {
        Guise g = this.who.guise();
        if (g.job() == Job.KNIGHT) return GuardArms.Kind.SWORD;
        if (s.owns(Soul.WEAPON) || s.level() > 34 || g.dice(34) % 100 >= 55) return null;
        int d = g.dice(31) % 10;
        // halberds are for those who watch over walls and halls
        return d < (g.race() == Race.ELF ? 5 : 2) ? GuardArms.Kind.BOW : d < 6 ? !g.kind().small() && g.dice(9) % 2 == 0 ? GuardArms.Kind.HALBERD : GuardArms.Kind.SPEAR : g.race() == Race.DWARF || g.race() == Race.ORC || g.race() == Race.STONEKIN ? GuardArms.Kind.AXE : GuardArms.Kind.SWORD;
    }

    /** With this in the hand. */
    private void take(boolean afar) {
        ItemStack stack = afar ? this.distant : this.weapon;
        this.afar = afar;
        if (this.friendly) stack = Outfit.wooden(this.arm);
        this.who.wield(EquipmentSlot.MAINHAND, stack);
        this.weigh(stack);
        this.draw = 0;
        ItemStack other = afar || this.arm.two() || this.arm.casts() && !afar ? ItemStack.EMPTY : this.arm == Arm.DAGGER ? this.who.saga().gear(Soul.SIDE) : this.who.job().fights ? this.shield() : this.who.saga().gear(Soul.SIDE);
        if (this.friendly && this.arm == Arm.DAGGER) other = Outfit.wooden(Arm.DAGGER);
        if (this.who.job() != Job.KNIGHT) this.who.wield(EquipmentSlot.OFFHAND, other);
    }

    // ---- arms for once

    /** Whether this one, who does not live from fighting, would stand up to somebody. */
    boolean dares(LivingEntity enemy) {
        Citizen w = this.who;
        if (w.fights() || w.outlaw() || w.guise().age().child() || w.isCaptive() || w.getHealth() < w.getMaxHealth() * 0.4F || w.role().equals("ward") || w.role().equals("wounded")) return false;
        Saga s = w.saga();
        double courage = 0.25 + s.level() * 0.045 + s.boon(Boon.COURAGE) + (Minds.is(w, Trait.BRAVE) ? 0.7 : 0) - (Minds.is(w, Trait.SHY) ? 0.8 : 0) + (w.getHealth() / w.getMaxHealth() - 1);
        double danger = enemy instanceof ServerPlayer p ? 1.1 + dragonheroes.Stat.level(dragonheroes.Hero.of(p)) * 0.02 : enemy instanceof Citizen c ? 0.5 + c.saga().level() * 0.03 : enemy.getMaxHealth() / 32;
        if (enemy instanceof net.minecraft.world.entity.monster.Creeper) danger += 1.2;
        return enemy.getMaxHealth() < 140 && courage > danger;
    }

    /** Takes up what they have at hand against this one, and puts it away again when it is over. Works for everybody. */
    void defend(LivingEntity enemy, int ticks) {
        Citizen w = this.who;
        if (w.guise().age().child() || w.isCaptive()) return;
        if (w.fights() && this.armed == 0) {
            this.provoked(enemy);
            return;
        }
        if (this.armed == 0) this.prepare();
        this.armed = w.tickCount + ticks;
        this.aim(enemy, w.tickCount + ticks);
    }

    private void prepare() {
        Saga s = this.who.saga();
        this.who.routine.leave();
        this.weapon = s.gear(Soul.WEAPON).copy();
        this.distant = s.gear(Soul.BOW).copy();
        this.arm = Arm.of(this.weapon);
        this.far = Arm.of(this.distant);
        this.shooter = this.arm.casts() || !this.distant.isEmpty() && s.arms() == Craft.BOW;
    }

    /** Fights although it is not their trade. */
    boolean armed() {
        return this.armed > 0;
    }

    /** A bout for practice with somebody: wooden arms, and no harm done. */
    void spar(LivingEntity other, int ticks) {
        Citizen w = this.who;
        if (!w.job().fights) {
            this.prepare();
            this.armed = w.tickCount + ticks;
        }
        w.routine.leave();
        this.friendly = true;
        this.aim(other, w.tickCount + ticks);
        // a moment to look each other in the eye
        this.next = w.tickCount + 34 + w.getRandom().nextInt(10);
    }

    boolean friendly() {
        return this.friendly;
    }

    /** Whether it is right to hit this one now. */
    boolean foe(LivingEntity e) {
        Citizen w = this.who;
        if (e == this.target || e == this.wanted) return true;
        if (this.friendly || w.sides(e)) return false;
        if (e instanceof Citizen c) return c.outlaw(w) || c.fight.target != null && (c.fight.target == w || w.sides(c.fight.target)) && !c.fight.friendly;
        return e instanceof Mob m && (m.getTarget() != null && w.sides(m.getTarget()) || Beasts.foe(m, w));
    }

    /** With the arms of its faith. */
    private ItemStack shield() {
        ItemStack stack = new ItemStack(Items.SHIELD);
        var patterns = this.who.level().registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
        var arms = new BannerPatternLayers.Builder();
        DyeColor field = switch (this.who.guise().faith()) {
            case CATHOLIC -> {
                arms.add(patterns.getOrThrow(BannerPatterns.STRAIGHT_CROSS), DyeColor.RED).add(patterns.getOrThrow(BannerPatterns.BORDER), DyeColor.YELLOW);
                yield DyeColor.WHITE;
            }
            case SATANIC -> {
                arms.add(patterns.getOrThrow(BannerPatterns.CROSS), DyeColor.RED).add(patterns.getOrThrow(BannerPatterns.RHOMBUS_MIDDLE), DyeColor.BLACK).add(patterns.getOrThrow(BannerPatterns.CURLY_BORDER), DyeColor.RED);
                yield DyeColor.BLACK;
            }
            case OLD -> {
                arms.add(patterns.getOrThrow(BannerPatterns.FLOWER), DyeColor.LIME).add(patterns.getOrThrow(BannerPatterns.BORDER), DyeColor.BROWN);
                yield DyeColor.GREEN;
            }
        };
        stack.set(DataComponents.BASE_COLOR, field);
        stack.set(DataComponents.BANNER_PATTERNS, arms.build());
        return stack;
    }

    /** What the hands hold while nothing happens. */
    void stance(boolean dark) {
        if (this.who.isSleeping() || this.active || this.lesson || this.who.outlaw() || !this.who.job().fights) return;
        ItemStack stack = this.shooter && !this.distant.isEmpty() ? this.distant : this.weapon;
        if (this.who.job() != Job.KNIGHT || this.who.getMainHandItem().isEmpty()) this.who.hold(EquipmentSlot.MAINHAND, stack);
        // both hands on a bow or a long shaft: others bring the light
        boolean bow = Arm.of(stack).shoots(), both = Arm.of(stack).two();
        if (dark && (bow || !both)) this.who.hold(EquipmentSlot.OFFHAND, new ItemStack(this.who.guise().dice(8) % 3 == 0 ? Items.LANTERN : Items.TORCH));
        else if (this.who.job() != Job.KNIGHT || this.who.getOffhandItem().is(Items.TORCH) || this.who.getOffhandItem().is(Items.LANTERN)) this.who.hold(EquipmentSlot.OFFHAND, both ? ItemStack.EMPTY : this.arm == Arm.DAGGER ? this.who.saga().gear(Soul.SIDE) : this.shield());
    }

    // ---- whom

    boolean on() {
        return this.target != null;
    }

    @Nullable
    LivingEntity target() {
        return this.target;
    }

    void chase(ServerPlayer culprit) {
        this.wanted = culprit;
        this.aim(culprit, Integer.MAX_VALUE);
    }

    void provoked(LivingEntity by) {
        if (by instanceof ServerPlayer player && (player.isCreative() || player.isSpectator())) return;
        this.aim(by, this.who.tickCount + 600);
        this.call(by, 26);
    }

    private void aim(LivingEntity target, int until) {
        if (this.target == target && this.until > until) return;
        if (this.who.visitor == target) Talk.shut(this.who);
        else if (!this.friendly) Talk.breaks(this.who, "fight");
        this.target = target;
        this.until = until;
        this.lost = 0;
        this.last = target.position();
        this.hunts = this.backUntil = 0;
        this.place = -1;
        if (this.who.isSleeping()) this.who.routine.leave();
    }

    void calm() {
        this.wanted = null;
        this.seek = null;
        if (this.target instanceof ServerPlayer) this.stop();
    }

    /** It is over, whoever the other one was. */
    void rest() {
        this.wanted = null;
        this.seek = null;
        if (this.target != null) this.stop();
    }

    void stop() {
        this.target = null;
        this.active = false;
        this.feats.stop();
        this.afar = false;
        this.who.setAggressive(false);
        this.who.stopUsingItem();
        this.who.getNavigation().stop();
        this.who.act(Act.IDLE);
        this.draw = 0;
        boolean played = this.friendly;
        this.friendly = false;
        if (this.armed > 0) {
            this.armed = 0;
            this.who.wield(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            this.who.wield(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        } else if (played) this.stand();
    }

    /** Those on the same side who are near and can fight. */
    private java.util.Collection<Citizen> mates() {
        if (this.who.town != null) return this.who.town.people();
        if (this.who.tickCount > this.lookedFor) {
            this.lookedFor = this.who.tickCount + 20;
            this.around = this.who.level().getEntitiesOfClass(Citizen.class, this.who.getBoundingBox().inflate(28, 8, 28), c -> c != this.who && c.isAlive() && this.who.sides(c));
        }
        return this.around;
    }

    private List<Citizen> around = List.of();
    private int lookedFor;

    /** Others who can fight and see to nothing else come too. */
    private void call(LivingEntity target, double range) {
        for (Citizen c : this.mates())
            if (c != this.who && c.fights() && c.fight.target == null && c.awake() && c.distanceToSqr(this.who) < range * range && !c.routine.follows()) {
                c.routine.leave();
                c.fight.aim(target, c.tickCount + 600);
            }
    }

    private boolean worth(LivingEntity target) {
        // nobody strikes who has given up
        if (target instanceof Citizen c && c.isCaptive()) return false;
        return target.isAlive() && !target.isRemoved() && (this.friendly || !(target instanceof ServerPlayer p && (p.isCreative() || p.isSpectator() || p.hasDisconnected())));
    }

    // ---- looking for somebody

    /** Something has happened there: goes and looks into every corner around for so many ticks. */
    void search(Vec3 at, int ticks) {
        if (this.on()) return;
        if (this.who.isSleeping()) this.who.stopSleeping();
        this.who.routine.leave();
        this.seek = at;
        this.seekUntil = this.who.tickCount + ticks;
        this.seekNext = 0;
        this.seekStep = 0;
    }

    boolean seeks() {
        return this.seek != null;
    }

    /** From the last place where something was seen, wider and wider, with a look around at every stop. */
    private boolean seek(ServerLevel level) {
        Citizen w = this.who;
        // whoever is spoken to stays, and looks for the rest afterwards
        if (this.seek == null || w.visitor != null) return false;
        if (w.tickCount > this.seekUntil) {
            this.seek = null;
            w.act(Act.IDLE);
            return false;
        }
        w.routine.doors(level);
        if (!w.getNavigation().isDone()) {
            w.act(Act.IDLE);
            this.seekNext = w.tickCount + 30 + w.getRandom().nextInt(30);
            return true;
        }
        if (w.tickCount < this.seekNext) {
            // left, right, behind the barrels
            w.act(Act.LOOK);
            if (w.tickCount % 14 == 0) this.seekYaw = w.getYRot() + (w.getRandom().nextFloat() - 0.5F) * 200;
            w.setYRot(net.minecraft.util.Mth.approachDegrees(w.getYRot(), this.seekYaw, 10));
            w.setYBodyRot(w.getYRot());
            w.setYHeadRot(w.getYRot());
            return true;
        }
        if (w.town != null && !w.town.mayPath()) return true;
        double wide = Math.min(16, 2 + this.seekStep++ * 1.8), turn = w.getRandom().nextDouble() * Math.PI * 2;
        BlockPos to = Room.start(level, BlockPos.containing(this.seek.x + Math.cos(turn) * wide, this.seek.y, this.seek.z + Math.sin(turn) * wide));
        this.seekNext = w.tickCount + 20;
        if (to != null && w.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 0, 1.12)) this.seekYaw = w.getYRot();
        return true;
    }

    // ---- how

    /** @return whether there is a fight that leaves no time for anything else */
    boolean tick(ServerLevel level) {
        Citizen w = this.who;
        if (!w.fights()) return false;
        if (this.target != null && (!worth(this.target) || this.target.level() != level || w.tickCount > this.until || this.target != this.wanted && this.target.distanceToSqr(w) > 34 * 34)) {
            if (this.target == this.wanted && !this.target.isAlive()) this.wanted = null;
            this.stop();
            if (this.wanted != null && worth(this.wanted) && this.wanted.level() == level) this.aim(this.wanted, Integer.MAX_VALUE);
        }
        this.feats.linger(level);
        if (this.target == null) {
            if (this.armed > 0 || this.friendly) {
                this.stop();
                return false;
            }
            if (w.isSleeping() || w.routine.near > 80) return false;
            if ((w.tickCount + w.getId()) % 25 == 0) this.watch(level);
            if (this.target == null) return this.seek(level);
        }
        LivingEntity t = this.target;
        if (!this.active) {
            this.active = true;
            this.lesson = false;
            this.seek = null;
            w.setAggressive(true);
            w.act(Act.IDLE);
            this.next = Math.max(this.next, w.tickCount + 6);
            if (w.outlaw()) this.stand();
            this.take(this.shooter && !this.distant.isEmpty() && t.distanceTo(w) > 5);
        }
        double far = t.distanceTo(w);
        boolean seen = w.tickCount % 5 == 0 ? w.sees(t) || far < 4 && w.hasLineOfSight(t) && !t.isInvisible() : this.lost == 0;
        if (w.tickCount % 5 == 0) this.lost = seen ? 0 : this.lost + 5;
        if (seen) {
            this.last = t.position();
            this.heading = t.getKnownMovement().multiply(1, 0, 1);
        } else if (this.lost > 260 && t != this.wanted) {
            Vec3 at = this.last;
            this.stop();
            if (at != null) this.search(at, 300);
            return true;
        }
        if (seen) w.getLookControl().setLookAt(t, 30, 40);
        w.routine.doors(level);
        if (!seen && this.lost > 40 && this.last != null && w.distanceToSqr(this.last) < 6) {
            // not here any more: where they were going, and from there around
            if (this.hunts == 0 && this.heading != null && this.heading.lengthSqr() > 1.0E-3) this.last = this.last.add(this.heading.normalize().scale(9));
            else {
                double turn = w.getRandom().nextDouble() * Math.PI * 2, wide = 5 + Math.min(14, this.hunts * 2);
                BlockPos to = Room.start(level, BlockPos.containing(this.last.x + Math.cos(turn) * wide, this.last.y, this.last.z + Math.sin(turn) * wide));
                if (to != null) this.last = Vec3.atBottomCenterOf(to);
            }
            this.hunts++;
        } else if (seen) this.hunts = 0;
        if (!this.friendly && this.retreats(level, t, far)) return true;
        double gap = far - t.getBbWidth() / 2 - 0.3;
        if (this.draw == 0 && this.feats.tick(level, t, gap, seen)) return true;
        if (this.arm.casts() && !this.friendly) {
            this.cast(level, t, far, seen);
            return true;
        }
        // from afar while there is room, and with steel in the hand when there is none
        if (!this.distant.isEmpty() && !this.friendly) {
            boolean high = t.getY() - w.getY() > 3.5;
            if (this.afar && gap < 3 && !high) this.take(false);
            else if (!this.afar && (this.shooter ? gap > 6 : gap > 8 && (high || w.tickCount % 200 < 60)) && gap < 18) this.take(true);
            else if (this.afar && !this.shooter && !high && gap < 5) this.take(false);
        }
        if (this.afar) this.shoot(level, t, far, seen);
        else this.strike(level, t, far, seen);
        return true;
    }

    /** What there is around that has to be fought. */
    private void watch(ServerLevel level) {
        Citizen w = this.who;
        if (w.outlaw()) {
            LivingEntity prey = level.getNearestPlayer(w, 20);
            if (prey != null && w.sides(prey)) prey = null;
            if (prey == null || !worth(prey) || !w.hasLineOfSight(prey)) prey = level.getNearestEntity(level.getEntitiesOfClass(Citizen.class, w.getBoundingBox().inflate(18, 6, 18), c -> !c.outlaw() && c.isAlive() && !c.isCaptive() && w.hasLineOfSight(c)), net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().range(20).ignoreLineOfSight(), w, w.getX(), w.getY(), w.getZ());
            if (prey != null) this.aim(prey, w.tickCount + 900);
            return;
        }
        Mob found = null;
        double best = 32 * 32;
        boolean attacked = w.realm() != null && Crusades.isAttacked(w.realm());
        for (Mob mob : level.getEntitiesOfClass(Mob.class, w.getBoundingBox().inflate(32, 24, 32), m -> m.isAlive() && (Beasts.dragon(m) || m.distanceToSqr(w) < 225 && Beasts.foe(m, w) || attacked && Crusades.marches(m, w.realm())))) {
            double d = mob.distanceToSqr(w);
            if (d < best && w.hasLineOfSight(mob)) {
                best = d;
                found = mob;
            }
        }
        if (found == null) return;
        w.routine.leave();
        this.aim(found, w.tickCount + 900);
        this.call(found, 26);
    }

    /** Badly hurt and with others there: some steps back, a drink, and in again. Once in every fight. */
    private boolean retreats(ServerLevel level, LivingEntity t, double far) {
        Citizen w = this.who;
        if (this.backUntil == 0 && w.getHealth() < w.getMaxHealth() * 0.35F && w.town != null && w.job() != Job.KNIGHT && !Minds.is(w, Trait.BRAVE)) {
            long others = w.town.guards().stream().filter(c -> c != w && c.fight.target == t && c.distanceToSqr(w) < 400).count();
            if (others < 2) return false;
            this.backUntil = w.tickCount + 120;
            Said.tell(w, Said.pick("people.dragon_realms.guard.back", w.getRandom()));
            // and calls for more
            level.playSound(null, w, dragonheroes.Chimes.WHISTLE, SoundSource.NEUTRAL, 1.4F, 0.9F);
            this.call(t, 55);
        }
        if (w.tickCount > this.backUntil) return false;
        if (w.isUsingItem()) w.stopUsingItem();
        int left = this.backUntil - w.tickCount;
        if (far < 9 && w.getNavigation().isDone()) {
            Vec3 away = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(w, 14, 5, t.position());
            if (away == null) {
                this.backUntil = w.tickCount;
                return false;
            }
            w.getNavigation().moveTo(away.x, away.y, away.z, 1.3);
        }
        if (left % 40 == 10) {
            w.heal(w.getMaxHealth() * 0.1F);
            level.playSound(null, w, SoundEvents.GENERIC_DRINK.value(), SoundSource.NEUTRAL, 0.5F, 1);
            level.sendParticles(ParticleTypes.HEART, w.getX(), w.getEyeY() + 0.5, w.getZ(), 1, 0.2, 0.1, 0.2, 0);
        }
        return true;
    }

    /** where it has been since when, to know that it goes nowhere */
    @Nullable
    private Vec3 jamAt;
    private int jamSince;

    /**
     * In a hole, behind a fence, on the wrong side of a stair: after some seconds without a step forward who knows the place finds the way out.
     * Only to somewhere from which there is a way to the target: whoever stands on a roof has not caught anybody in a trap.
     */
    private boolean frees(ServerLevel level, Vec3 goal) {
        Citizen w = this.who;
        if (this.jamAt == null || w.position().distanceToSqr(this.jamAt) > 2.5) {
            this.jamAt = w.position();
            this.jamSince = w.tickCount;
            return false;
        }
        int since = w.tickCount - this.jamSince;
        if (since < 80 || !w.onGround()) return false;
        Vec3 from = w.position();
        boolean unseen = Routine.unseen(level, from);
        // before the eyes of a player it takes longer, and it is only a step
        if (!unseen && since < 160) return false;
        BlockPos to = BlockPos.containing(goal);
        if (leads(w, from, to)) return false;
        List<BlockPos> around = new java.util.ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(w.blockPosition().offset(-3, -2, -3), w.blockPosition().offset(3, 4, 3))) if (!p.equals(w.blockPosition()) && Room.stands(level, p)) around.add(p.immutable());
        around.sort(java.util.Comparator.comparingDouble(p -> p.distToCenterSqr(from) + (p.getY() > from.y + 0.5 ? 0 : 6)));
        for (int i = 0, tries = 0; i < around.size() && tries < 5; i += 1 + around.size() / 12, tries++) if (this.moves(w, from, Vec3.atBottomCenterOf(around.get(i)), to)) return true;
        if (since > 240 && unseen) {
            BlockPos far = Roads.place(level, goal, 9, 18);
            if (far != null && Routine.unseen(level, Vec3.atBottomCenterOf(far)) && this.moves(w, from, Vec3.atBottomCenterOf(far), to)) return true;
        }
        this.jamSince = w.tickCount - 60;
        return false;
    }

    private boolean moves(Citizen w, Vec3 from, Vec3 there, BlockPos to) {
        if (!leads(w, there, to)) {
            w.setPos(from);
            return false;
        }
        w.setPos(there);
        w.getNavigation().stop();
        this.jamAt = null;
        this.look = 0;
        return true;
    }

    /** Whether one gets from here to there. Leaves them standing there. */
    private static boolean leads(Citizen w, Vec3 from, BlockPos to) {
        w.setPos(from);
        var path = w.getNavigation().createPath(to, 1);
        return path != null && path.canReach();
    }

    private void go(Vec3 at, double speed) {
        Citizen w = this.who;
        if (w.tickCount % 10 == 0 && w.level() instanceof ServerLevel level && this.frees(level, this.target != null && this.lost == 0 ? this.target.position() : at)) return;
        if (w.tickCount < this.look && !w.getNavigation().isDone()) return;
        if (w.tickCount < this.look - 8) return;
        this.look = w.tickCount + 12 + w.getRandom().nextInt(6);
        // not a step forward for two seconds: straight on, whatever the plan was
        boolean stuck = this.stuckAt != null && w.position().distanceToSqr(this.stuckAt) < 0.6;
        if (!stuck) {
            this.stuckAt = w.position();
            this.stuck = 0;
        } else if (++this.stuck > 2) {
            LivingEntity t = this.target;
            if (t != null) at = this.lost == 0 ? t.position() : at;
            if (w.onGround()) w.getJumpControl().jump();
            this.stuck = 0;
        }
        if (w.getNavigation().moveTo(at.x, at.y, at.z, 0, speed)) return;
        // no way there: as close as one gets, and from there one sees
        Vec3 other = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosTowards(w, 10, 6, at, Math.PI / 2);
        if (other != null) w.getNavigation().moveTo(other.x, other.y, other.z, 0, speed);
    }

    /** Which one of those who fight hand to hand against the same one this is, by how close they are; and how many there are. */
    private int place(LivingEntity t) {
        Citizen w = this.who;
        if (this.friendly) return 0;
        double mine = w.distanceToSqr(t);
        int n = 0;
        for (Citizen c : this.mates()) if (c != w && c.fight.target == t && c.fight.active && !c.fight.afar && !c.fight.arm.casts() && c.fight.backUntil < c.tickCount) {
            double theirs = c.distanceToSqr(t);
            if (theirs < mine || theirs == mine && c.getId() < w.getId()) n++;
        }
        return n;
    }

    /** One in front, one at each side, and the rest around with the shield up, waiting for their turn. */
    private Vec3 post(LivingEntity t, int place, double reach) {
        Citizen w = this.who;
        Vec3 way = w.position().subtract(t.position()).multiply(1, 0, 1), front = Vec3.directionFromRotation(0, t.getYHeadRot());
        if (place == 0 || t.getBbWidth() > 2) return t.position();
        // at the side that is nearer already
        double side = front.x * way.z - front.z * way.x > 0 ? 1 : -1;
        if (place < ATTACK) {
            Vec3 out = front.yRot((float) (-side * Math.toRadians(place == 1 ? 100 : 145)));
            return t.position().add(out.scale(reach * 0.75));
        }
        Vec3 out = way.lengthSqr() < 0.01 ? front : way.normalize();
        return t.position().add(out.yRot((float) (Math.sin(w.tickCount / 40.0 + w.getId()) * 0.5)).scale(5));
    }

    private void strike(ServerLevel level, LivingEntity t, double far, boolean seen) {
        Citizen w = this.who;
        this.draw = 0;
        double reach = 2.5 + this.arm.reach + t.getBbWidth() / 2;
        boolean ready = w.tickCount >= this.next, shield = w.getOffhandItem().has(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS);
        if (w.tickCount % 10 == 0 || this.place < 0) this.place = this.place(t);
        boolean waits = seen && this.place >= ATTACK && far > 2;
        if (!seen) this.go(this.last, 1.38);
        else if (waits) {
            if (Math.abs(far - 5) > 1.2) this.go(this.post(t, this.place, reach), far > 8 ? 1.38 : 0.8);
        } else if (far > reach * 0.8) this.go(far > 6 || this.place == 0 ? t.position().add(t.getKnownMovement().multiply(4, 0, 4)) : this.post(t, this.place, reach), 1.38);
        else {
            w.getNavigation().stop();
            // every arm has its own steps between two blows
            if (!ready && w.onGround()) {
                if (this.arm.shy() && far < reach * 0.72) w.getMoveControl().strafe(-0.55F, 0);
                else if (this.arm.dances() || this.friendly) {
                    if (w.getRandom().nextInt(30) == 0) this.side = -this.side;
                    w.getMoveControl().strafe(0, 0.42F * this.side);
                }
            }
        }
        if (!waits && far <= reach && ready && seen) {
            w.stopUsingItem();
            w.setYBodyRot(w.yawTo(t.position()));
            w.swingForAttack(InteractionHand.MAIN_HAND);
            if (w.doHurtTarget(level, t)) Blows.after(level, w, t, this.arm);
            this.next = w.tickCount + Math.max(8, Math.round(this.arm.ticks * (1 - w.saga().boon(Boon.HASTE)))) + w.getRandom().nextInt(8);
            if (w.getRandom().nextInt(5) == 0) Voices.shout(w);
            return;
        }
        if (!shield) return;
        // behind the shield while there is nothing else to do, and against who shoots
        boolean shoots = t.isUsingItem() && (t.getUseItem().is(Items.BOW) || t.getUseItem().is(Items.CROSSBOW) || t.getUseItem().is(Items.TRIDENT)), up = waits && far < 9 || shoots && far > 4 || !ready && this.next - w.tickCount > 4 && this.next - w.tickCount < 18 && far < 7;
        if (up && !w.isUsingItem()) w.startUsingItem(InteractionHand.OFF_HAND);
        else if (!up && w.isUsingItem()) w.stopUsingItem();
    }

    /** One of their own is in the way of the arrow. */
    private boolean blocked(LivingEntity t) {
        Citizen w = this.who;
        Vec3 from = w.getEyePosition(), way = t.getEyePosition().subtract(from);
        double length = way.length();
        way = way.scale(1 / Math.max(0.1, length));
        for (Citizen c : this.mates()) {
            if (c == w || c == t || c.distanceToSqr(w) > length * length) continue;
            Vec3 to = c.getEyePosition().subtract(from);
            double along = to.dot(way);
            if (along > 0.5 && along < length - 1 && to.subtract(way.scale(along)).horizontalDistanceSqr() < 0.6) return true;
        }
        // nor through a player who fights on the same side
        for (net.minecraft.world.entity.player.Player p : w.level().players()) {
            if (p == t || p == this.wanted || p.distanceToSqr(w) > length * length) continue;
            Vec3 to = p.getEyePosition().subtract(from);
            double along = to.dot(way);
            if (along > 0.5 && along < length - 1 && to.subtract(way.scale(along)).horizontalDistanceSqr() < 0.6) return true;
        }
        return false;
    }

    private void shoot(ServerLevel level, LivingEntity t, double far, boolean seen) {
        Citizen w = this.who;
        if (!seen || far > 22) {
            if (w.isUsingItem()) w.stopUsingItem();
            this.draw = 0;
            this.go(this.last, 1.2);
            return;
        }
        boolean blocked = w.tickCount % 10 == 0 ? this.blocked = this.blocked(t) : this.blocked;
        if (this.draw == 0 && (far < 8 || blocked) && w.getNavigation().isDone() && w.tickCount >= this.look) {
            // room to draw the bow: back if they are too close, or a few steps aside
            this.look = w.tickCount + 20;
            Vec3 to = far < 8 ? net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(w, 9, 4, t.position()) : null;
            if (to == null) {
                Vec3 side = t.position().subtract(w.position()).multiply(1, 0, 1).normalize().yRot((float) ((w.getId() % 2 == 0 ? 1 : -1) * Math.PI / 2)).scale(3);
                to = w.position().add(side);
            }
            w.getNavigation().moveTo(to.x, to.y, to.z, 1.25);
        }
        if (!w.getNavigation().isDone()) return;
        w.setYBodyRot(w.yawTo(t.position()));
        if (this.far.thrown()) {
            // the arm goes back, and out it flies
            if (blocked || w.tickCount < this.next) return;
            w.swingForAttack(InteractionHand.MAIN_HAND);
            w.hurl(level, t, this.far, 1);
            this.next = w.tickCount + this.far.ticks + w.getRandom().nextInt(16);
            return;
        }
        if (this.draw == 0 && w.tickCount >= this.next && !blocked) w.startUsingItem(InteractionHand.MAIN_HAND);
        if ((w.isUsingItem() || this.draw > 0) && ++this.draw > (this.far == Arm.CROSSBOW ? 30 : 22)) {
            w.stopUsingItem();
            w.loose(level, t, this.far.force, this.far == Arm.CROSSBOW ? 2.6F : this.far == Arm.LONGBOW ? 2.2F : 2, 3, null);
            this.draw = 0;
            this.next = w.tickCount + Math.max(12, this.far.ticks - 2) + w.getRandom().nextInt(16);
        }
    }

    /** With a wand: from some steps away, one spell after the other. */
    private void cast(ServerLevel level, LivingEntity t, double far, boolean seen) {
        Citizen w = this.who;
        if (!seen || far > 16) {
            this.draw = 0;
            this.go(this.last, 1.2);
            return;
        }
        if (this.draw == 0 && far < 6 && w.getNavigation().isDone() && w.tickCount >= this.look) {
            this.look = w.tickCount + 20;
            Vec3 to = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(w, 9, 4, t.position());
            if (to != null) w.getNavigation().moveTo(to.x, to.y, to.z, 1.25);
        }
        if (!w.getNavigation().isDone()) return;
        w.setYBodyRot(w.yawTo(t.position()));
        if (this.draw == 0 && w.tickCount < this.next) return;
        w.act(Act.CAST);
        if (this.draw % 3 == 0) level.sendParticles(ParticleTypes.ENCHANT, w.getX(), w.getY(0.8), w.getZ(), 3, 0.4, 0.4, 0.4, 0.02);
        if (++this.draw < 16) return;
        this.draw = 0;
        w.act(Act.IDLE);
        w.swingForAttack(InteractionHand.MAIN_HAND);
        w.lookAt(t, 180, 90);
        this.next = w.tickCount + 12 + (Arms.MAGIC ? Arcana.cast(level, w, t, false, this.spells++, w.spellForce()) : Blows.spark(level, w, t));
    }
}
