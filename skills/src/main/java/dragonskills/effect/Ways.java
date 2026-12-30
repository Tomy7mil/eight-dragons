package dragonskills.effect;

import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import dragonskills.DragonSkills;
import dragonskills.Progress;
import dragonskills.Skill;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * What the skills of the ways have in common. Their shares of damage are added up, and all of them together give no more than {@link #MOST_GIVEN} and spare no more than {@link #MOST_TAKEN}:
 * they make a player broader, not a multiple of one. The screen says so too.
 */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class Ways {
    public static final float MOST_GIVEN = 0.25F, MOST_TAKEN = 0.12F;
    /** below this share of health somebody is in danger */
    static final float DANGER = 0.3F;

    private Ways() {
    }

    /** What kind of blow it is. */
    enum Blow {
        SPELL, SHOT, MELEE, OTHER;

        static Blow of(DamageSource source) {
            if (Combat.isSpell(source)) return SPELL;
            ItemStack weapon = source.getWeaponItem();
            if (source.is(DamageTypeTags.IS_PROJECTILE)) return weapon == null || !weapon.is(Combat.THROWN) ? SHOT : OTHER;
            return source.isDirect() ? MELEE : OTHER;
        }
    }

    // ---- numbers for the fight

    static float given(ServerLevel level, ServerPlayer player, LivingEntity target, DamageSource source) {
        Memory memory = Memory.of(player);
        long now = level.getGameTime();
        Blow blow = Blow.of(source);
        float sum = WarriorWay.given(player, target, blow, memory, now) + SmithWay.given(player, source, memory, now) + (MinerWay.dark(player) ? Skill.DARK_DWELLER.percent(player) : 0) + TamerWay.given(player, blow)
                + MageWay.given(player, target, source, blow, memory, now) + ArcherWay.given(player, target, source, blow, memory, now) + RogueWay.given(player, target, blow);
        return (1 + Math.min(MOST_GIVEN, sum)) * MageWay.burst(level, player, target, blow) * ArcherWay.burst(source, player) * RogueWay.burst(level, player, blow, memory, now);
    }

    static float taken(ServerPlayer player, @Nullable Entity attacker) {
        Memory memory = Memory.of(player);
        long now = player.level().getGameTime();
        float sum = (memory.on(Skill.RUNE_CLOAK, now) ? Skill.RUNE_CLOAK.percent(player) : 0) + WarriorWay.spared(player, memory) + SmithWay.spared(player) + (MinerWay.dark(player) ? Skill.DARK_DWELLER.percent(player) : 0);
        return (1 - Math.min(MOST_TAKEN, sum)) * (attacker instanceof LivingEntity ? WarriorWay.colossus(player, memory, now) : 1);
    }

    /** What those on the side of a player take less, whoever they are. */
    static float guarded(LivingEntity target, DamageSource source) {
        return WarriorWay.guarded(target) * TamerWay.guarded(target, source);
    }

    // ---- who is who

    /** Whom a blow that goes all around may touch: monsters, and whoever is after the player or their own. Nobody who has done nothing. */
    public static boolean foe(ServerPlayer player, LivingEntity e) {
        if (e == player || !e.isAlive() || e instanceof Player || !(e instanceof Mob mob) || Combat.owner(e) != null || SocialSkills.ally(player, e)) return false;
        LivingEntity after = mob.getTarget();
        if (after != null && (after == player || SocialSkills.ally(player, after))) return true;
        return e instanceof Enemy && !(e instanceof NeutralMob);
    }

    static List<LivingEntity> foes(ServerPlayer player, Vec3 at, double r) {
        return player.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(r), e -> e.distanceToSqr(at) <= r * r && foe(player, e)).stream()
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(at))).toList();
    }

    static List<LivingEntity> allies(ServerPlayer player, double r) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(r), e -> e.distanceToSqr(player) <= r * r && SocialSkills.ally(player, e));
    }

    /** while one of those blows on the side is being dealt: nobody drinks from it */
    static boolean aside;

    /** A blow on the side that nothing makes stronger, and that does not get in the way of the next real one. */
    static void strike(ServerLevel level, ServerPlayer player, LivingEntity e, float amount) {
        if (amount <= 0 || !e.isAlive()) return;
        int wait = e.damageCooldownTime;
        e.damageCooldownTime = 0;
        aside = true;
        try {
            e.hurtServer(level, IafDamageTypes.bonusDamage(player), amount);
        } finally {
            aside = false;
        }
        e.damageCooldownTime = wait;
    }

    static void push(LivingEntity e, Vec3 from, double much, double up) {
        Vec3 away = e.position().subtract(from).multiply(1, 0, 1).normalize();
        e.push(away.x * much, up, away.z * much);
        e.syncVelocity = true;
    }

    static void sparks(ServerLevel level, ParticleOptions what, LivingEntity at, int count) {
        level.sendParticles(what, at.getX(), at.getY(0.6), at.getZ(), count, at.getBbWidth() / 2, at.getBbHeight() / 4, at.getBbWidth() / 2, 0.05);
    }

    /** Once the tick is over: on its own thread the server would do it at once, in the middle of what is going on. */
    static void after(ServerLevel level, Runnable what) {
        level.getServer().schedule(new net.minecraft.server.TickTask(level.getServer().getTickCount() + 1, what));
    }

    static boolean inDanger(LivingEntity e) {
        return e.isAlive() && e.getHealth() < e.getMaxHealth() * DANGER;
    }

    // ---- once in a while

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
        CookWay.fish(player);
        if (player.isSpectator() || player.tickCount % 10 != 4) return;
        ServerLevel level = player.level();
        Memory memory = Memory.of(player);
        long now = level.getGameTime();
        memory.idle = player.getKnownMovement().horizontalDistanceSqr() < 0.0005 ? memory.idle + 10 : 0;
        MageWay.tick(player, memory);
        WarriorWay.tick(level, player, memory, now);
        SmithWay.tick(level, player, memory, now);
        MinerWay.tick(level, player);
        CookWay.tick(level, player);
        TamerWay.tick(level, player);
        ArcherWay.tick(level, player);
        RogueWay.tick(level, player, memory, now);
        CharismaWay.tick(level, player, memory, now);
    }

    /** An attribute that comes and goes with what is happening. */
    static void lend(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> what, Skill skill, double amount, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation operation) {
        Progress.modify(player, what, DragonSkills.id(skill.id), amount, operation);
    }
}
