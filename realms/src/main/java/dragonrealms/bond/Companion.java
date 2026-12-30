package dragonrealms.bond;

import dragonheroes.Boost;
import dragonheroes.Race;
import dragonheroes.Traits;
import dragonrealms.DragonRealms;
import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Said;
import dragonrealms.saga.Arm;
import dragonrealms.saga.Blows;
import dragonrealms.saga.Boon;
import dragonrealms.saga.Outfit;
import dragonrealms.saga.Saga;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Somebody who goes with a player, or shares a house with one: the body of a {@link Soul}. It thinks for itself: {@link Stride} walks, {@link Battle} fights, {@link Chores} works
 * and {@link Wits} looks around and talks.
 */
public class Companion extends Citizen implements Kindred, OwnableEntity {
    private static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> OWNER = SynchedEntityData.defineId(Companion.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);
    private static final EntityDataAccessor<String> NAME = SynchedEntityData.defineId(Companion.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> DOWN = SynchedEntityData.defineId(Companion.class, EntityDataSerializers.BOOLEAN);
    /** how often they have struck with a blade in each hand, by turns: whoever draws them knows by it which hand it was */
    private static final EntityDataAccessor<Integer> STRIKES = SynchedEntityData.defineId(Companion.class, EntityDataSerializers.INT);
    static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** how much help it takes to get somebody up: every click counts 4, which is one every 4 ticks while the button is held */
    private static final int AID = 48;

    @Nullable
    private Soul soul;
    public final Stride stride = new Stride(this);
    public final Battle battle = new Battle(this);
    public final Chores chores = new Chores(this);
    public final Wits wits = new Wits(this);
    final Watch watch = new Watch(this);
    public final Feet feet;
    /** something that the right hand holds for a while instead of what it should: a rod, a pan */
    @Nullable
    public ItemStack prop;
    /** place in the band: 0, 1, 2... */
    public int slot;
    private int aid, aided = -100;
    /** how often in a row it was seen in the water without coming any closer, and how far away it was the last time */
    int soaked;
    /** half seconds that the player has been gone from a fight of theirs */
    int left;
    /** where they have stood last with nothing around that burns */
    @Nullable
    Vec3 firm;
    /** when they have been pulled out of something the last time */
    long saved = -1000;
    double shore;

    public Companion(EntityType<? extends Companion> type, Level level) {
        super(type, level);
        this.moveControl = this.feet = new Feet(this);
        this.setPathfindingMalus(PathType.WATER, 4);
        this.setPathfindingMalus(PathType.WATER_BORDER, 1);
        this.setPathfindingMalus(PathType.LAVA, -1);
        this.setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 10);
        this.setPathfindingMalus(PathType.DAMAGING_IN_NEIGHBOR, 10);
        this.setPathfindingMalus(PathType.DOOR_WOOD_CLOSED, 0);
    }

    public static AttributeSupplier.Builder traits() {
        return Citizen.attributes().add(Attributes.ATTACK_SPEED, 4).add(Attributes.ENTITY_INTERACTION_RANGE, 3).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.LUCK).add(Attributes.BLOCK_BREAK_SPEED);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(OWNER, Optional.empty());
        data.define(NAME, "");
        data.define(DOWN, false);
        data.define(STRIKES, 0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new Trail(this, level);
    }

    // ---- who it is

    @Nullable
    @Override
    public Soul bond() {
        return this.soul;
    }

    @Override
    public Mob entity() {
        return this;
    }

    /** Takes the shape of somebody. */
    public void embody(Soul soul) {
        this.soul = soul;
        soul.body = this;
        this.become(soul.guise);
        for (EquipmentSlot slot : EquipmentSlot.values()) if (slot.isArmor() || slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) this.setItemSlot(slot, ItemStack.EMPTY);
        this.entityData.set(NAME, soul.name());
        this.entityData.set(OWNER, soul.owner == null ? Optional.empty() : Optional.of(EntityReference.of(soul.owner)));
        this.entityData.set(DOWN, soul.down > 0);
        this.battle.study();
        this.dress();
        this.strengthen();
        this.setHealth(soul.health < 0 ? this.getMaxHealth() : Math.clamp(soul.health, 1, this.getMaxHealth()));
    }

