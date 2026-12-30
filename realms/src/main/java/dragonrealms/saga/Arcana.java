package dragonrealms.saga;

import dragongrimoires.School;
import dragongrimoires.entity.SpellEntity;
import dragongrimoires.entity.SpellEntity.Kind;
import dragongrimoires.item.GrimoireItem;
import dragongrimoires.item.WandItem;
import dragongrimoires.network.FxKind;
import dragongrimoires.spell.Magic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import dragonrealms.bond.Soul;
import dragonrealms.people.Citizen;

import java.util.List;

/** The spells of people, made of those of Dragon Grimoires. Only loaded together with that mod: {@link dragonrealms.bond.Arms#MAGIC}. */
public final class Arcana {
    private Arcana() {
    }

    /** Spells of people may hurt a player if there is a quarrel between them. */
    public static void listen() {
        Magic.hostile = Magic.hostile.or((caster, player) -> caster instanceof Citizen who && who.foe(player));
    }

    public static boolean tool(ItemStack stack) {
        return stack.getItem() instanceof WandItem || stack.getItem() instanceof GrimoireItem;
    }

    /** The element of the book, if it has one, or the one in the blood. */
    private static School school(Citizen who) {
        Soul soul = who.bond();
        if (soul != null) for (int slot : new int[]{Soul.SIDE, Soul.WEAPON}) {
            if (!(soul.gear.getItem(slot).getItem() instanceof GrimoireItem book)) continue;
            List<School> gems = GrimoireItem.gems(soul.gear.getItem(slot));
            if (book.school != null) return book.school;
            if (!gems.isEmpty()) return gems.get(who.tickCount / 200 % gems.size());
            var spells = book.spells(soul.gear.getItem(slot));
            if (!spells.isEmpty()) return spells.get(who.getRandom().nextInt(spells.size())).spell().school;
        }
        for (School school : School.values()) if (school.id.equals(Outfit.element(who.guise()))) return school;
        return School.ARCANE;
    }

    /** What the book adds to it. */
    private static float book(Citizen who) {
        Soul soul = who.bond();
        float force = 0;
        if (soul != null) for (int slot : new int[]{Soul.SIDE, Soul.WEAPON}) if (soul.gear.getItem(slot).getItem() instanceof GrimoireItem book) force += book.stats.power() + book.stats.mana() * 0.0015F;
        return force;
    }

