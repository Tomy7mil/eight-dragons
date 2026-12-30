package dragonrealms.bond;

import dragonrealms.people.Act;
import dragonrealms.people.People;
import dragonrealms.people.Trait;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** What people do while they wait: each one something else, by what they are like and by what there is around. Nobody stands there like a post. */
public final class Leisure {
    private enum Thing {
        /** the back against a wall */
        LEAN,
        /** on the ground, or on a step */
        SIT,
        /** down on the heels before a flower, or an animal that lets itself be stroked */
        FLOWER, PET,
        /** some blows into the air */
        DRILL, READ, CARVE, COUNT, PRAY, DANCE,
        /** a look around from a little higher, or at the view */
        VIEW,
        /** a few steps, to look at something */
        STROLL,
        /** jumps about, because it is boring */
        HOP, SNACK
    }

    private final Companion who;
    @Nullable
    private Thing thing, last;
    @Nullable
    private Vec3 at, look;
    private int since, there, lasts, next;
    private boolean sits;
    @Nullable
    private Animal pet;

    Leisure(Companion who) {
        this.who = who;
    }

    public boolean on() {
        return this.thing != null;
    }

    /** Up again, whatever it was. */
    void stop() {
        if (this.sits) {
            this.sits = false;
            this.who.setNoGravity(false);
            this.who.noPhysics = false;
            if (this.who.level() instanceof ServerLevel level) {
                Vec3 up = Ground.floor(level, this.who.position().add(0, 0.6, 0), 1);
                this.who.setPos(up == null ? this.who.position().add(0, 0.5, 0) : new Vec3(this.who.getX(), up.y, this.who.getZ()));
            }
            this.who.needsSync = true;
        }
        if (this.thing == null) return;
        this.thing = null;
        this.pet = null;
        this.next = this.who.tickCount + 60 + this.who.getRandom().nextInt(160);
        this.who.act(Act.IDLE);
        this.who.prop = null;
        this.who.dress();
    }

    /** Has nothing to do, and neither has the one they are with. @param still for how many ticks already. @return whether they are busy with something of their own */
    boolean tick(ServerLevel level, @Nullable LivingEntity lead, int still) {
        int t = this.who.tickCount;
        // whoever is not there yet has something better to do
        double most = this.thing == null ? 8 : 11;
        // back to one's place when the player begins to work right there
        if (lead != null && this.thing != null && (Berth.of(level, lead).busy() && lead.distanceToSqr(this.who) < 20 || t % 20 == 0 && Berth.of(level, lead).bothers(this.who))) this.stop();
        if (still < 90 || this.who.isInWater() || lead != null && (lead.distanceToSqr(this.who) > most * most || Math.abs(lead.getY() - this.who.getY()) > 3.5)) {
            if (this.thing != null) this.stop();
            return false;
        }
        if (this.thing == null) {
            if (t < this.next || !this.who.stride.idle() || !this.who.onGround() || Scramble.near(this.who) || lead != null && !Berth.of(level, lead).placed(this.who)) return false;
            this.choose(level, lead, still);
            if (this.thing == null) {
                this.next = t + 60;
                return false;
            }
        }
        if (this.there < 0) {
            if (this.at == null || this.at.subtract(this.who.position()).horizontalDistance() < (this.thing == Thing.LEAN || this.thing == Thing.SIT ? 0.25 : 0.7)) {
                this.there = t;
                if (!this.who.stride.idle()) this.who.stride.stop();
                this.arrive(level);
            } else {
                if (t - this.since > 120) {
                    this.stop();
                    return false;
                }
                Vec3 way = this.at.subtract(this.who.position());
                if (way.horizontalDistance() > 1.2) this.who.stride.go(this.at, Stride.WALK * 0.75, 0);
                else {
                    if (!this.who.stride.idle()) this.who.stride.stop();
                    this.who.feet.step(way, Math.min(Stride.WALK * 0.6, way.horizontalDistance() * 0.5));
                }
                return true;
            }
        }
        int on = t - this.there;
        if (on > this.lasts || this.thing == Thing.PET && (this.pet == null || !this.pet.isAlive() || this.pet.distanceToSqr(this.who) > 9)) {
            this.stop();
            return false;
        }
        this.perform(level, on);
        return true;
    }

    // ---- what