    @Override
    protected Component getTypeName() {
        String name = this.entityData.get(NAME);
        return name.isEmpty() ? super.getTypeName() : Component.literal(name);
    }

    @Override
    public boolean bonded() {
        return true;
    }

    @Override
    protected String page() {
        return dragonrealms.people.Talk.MATE;
    }

    @Nullable
    @Override
    public EntityReference<LivingEntity> getOwnerReference() {
        return this.entityData.get(OWNER).orElse(null);
    }

    /** The player whom they go with, if they are in this world. */
    @Nullable
    public ServerPlayer lead() {
        return this.getOwner() instanceof ServerPlayer player && player.level() == this.level() && !player.isSpectator() ? player : null;
    }

    public boolean down() {
        return this.entityData.get(DOWN);
    }

    public Battle battle() {
        return this.battle;
    }

    @Override
    public boolean obeys(ServerPlayer player) {
        return this.soul != null && Band.commands(player, this.soul);
    }

    /** Belongs to no player: then arms are only worth what the hand is worth that holds them, as with everybody else out there. */
    boolean wild() {
        return this.soul == null || this.soul.owner == null;
    }

    /** What the years, the trade and the blood have made of them. */
    @Override
    public void strengthen() {
        if (this.soul == null) return;
        Saga saga = this.saga();
        this.learnt(saga.level());
        this.soul.level = saga.level();
        this.soul.xp = Math.round(saga.progress() * 100);
        int level = this.level_();
        this.rank(level);
        Job job = this.guise().job();
        this.base(Attributes.MAX_HEALTH, 26 + level * 1.9 + (job.fights ? 10 : job == Job.SMITH || job == Job.MINER || job == Job.LORD ? 6 : 0));
        this.weigh();
        this.base(Attributes.ARMOR, Math.min(8, level * 0.16));
        this.base(Attributes.KNOCKBACK_RESISTANCE, Math.min(0.5, 0.1 + level * 0.006));
        this.base(Attributes.MOVEMENT_SPEED, 0.3);
        // half of each for those who have two
        Race a = this.guise().race(), b = this.guise().other();
        for (Race race : Race.values()) {
            double part = (race == a ? 0.5 : 0) + (race == b ? 0.5 : 0);
            var id = DragonRealms.id("blood/" + race.id());
            for (Boost boost : Traits.of(race)) {
                String what = boost.attribute().getPath();
                if (what.equals("scale") || what.equals("movement_speed")) continue;
                boost.holder().ifPresent(h -> {
                    AttributeInstance instance = this.getAttribute(h);
                    if (instance == null) return;
                    instance.removeModifier(id);
                    if (part > 0) instance.addTransientModifier(new AttributeModifier(id, boost.amount() * part, boost.operation()));
                });
            }
        }
        this.boon(Attributes.MAX_HEALTH, saga.boon(Boon.HEALTH));
        this.boon(Attributes.ATTACK_DAMAGE, saga.boon(Boon.DAMAGE));
        this.boon(Attributes.ARMOR, saga.boon(Boon.ARMOR));
        this.boon(Attributes.MOVEMENT_SPEED, saga.boon(Boon.SPEED));
        this.boon(Attributes.ATTACK_SPEED, saga.boon(Boon.HASTE));
        if (this.getHealth() > this.getMaxHealth()) this.setHealth(this.getMaxHealth());
    }

    /** The level that their body is worth now. */
    private int level_() {
        return this.soul.fit > 0 ? this.soul.fit : this.saga().level();
    }

    /** What a blow is worth, with what is in the hand now. */
    private void weigh() {
        ItemStack held = this.getMainHandItem();
        int level = this.level_();
        if (!this.wild()) this.base(Attributes.ATTACK_DAMAGE, 1.5 + level * 0.11);
        else this.base(Attributes.ATTACK_DAMAGE, (3.5 + level * 0.16) * Arm.of(held).force + (Outfit.worth(held) - 2) * 0.35 - dragonrealms.people.GuardArms.bonus(held));
    }

