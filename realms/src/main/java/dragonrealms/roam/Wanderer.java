package dragonrealms.roam;

import dragonrealms.bond.Chores;
import dragonrealms.bond.Companion;
import dragonrealms.bond.Kindred;
import dragonrealms.bond.Soul;
import dragonrealms.people.Act;
import dragonrealms.people.Busy;
import dragonrealms.people.Citizen;
import dragonrealms.people.Said;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Somebody who is out in the world with others: the body of one of a {@link Party}, for as long as there is a player to see it. It walks, works and fights as a
 * companion does; what for is for the {@link Guide} of the party to say.
 */
public class Wanderer extends Companion {
    /** 0 a traveller, 1 one of a place, 2 a robber who has shown what he is */
    private static final EntityDataAccessor<Integer> SORT = SynchedEntityData.defineId(Wanderer.class, EntityDataSerializers.INT);
    @Nullable
    Party party;
    @Nullable
    private Doing doing;
    /** the one who is fighting this one may finish it: nobody waits for help */
    @Nullable
    private ServerPlayer slayer;
    /** blows of a player that could have been a mistake: at which tick the last one */
    private int pushed = -1000;
    /** has worked hard: until which tick there is a rest, if somebody goes along who has to keep up */
    int tired;
    /** what a blow of this one is worth against players: they are never much too strong */
    float mercy = 1;

    public Wanderer(EntityType<? extends Wanderer> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(SORT, 0);
    }

    // ---- who it is

    void join(Party party, Soul soul) {
        this.party = party;
        this.entityData.set(SORT, party.free() ? 0 : 1);
        this.embody(soul);
    }

    /** From now on everybody can see what they live from. */
    void reveal() {
        this.entityData.set(SORT, 2);
    }

    @Override
    public boolean bonded() {
        return false;
    }

    /** Not for those who rob, court or accuse the people of a place. */
    @Override
    public boolean fair() {
        return false;
    }

    @Override
    public boolean outlaw() {
        return this.entityData.get(SORT) == 2;
    }

    @Override
    public String page() {
        return dragonrealms.people.Talk.PARTY;
    }

    @Nullable
    @Override
    public Realm realm() {
        return this.party == null ? null : this.party.home;
    }

    @Override
    public MutableComponent calling() {
        return this.entityData.get(SORT) == 0 ? Component.translatable("roam.dragon_realms.rover." + this.job().id() + (this.woman() ? ".f" : "")) : super.calling();
    }

    @Nullable
    Guide guide() {
        return this.party == null ? null : this.party.guide;
    }

    // ---- sides

    /** Whether the two would never hurt each other. One of them at least is a traveller. */
    public static boolean side(Entity one, Entity other) {
        return one instanceof Wanderer w ? w.friend(other) : other instanceof Wanderer o && o.friend(one);
    }

    boolean friend(Entity other) {
        Party p = this.party;
        if (other == this || p == null) return true;
        if (other instanceof Wanderer w) return w.party == p || w.party == null || p.against != w.party.id && w.party.against != p.id;
        if (other instanceof Player player) return !p.foe(player.getUUID());
        if (other instanceof Companion mate && mate.getOwnerReference() != null) return !p.foe(mate.getOwnerReference().getUUID());
        if (other instanceof Citizen c) return c.outlaw() == this.outlaw() || !c.outlaw() && !p.outlaw;
        if (other instanceof Kindred) return true;
        return other instanceof OwnableEntity pet && pet.getOwnerReference() != null && !p.foe(pet.getOwnerReference().getUUID());
    }

    /** Whom they are after: so that everybody else knows it too. */
    @Nullable
    @Override
    public LivingEntity getTarget() {
        LivingEntity after = this.battle == null ? null : this.battle.target();
        return after != null ? after : super.getTarget();
    }

    /** Whoever fights with them has to be able to hit them. */
    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    // ---- what it does

    /** Something to do from now on, instead of whatever it was. */
    void begin(@Nullable Doing next) {
        if (this.doing != null) this.doing.end(this);
        this.doing = next;
    }

    @Nullable
    Doing doing() {
        return this.doing;
    }

    /** Has nothing to do but to go with the others. */
    boolean idle() {
        return this.doing == null && !this.chores.busy() && !this.battle.on() && !this.down() && this.isAlive();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        dragonrealms.Safely.run("The mind of a traveller", () -> this.wander(level));
    }