    private void choose(ServerLevel level, @Nullable LivingEntity lead, int still) {
        RandomSource dice = this.who.getRandom();
        Set<Trait> traits = this.who.bond() == null ? Set.of() : this.who.bond().traits();
        Job job = this.who.job();
        Battle.Style style = this.who.battle.style();
        List<Thing> all = new ArrayList<>();
        this.add(all, Thing.LEAN, traits.contains(Trait.LAZY) || traits.contains(Trait.SUSPICIOUS) ? 5 : 3);
        this.add(all, Thing.SIT, (traits.contains(Trait.LAZY) ? 7 : 2) + (still > 600 ? 5 : 0));
        this.add(all, Thing.FLOWER, traits.contains(Trait.CURIOUS) || traits.contains(Trait.KIND) ? 4 : 2);
        this.add(all, Thing.PET, job == Job.TAMER || traits.contains(Trait.KIND) ? 8 : 4);
        this.add(all, Thing.DRILL, style.far() ? 0 : traits.contains(Trait.BRAVE) ? 5 : 3);
        this.add(all, Thing.READ, job == Job.MAGE || job == Job.PRIEST ? 5 : traits.contains(Trait.CURIOUS) ? 2 : 0);
        this.add(all, Thing.CARVE, job == Job.HUNTER || job == Job.FARMER || job == Job.MINER ? 3 : 1);
        this.add(all, Thing.COUNT, traits.contains(Trait.GREEDY) || job == Job.MERCHANT ? 5 : 0);
        this.add(all, Thing.PRAY, traits.contains(Trait.PIOUS) || job == Job.PRIEST ? 3 : 0);
        this.add(all, Thing.DANCE, traits.contains(Trait.CHEERFUL) ? 2 : 0);
        this.add(all, Thing.VIEW, 3);
        this.add(all, Thing.STROLL, 4);
        this.add(all, Thing.HOP, traits.contains(Trait.CHEERFUL) || traits.contains(Trait.BRAVE) ? 2 : traits.contains(Trait.GRUMPY) || traits.contains(Trait.LAZY) ? 0 : 1);
        this.add(all, Thing.SNACK, this.who.getHealth() < this.who.getMaxHealth() ? 0 : 1);
        for (int i = 0; i < 6 && !all.isEmpty(); i++) {
            Thing one = all.get(dice.nextInt(all.size()));
            if (one == this.last || !this.finds(level, one, lead)) {
                all.removeIf(o -> o == one);
                continue;
            }
            this.thing = this.last = one;
            this.since = this.who.tickCount;
            this.there = -1;
            return;
        }
    }

    private void add(List<Thing> all, Thing one, int many) {
        for (int i = 0; i < many; i++) all.add(one);
    }