    private void boon(Holder<Attribute> attribute, float share) {
        AttributeInstance instance = this.getAttribute(attribute);
        if (instance == null) return;
        var id = DragonRealms.id("saga");
        instance.removeModifier(id);
        if (share > 0) instance.addTransientModifier(new AttributeModifier(id, share, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    @Override
    public boolean sides(@Nullable Entity other) {
        return other != null && ally(this, other);
    }

    @Override
    public boolean foe(LivingEntity other) {
        return this.battle.foe(other);
    }

    @Override
    public boolean performs() {
        return this.battle.busy();
    }

    /** In few words and only to the player whom it concerns: beside their name for a moment. */
    @Override
    public void shows(String what) {
        ServerPlayer lead = this.lead();
        if (lead != null && lead.distanceToSqr(this) < 48 * 48) net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(lead, new dragonrealms.saga.SagaNet.Used(this.getId(), what));
    }

    /** All that they can do now and then, the best first, and what of it comes later. */
    public List<dragonrealms.saga.SagaNet.Skill> skills() {
        Saga s = this.saga();
        List<dragonrealms.saga.SagaNet.Skill> all = new java.util.ArrayList<>();
        var gift = dragonrealms.saga.Gift.of(this.guise().job());
        int rank = dragonrealms.saga.Gift.rank(s.level());
        all.add(skill("gift:" + gift.id(), rank, 5, gift.rest, this.battle.repertoire.left("gift:" + gift.id()), dragonrealms.saga.Gift.next(s.level())));
        if (this.soul != null && Perk.has(this.soul)) all.add(skill(this.battle.perk().id(), 1, 1, 0, this.battle.perk().left(), 0));
        for (var k : dragonrealms.saga.Knack.FEATS) if (s.rank(k) > 0) all.add(skill("knack:" + k.id(), s.rank(k), k.ranks, k.rest(), k.works() ? this.battle.repertoire.left("knack:" + k.id()) : this.battle.feats.left(k), 0));
        for (String relic : Repertoire.worn(this)) all.add(skill("relic:" + relic, Repertoire.grade(this, relic), 5, Repertoire.wait(this, relic), this.battle.repertoire.rests(relic), 0));
        all.add(skill(Repertoire.LEAP, 1, 1, 0, 0, 0));
        all.add(skill(Repertoire.ROLL, 1, 1, 0, 0, 0));
        return all;
    }

    private dragonrealms.saga.SagaNet.Skill skill(String id, int rank, int most, int rest, int left, int from) {
        return new dragonrealms.saga.SagaNet.Skill(id, rank, most, rest, left / 20, this.saga().on(id), from);
    }

    @Override
    public boolean spars() {
        return false;
    }

    @Override
    public double might() {
        return (1.9 + (this.soul == null ? 1 : this.level_()) * 0.045 + (this.guise().job() == Job.HUNTER ? 0.4 : 0)) * 3.4 * (1 + this.saga().boon(Boon.SHOT)) * (this.wild() ? 0.8 : 1);
    }

    /** Whoever has seen much knows where to aim on something enormous. Against anything else, and against people, it changes nothing. */
    public double seasoned(LivingEntity target) {
        int level = this.soul == null ? 1 : this.level_();
        return this.wild() || target instanceof net.minecraft.world.entity.player.Player || !Reflex.boss(target) ? 1 : 1 + level * level * 0.0005;
    }

    @Override
    public float spellForce() {
        return (1 + (this.soul == null ? 1 : this.level_()) * 0.03F) * (1 + this.saga().boon(Boon.SPELL)) * (this.wild() ? 0.7F : 1);
    }

    @Override
    protected ItemStack arrow(LivingEntity target) {
        return this.soul == null ? super.arrow(target) : this.chores.arrow(target);
    }

    private void base(Holder<Attribute> attribute, double value) {
        AttributeInstance instance = this.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    /** Puts on what is in the gear. What is in the hands is for {@link Battle} to say. */
    public void dress() {
        if (this.soul == null) return;
        // nobody sits at a table with a helmet on
        for (int i = 0; i < WORN.length; i++) this.wear(WORN[i], i == Soul.HEAD && this.drive != null ? ItemStack.EMPTY : this.soul.gear.getItem(i));
        Charms.adorn(this, this.soul);
        if (this.down()) return;
        boolean free = this.drive != null;
        this.wear(EquipmentSlot.MAINHAND, this.prop != null ? this.prop : free ? ItemStack.EMPTY : this.battle.hand());
        this.wear(EquipmentSlot.OFFHAND, free ? ItemStack.EMPTY : this.battle.other());
        if (this.wild()) this.weigh();
    }

    /** The very same thing, not a copy: what wears it out is seen in both. */
    void wear(EquipmentSlot slot, ItemStack stack) {
        if (this.getItemBySlot(slot) == stack || stack.isEmpty() && this.getItemBySlot(slot).isEmpty()) return;
        if (this.isUsingItem() && slot == (this.getUsedItemHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND)) this.stopUsingItem();
        this.setItemSlot(slot, stack);
        this.setDropChance(slot, 0);
    }

    // ---- two blades

    private boolean lent;

    /** Whether what is in the right hand at this moment belongs to the other one. */
    boolean lent() {
        return this.lent;
    }

    /** One more strike with a blade in each hand; see {@link Twin}. */
    void strikes(int turn) {
        this.entityData.set(STRIKES, turn + 1);
    }

    /** Known on both sides: how many there have been. The last one was number n - 1 of the turns. */
    public int strikes() {
        return this.entityData.get(STRIKES);
    }

    /** A blow with what is in the other hand. For that moment it is in the right one, so that its harm, its spells and its wear are its own, as with a player. */
    boolean second(ServerLevel level, LivingEntity target) {
        ItemStack main = this.getMainHandItem(), off = this.getOffhandItem();
        this.lent = true;
        this.swap(main, off);
        this.equipment.set(EquipmentSlot.OFFHAND, main);
        try {
            return this.doHurtTarget(level, target);
        } finally {
            this.swap(off, main);
            this.equipment.set(EquipmentSlot.OFFHAND, off);
            this.lent = false;
        }
    }

    /** Without sounds and packets. The pace stays: that is for {@link Battle} to say. */
    private void swap(ItemStack old, ItemStack now) {
        old.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            AttributeInstance instance = this.getAttribute(attribute);
            if (instance != null && !attribute.is(Attributes.ATTACK_SPEED)) instance.removeModifier(modifier.id());
        });
        this.equipment.set(EquipmentSlot.MAINHAND, now);
        now.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            AttributeInstance instance = this.getAttribute(attribute);
            if (instance != null && !attribute.is(Attributes.ATTACK_SPEED)) instance.addOrUpdateTransientModifier(modifier);
        });
    }

