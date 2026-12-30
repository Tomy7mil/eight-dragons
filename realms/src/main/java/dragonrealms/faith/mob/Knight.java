package dragonrealms.faith.mob;

import dragonheroes.Race;
import dragonrealms.DragonRealms;
import dragonrealms.faith.Crusades;
import dragonrealms.faith.Devotions;
import dragonrealms.faith.FaithContent;
import dragonrealms.faith.Grace;
import dragonrealms.faith.Knights;
import dragonrealms.faith.Noises;
import dragonrealms.people.Person;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** The elite of a faith. They keep a temple, a shrine or a gate, go for whoever the law sends them after, and hunt what their faith cannot stand. */
public class Knight extends Actor implements Person {
    public enum Order {
        // counterparts: the same health, blow and armour in every faith; what sets them apart is what they do with them
        CRUSADER(Faith.CATHOLIC, false, 165, 12, 13, 0.27, 0.75F, 2.3F), GRAND_MASTER(Faith.CATHOLIC, true, 520, 16, 16, 0.26, 0.85F, 2.65F),
        HELL_KNIGHT(Faith.SATANIC, false, 165, 12, 13, 0.27, 0.8F, 2.4F), HERALD(Faith.SATANIC, true, 520, 16, 16, 0.26, 0.85F, 2.65F),
        WARDEN(Faith.OLD, false, 165, 12, 13, 0.27, 0.75F, 2.4F);

        public final Faith faith;
        public final boolean commands;
        final double health, damage, armor, speed;
        public final float width, height;

        Order(Faith faith, boolean commands, double health, double damage, double armor, double speed, float width, float height) {
            this.faith = faith;
            this.commands = commands;
            this.health = health;
            this.damage = damage;
            this.armor = armor;
            this.speed = speed;
            this.width = width;
            this.height = height;
        }

        public String id() {
            return this.name().toLowerCase(Locale.ROOT);
        }

        public AttributeSupplier.Builder attributes() {
            return createMobAttributes().add(Attributes.MAX_HEALTH, this.health).add(Attributes.ATTACK_DAMAGE, this.damage).add(Attributes.ARMOR, this.armor).add(Attributes.ARMOR_TOUGHNESS, this.commands ? 8 : 4)
                    .add(Attributes.MOVEMENT_SPEED, this.speed).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, this.commands ? 1 : 0.6).add(Attributes.STEP_HEIGHT, 1.1);
        }