    private boolean finds(ServerLevel level, Thing one, @Nullable LivingEntity lead) {
        RandomSource dice = this.who.getRandom();
        BlockPos feet = this.who.blockPosition();
        this.at = this.look = null;
        this.pet = null;
        this.lasts = 160 + dice.nextInt(180);
        // not where the player works, and never in the way
        Soul soul = this.who.bond();
        // whoever has been told to wait does not stroll about: two steps, no more
        Vec3 post = soul != null && soul.order == Soul.Order.WAIT && soul.post != null ? Vec3.atBottomCenterOf(soul.post.pos()) : null;
        java.util.function.Predicate<Vec3> free = v -> (lead == null || post != null || Berth.of(level, lead).fine(this.who, v)) && (post == null || v.distanceToSqr(post) < 2.4) && level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(v, v).inflate(0.5, 1, 0.5), e -> e != this.who).isEmpty();
        switch (one) {
            case LEAN -> {
                for (BlockPos p : Ground.around(level, feet, 5, 60)) for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos wall = p.relative(d);
                    if (!level.getBlockState(wall).isCollisionShapeFullBlock(level, wall) || !level.getBlockState(wall.above()).isCollisionShapeFullBlock(level, wall.above()) || !level.getBlockState(p.relative(d.getOpposite())).getCollisionShape(level, p.relative(d.getOpposite())).isEmpty()) continue;
                    Vec3 spot = Vec3.atBottomCenterOf(p).add(d.getStepX() * 0.16, 0, d.getStepZ() * 0.16);
                    if (!free.test(spot)) continue;
                    this.at = spot;
                    this.look = Vec3.atBottomCenterOf(p).subtract(d.getStepX() * 4, 0, d.getStepZ() * 4);
                    this.lasts += 160;
                    return true;
                }
                return false;
            }
            case SIT -> {
                Vec3 ground = null;
                for (BlockPos p : Ground.around(level, feet, 4, 40)) {
                    BlockState under = level.getBlockState(p.below());
                    boolean seat = under.getBlock() instanceof SlabBlock || under.getBlock() instanceof StairBlock;
                    Vec3 spot = Vec3.atBottomCenterOf(p);
                    if (!free.test(spot)) continue;
                    if (seat) {
                        this.at = spot;
                        break;
                    }
                    if (ground == null && !p.equals(feet) || dice.nextInt(12) == 0) ground = spot;
                }
                if (this.at == null) this.at = ground;
                if (this.at == null) return false;
                this.look = lead == null || dice.nextInt(3) == 0 ? this.view(level) : lead.position();
                this.lasts += 260;
                return true;
            }
            case FLOWER -> {
                for (BlockPos p : BlockPos.betweenClosed(feet.offset(-6, -1, -6), feet.offset(6, 1, 6))) if (level.getBlockState(p).is(BlockTags.FLOWERS) && dice.nextInt(3) == 0 && this.beside(level, Vec3.atBottomCenterOf(p), free)) return true;
                return false;
            }
            case PET -> {
                for (Animal a : level.getEntitiesOfClass(Animal.class, this.who.getBoundingBox().inflate(8, 2, 8), a -> a.isAlive() && a.getBbWidth() < 1.5 && a.getTarget() == null && !(a instanceof net.minecraft.world.entity.monster.Enemy) && a.onGround())) if (this.beside(level, a.position(), free)) {
                    this.pet = a;
                    this.lasts = 120;
                    return true;
                }
                return false;
            }
            case VIEW -> {
                if (!level.canSeeSky(feet)) return false;
                BlockPos best = null;
                for (BlockPos p : Ground.around(level, feet, 6, 90)) if (free.test(Vec3.atBottomCenterOf(p)) && (best == null || p.getY() > best.getY())) best = p;
                if (best == null) return false;
                this.at = Vec3.atBottomCenterOf(best);
                this.look = this.view(level);
                return true;
            }
            case STROLL, DANCE, DRILL, HOP -> {
                List<BlockPos> floor = Ground.around(level, feet, 6, 90);
                for (int i = 0; i < 8 && !floor.isEmpty(); i++) {
                    Vec3 spot = Vec3.atBottomCenterOf(floor.get(dice.nextInt(floor.size())));
                    if (!free.test(spot) || one != Thing.STROLL && lead != null && spot.distanceToSqr(lead.position()) < 9) continue;
                    this.at = spot;
                    this.look = this.view(level);
                    this.lasts = one == Thing.HOP ? 34 : one == Thing.STROLL ? 70 + dice.nextInt(60) : 110;
                    return true;
                }
                return false;
            }
            case SNACK -> {
                var pack = this.who.bond().pack;
                for (int i = 0; i < pack.getContainerSize(); i++) if (pack.getItem(i).has(net.minecraft.core.component.DataComponents.FOOD) && !Chores.awful(pack.getItem(i)) && pack.getItem(i).getCount() > 3) {
                    this.who.prop = pack.getItem(i).copyWithCount(1);
                    this.lasts = 60;
                    return true;
                }
                return false;
            }
            default -> {
                this.look = lead != null && dice.nextBoolean() ? lead.position() : this.view(level);
                return true;
            }
        }
    }

    private boolean beside(ServerLevel level, Vec3 to, java.util.function.Predicate<Vec3> free) {
        Vec3 way = this.who.position().subtract(to).horizontal();
        if (way.lengthSqr() < 0.01) way = new Vec3(1, 0, 0);
        for (int i = 0; i < 6; i++) {
            Vec3 spot = Ground.floor(level, to.add(way.normalize().yRot(i * 1.05F).scale(0.95)), 1);
            if (spot == null || !free.test(spot) || !Ground.clear(level, this.who, spot)) continue;
            this.at = spot;
            this.look = to;
            return true;
        }
        return false;
    }

    /** Out into the open: of some directions the one where the eyes go farthest. */
    private Vec3 view(ServerLevel level) {
        Vec3 eye = this.who.getEyePosition(), best = null;
        double most = -1;
        double turn = this.who.getRandom().nextDouble() * 6.28;
        for (int i = 0; i < 6; i++) {
            Vec3 to = eye.add(Math.cos(turn + i * 1.05) * 24, 1, Math.sin(turn + i * 1.05) * 24);
            var hit = level.clip(new net.minecraft.world.level.ClipContext(eye, to, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, this.who));
            double far = hit.getLocation().distanceToSqr(eye);
            if (far > most) {
                most = far;
                best = to;
            }
        }
        return best;
    }

    // ---- how

    private void arrive(ServerLevel level) {
        switch (this.thing) {
            case READ -> this.who.prop = new ItemStack(People.OPEN_BOOK.get());
            case CARVE -> this.who.prop = new ItemStack(Items.STICK);
            case COUNT -> this.who.prop = new ItemStack(Items.EMERALD);
            case LEAN, SIT, FLOWER, PET, PRAY, DANCE, HOP -> this.who.prop = ItemStack.EMPTY;
            case SNACK -> {
            }
            default -> this.who.prop = null;
        }
        this.who.dress();
        if (this.thing == Thing.SIT) {
            BlockPos under = BlockPos.containing(this.who.position().add(0, -0.1, 0));
            boolean seat = level.getBlockState(under).getBlock() instanceof SlabBlock || level.getBlockState(under).getBlock() instanceof StairBlock;
            this.sits = true;
            this.who.setNoGravity(true);
            this.who.noPhysics = true;
            this.who.setDeltaMovement(Vec3.ZERO);
            this.who.setPos(this.at.x, this.who.getY() - (seat ? 0.5 : 0.42), this.at.z);
            if (this.look != null) this.who.face(this.who.yawTo(this.look));
            this.who.needsSync = true;
        }
        if (this.who.getRandom().nextInt(3) == 0) Quips.say(this.who, "idle." + this.thing.name().toLowerCase(java.util.Locale.ROOT), 3600);
    }

    private void perform(ServerLevel level, int on) {
        RandomSource dice = this.who.getRandom();
        if (this.thing == Thing.PET && this.pet != null) this.look = this.pet.position();
        if (this.look != null && !this.sits) this.who.turn(this.look, 12);
        if (this.sits) this.who.setDeltaMovement(Vec3.ZERO);
        if (this.look != null && on % 60 == 0 && this.thing != Thing.READ) this.who.getLookControl().setLookAt(this.look.x, this.look.y + (this.thing == Thing.FLOWER || this.thing == Thing.PET ? 0.3 : 1.5), this.look.z, 12, 20);
        this.who.act(switch (this.thing) {
            case LEAN -> Act.LEAN;
            case SIT -> Act.SIT;
            case FLOWER, PET -> Act.CROUCH;
            case READ -> Act.READ;
            case CARVE -> Act.CARVE;
            case COUNT -> Act.COUNT;
            case PRAY -> Act.PRAY;
            case DANCE -> Act.DANCE;
            case VIEW -> Act.LOOK;
            case SNACK -> on > 6 && on < 50 ? Act.EAT.seated() ? Act.IDLE : Act.EAT : Act.IDLE;
            default -> Act.IDLE;
        });
        switch (this.thing) {
            case DRILL -> {
                if (on % 17 == 5 && on < 100) {
                    this.who.swingForAttack(InteractionHand.MAIN_HAND);
                    level.playSound(null, this.who, net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_NODAMAGE, net.minecraft.sounds.SoundSource.NEUTRAL, 0.35F, 1.1F);
                    Vec3 way = Vec3.directionFromRotation(0, this.who.getYRot()).yRot(on % 2 == 0 ? 1.4F : -1.4F);
                    this.who.push(way.x * 0.12, 0, way.z * 0.12);
                }
            }
            case HOP -> {
                if (on % 11 == 1 && this.who.onGround()) {
                    this.who.setDeltaMovement(0, 0.42, 0);
                    this.who.syncVelocity = true;
                }
            }
            case PET -> {
                if (on % 30 == 12) {
                    level.sendParticles(ParticleTypes.HEART, this.pet.getX(), this.pet.getY(1.1), this.pet.getZ(), 1, 0.2, 0.1, 0.2, 0);
                    this.pet.playAmbientSound();
                }
                if (this.pet instanceof OwnableEntity || on < 100) this.pet.getNavigation().stop();
            }
            case SNACK -> {
                if (on % 7 == 0 && on < 50) this.who.playSound(net.minecraft.sounds.SoundEvents.GENERIC_EAT.value(), 0.35F, 1);
            }
            default -> {
            }
        }
        if (this.thing == Thing.SIT && on % 90 == 45 && this.who.lead() instanceof ServerPlayer lead && dice.nextInt(3) > 0) this.who.getLookControl().setLookAt(lead, 14, 20);
    }
}