    // ---- what it does

    @Override
    protected void customServerAiStep(ServerLevel level) {
        dragonrealms.Safely.run("The mind of a companion", () -> this.mind(level));
    }

    private void mind(ServerLevel level) {
        // a body that nobody knows any more is only a picture
        if (this.soul == null || this.soul.body != this) {
            this.discard();
            return;
        }
        if (this.tickCount % 10 == 0) {
            this.dress();
            this.soul.look();
            if (this.tickCount % 100 == 0) this.catchUp();
            if (this.tickCount % 20 == 0 && !this.down()) {
                Charms.settle(this.soul, this);
                Expeditions.shift(this.soul);
                if (this.lead() != null && this.distanceToSqr(this.lead()) < 100) Expeditions.tells(this);
                Charms.tick(this);
            }
        }
        if (this.down()) {
            this.lie(level);
            return;
        }
        ServerPlayer lead = this.lead();
        // on their way out: nobody can ask them for anything any more, but whoever attacks them gets an answer
        if (this.soul.away()) {
            if (this.battle.tick(level, null)) this.stride.tick(level);
            if (!this.isRemoved()) Expeditions.walks(level, this);
            return;
        }
        if (lead != null) this.stride.watch(lead);
        if (this.tickCount % 5 == 0 && this.onGround() && !this.isOnFire() && Ground.stands(level, this.blockPosition())) this.firm = this.position();
// an evening, a dance, an embrace: whoever has that on their mind thinks of nothing else
        if (this.drive != null) {
            this.wits.leisure.stop();
            this.stride.hands.halt();
            if (!this.battle.pressed(level) && this.drive.tick(level, this)) {
                this.stride.tick(level);
                return;
            }
            this.drive = null;
        }
        // up from the floor before anything else happens
        if (this.wits.leisure.on() && (this.battle.on() || this.hurtTime > 0 || this.isSleeping() || this.isPassenger() || this.visitor() != null || this.chores.busy() || this.soul.order == Soul.Order.GUARD)) this.wits.leisure.stop();
        ServerPlayer visitor = Folks.visitor(this);
        if (visitor != null) {
            if (this.battle.pressed(level)) Folks.shut(this);
            else {
                this.stride.stop();
                this.getLookControl().setLookAt(visitor, 30, 30);
                this.turn(visitor.position(), 12);
                this.stride.tick(level);
                return;
            }
        }
        if (this.isInWater() && !this.gills()) dragonrealms.people.Swim.breathe(level, this);
        if (this.isSleeping()) {
            this.wits.sleep(level, lead);
            return;
        }
        if (this.isPassenger()) this.wits.ride(level, lead);
        else if (!this.battle.tick(level, lead) && !this.wits.poses(level) && !this.chores.tick(level, lead)) this.accompany(level, lead);
        this.wits.tick(level, lead);
        this.stride.tick(level);
    }

