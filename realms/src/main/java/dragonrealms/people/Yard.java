package dragonrealms.people;

import dragonrealms.build.Districts;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realm;
import dragonrealms.saga.Bouts;
import dragonrealms.saga.Craft;
import dragonrealms.saga.Mentor;
import dragonrealms.saga.Outfit;
import dragonrealms.saga.Saga;
import dragonrealms.saga.Sagas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * How the people of a place make each other better, where everybody can see it: guards and hunters practise with wooden arms, a master shows an apprentice how it is done,
 * the smith makes something better for whoever has outgrown what they carry, and the mage puts a spell on it. Now and then, near a player, and one or two at a time.
 */
final class Yard {
    enum Sort {SPAR, LESSON, DRILL, SMITH, ENCHANT}

    private static final class Scene {
        final Sort sort;
        final Citizen one, two;
        final Vec3 at;
        /** all the others who stand in the row of a drill */
        final List<Citizen> row = new ArrayList<>();
        Routine.@Nullable Errand mine, theirs;
        int step, time;
        Craft craft = Craft.BLADE;

        Scene(Sort sort, Citizen one, Citizen two, Vec3 at) {
            this.sort = sort;
            this.one = one;
            this.two = two;
            this.at = at;
        }
    }

    private final Town town;
    private final List<Scene> now = new ArrayList<>();
    /** seconds until something else begins */
    private int next = 12;

    Yard(Town town) {
        this.town = town;
    }

    /** Once a second. */
    void tick(ServerLevel level) {
        this.now.removeIf(s -> {
            if (this.goes(level, s)) return false;
            List<Citizen> all = new ArrayList<>(s.row);
            all.add(s.one);
            all.add(s.two);
            for (Citizen c : all) c.fight.lesson = false;
            for (Citizen c : all) if (!Bouts.on(c) && !c.fight.on() && c.isAlive() && s.step < 9) c.routine.leave();
            return true;
        });
        if (--this.next > 0) return;
        this.next = 12;
        if (this.now.size() > 1) return;
        List<Sort> sorts = new ArrayList<>(List.of(Sort.values()));
        java.util.Collections.shuffle(sorts, new java.util.Random(level.getRandom().nextLong()));
        for (Sort sort : sorts) if (this.begin(level, sort)) {
            this.next = 45 + level.getRandom().nextInt(50);
            return;
        }
    }

    /** Something of that kind, right now. @return whether there is somebody for it */
    boolean begin(ServerLevel level, Sort sort) {
        Scene s = switch (sort) {
            case SPAR -> this.spar(level);
            case LESSON -> this.lesson(level);
            case DRILL -> this.drill(level);
            case SMITH -> this.smith(level);
            case ENCHANT -> this.enchant(level);
        };
        if (s == null) return false;
        this.now.add(s);
        return true;
    }

    /** Where the last one of them goes on, or null. */
    @Nullable
    Vec3 where() {
        return this.now.isEmpty() ? null : this.now.getLast().at;
    }

    String story() {
        return this.now.stream().map(s -> s.sort + " " + s.one.guise().name() + " + " + s.two.guise().name() + " step " + s.step + " at " + BlockPos.containing(s.at).toShortString()).toList().toString();
    }

    // ---- who has time

    private boolean spare(Citizen c) {
        if (!c.isAlive() || !c.awake() || !c.fair() || c.visitor != null || c.isCaptive() || c.guest || c.heist != null || c.taken > 0 || c.fear.on() || c.fight.on() || !c.routine.spare() || c.routine.near > (c.job().fights ? 64 : 44)) return false;
        for (Scene s : this.now) if (s.one == c || s.two == c || s.row.contains(c)) return false;
        return true;
    }

    private List<Citizen> some(Predicate<Citizen> who) {
        List<Citizen> all = new ArrayList<>();
        for (Citizen c : this.town.people()) if (this.spare(c) && who.test(c)) all.add(c);
        java.util.Collections.shuffle(all, new java.util.Random(this.town.level.getRandom().nextLong()));
        return all;
    }

    private static boolean day(ServerLevel level) {
        int hour = Routine.hour(level);
        return hour > 300 && hour < 12500;
    }

    // ---- how it begins