    private void wander(ServerLevel level) {
        Guide guide = this.guide();
        if (guide == null || !guide.folk.contains(this)) {
            this.discard();
            return;
        }
        if (this.doing != null && (this.battle.on() || this.down() || this.hurtTime > 0) && this.doing.fragile()) this.begin(null);
        if (this.isSleeping()) {
            if (this.doing == null || !this.doing.tick(level, this)) {
                this.begin(null);
                if (this.isSleeping()) this.stopSleeping();
            }
            if (this.tickCount % 20 == 0 && this.getHealth() < this.getMaxHealth()) this.heal(1);
            return;
        }
        super.customServerAiStep(level);
    }

    @Override
    protected void accompany(ServerLevel level, @Nullable ServerPlayer lead) {
        Guide guide = this.guide();
        if (guide == null) return;
        if (this.doing != null) {
            if (this.doing.tick(level, this)) return;
            this.begin(null);
        }
        guide.idle(this);
    }

    /** Only the leaves and the ground of nobody. */
    @Override
    protected boolean may(ServerLevel level, BlockPos at) {
        return Land.allowed(level) && this.party != null && Land.free(level, at, this.party);
    }

    @Override
    protected boolean wild(ServerLevel level, BlockPos at) {
        return this.may(level, at);
    }

    @Override
    protected void gained(Chores.Task task, ItemStack stack) {
        Guide guide = this.guide();
        if (guide != null) guide.gained(this, task, stack);
    }

    @Override
    protected void placed(BlockPos at) {
        if (this.party != null) this.party.own.add(at.asLong());
    }

    /** They have words of their own for what they do. */
    @Override
    protected void mutter(String key) {
        if (key.equals("work.hard") && this.getRandom().nextInt(3) == 0) this.say("roam.dragon_realms.hard");
    }

    @Override
    public void say(String key) {
        Said.tell(this, Said.pick(key, this.getRandom()));
    }