    /** Nothing to do: be where the player wants. */
    protected void accompany(ServerLevel level, @Nullable ServerPlayer lead) {
        Soul s = this.soul;
        if (s.life == Soul.Life.HOME) {
            this.wits.home(level);
            return;
        }
        if (s.order == Soul.Order.FOLLOW) {
            if (lead == null) this.stride.stop();
            else if (!this.wits.rest(level, lead)) this.stride.follow(level, lead, this.slot);
            return;
        }
        if (s.post == null || !s.post.dimension().equals(level.dimension())) return;
        Vec3 post = Vec3.atBottomCenterOf(s.post.pos());
        // sent home: there they do what one does at home, until somebody calls for them
        if (House.lives(level.getServer(), s)) {
            this.wits.home(level);
            return;
        }
        if (s.order == Soul.Order.GUARD) {
            this.watch.tick(level, lead);
            return;
        }
        double off = post.subtract(this.position()).horizontalDistance();
        if (off > (this.wits.leisure.on() ? 1.9 : 1.2) || Math.abs(post.y - this.getY()) > 2.5) {
            this.wits.leisure.stop();
            this.act(Act.IDLE);
            this.stride.go(post, off > 8 ? Stride.RUN : Stride.WALK, 0);
            return;
        }
        if (!this.stride.idle()) this.stride.stop();
        // out of the way of the player, but not further than that
        Vec3 aside = lead == null || lead.distanceToSqr(this) > 40 ? null : Berth.of(level, lead).aside(this);
        if (aside != null) {
            this.wits.leisure.stop();
            this.feet.step(aside, Stride.WALK);
        } else if (!this.wits.leisure.tick(level, null, 400)) this.act(Act.IDLE);
    }

    public void turn(Vec3 to, float most) {
        float yaw = Mth.approachDegrees(this.getYRot(), this.yawTo(to), most);
        this.setYRot(yaw);
        this.setYBodyRot(yaw);
    }

