package dragonrealms.saga;

import dragonheroes.Chimes;
import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Minds;
import dragonrealms.people.Said;
import dragonrealms.people.Skill;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Friendly bouts: the first one to touch the other so many times wins. No blow of a bout takes any health from anybody, so that it is safe in every kind of world;
 * anything else that hurts one of the two ends it.
 */
public final class Bouts {
    /** touches that win */
    public static final int POINTS = 5;

    private static final class Bout {
        final Citizen one;
        final LivingEntity other;
        int mine, theirs;
        /** tick of the last touch, and when it all is over */
        long last, until;

        Bout(Citizen one, LivingEntity other, long until) {
            this.one = one;
            this.other = other;
            this.until = until;
        }
    }

    /** both of each bout */
    private static final Map<LivingEntity, Bout> ALL = new HashMap<>();
    /** those whose bout has just ended: a last blow that was on its way does no harm either */
    private static final Map<LivingEntity, Long> OVER = new java.util.WeakHashMap<>();

    private Bouts() {
    }

    public static void clear() {
        ALL.clear();
        OVER.clear();
    }

    public static boolean on(LivingEntity who) {
        return ALL.containsKey(who);
    }

    /** Two of the people, or one of them and a player. @return whether both have time for it */
    public static boolean begin(Citizen one, LivingEntity other) {
        if (on(one) || on(other) || !one.awake() || !(one.level() instanceof ServerLevel level)) return false;
        Bout b = new Bout(one, other, level.getGameTime() + (other instanceof ServerPlayer ? 2400 : 700));
        ALL.put(one, b);
        ALL.put(other, b);
        Folks.spar(one, other, other instanceof ServerPlayer ? 2400 : 700);
        if (other instanceof Citizen c) Folks.spar(c, one, 700);
        if (other instanceof ServerPlayer player) {
            player.sendOverlayMessage(text("begin", POINTS).withColor(0xFFE08A));
            Chimes.tell(player, Chimes.WHISTLE);
        }
        return true;
    }

    private static net.minecraft.network.chat.MutableComponent text(String key, Object... with) {
        return Component.translatable("bout.dragon_realms." + key, with);
    }

    /** Somebody has hit somebody. @return whether it was part of a bout: then it does no harm */
    public static boolean touched(LivingEntity struck, LivingEntity by, DamageSource source) {
        Bout b = ALL.isEmpty() ? null : ALL.get(struck);
        if (b == null) {
            Long until = OVER.isEmpty() ? null : OVER.get(struck);
            return until != null && struck.level().getGameTime() < until && OVER.containsKey(by);
        }
        if (b.one != by && b.other != by) {
            end(b, null);
            return false;
        }
        if (!(struck.level() instanceof ServerLevel level)) return true;
        long now = level.getGameTime();
        if (now - b.last < 9) return true;
        boolean parried;
        if (struck instanceof Citizen c) {
            Saga s = c.saga();
            parried = c.getRandom().nextFloat() < Math.min(0.45F, 0.08F + s.level() * 0.005F + s.boon(Boon.EVADE) + s.boon(Boon.BLOCK) * 0.5F);
        } else parried = struck.isBlocking() && struck.getViewVector(1).dot(by.position().subtract(struck.position()).normalize()) > 0;
        b.last = now;
        Vec3 away = struck.position().subtract(by.position()).horizontal().normalize();
        struck.push(away.x * 0.28, 0.06, away.z * 0.28);
        struck.syncVelocity = true;
        if (parried) {
            level.playSound(null, struck, SoundEvents.SHIELD_BLOCK.value(), SoundSource.NEUTRAL, 0.8F, 1.3F);
            level.sendParticles(ParticleTypes.CRIT, struck.getX(), struck.getY(0.7), struck.getZ(), 6, 0.3, 0.2, 0.3, 0.2);
            return true;
        }
        if (by == b.one) b.mine++;
        else b.theirs++;
        level.playSound(null, struck, SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.NEUTRAL, 1, 1.2F);
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, struck.getX(), struck.getY(0.7), struck.getZ(), 9, 0.25, 0.3, 0.25, 0.15);
        if (b.other instanceof ServerPlayer player) {
            player.sendOverlayMessage(text("score", b.theirs, b.mine).withColor(by == player ? 0xA8E8A0 : 0xF0B0A0));
            Chimes.tell(player, by == player ? Chimes.TRUST_UP : Chimes.TRUST_DOWN, 0.5F, 1.2F);
        }
        if (Math.max(b.mine, b.theirs) >= POINTS) end(b, by);
        return true;
    }

    public static void tick(ServerLevel level) {
        if (ALL.isEmpty()) return;
        for (Bout b : List.copyOf(new java.util.HashSet<>(ALL.values()))) {
            if (b.one.level() != level) continue;
            boolean gone = b.one.isRemoved() || b.other.isRemoved() || !b.one.isAlive() || !b.other.isAlive() || b.other.level() != level || b.other.distanceToSqr(b.one) > 18 * 18;
            if (gone || level.getGameTime() > b.until || !b.one.spars()) end(b, b.mine == b.theirs || gone ? null : b.mine > b.theirs ? b.one : b.other);
        }
    }

    private static void end(Bout b, @Nullable LivingEntity winner) {
        ALL.remove(b.one);
        ALL.remove(b.other);
        if (!(b.one.level() instanceof ServerLevel level)) return;
        OVER.put(b.one, level.getGameTime() + 40);
        OVER.put(b.other, level.getGameTime() + 40);
        List<Citizen> both = new ArrayList<>(List.of(b.one));
        if (b.other instanceof Citizen c) both.add(c);
        for (Citizen c : both) {
            Folks.calm(c);
            if (c.isRemoved() || !c.isAlive()) continue;
            Folks.poses(c, winner == c ? Act.CHEER : Act.BOW, 60);
            int touches = b.mine + b.theirs;
            Sagas.earn(c, c.saga().arms(), Math.min(28, 6 + touches * 2 + (b.other instanceof ServerPlayer ? 8 : 0)));
        }
        if (winner instanceof Citizen c) Said.tell(c, Said.pick("bout.dragon_realms.won", c.getRandom()));
        else if (!b.one.isRemoved()) Said.tell(b.one, Said.pick(winner == null ? "bout.dragon_realms.draw" : "bout.dragon_realms.lost", b.one.getRandom()));
        if (!(b.other instanceof ServerPlayer player) || player.hasDisconnected()) return;
        boolean won = winner == player, any = b.mine + b.theirs > 2;
        player.sendSystemMessage(text(won ? "over.won" : winner == null ? "over.draw" : "over.lost", b.theirs, b.mine, b.one.getDisplayName()).withColor(won ? 0xA8E8A0 : 0xC8D8E8));
        if (won) Chimes.tell(player, Chimes.LEARN);
        if (!any || !Mentor.may(player, "bout", 3)) return;
        Skill.teach(player, "spar", (won ? 16 : 9) + b.one.saga().level() * (won ? 0.7F : 0.4F));
        Minds.like(player, b.one, won ? 3 : 4, "bout");
    }
}