    /** Where there is room for two and for those who look on: the yard of the guards if it is close, or some free ground. */
    @Nullable
    private BlockPos ground(ServerLevel level, Citizen near) {
        BlockPos yard = Districts.yard(this.town.realm);
        if (yard != null && yard.closerToCenterThan(near.position(), 60) && Room.stands(level, yard)) return yard;
        for (int i = 0; i < 14; i++) {
            BlockPos at = Pastimes.around(level, near, near.position(), 1, 9);
            if (at == null) continue;
            boolean wide = true;
            for (Direction d : Direction.Plane.HORIZONTAL) wide &= Room.stands(level, at.relative(d)) && Room.stands(level, at.relative(d, 2));
            if (wide) return at;
        }
        return null;
    }

    private static Routine.Errand errand(BlockPos at, Act act, Vec3 face) {
        Routine.Errand e = new Routine.Errand(at).act(act, 1200).facing(face);
        e.speed = 1.08;
        return e;
    }

    @Nullable
    private Scene spar(ServerLevel level) {
        if (!day(level) || this.town.wet()) return null;
        List<Citizen> all = this.some(c -> c.job() == Job.GUARD || c.job() == Job.HUNTER || c.saga().arms().fights && c.saga().level() >= 8 && Minds.is(c, Trait.BRAVE) && c.job() != Job.PRIEST && c.job() != Job.LORD);
        // those who are close to each other, guards first
        all.sort(Comparator.comparingInt(c -> c.job().fights ? 0 : 1));
        for (int far : new int[]{18, 44}) for (Citizen a : all) for (Citizen b : all) {
            if (a == b || a.distanceToSqr(b) > far * far || a.distanceToSqr(b) < (far == 44 ? 18 * 18 : 0)) continue;
            BlockPos at = this.ground(level, a);
            if (at == null) return null;
            Vec3 middle = Vec3.atBottomCenterOf(at);
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(level.getRandom());
            Scene s = new Scene(Sort.SPAR, a, b, middle);
            a.routine.take(s.mine = errand(at.relative(side), Act.GUARD, middle).aim("spar", Report.name(b)));
            b.routine.take(s.theirs = errand(at.relative(side.getOpposite()), Act.GUARD, middle).aim("spar", Report.name(a)));
            return s;
        }
        return null;
    }