    @Override
    public boolean awake() {
        return this.isAlive() && !this.isSleeping() && !this.down();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide() && this.soul != null && !this.down() && this.tickCount % 20 == 0) this.mend();
    }

    /** Wounds close by themselves, slowly. */
    private void mend() {
        if (this.getHealth() >= this.getMaxHealth() || this.battle.on() || this.tickCount - this.getLastHurtByMobTimestamp() < 100) return;
        this.heal((this.soul.life == Soul.Life.HOME || this.isSleeping() ? 1.5F : 0.3F + this.soul.level * 0.01F) * (1 + this.saga().boon(Boon.MEND)));
    }

    // ---- others

    /** Those on the same side, who neither hurt them nor are hurt by them: players, companions, children, and the beasts of players. */
    static boolean ally(Companion who, @Nullable Entity other) {
        if (other == null) return false;
        if (who instanceof dragonrealms.roam.Wanderer || other instanceof dragonrealms.roam.Wanderer) return dragonrealms.roam.Wanderer.side(who, other);
        if (other == who || other instanceof Player || other instanceof Kindred) return true;
        return other instanceof OwnableEntity pet && pet.getOwnerReference() != null && pet.getOwner() instanceof Player;
    }

    @Override
    protected boolean considersEntityAsAlly(Entity other) {
        return ally(this, other) || super.considersEntityAsAlly(other);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity other) {
        if (!ally(this, other)) super.push(other);
    }

    @Override
    protected void doPush(Entity other) {
        if (!ally(this, other)) super.doPush(other);
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    /** The blows and clicks of others go through them in the heat of a fight. */
    @Override
    public boolean isPickable() {
        return super.isPickable() && (!this.isAggressive() || this.down());
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (this.soul == null) return InteractionResult.PASS;
        if (this.soul.away()) return InteractionResult.SUCCESS;
        if (this.down()) {
            this.help(p, 4);
            return InteractionResult.SUCCESS;
        }
        if (this.isSleeping()) this.stopSleeping();
        if (this.drive != null) {
            this.drive.touched(p, this);
            return InteractionResult.SUCCESS;
        }
        if (p.isSecondaryUseActive() && Band.commands(p, this.soul)) PackMenu.open(p, this);
        // whoever has just helped them up still has the finger on the button
        else if (this.tickCount - this.aided > 40) Folks.talk(p, this);
        return InteractionResult.SUCCESS;
    }

    // ---- wounds

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.soul == null || this.down()) return false;
        Entity by = source.getEntity();
        if (by != null && by != this && ally(this, by)) return false;
        if (source.is(DamageTypes.IN_WALL)) {
            Band.bring(level, this);
            return false;
        }
        // who is expecting is looked after by all
        if (Family.expects(this.soul, level.getServer())) damage *= 0.25F;
        // neither lava nor the void are places to wait for help
        if (source.is(DamageTypes.LAVA) && Band.save(level, this)) damage *= 0.5F;
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) && Band.save(level, this)) return false;
        if (source.is(DamageTypes.FALL)) damage *= 0.4F;
        if (source.is(DamageTypeTags.IS_EXPLOSION)) damage *= 0.7F;
        ServerPlayer lead = this.lead();
        if (lead != null) damage *= 1 - Leader.guard(lead);
        if (by instanceof LivingEntity rival && this.battle.on()) {
            damage = Blows.met(this, rival, source, damage);
            if (damage <= 0) return false;
        }
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && by instanceof LivingEntity attacker) this.battle.struck(attacker);
        return hurt;
    }

    /** They do not die: they fall, and somebody may help them up. */
    @Override
    public void die(DamageSource source) {
        if (!(this.level() instanceof ServerLevel level) || this.soul == null || this.soul.body != this) {
            super.die(source);
            return;
        }
        boolean lost = source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL) || this.isInLava();
        // out of the ashes, if they wear what it takes
        if (!lost && Charms.rises(this)) return;
        this.setHealth(1);
        this.battle.stop();
        this.chores.stop();
        Expeditions.forget(this.soul);
        this.removeAllEffects();
        this.clearFire();
        this.stopUsingItem();
        this.stopRiding();
        if (this.isSleeping()) this.stopSleeping();
        if (lost) {
            this.carried(level, true);
            return;
        }
        this.wits.leisure.stop();
        this.soul.down = level.getGameTime() + Band.HELP;
        this.aid = 0;
        this.entityData.set(DOWN, true);
        this.stride.stop();
        this.setAggressive(false);
        this.wear(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        this.wear(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        Charms.adorn(this, this.soul);
        this.act(Act.DOWN);
        this.playSound(SoundEvents.PLAYER_DEATH, 0.8F, this.getVoicePitch());
        // nobody hits who lies on the floor
        for (Mob mob : level.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(24), m -> m.getTarget() == this)) mob.setTarget(null);
        Band.fell(level, this.soul, source);
    }

    /** The death that everybody else dies. */
    protected final void perish(DamageSource source) {
        super.die(source);
    }

    private void lie(ServerLevel level) {
        this.act(Act.DOWN);
        if (!this.stride.idle()) this.stride.stop();
        if (this.isInWater()) this.setDeltaMovement(this.getDeltaMovement().add(0, 0.05, 0));
        if (this.aid > 0 && this.tickCount - this.aided > 30) this.aid--;
        if (this.tickCount % 40 == 0) level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, this.getX(), this.getY(0.5), this.getZ(), 1, 0.1, 0.1, 0.1, 0);
        if (this.tickCount % 220 == 60) Said.tell(this, Said.pick("bond.dragon_realms.down", this.getRandom()));
        if (level.getGameTime() > this.soul.down) this.carried(level, false);
    }

    /** Nobody has helped in time, or there is nothing left to help. @param lost out of the world, in lava... */
    protected void carried(ServerLevel level, boolean lost) {
        Band.carried(level, this.soul, lost);
    }

    /** Whether their hands may touch this block: for {@link Chores}. */
    protected boolean may(ServerLevel level, BlockPos at) {
        return true;
    }

    /** Whether this is land of nobody, where the hands may put some earth for a moment. */
    protected boolean wild(ServerLevel level, BlockPos at) {
        return dragonrealms.roam.Parties.wild(level, at);
    }

    @Override
    public int getMaxFallDistance() {
        // a leap of four is nothing for whoever is well
        return this.getHealth() > this.getMaxHealth() * 0.4F ? 4 : 3;
    }

    /** Has got something out of the ground or out of a tree. */
    protected void gained(Chores.Task task, ItemStack stack) {
        ServerPlayer lead = this.lead();
        if (lead != null) dragonrealms.roam.Parties.helped(lead, stack);
        dragonrealms.saga.Sagas.earn(this, switch (task) {
            case WOOD -> dragonrealms.saga.Craft.WOOD;
            case ORE, DIG, STONE, TUNNEL, MINE -> dragonrealms.saga.Craft.MINING;
            default -> dragonrealms.saga.Craft.LAND;
        }, 0.1F);
    }

    /** Has put a torch there. */
    protected void placed(BlockPos at) {
    }

    /** What they say about their work: a list of the texts of the band. */
    protected void mutter(String key) {
        Said.tell(this, Said.pick("bond.dragon_realms." + key, this.getRandom()));
    }

    /** How hard they work: 1 is as hard as they can. */
    public float zeal() {
        return 1;
    }

    /** What they are at, for those who go with them. */
    public dragonrealms.people.Busy busy() {
        if (this.soul == null) return dragonrealms.people.Busy.NOTHING;
        if (this.down()) return dragonrealms.people.Busy.FALLEN;
        if (this.isSleeping()) return dragonrealms.people.Busy.SLEEP;
        if (this.battle.on()) return dragonrealms.people.Busy.FIGHT;
        if (this.chores.busy()) return this.chores.busyWith();
        if (dragonrealms.people.Swim.deep(this)) return dragonrealms.people.Busy.SWIM;
        if (this.act() == Act.CROUCH) return dragonrealms.people.Busy.FIRE;
        return switch (this.soul.order) {
            case WAIT -> dragonrealms.people.Busy.WAIT;
            case GUARD -> dragonrealms.people.Busy.GUARD;
            default -> this.stride.stuck() > 60 ? dragonrealms.people.Busy.LOST : dragonrealms.people.Busy.FOLLOW;
        };
    }

    /** Somebody kneels by their side. */
    public void help(LivingEntity who, int much) {
        if (!this.down() || !(this.level() instanceof ServerLevel level)) return;
        this.aided = this.tickCount;
        this.aid += much;
        if (this.aid < AID) {
            if (who instanceof ServerPlayer player) player.sendOverlayMessage(Component.translatable("bond.dragon_realms.helping", this.soul.shortName(), Math.min(99, this.aid * 100 / AID)).withColor(0xA8E8C8));
            return;
        }
        this.soul.down = 0;
        this.entityData.set(DOWN, false);
        this.setHealth(this.getMaxHealth() * 0.35F);
        this.damageCooldownTime = 30;
        this.act(Act.IDLE);
        this.dress();
        level.sendParticles(ParticleTypes.HEART, this.getX(), this.getY(1.1), this.getZ(), 5, 0.3, 0.2, 0.3, 0);
        this.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, 0.9F);
        Said.tell(this, Said.pick("bond.dragon_realms.risen", this.getRandom()));
        if (who instanceof ServerPlayer player) Band.helped(player, this.soul);
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return super.canBeSeenAsEnemy() && !this.down();
    }

    /** What the arms, the place from where the blow comes and the player at their side add to it. */
    protected float power(LivingEntity target, DamageSource source) {
        ServerPlayer lead = this.lead();
        return (1 + (lead == null ? 0 : Leader.might(lead))) * this.battle.power(target, source);
    }

    // ---- keeping: the soul does it

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide()) {
            this.stride.hands.clear();
            if (this.getVehicle() != null && Skiff.ours(this.getVehicle())) Skiff.leave(this, this.getVehicle());
        }
        if (this.soul != null && this.soul.body == this) {
            this.soul.look();
            this.soul.body = null;
        }
        super.remove(reason);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
    }

    @Override
    public List<ItemStack> pockets() {
        return List.of();
    }
}