        public static Order of(Faith faith, boolean commands) {
            return switch (faith) {
                case CATHOLIC -> commands ? GRAND_MASTER : CRUSADER;
                case SATANIC -> commands ? HERALD : HELL_KNIGHT;
                case OLD -> WARDEN;
            };
        }
    }

    /** the six ways of the head of a warden */
    private static final List<String> CROWNS = List.of("tree", "forge", "sea", "moon", "bone", "sun");

    public final Order order;
    private Race race = Race.HUMAN;
    @Nullable
    private Realm realm;
    /** where it stands when there is nothing to do */
    @Nullable
    private BlockPos post;
    /** the place that it marches against */
    @Nullable
    private Realm crusade;
    @Nullable
    private UUID quarry;
    private final List<ItemStack> pockets = new ArrayList<>();
    private boolean filled;
    @Nullable
    private final ServerBossEvent bar;
    private int angry;

    public Knight(EntityType<? extends Knight> type, Level level, Order order) {
        super(type, level, order.id(), order.faith);
        this.order = order;
        this.xpReward = order.commands ? 120 : 25;
        this.bar = order.commands ? new ServerBossEvent(Mth.createInsecureUUID(this.random), this.getDisplayName(), order.faith == Faith.CATHOLIC ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10) : null;
        this.setPersistenceRequired();
        if (this.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation ground) ground.setCanOpenDoors(true);
        if (!level.isClientSide()) this.learn();
    }

    // ---- who it is

    /** Gives it a place in the world. The race says which old god a warden keeps, and which weapon a crusader likes. */
    public void enlist(@Nullable Realm realm, Race race) {
        this.realm = realm;
        this.race = race;
        this.setLook(this.order == Order.WARDEN ? race.ordinal() : this.random.nextInt(3) == 0 ? 1 : 0);
        if (this.order == Order.WARDEN) this.getAttribute(Attributes.SCALE).setBaseValue(0.5 + race.scale / 2);
    }

    /** Where it stands from now on. */
    public void keep(BlockPos post) {
        this.post = post.immutable();
        this.setHomeTo(this.post, 9);
    }

    public void march(Realm against) {
        this.crusade = against;
    }

    @Nullable
    public Realm crusade() {
        return this.crusade;
    }

    @Override
    public Job job() {
        return Job.KNIGHT;
    }

    @Override
    public Race race() {
        return this.order == Order.WARDEN ? Race.values()[Math.floorMod(this.look(), Race.values().length)] : this.race;
    }

    @Override
    @Nullable
    public Realm realm() {
        return this.realm;
    }

    /** the kind of old god of a lineage: one of {@link #CROWNS} */
    public static int crown(Race race) {
        return switch (race) {
            case ELF, FAE, ORC -> 0;
            case DWARF, STONEKIN -> 1;
            case TRITON -> 2;
            case LYCAN, FELINE -> 3;
            case REVENANT, TIEFLING -> 4;
            case HUMAN, DRAGONBORN -> 5;
        };
    }

    @Override
    public List<String> hidden() {
        if (this.order == Order.WARDEN) {
            List<String> out = new ArrayList<>(CROWNS);
            out.remove(crown(this.race()));
            return out;
        }
        return this.order != Order.CRUSADER ? List.of() : this.look() == 1 ? List.of("sword") : List.of("halberd");
    }

    @Override
    public int glow() {
        return this.order == Order.WARDEN ? 0xFF000000 | this.race().color : -1;
    }

    // ---- what it does

    private void learn() {
        switch (this.order) {
            case CRUSADER -> {
                this.act("slash").reach(3).weight(12).at(11, () -> this.cut(3.3, 0.2, 1, 0.45));
                this.act("thrust").reach(3.8).weight(7).at(11, () -> this.cut(4, 0.8, 1.1, 0.6));
                this.act("combo").reach(3).weight(6).rest(90).aim(38).at(11, () -> this.cut(3.3, -0.1, 0.8, 0.2)).at(23, () -> this.cut(3.3, -0.1, 0.8, 0.2)).at(36, () -> this.cut(3.6, 0.3, 1.2, 0.7));
                this.act("charge").range(5, 15).rest(150).weight(16).lasts(46).aim(6).at(0, () -> this.playSound(SoundEvents.RAVAGER_ROAR, 0.6F, 1.6F)).during(6, 28, _ -> this.run(true)).at(28, () -> this.play("bash"));
                this.act("judge").range(3, 18).rest(220).weight(12).at(2, () -> this.judgement(1)).at(20, () -> this.playSound(SoundEvents.TRIDENT_HIT_GROUND, 1, 0.8F));
                this.act("pray").range(0, 24).rest(420).weight(30).aim(4).when(this::troubled).at(12, () -> this.bless(3.6, 0.1F));
            }
            case GRAND_MASTER -> {
                this.act("slash").reach(3.6).weight(10).at(16, () -> this.cut(4.2, 0.4, 1.3, 0.8));
                this.act("combo").reach(3.6).weight(10).rest(60).aim(48).at(14, () -> this.cut(4.2, -0.2, 0.9, 0.2)).at(28, () -> this.cut(4.2, -0.2, 0.9, 0.2)).at(46, () -> this.cut(4.4, 0.3, 1.4, 0.9));
                this.act("leap").range(5, 16).rest(140).weight(14).aim(12).at(11, this::jump).at(28, () -> this.land(4.2, 1.2));
                this.act("judge").range(0, 24).rest(170).weight(14).at(4, () -> this.judgement(5));
                this.act("pray").range(0, 30).rest(480).weight(30).aim(4).when(this::troubled).at(14, () -> this.bless(5, 0.08F));
            }
            case HELL_KNIGHT -> {
                this.act("slash").reach(3.2).weight(12).at(13, () -> this.burn(this.cut(3.6, 0.3, 1.1, 0.5)));
                this.act("combo").reach(3.2).weight(8).rest(70).aim(28).at(12, () -> this.burn(this.cut(3.6, -0.1, 0.85, 0.2))).at(25, () -> this.burn(this.cut(3.6, -0.1, 0.95, 0.6)));
                this.act("chain").range(5, 18).rest(130).weight(18).aim(11).at(10, () -> this.chain(1)).at(22, this::pull);
                this.act("pentagram").range(0, 14).rest(200).weight(11).at(16, () -> this.star(this.prey(), 3.2, 24));
                this.act("drink").reach(3).rest(320).weight(26).aim(14).when(() -> this.getHealth() < this.getMaxHealth() * 0.55F).during(14, 41, this::drink);
                this.act("charge").range(6, 14).rest(200).weight(7).lasts(36).aim(6).at(0, () -> this.playSound(SoundEvents.RAVAGER_ROAR, 0.7F, 0.7F)).during(6, 26, _ -> this.run(false)).at(26, () -> this.play(null));
            }
            case HERALD -> {
                this.act("slash").reach(4).weight(10).at(16, () -> this.burn(this.cut(4.6, 0.3, 1.3, 0.4)));
                this.act("combo").reach(4).weight(10).rest(70).aim(46).at(14, () -> this.burn(this.cut(4.6, -0.3, 0.8, 0.1))).at(28, () -> this.burn(this.cut(4.6, -0.3, 0.8, 0.1))).at(44, () -> this.burn(this.cut(4.6, -0.3, 1.1, 0.6)));
                this.act("chain").range(4, 22).rest(140).weight(16).aim(11).at(10, () -> this.chain(3)).at(24, this::pull);
                this.act("summon").range(0, 24).rest(360).weight(18).when(() -> this.level().getEntitiesOfClass(Imp.class, this.getBoundingBox().inflate(24), i -> i.master() == this).isEmpty()).at(20, () -> Imp.call(this.world(), this, 3, 600));
                this.act("pentagram").range(0, 20).rest(180).weight(13).at(18, () -> {
                    this.star(this.position(), 5.5, 26);
                    if (this.far() > 7) this.star(this.prey(), 3.2, 20);
                });
                this.act("drink").reach(3.6).rest(400).weight(26).aim(14).when(() -> this.getHealth() < this.getMaxHealth() * 0.5F).during(14, 44, this::drink);
            }
            case WARDEN -> {
                this.act("thrust").reach(3.6).weight(12).at(11, () -> this.cut(4, 0.7, 1, 0.4));
                this.act("sweep").reach(3).weight(8).rest(50).at(14, () -> this.cut(3.6, -0.2, 0.9, 0.7));
                this.act("roots").range(0, 16).rest(140).weight(14).at(6, () -> Sign.put(this.world(), Sign.Kind.RUNE, Faith.OLD, this, this.prey(), 2.8, this.damage(1.1), 14, 34).of(this.race()));
            }
        }
    }

    private Vec3 prey() {
        LivingEntity prey = this.getTarget();
        return prey == null ? this.position().add(this.forward().scale(3)) : prey.position();
    }

    private double far() {
        return this.getTarget() == null ? 0 : this.far(this.getTarget());
    }

    private List<LivingEntity> brothers(double r) {
        return Grace.around(this.level(), this.position(), r, 5).stream().filter(e -> e != this && this.brother(e)).toList();
    }

    private boolean brother(LivingEntity e) {
        return e instanceof Actor actor && actor.faith == this.faith || e instanceof Person person && person.realm() != null && this.realm != null && person.realm().centre().equals(this.realm.centre()) && e != this.getTarget();
    }

    private boolean troubled() {
        return this.getHealth() < this.getMaxHealth() * 0.5F || this.brothers(9).stream().anyMatch(e -> e.getHealth() < e.getMaxHealth() * 0.6F);
    }

    private void judgement(int count) {
        LivingEntity prey = this.getTarget();
        for (int i = 0; i < count; i++) {
            Vec3 lead = prey == null ? this.prey() : prey.position().add(prey.getDeltaMovement().multiply(4, 0, 4));
            Vec3 at = i == 0 ? lead : lead.add(new Vec3(3.6, 0, 0).yRot((float) (i * Math.PI * 2 / (count - 1) + this.random.nextFloat() * 0.4)));
            Sign.put(this.world(), Sign.Kind.JUDGEMENT, this.faith, this, at, count == 1 ? 2.2 : 2, this.damage(1.35), 18 + i * 3, 44 + i * 3);
        }
        this.playSound(SoundEvents.BEACON_ACTIVATE, 0.9F, 1.6F);
    }

    /** the wall of light, and wounds that close behind it */
    private void bless(double radius, float share) {
        Sign.put(this.world(), Sign.Kind.VOW, this.faith, this, this.position(), radius, 0, 0, 160).on(this);
        this.heal(this.getMaxHealth() * share);
        for (LivingEntity e : this.brothers(9)) {
            e.heal(e.getMaxHealth() * 0.08F);
            this.world().sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + e.getBbHeight() + 0.2, e.getZ(), 3, 0.3, 0.1, 0.3, 0);
        }
        this.playSound(SoundEvents.BELL_RESONATE, 0.9F, 1.5F);
    }

    private void run(boolean shield) {
        if (this.act == null) return;
        Vec3 f = this.forward();
        this.setDeltaMovement(f.x * 0.52, this.getDeltaMovement().y, f.z * 0.52);
        this.syncVelocity = true;
        if (this.time % 4 == 0) this.playSound(Noises.HEAVY_STEP, 0.8F, 0.8F);
        if (this.time % 2 == 0) this.world().sendParticles(shield ? ParticleTypes.END_ROD : ParticleTypes.FLAME, this.getX(), this.getY() + 0.2, this.getZ(), 2, 0.3, 0.1, 0.3, 0.02);
        List<LivingEntity> met = Grace.near(this, this.level(), this.position().add(f.scale(0.9)), 1.2, 2);
        if (met.isEmpty()) return;
        for (LivingEntity e : met) {
            if (!this.hit(e, shield ? 1.1 : 1.3, 1.3, 0.35)) continue;
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2), this);
            if (!shield) e.igniteForSeconds(4);
        }
        this.playSound(SoundEvents.SHIELD_BLOCK.value(), 1, 0.6F);
        if (shield) this.play("bash");
        else this.play(null);
        // what is left is getting its breath back
        this.time = this.act.length - 16;
    }

    private void jump() {
        Vec3 to = this.prey().subtract(this.position());
        this.setDeltaMovement(to.x / 15, 0.72, to.z / 15);
        this.syncVelocity = true;
    }

    private void land(double radius, double factor) {
        ServerLevel level = this.world();
        Vec3 at = this.position().add(this.forward().scale(1.2));
        Sign.put(level, Sign.Kind.JUDGEMENT, this.faith, this, at, radius, 0, 1, 24);
        this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.1F);
        for (LivingEntity e : Grace.near(this, level, at, radius, 2)) this.hit(e, factor, 0.7, 0.5);
    }

    private void burn(List<LivingEntity> hurt) {
        for (LivingEntity e : hurt) if (this.random.nextInt(3) == 0) e.igniteForSeconds(2);
        this.world().sendParticles(ParticleTypes.FLAME, this.getX() + this.forward().x * 2, this.getY() + 1.1, this.getZ() + this.forward().z * 2, 14, 0.8, 0.4, 0.8, 0.03);
    }

    private void star(Vec3 at, double radius, int delay) {
        Sign.put(this.world(), Sign.Kind.PENTAGRAM, this.faith, this, at, radius, this.damage(1.2), delay, delay + 80);
        this.playSound(SoundEvents.WITHER_SPAWN, 0.25F, 1.7F);
    }

    /** Fire that ties: the one it fights, and whoever stands by its side. */
    private void chain(int most) {
        LivingEntity prey = this.getTarget();
        if (prey == null) return;
        this.playSound(Noises.CHAIN_THROW, 1.4F, 0.6F);
        Grace.near(this, this.level(), prey.position(), 6, 4).stream().filter(this::hasLineOfSight).sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(prey))).limit(most).forEach(e -> {
            Sign.put(this.world(), Sign.Kind.CHAIN, this.faith, this, e.position(), 1, 0, 0, 22).on(e);
            this.hit(e, 0.4, 0, 0);
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 26, 3), this);
        });
    }

    private void pull() {
        for (Sign sign : Sign.here(this.level(), Sign.Kind.CHAIN, this.position(), 26)) {
            if (sign.from() != this || !(sign.held() instanceof LivingEntity e)) continue;
            Vec3 to = this.position().add(this.forward().scale(1.6)).subtract(e.position());
            double hold = 1 - Math.min(1, e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) * 0.6;
            e.setDeltaMovement(to.x * 0.22 * hold, Math.min(0.55, 0.28 + to.y * 0.12), to.z * 0.22 * hold);
            e.syncVelocity = true;
            e.igniteForSeconds(2);
        }
        this.playSound(Noises.CHAIN_SNAP, 1.4F, 0.6F);
    }

    private void drink(int t) {
        if (t % 5 != 0) return;
        LivingEntity prey = this.getTarget();
        if (prey == null || this.far(prey) > 4.5 || !this.hasLineOfSight(prey)) return;
        if (!this.hit(prey, 0.3, 0, 0)) return;
        this.heal(this.getMaxHealth() * (this.order.commands ? 0.033F : 0.045F));
        // what one drinks, the pact shares: their answer to the prayer of the crusaders
        for (LivingEntity e : this.brothers(9)) {
            e.heal(e.getMaxHealth() * 0.026F);
            this.world().sendParticles(net.minecraft.core.particles.DustParticleOptions.REDSTONE, e.getX(), e.getY() + e.getBbHeight() + 0.2, e.getZ(), 3, 0.3, 0.1, 0.3, 0);
        }
        Vec3 from = prey.position().add(0, prey.getBbHeight() * 0.7, 0), to = this.getEyePosition().subtract(from);
        for (int i = 0; i < 8; i++) {
            Vec3 p = from.add(to.scale(i / 8.0));
            this.world().sendParticles(net.minecraft.core.particles.DustParticleOptions.REDSTONE, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0);
        }
        this.playSound(SoundEvents.HONEY_DRINK.value(), 0.8F, 0.6F);
    }

    // ---- whom it fights

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new Fight());
        this.goalSelector.addGoal(3, new March());
        this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.8));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.6, 0.0004F));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 9));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return super.canUse() && !(Knight.this.getLastHurtByMob() instanceof LivingEntity e && Knight.this.brother(e));
            }
        });
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, (e, _) -> this.hates(e)));
    }

    /** Goes to the place that its band attacks. */
    private final class March extends Goal {
        March() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return Knight.this.crusade != null && Knight.this.getTarget() == null && !Knight.this.crusade.centre().closerToCenterThan(Knight.this.position(), 7);
        }

        @Override
        public void tick() {
            if (Knight.this.tickCount % 20 != 0 && !Knight.this.getNavigation().isDone()) return;
            Vec3 to = Vec3.atBottomCenterOf(Knight.this.crusade.centre()), way = to.subtract(Knight.this.position()).multiply(1, 0, 1);
            Vec3 next = way.length() < 24 ? to : Grace.floor(Knight.this.level(), Knight.this.position().add(way.normalize().scale(16)).add(0, 6, 0));
            Knight.this.getNavigation().moveTo(next.x, next.y, next.z, 1);
        }
    }

    /** On sight, without anybody having to say so. */
    private boolean hates(LivingEntity e) {
        if (this.brother(e) || e instanceof Actor actor && actor.faith == this.faith) return false;
        if (e instanceof ServerPlayer player) return player.getUUID().equals(this.quarry) || this.awareOf(player) && Devotions.hunted(player, this.faith);
        if (e instanceof Knight other) return this.faith.hates(other.faith);
        // a war is between those who carry weapons
        if (e instanceof Person person) return person.job().fights && this.crusade != null && person.realm() != null && person.realm().centre().equals(this.crusade.centre()) || person instanceof LivingEntity && this.realm != null && Crusades.marches(e, this.realm);
        if (this.crusade != null) return false;
        if (e instanceof net.minecraft.world.entity.Mob mob && dragonrealms.people.Beasts.dragon(mob)) return true;
        return e instanceof Enemy && !(e instanceof Creeper) && (this.faith != Faith.SATANIC || !Grace.unholy(e)) && e.distanceToSqr(this) < 400;
    }

    private boolean awareOf(ServerPlayer player) {
        return this.sees(player);
    }

    @Override
    public boolean foe(LivingEntity other) {
        if (this.brother(other)) return false;
        return super.foe(other) || !(other instanceof Player) && this.hates(other) || other.getUUID().equals(this.quarry) || other instanceof Imp imp && imp.master() instanceof LivingEntity m && this.foe(m) && m != this;
    }

    @Override
    public boolean awake() {
        return this.isAlive() && !this.isImmobile();
    }

    @Override
    public boolean sees(LivingEntity e) {
        if (!this.isAlive() || e.isInvisible() || e.isSpectator()) return false;
        double far = e.isCrouching() ? 7 : 18;
        if (this.level().isDarkOutside() && this.level().getMaxLocalRawBrightness(e.blockPosition()) < 7) far *= 0.6;
        Vec3 to = e.getEyePosition().subtract(this.getEyePosition());
        double d = to.length();
        return d < far && (d < 1.6 && !e.isCrouching() || to.normalize().dot(Vec3.directionFromRotation(0, this.yHeadRot)) > 0.25) && this.hasLineOfSight(e);
    }

    @Override
    public void chase(ServerPlayer culprit) {
        if (culprit.isCreative() || culprit.isSpectator()) return;
        this.quarry = culprit.getUUID();
        this.setTarget(culprit);
        this.angry = 1200;
    }

    @Override
    public void alarm(ServerPlayer culprit, int ticks) {
        this.say("say." + DragonRealms.ID + "." + this.faith.id() + ".alarm");
        this.chase(culprit);
    }

    @Override
    public void calm() {
        this.quarry = null;
        this.angry = 0;
        if (this.getTarget() instanceof Player) this.setTarget(null);
        this.interrupt();
    }

    @Override
    public List<ItemStack> pockets() {
        if (!this.filled) {
            this.filled = true;
            this.pockets.add(new ItemStack(Items.EMERALD, 2 + this.random.nextInt(this.order.commands ? 9 : 4)));
            if (this.faith != Faith.OLD) this.pockets.add(new ItemStack(FaithContent.seal(this.faith), 1));
            if (this.faith == Faith.CATHOLIC && this.random.nextBoolean()) this.pockets.add(new ItemStack(FaithContent.HOLY_WATER.get(), 1));
        }
        return this.pockets;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        dragonrealms.people.Swim.tick(level, this, false, this.getTarget() != null);
        // a band whose war is over goes home
        if (this.crusade != null && this.tickCount % 100 == 50 && !Crusades.isAttacked(this.crusade)) {
            this.discard();
            return;
        }
        // somebody else has its place already
        if (this.tickCount % 200 == 150 && this.post != null && level.getBlockEntity(this.post) instanceof dragonrealms.realm.SpotBlockEntity spot && spot.job() == Job.KNIGHT && spot.person != null && !spot.person.equals(this.getUUID())) {
            this.discard();
            return;
        }
        LivingEntity prey = this.getTarget();
        if (this.post == null && this.onGround()) {
            this.post = this.blockPosition();
            if (this.realm != null && this.crusade == null) this.setHomeTo(this.post, 9);
        }
        if (this.angry > 0 && --this.angry == 0) this.calm();
        if (this.quarry != null && prey == null && this.tickCount % 20 == 0 && level.getEntity(this.quarry) instanceof ServerPlayer p && p.isAlive() && p.distanceToSqr(this) < 1600 && this.hasLineOfSight(p)) this.setTarget(p);
        // a wound closes in peace
        if (prey == null && this.tickCount % 40 == 0 && this.getHealth() < this.getMaxHealth()) this.heal(this.getMaxHealth() * 0.02F);
        if (this.bar == null) return;
        this.bar.setProgress(this.getHealth() / this.getMaxHealth());
        if (this.tickCount % 10 != 0) return;
        boolean fights = prey != null;
        for (ServerPlayer player : List.copyOf(this.bar.getPlayers())) if (!fights || player.distanceToSqr(this) > 48 * 48) this.bar.removePlayer(player);
        if (prey instanceof Player || fights && this.getLastHurtByMob() instanceof Player) for (ServerPlayer player : level.players()) if (player.distanceToSqr(this) < 32 * 32) this.bar.addPlayer(player);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (this.bar != null) this.bar.removeAllPlayers();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(this.level() instanceof ServerLevel level)) return;
        if (this.post != null) Knights.fallen(level, this.post);
        if (source.getEntity() instanceof ServerPlayer player) Devotions.slain(player, this);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (this.faith == Faith.SATANIC && source.is(DamageTypeTags.IS_FIRE) && source.getEntity() == null) return false;
        // the shield of a crusader covers its front while it is not striking
        if (this.order == Order.CRUSADER && source.getSourcePosition() != null && !source.is(DamageTypeTags.BYPASSES_SHIELD) && (this.act == null || this.act.name.equals("charge"))) {
            Vec3 to = source.getSourcePosition().subtract(this.position()).multiply(1, 0, 1).normalize();
            if (to.dot(this.forward()) > 0.5) {
                if (source.is(DamageTypeTags.IS_PROJECTILE)) {
                    this.playSound(SoundEvents.SHIELD_BLOCK.value(), 0.8F, 1.1F);
                    return false;
                }
                amount *= 0.8F;
            }
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) {
        return super.causeFallDamage(distance - 5, factor, source);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (this.bar != null) this.bar.setName(this.getDisplayName());
    }

    // ---- what is kept

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (this.realm != null) output.store("realm", Realm.CODEC, this.realm);
        if (this.crusade != null) output.store("crusade", Realm.CODEC, this.crusade);
        if (this.post != null) output.store("post", BlockPos.CODEC, this.post);
        if (this.quarry != null) output.store("quarry", UUIDUtil.CODEC, this.quarry);
        output.putString("race", this.race.id());
        if (this.filled) output.store("pockets", ItemStack.OPTIONAL_CODEC.listOf(), this.pockets);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.realm = input.read("realm", Realm.CODEC).orElse(null);
        this.crusade = input.read("crusade", Realm.CODEC).orElse(null);
        this.post = input.read("post", BlockPos.CODEC).orElse(null);
        this.quarry = input.read("quarry", UUIDUtil.CODEC).orElse(null);
        if (this.quarry != null) this.angry = 600;
        if (this.post != null && this.realm != null && this.crusade == null) this.setHomeTo(this.post, 9);
        Race race = Race.byId(input.getStringOr("race", "human"));
        this.race = race == null ? Race.HUMAN : race;
        this.pockets.clear();
        input.read("pockets", ItemStack.OPTIONAL_CODEC.listOf()).ifPresent(list -> {
            this.filled = true;
            this.pockets.addAll(list);
        });
    }

    // ---- sounds

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return switch (this.order) {
            case HELL_KNIGHT -> SoundEvents.PIGLIN_BRUTE_AMBIENT;
            case HERALD -> SoundEvents.EVOKER_AMBIENT;
            default -> null;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return switch (this.order) {
            case HELL_KNIGHT, HERALD -> SoundEvents.PIGLIN_BRUTE_HURT;
            case WARDEN -> SoundEvents.PILLAGER_HURT;
            default -> SoundEvents.IRON_GOLEM_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (this.order) {
            case HELL_KNIGHT, HERALD -> SoundEvents.PIGLIN_BRUTE_DEATH;
            case WARDEN -> SoundEvents.PILLAGER_DEATH;
            default -> SoundEvents.VINDICATOR_DEATH;
        };
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (this.order.commands ? 0.55F : this.order == Order.HELL_KNIGHT ? 0.6F : this.order == Order.CRUSADER ? 1.35F : 0.85F);
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        this.playSound(this.order == Order.WARDEN ? Noises.WOOD_STEP : Noises.CHAIN_STEP, 0.5F, 0.8F);
    }

    @Override
    public Component getTypeName() {
        return this.order == Order.WARDEN ? Component.translatable("entity." + DragonRealms.ID + ".warden." + CROWNS.get(crown(this.race()))) : super.getTypeName();
    }
}