    /** A veteran and those who have served for less time, blow after blow all together. */
    @Nullable
    private Scene drill(ServerLevel level) {
        if (!day(level) || this.town.wet()) return null;
        List<Citizen> all = this.some(c -> c.job() == Job.GUARD);
        if (all.size() < 3) return null;
        all.sort(Comparator.comparingInt(c -> -c.saga().level()));
        Citizen lead = all.getFirst();
        List<Citizen> rest = all.stream().filter(c -> c != lead && c.saga().level() < lead.saga().level() - 1 && c.distanceToSqr(lead) < 48 * 48).sorted(Comparator.comparingDouble(c -> c.distanceToSqr(lead))).limit(4).toList();
        BlockPos at = rest.size() < 2 ? null : this.ground(level, lead);
        if (at == null) return null;
        for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(level.getRandom())) {
            List<BlockPos> places = new ArrayList<>();
            for (int i = 0; i < rest.size(); i++) {
                BlockPos p = at.relative(d, 3).relative(d.getClockWise(), i * 2 - rest.size() + 1);
                for (int dy : new int[]{0, -1, 1}) if (Room.stands(level, p.above(dy))) {
                    places.add(p.above(dy));
                    break;
                }
            }
            if (places.size() < rest.size()) continue;
            Scene s = new Scene(Sort.DRILL, lead, rest.getFirst(), Vec3.atBottomCenterOf(at));
            lead.routine.take(s.mine = errand(at, Act.GUARD, s.at.add(d.getStepX() * 3, 1.4, d.getStepZ() * 3)).aim("drills"));
            for (int i = 0; i < rest.size(); i++) {
                Routine.Errand e = errand(places.get(i), Act.GUARD, Vec3.atCenterOf(places.get(i).relative(d.getOpposite(), 3)).add(0, 0.9, 0)).aim("drill", Report.name(lead));
                rest.get(i).routine.take(e);
                if (i == 0) s.theirs = e;
                else s.row.add(rest.get(i));
            }
            return s;
        }
        return null;
    }

    private boolean drills(ServerLevel level, Scene s) {
        List<Citizen> all = new ArrayList<>(s.row);
        all.add(s.two);
        // whoever comes late falls in with the next blow
        all.removeIf(c -> !c.isAlive() || c.fight.on() || c.distanceToSqr(s.at) > 40 || !c.getNavigation().isDone());
        s.one.setYBodyRot(s.one.yawTo(s.two.position()));
        for (Citizen c : all) c.setYBodyRot(c.yawTo(c.position().add(s.at.subtract(s.two.position()))));
        if (s.time % 2 == 0) {
            s.one.swingForAttack(net.minecraft.world.InteractionHand.MAIN_HAND);
            for (Citizen c : all) c.swingForAttack(net.minecraft.world.InteractionHand.MAIN_HAND);
            level.playSound(null, s.one, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.6F, 0.8F);
            if (s.time % 6 == 0) Voices.shout(s.one);
        }
        if (s.time == 9) Said.tell(s.one, Said.pick("yard.dragon_realms.drill.again", s.one.getRandom()));
        if (s.time < 20) return true;
        s.step = 9;
        Said.tell(s.one, Said.pick("yard.dragon_realms.drill.done", s.one.getRandom()));
        s.one.routine.still(Act.BOW, 40);
        Sagas.earn(s.one, s.one.saga().arms(), 8);
        for (Citizen c : all) {
            c.fight.arm();
            c.routine.still(Act.CHEER, 40);
            Sagas.earn(c, c.saga().arms(), 18 + s.one.saga().level() * 0.4F);
        }
        s.one.fight.arm();
        return false;
    }

    @Nullable
    private Scene lesson(ServerLevel level) {
        List<Citizen> all = this.some(c -> true);
        List<Citizen> masters = all.stream().filter(c -> c.saga().skill(c.saga().calling()) >= 12).sorted(Comparator.comparingInt(c -> -c.saga().level())).limit(8).toList();
        for (Citizen master : masters) {
            Craft craft = master.saga().calling();
            int skill = master.saga().skill(craft);
            for (Citizen pupil : all) {
                if (pupil == master || pupil.distanceToSqr(master) > 34 * 34 || skill - pupil.saga().skill(craft) < 4) continue;
                // of the same trade, or somebody who has begun to learn it
                if (pupil.job() != master.job() && pupil.saga().skill(craft) < 2 && !Kin.friends(master, pupil)) continue;
                BlockPos at = Room.stands(level, master.blockPosition()) ? master.blockPosition() : Room.start(level, master.blockPosition());
                BlockPos beside = at == null ? null : Pastimes.around(level, pupil, Vec3.atBottomCenterOf(at), 1, 2);
                if (beside == null || beside.equals(at)) continue;
                Scene s = new Scene(Sort.LESSON, master, pupil, Vec3.atBottomCenterOf(at));
                s.craft = craft;
                master.routine.take(s.mine = errand(at, Act.IDLE, Vec3.atCenterOf(beside)).aim("teach", Report.name(pupil)));
                pupil.routine.take(s.theirs = errand(beside, Act.LISTEN, Vec3.atCenterOf(at).add(0, 0.8, 0)).aim("learn", Report.name(master)));
                return s;
            }
        }
        return null;
    }

    /** Somebody who works for others at their place, and somebody who comes for it. */
    @Nullable
    private Scene visit(ServerLevel level, Sort sort, Predicate<Citizen> keeper, Predicate<Citizen> guest) {
        List<Citizen> keepers = this.some(keeper);
        if (keepers.isEmpty()) return null;
        for (Citizen c : this.some(guest)) for (Citizen k : keepers) {
            if (c == k || c.distanceToSqr(k) > 40 * 40) continue;
            BlockPos at = k.blockPosition(), before = Pastimes.around(level, c, k.position(), 1, 3);
            if (before == null) continue;
            Scene s = new Scene(sort, k, c, k.position());
            String what = sort == Sort.SMITH ? "forge" : "bewitch";
            k.routine.take(s.mine = errand(at, Act.IDLE, Vec3.atCenterOf(before)).aim(what, Report.name(c)));
            c.routine.take(s.theirs = errand(before, Act.LISTEN, k.getEyePosition()).aim(what + ".waits", Report.name(k)));
            return s;
        }
        return null;
    }

    @Nullable
    private Scene smith(ServerLevel level) {
        return this.visit(level, Sort.SMITH, c -> c.job() == Job.SMITH, c -> (c.job().fights || c.saga().arms().fights) && c.job() != Job.PRIEST && c.job() != Job.KNIGHT);
    }

    @Nullable
    private Scene enchant(ServerLevel level) {
        return this.visit(level, Sort.ENCHANT, c -> c.saga().calling() == Craft.MAGIC && c.saga().level() >= 9, c -> c.job().fights && c.job() != Job.KNIGHT && !c.getMainHandItem().isEmpty() && !c.getMainHandItem().isEnchanted());
    }

    // ---- how it goes on

    /** @return whether it does */
    private boolean goes(ServerLevel level, Scene s) {
        Citizen a = s.one, b = s.two;
        if (!a.isAlive() || !b.isAlive() || a.isRemoved() || b.isRemoved() || !a.awake() || !b.awake() || a.fear.on() || b.fear.on()) return false;
        s.time++;
        if (s.sort == Sort.SPAR && s.step == 2) {
            if (Bouts.on(a)) return true;
            s.step = 9;
            return false;
        }
        if (a.fight.on() || b.fight.on() || !a.routine.has(s.mine) || !b.routine.has(s.theirs) || a.visitor != null || b.visitor != null) return false;
        if (s.step == 0) {
            if (!a.routine.there(s.mine) || !b.routine.there(s.theirs)) return s.time < 60;
            s.step = 1;
            s.time = 0;
            this.face(a, b);
            Said.tell(a, Said.pick("yard.dragon_realms." + s.sort.name().toLowerCase(java.util.Locale.ROOT) + ".begin", a.getRandom()));
            if (s.sort == Sort.SPAR) {
                a.act(Act.BOW);
                b.act(Act.BOW);
                this.crowd(level, s);
            } else if (s.sort == Sort.DRILL) {
                List<Citizen> all = new ArrayList<>(s.row);
                all.add(a);
                all.add(b);
                for (Citizen c : all) {
                    c.fight.lesson = true;
                    c.wield(net.minecraft.world.entity.EquipmentSlot.MAINHAND, Outfit.wooden(dragonrealms.saga.Arm.SWORD));
                    c.wield(net.minecraft.world.entity.EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                }
            } else a.act(s.sort == Sort.LESSON ? Mentor.act(s.craft) : s.sort == Sort.SMITH ? Act.HAMMER : Act.CAST);
            if (s.sort == Sort.LESSON) this.tool(a, s.craft);
            else if (s.sort == Sort.SMITH) a.hold(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(People.HAMMER.get()));
            return true;
        }
        if (s.sort == Sort.DRILL) return this.drills(level, s);
        this.face(a, b);
        return switch (s.sort) {
            case SPAR -> {
                if (s.time < 2) yield true;
                s.step = 2;
                yield Bouts.begin(a, b);
            }
            case DRILL -> false;
            case LESSON -> this.teaches(level, s);
            case SMITH -> this.forges(level, s);
            case ENCHANT -> this.enchants(level, s);
        };
    }

    private void face(Citizen a, Citizen b) {
        a.getLookControl().setLookAt(b, 30, 30);
        b.getLookControl().setLookAt(a, 30, 30);
        a.setYBodyRot(a.yawTo(b.position()));
        b.setYBodyRot(b.yawTo(a.position()));
    }

    private void tool(Citizen who, Craft craft) {
        if (who.fights()) return;
        ItemStack tool = craft.fights ? craft == Craft.MAGIC || craft == Craft.FAITH ? ItemStack.EMPTY : Outfit.wooden(dragonrealms.saga.Arm.SWORD) : Outfit.tool(who.saga(), craft);
        if (!tool.isEmpty()) who.hold(net.minecraft.world.entity.EquipmentSlot.MAINHAND, tool);
    }

    /** Two or three who have nothing better to do come and cheer. */
    private void crowd(ServerLevel level, Scene s) {
        int n = 0;
        for (Citizen c : this.some(c -> Pastimes.free(c) && c.distanceToSqr(s.at) < 20 * 20)) {
            BlockPos at = Pastimes.around(level, c, s.at, 4, 7);
            if (at == null) continue;
            Routine.Errand e = new Routine.Errand(at).act(n % 2 == 0 ? Act.CHEER : Act.LOOK, 420).facing(s.at.add(0, 1.4, 0)).aim("fights");
            c.routine.take(e);
            if (++n > 2) return;
        }
    }

    private boolean teaches(ServerLevel level, Scene s) {
        Citizen a = s.one, b = s.two;
        if (s.time == 6) Said.tell(b, Said.pick("yard.dragon_realms.lesson.ask", b.getRandom()));
        if (s.time == 9) {
            this.tool(b, s.craft);
            b.act(Mentor.act(s.craft));
            a.act(Act.TALK);
            Said.tell(a, Said.pick("yard.dragon_realms.lesson.again", a.getRandom()));
        }
        if (s.time % 2 == 0) {
            Citizen busy = s.time < 9 ? a : b;
            level.playSound(null, busy, Mentor.sound(s.craft), SoundSource.NEUTRAL, 0.35F, 0.9F + level.getRandom().nextFloat() * 0.3F);
        }
        if (s.time < 18) return true;
        s.step = 9;
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, b.getX(), b.getY(1), b.getZ(), 8, 0.4, 0.4, 0.4, 0);
        Said.tell(b, Said.pick("yard.dragon_realms.lesson.done", b.getRandom()));
        a.routine.still(Act.LAUGH, 50);
        b.routine.still(Act.CHEER, 50);
        Sagas.earn(b, s.craft, 26 + a.saga().level() * 0.5F);
        Sagas.earn(a, s.craft, 9);
        a.mind.meet(Mind.Need.COMPANY);
        b.mind.meet(Mind.Need.COMPANY);
        return false;
    }

    private boolean forges(ServerLevel level, Scene s) {
        Citizen a = s.one, b = s.two;
        RandomSource dice = level.getRandom();
        if (s.time % 2 == 0) {
            Vec3 at = a.position().add(Vec3.directionFromRotation(0, a.yBodyRot).scale(0.7));
            level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 1, at.z, 3, 0.1, 0.05, 0.1, 0);
            level.playSound(null, a, SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 0.25F, 1.1F + dice.nextFloat() * 0.2F);
        }
        if (s.time < 9) return true;
        s.step = 9;
        Saga saga = b.saga();
        ItemStack better = Outfit.better(saga, a.saga().skill(Craft.FORGE));
        if (better.isEmpty()) Said.tell(a, Said.pick("yard.dragon_realms.smith.mend", a.getRandom()));
        else {
            Sagas.of(level.getServer()).equip(b.soul(), b.guise(), dragonrealms.bond.Soul.WEAPON, better);
            Said.tell(a, Said.pick("yard.dragon_realms.smith.new", a.getRandom()));
        }
        b.fight.arm();
        if (!b.job().fights) b.hold(net.minecraft.world.entity.EquipmentSlot.MAINHAND, saga.gear(dragonrealms.bond.Soul.WEAPON));
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, b.getX(), b.getY(0.7), b.getZ(), 12, 0.3, 0.3, 0.3, 0.2);
        level.playSound(null, b, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 0.8F, 1.1F);
        Sagas.earn(a, Craft.FORGE, better.isEmpty() ? 8 : 22);
        a.routine.still(Act.BOW, 40);
        b.routine.still(Act.CHEER, 50);
        return false;
    }

    private boolean enchants(ServerLevel level, Scene s) {
        Citizen a = s.one, b = s.two;
        Vec3 hand = b.position().add(0, 1.1, 0);
        level.sendParticles(ParticleTypes.ENCHANT, hand.x, hand.y + 0.4, hand.z, 14, 0.4, 0.4, 0.4, 0.6);
        if (s.time % 3 == 0) level.playSound(null, b, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.NEUTRAL, 0.5F, 1.2F);
        if (s.time < 8) return true;
        s.step = 9;
        ItemStack done = b.getMainHandItem().copy();
        int place = dragonrealms.saga.Arm.of(done).shoots() ? dragonrealms.bond.Soul.BOW : dragonrealms.bond.Soul.WEAPON;
        if (Outfit.bewitch(done, 1 + a.saga().skill(Craft.MAGIC) / 16) && place == dragonrealms.bond.Soul.WEAPON) {
            boolean gift = b.saga().gift(place);
            Sagas.of(level.getServer()).equip(b.soul(), b.guise(), place, done, gift);
            b.fight.arm();
        } else b.wield(net.minecraft.world.entity.EquipmentSlot.MAINHAND, done);
        level.sendParticles(ParticleTypes.END_ROD, hand.x, hand.y, hand.z, 16, 0.3, 0.3, 0.3, 0.05);
        level.playSound(null, b, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1, 1.3F);
        Said.tell(b, Said.pick("yard.dragon_realms.enchant.done", b.getRandom()));
        Sagas.earn(a, Craft.MAGIC, 20);
        a.routine.still(Act.BOW, 40);
        b.routine.still(Act.CHEER, 50);
        return false;
    }
}