    /** What the robes and the wand add to magic of that kind, the same as for a player. */
    private static float robes(Citizen who, School school) {
        double[] more = {0, 1};
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) who.getItemBySlot(slot).forEachModifier(slot, (attribute, modifier) -> {
            if (!attribute.equals(school.power())) return;
            if (modifier.operation() == net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE) more[0] += modifier.amount();
            else more[1] += modifier.amount();
        });
        return (float) ((1 + more[0]) * more[1]);
    }

    /**
     * @param force 1 is somebody who has just begun
     * @param turn  how many they have cast in this fight: every fourth one is for many
     * @return ticks until the next one
     */
    public static int cast(ServerLevel level, Citizen who, LivingEntity target, boolean holy, int turn, float force) {
        force += book(who);
        School school = holy ? School.ARCANE : school(who);
        force *= holy ? 0.8F : robes(who, school);
        Vec3 at = target.getBoundingBox().getCenter(), aim = at.add(target.getDeltaMovement().multiply(6, 0, 6)).subtract(who.getEyePosition()).normalize();
        List<LivingEntity> crowd = foes(who, target.position(), 4);
        // many together: something for all of them
        if (turn % 4 == 3 && (crowd.size() > 2 || target.getMaxHealth() > 100)) {
            storm(level, who, target, school, force, crowd);
            return 46;
        }
        switch (school) {
            case FIRE -> SpellEntity.shoot(who, Kind.LANCE, aim, 1.7F, 6 * force, 1);
            case ICE -> {
                for (int i = -1; i <= 1; i++) SpellEntity.shoot(who, Kind.SHARD, aim.yRot(i * 0.09F), 1.9F, 2.7F * force, 0.8F);
            }
            case LIGHTNING -> {
                Magic.hurt(who, who, target, School.LIGHTNING, 5.4F * force);
                Magic.fx(level, FxKind.BOLT, school, Magic.hand(who), at, 0.09F, 9, 0);
                LivingEntity next = crowd.stream().filter(e -> e != target).findFirst().orElse(null);
                if (next != null) {
                    Magic.hurt(who, who, next, School.LIGHTNING, 3.4F * force);
                    Magic.fx(level, FxKind.BOLT, school, at, next.getBoundingBox().getCenter(), 0.07F, 9, 0);
                }
            }
            case WATER -> SpellEntity.shoot(who, Kind.BLADE, aim, 1.25F, 6 * force, 1.1F);
            case PLANT -> {
                for (int i = -1; i <= 1; i++) SpellEntity.shoot(who, Kind.LEAF, aim.yRot(i * 0.12F), 1.2F, 2.6F * force, 0.8F);
            }
            case EARTH -> SpellEntity.shoot(who, Kind.BOULDER, aim.add(0, 0.12, 0), 1.15F, 7 * force, 0.9F);
            case WIND -> {
                for (int i = -1; i <= 1; i++) SpellEntity.shoot(who, Kind.FEATHER, aim.yRot(i * 0.1F), 1.6F, 2.6F * force, 0.8F);
            }
            case ARCANE -> {
                for (int i = 0; i < 3; i++) SpellEntity.shoot(who, Kind.MISSILE, aim.add(0, 0.12, 0).yRot((i - 1) * 0.35F), 0.85F, 2.5F * force, 0.8F);
            }
        }
        Magic.sound(level, who.position(), switch (school) {
            case FIRE -> SoundEvents.BLAZE_SHOOT.value();
            case ICE -> SoundEvents.PLAYER_HURT_FREEZE;
            case LIGHTNING -> SoundEvents.TRIDENT_THUNDER.value();
            case WATER -> SoundEvents.PLAYER_SPLASH;
            case PLANT -> SoundEvents.BREEZE_WIND_CHARGE_BURST.value();
            case EARTH -> SoundEvents.MACE_SMASH_GROUND;
            case WIND -> SoundEvents.BREEZE_SHOOT;
            case ARCANE -> SoundEvents.AMETHYST_BLOCK_CHIME;
        }, school == School.LIGHTNING ? 0.4F : 0.8F, 1.3F);
        return 20;
    }

    /** Those whom it is meant for: never a neighbour who only stands there. */
    private static List<LivingEntity> foes(Citizen who, Vec3 at, double wide) {
        List<LivingEntity> all = new java.util.ArrayList<>(Magic.targets(who, at, wide));
        all.removeIf(e -> !who.foe(e));
        return all;
    }

    /** From the sky on all of them, never on friends. */
    private static void storm(ServerLevel level, Citizen who, LivingEntity target, School school, float force, List<LivingEntity> crowd) {
        storm(level, who, target.position(), school, force, target instanceof net.minecraft.world.entity.player.Player ? 26 : 14);
    }

    private static void storm(ServerLevel level, Citizen who, Vec3 centre, School school, float force, int warning) {
        Magic.fx(level, FxKind.SIGIL, school, centre.add(0, 0.06, 0), new Vec3(0, 1, 0), 4, warning + 16, 0);
        Magic.later(level, warning, () -> {
            for (LivingEntity e : foes(who, centre, 4)) {
                Magic.hurt(who, who, e, school, 7.5F * force);
                switch (school) {
                    case FIRE -> Magic.ignite(who, e, 60);
                    case ICE -> Magic.chill(who, e, 80);
                    case WATER -> Magic.soak(who, e, 80);
                    case PLANT -> Magic.root(who, e, 40);
                    case EARTH -> Magic.fracture(who, e, 80);
                    default -> {
                    }
                }
            }
            Magic.fx(level, FxKind.STRIKE, school, centre, Vec3.ZERO, 2.4F, 14, 0);
            Magic.fx(level, FxKind.SHOCKWAVE, school, centre, Vec3.ZERO, 4, 14, 0);
            Magic.sound(level, centre, SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.4F);
        });
    }

    /** A star falls where most of them are. */
    public static void star(ServerLevel level, Citizen who, LivingEntity target, float force) {
        force += book(who);
        Vec3 at = target.position(), from = at.add(who.getLookAngle().multiply(-10, 0, -10)).add(0, 26, 0);
        SpellEntity meteor = SpellEntity.create(who, Kind.METEOR, from, 15 * force, 1.3F);
        meteor.setDeltaMovement(at.subtract(from).normalize().scale(1.25));
        meteor.setTarget(at);
        level.addFreshEntity(meteor);
        Magic.fx(level, FxKind.SIGIL, School.FIRE, at.add(0, 0.06, 0), new Vec3(0, 1, 0), 4.5F, 40, 0);
        Magic.sound(level, at, SoundEvents.FIRECHARGE_USE, 2, 0.5F);
    }

    /** The greatest that a mage of the people knows: a sign on the ground, and some moments later the sky falls on it. */
    public static void tempest(ServerLevel level, Citizen who, Vec3 centre, float force, int warning) {
        storm(level, who, centre, school(who), force + book(who), warning);
    }

    /** Everything around is pushed away. */
    public static void nova(ServerLevel level, Citizen who, float force, double wide) {
        School school = school(who);
        Magic.fx(level, FxKind.SHOCKWAVE, school, who.position(), Vec3.ZERO, (float) wide, 14, 0);
        Magic.sound(level, who.position(), SoundEvents.ILLUSIONER_CAST_SPELL, 1, 0.8F);
        for (LivingEntity e : foes(who, who.position(), wide)) {
            Magic.hurt(who, who, e, school, force);
            Vec3 away = e.position().subtract(who.position()).horizontal().normalize();
            e.push(away.x * 1.1, 0.35, away.z * 1.1);
            e.syncVelocity = true;
        }
    }

    /** A sign on the floor, to say what is coming. */
    public static void sign(ServerLevel level, Citizen who, Vec3 at, double wide, int ticks, boolean holy) {
        Magic.fx(level, FxKind.SIGIL, holy ? School.ARCANE : school(who), at.add(0, 0.06, 0), new Vec3(0, 1, 0), (float) wide, ticks, 0);
    }

    public static void ward(ServerLevel level, LivingEntity one, int ticks) {
        Magic.fx(level, FxKind.BUBBLE, School.ARCANE, one.position(), Vec3.ZERO, one.getBbHeight() * 0.7F, ticks, one.getId());
    }

    public static void light(ServerLevel level, LivingEntity who) {
        Magic.fx(level, FxKind.HEAL, School.ARCANE, who.position(), Vec3.ZERO, who.getBbHeight(), 24, who.getId());
    }
}