    // ---- others

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && this.party != null && (this.party.foe(p.getUUID()) || this.battle.pressed((ServerLevel) this.level()))) {
            this.busy(p, this.party.foe(p.getUUID()) ? "foe" : "fight");
            return InteractionResult.SUCCESS;
        }
        // something for the wound, from those who go along
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && this.party != null && this.party.fellow(p.getUUID()) && this.guide() != null && this.guide().outing().heals(p, this)) return InteractionResult.SUCCESS;
        if (this.isSleeping() && player instanceof ServerPlayer) {
            this.say("people.dragon_realms.asleep");
            this.busy((ServerPlayer) player, "asleep");
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        Entity by = source.getEntity();
        Guide guide = this.guide();
        if (guide != null && by instanceof ServerPlayer player && !this.down() && !this.party.foe(player.getUUID())) {
            if (this.party.fellow(player.getUUID())) return false;
            // the first blow may be a mistake, unless somebody comes from behind to kill
            Meetings.One known = guide.meetings.with(player);
            // they have just let the arms down: whoever is still striking has not seen it yet
            if (known != null && known.truce > guide.meetings.now()) return false;
            if (!player.isCrouching() && this.tickCount - this.pushed > 200 && (known == null || !known.fought)) {
                this.pushed = this.tickCount;
                guide.meetings.push(player, this);
                return false;
            }
            if (this.tickCount - this.pushed < 8) return false;
            guide.meetings.struck(player, this);
        }
        if (by instanceof ServerPlayer player) this.slayer = player;
        else if (by instanceof Companion mate && mate.getOwner() instanceof ServerPlayer lead) this.slayer = lead;
        else if (by != null) this.slayer = null;
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && guide != null && by instanceof LivingEntity attacker) guide.attacked(this, attacker);
        return hurt;
    }

    @Override
    protected float power(LivingEntity target, DamageSource source) {
        // arrows and spells are held down against people of flesh and blood: monsters get all of it
        float full = target instanceof net.minecraft.world.entity.monster.Enemy && source.getDirectEntity() != this ? 1.3F : 1;
        return super.power(target, source) * (target instanceof Player ? this.mercy : full);
    }

    @Override
    public void die(DamageSource source) {
        // whoever they were fighting does not leave them there for others to help up
        if (this.party != null && this.level() instanceof ServerLevel level && (this.slayer != null || this.outlaw() || source.getEntity() instanceof Wanderer)) {
            this.fall(level, source);
            return;
        }
        super.die(source);
    }

    /** Dead for good. */
    private void fall(ServerLevel level, DamageSource source) {
        Guide guide = this.guide();
        this.begin(null);
        if (guide != null) guide.died(this, source.getEntity() instanceof LivingEntity by ? by : null, this.slayer);
        this.party = null;
        this.setHealth(0);
        this.perish(source);
    }

    @Override
    protected void carried(ServerLevel level, boolean lost) {
        this.fall(level, this.getLastDamageSource() == null ? level.damageSources().generic() : this.getLastDamageSource());
    }

    @Override
    public void help(net.minecraft.world.entity.LivingEntity who, int much) {
        boolean lay = this.down();
        super.help(who, much);
        if (lay && !this.down() && who instanceof ServerPlayer p && this.party != null && this.party.fellow(p.getUUID()) && this.guide() != null) this.guide().outing().aided(p, this);
    }

    /** Those who have company do not work as if they were alone. */
    @Override
    public float zeal() {
        return this.guide() != null && this.guide().easy() ? 0.26F : 1;
    }

    /** What the journey is for and how far they have got, as part of the name of a text: "hunt.go", "camp"... or null. */
    @Nullable
    public String bound() {
        if (this.party == null) return null;
        // nobody goes on before all of them are there
        if ((this.party.stage == Party.Stage.GO || this.party.stage == Party.Stage.BACK) && this.stride.idle() && this.doing == null) return "wait";
        return switch (this.party.stage) {
            case CAMP -> "camp";
            case GO -> this.party.purpose.name().toLowerCase(java.util.Locale.ROOT) + ".go";
            case BACK -> "back";
            default -> this.party.purpose.name().toLowerCase(java.util.Locale.ROOT) + ".at";
        };
    }

    @Override
    public Busy busy() {
        Guide g = this.guide();
        if (g == null) return Busy.NOTHING;
        if (this.down()) return Busy.FALLEN;
        if (this.isSleeping()) return Busy.SLEEP;
        if (this.battle.on()) return this.battle.target() instanceof net.minecraft.world.entity.animal.Animal a && a.getTarget() == null ? Busy.HUNT : Busy.FIGHT;
        if (dragonrealms.people.Swim.deep(this)) return Busy.SWIM;
        if (this.doing != null) {
            Busy busy = this.doing.busy(this);
            if (busy != Busy.NOTHING) return busy;
        }
        if (this.chores.busy()) return super.busy();
        if (this.getHealth() < this.getMaxHealth() * 0.35F) return Busy.WOUNDED;
        if (g.outing != null && g.outing.paused()) return Busy.REST;
        if (this == g.head && (this.party.stage == Party.Stage.GO || this.party.stage == Party.Stage.BACK) && this.doing == null) return Busy.WAIT;
        return Busy.NOTHING;
    }

    boolean unseen(ServerLevel level) {
        return dragonrealms.people.Folks.unseen(level, this.position());
    }

    /** Sits, on nothing but the ground or on a seat: no more physics until it gets up. */
    void seat(Vec3 at, float yaw, Act act) {
        this.stride.stop();
        this.setNoGravity(true);
        this.noPhysics = true;
        this.setDeltaMovement(Vec3.ZERO);
        this.setPos(at);
        this.face(yaw);
        this.act(act);
        this.needsSync = true;
    }

    /** A bed of straw falls apart when somebody gets up; theirs last until the morning. */
    @Override
    public void stopSleeping() {
        BlockPos bed = this.getSleepingPos().orElse(null);
        if (bed == null || !(this.level() instanceof ServerLevel level) || !level.isLoaded(bed) || !(level.getBlockState(bed).getBlock() instanceof net.minecraft.world.level.block.StrawBedBlock)) {
            super.stopSleeping();
            return;
        }
        var state = level.getBlockState(bed);
        level.setBlock(bed, state.setValue(net.minecraft.world.level.block.AbstractBedBlock.OCCUPIED, false), net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE);
        this.clearSleepingPos();
        this.setPose(net.minecraft.world.entity.Pose.STANDING);
        Vec3 out = null;
        for (BlockPos p : BlockPos.withinManhattan(bed, 3)) if (dragonrealms.bond.Ground.stands(level, p) && !(level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.AbstractBedBlock)) {
            out = Vec3.atBottomCenterOf(p);
            break;
        }
        if (out != null) this.setPos(out);
        else this.setPos(bed.getX() + 0.5, bed.getY() + 0.4, bed.getZ() + 0.5);
        this.needsSync = true;
    }

    void rise() {
        this.setNoGravity(false);
        this.noPhysics = false;
        this.act(Act.IDLE);
    }
}
