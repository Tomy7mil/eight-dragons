package dragonrealms.friends;

import dragonheroes.Chimes;
import dragonrealms.DragonRealms;
import dragonrealms.date.Company;
import dragonrealms.people.Act;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A friendly duel. The blows count what they would do, after armour and all, but against a strength that is only there for the duel: the health of nobody is touched, so that nobody
 * can die of it in any world. As long as it lasts, and some seconds more, nothing else does any harm to the two either: what burns or falls counts like a blow, and whoever comes in
 * from outside ends it at once.
 */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Duel {
    /** ticks: until it begins, how long it may take, and how long nothing hurts the two afterwards */
    static final int READY = 60, LONGEST = 3600, AFTER = 100;
    private static final double WIDE = 26;

    private static final class Side {
        final ServerPlayer player;
        final Vec3 start;
        final Set<net.minecraft.core.Holder<MobEffect>> had = new HashSet<>();
        final float health;
        float left, most;
        int last = -100;

        Side(ServerPlayer player) {
            this.player = player;
            this.start = player.position();
            for (MobEffectInstance e : player.getActiveEffects()) this.had.add(e.getEffect());
            this.health = player.getHealth();
            this.left = this.most = player.getMaxHealth();
        }
    }

    private static final List<Duel> ALL = new ArrayList<>();
    /** until when, in ticks of the server, nothing hurts those whose duel is over */
    private static final Map<UUID, Integer> SPARED = new HashMap<>();

    private final Side one, two;
    private final ServerLevel level;
    private int t;

    private Duel(ServerPlayer one, ServerPlayer two) {
        this.one = new Side(one);
        this.two = new Side(two);
        this.level = one.level();
    }

    static void clear() {
        ALL.clear();
        SPARED.clear();
    }

    @Nullable
    private static Duel of(Entity player) {
        for (Duel d : ALL) if (d.one.player == player || d.two.player == player) return d;
        return null;
    }

    public static boolean on(Entity player) {
        return !ALL.isEmpty() && of(player) != null;
    }

    /** Why these two cannot, or null. */
    @Nullable
    static Component bar(ServerPlayer one, ServerPlayer two) {
        if (!one.canHarmPlayer(two) || !two.canHarmPlayer(one)) return Asks.text("duel.pvp");
        return one.isCreative() || two.isCreative() ? Asks.text("duel.creative") : null;
    }

    static void begin(ServerPlayer one, ServerPlayer two) {
        if (on(one) || on(two) || bar(one, two) != null) return;
        ALL.add(new Duel(one, two));
        for (ServerPlayer p : new ServerPlayer[]{one, two}) {
            p.sendOverlayMessage(Asks.text("duel.ready").withColor(0xFFE08A));
            Chimes.tell(p, Chimes.WHISTLE);
        }
    }

    private Side side(Entity player) {
        return this.one.player == player ? this.one : this.two;
    }

    private Side other(Side side) {
        return side == this.one ? this.two : this.one;
    }

    // ---- blows

    /** Whose blow it is: that of the other one, or of a beast of theirs. */
    private static boolean from(DamageSource source, ServerPlayer other) {
        Entity by = source.getEntity();
        return by == other || by instanceof OwnableEntity pet && pet.getOwner() == other || by == null && source.getDirectEntity() instanceof OwnableEntity thing && thing.getOwner() == other;
    }

    /** After everybody else has said what the blow is worth: then it does not happen. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onBlow(LivingIncomingDamageEvent event) {
        if (ALL.isEmpty() && SPARED.isEmpty() || !(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypes.GENERIC_KILL)) return;
        Duel duel = of(player);
        if (duel == null) {
            if (SPARED.getOrDefault(player.getUUID(), 0) > player.level().getServer().getTickCount()) {
                event.setCanceled(true);
                if (event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) back(player, null);
            }
            return;
        }
        event.setCanceled(true);
        Side side = duel.side(player);
        DamageSource source = event.getSource();
        ServerPlayer other = duel.other(side).player;
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            duel.end(duel.other(side), null);
            back(player, side.start);
            return;
        }
        if (source.getEntity() instanceof LivingEntity by && !from(source, other) && by != player) {
            duel.end(null, Asks.text("duel.cut", by.getDisplayName()));
            return;
        }
        if (duel.t < READY) return;
        duel.strike(side, source, event.getAmount());
    }

    private void strike(Side side, DamageSource source, float amount) {
        ServerPlayer player = side.player;
        if (this.t - side.last < 10 || amount <= 0) return;
        Vec3 from = source.getSourcePosition();
        Vec3 away = from == null ? Vec3.ZERO : player.position().subtract(from).horizontal();
        if (away.lengthSqr() > 1.0E-4) away = away.normalize();
        if (player.isBlocking() && away.lengthSqr() > 0 && player.getViewVector(1).dot(away) < 0 && !source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            side.last = this.t;
            this.level.playSound(null, player, SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.8F, 1.1F);
            return;
        }
        float worth = amount;
        if (!source.is(DamageTypeTags.BYPASSES_ARMOR)) worth = CombatRules.getDamageAfterAbsorb(player, worth, source, player.getArmorValue(), (float) player.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        if (player.hasEffect(MobEffects.RESISTANCE)) worth *= Math.max(0, 1 - 0.2F * (player.getEffect(MobEffects.RESISTANCE).getAmplifier() + 1));
        float guard = EnchantmentHelper.getDamageProtection(this.level, player, source);
        if (guard > 0) worth = CombatRules.getDamageAfterMagicAbsorb(worth, guard);
        // not over with one blow, or it would be no duel
        worth = Math.min(worth, side.most * 0.34F);
        side.last = this.t;
        side.left -= worth;
        // it looks and sounds like one
        this.level.broadcastDamageEvent(player, source);
        this.level.playSound(null, player, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.7F, 1.2F);
        this.level.sendParticles(ParticleTypes.ENCHANTED_HIT, player.getX(), player.getY(0.7), player.getZ(), 6, 0.25, 0.3, 0.25, 0.15);
        if (away.lengthSqr() > 0) {
            player.push(away.x * 0.34, player.onGround() ? 0.16 : 0, away.z * 0.34);
            player.syncVelocity = true;
        }
        this.show();
        if (side.left <= 0) this.end(this.other(side), null);
    }

    /** Should all else fail: nobody dies in here. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onDeath(LivingDeathEvent event) {
        if (ALL.isEmpty() && SPARED.isEmpty() || !(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypes.GENERIC_KILL)) return;
        Duel duel = of(player);
        if (duel == null && SPARED.getOrDefault(player.getUUID(), 0) <= player.level().getServer().getTickCount()) return;
        event.setCanceled(true);
        player.setHealth(Math.max(1, duel == null ? 1 : Math.min(duel.side(player).health, player.getMaxHealth())));
        if (duel != null) duel.end(duel.other(duel.side(player)), null);
    }

    // ---- the end

    private void show() {
        for (Side s : new Side[]{this.one, this.two}) {
            Side o = this.other(s);
            FriendNet.send(s.player, new FriendNet.Bout(o.player.getId(), Math.max(0, s.left / s.most), Math.max(0, o.left / o.most), Math.max(0, READY - this.t)));
        }
    }

    /** Out of the fire, the water or the air to where one stood when it began. */
    private static void back(ServerPlayer player, @Nullable Vec3 start) {
        Vec3 to = start;
        if (to == null) {
            var home = player.level().getRespawnData();
            to = Vec3.atBottomCenterOf(player.level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, home.pos()));
        }
        player.stopRiding();
        player.teleportTo(to.x, to.y, to.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.clearFire();
    }

    /** @param winner nobody if something has come between; why: only then */
    private void end(@Nullable Side winner, @Nullable Component why) {
        if (!ALL.remove(this)) return;
        int now = this.level.getServer().getTickCount();
        for (Side s : new Side[]{this.one, this.two}) {
            ServerPlayer p = s.player;
            FriendNet.send(p, new FriendNet.Bout(-1, 0, 0, 0));
            if (p.hasDisconnected() || p.isRemoved()) continue;
            SPARED.put(p.getUUID(), now + AFTER);
            // nothing of it stays
            for (MobEffectInstance e : List.copyOf(p.getActiveEffects())) if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && !s.had.contains(e.getEffect())) p.removeEffect(e.getEffect());
            if (p.level() == this.level && (p.isInLava() || p.fallDistance > 4 || p.getY() < this.level.getMinY() + 1)) back(p, s.start);
            // where one stood there may be lava by now: time to get out of it
            if (p.isInLava() || p.isOnFire()) p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0, true, false, true));
            p.clearFire();
            p.resetFallDistance();
            p.setTicksFrozen(0);
            p.setAirSupply(p.getMaxAirSupply());
            if (winner == null) {
                p.sendOverlayMessage((why == null ? Asks.text("duel.draw") : why.copy()).withColor(0xE9D8B0));
                continue;
            }
            boolean won = s == winner;
            p.sendOverlayMessage(Asks.text(won ? "duel.won" : "duel.lost", this.other(s).player.getDisplayName()).withColor(won ? 0xA8E8A0 : 0xE9D8B0));
            Chimes.tell(p, won ? Chimes.LEARN : Chimes.TRUST_UP, 0.7F, 1);
            Company.gesture(p, won ? Act.CHEER : Act.BOW, 40);
            if (s.left < s.most || this.other(s).left < this.other(s).most) dragonrealms.saga.Spars.taught(p, won);
        }
    }

    static void gone(ServerPlayer player) {
        Duel d = of(player);
        if (d != null) d.end(null, Asks.text("duel.away", player.getDisplayName()));
        SPARED.remove(player.getUUID());
    }

    static void tick(MinecraftServer server) {
        if (!SPARED.isEmpty()) SPARED.values().removeIf(until -> until <= server.getTickCount());
        for (Duel d : List.copyOf(ALL)) {
            d.t++;
            boolean cut = false;
            for (Side s : new Side[]{d.one, d.two}) {
                ServerPlayer p = s.player;
                if (!p.isAlive() || p.hasDisconnected() || p.isRemoved() || p.isSpectator() || p.level() != d.level) {
                    d.end(null, Asks.text("duel.away", p.getDisplayName()));
                    cut = true;
                    break;
                }
                if (p.getY() < d.level.getMinY() - 4) {
                    d.end(d.other(s), null);
                    back(p, s.start);
                    cut = true;
                    break;
                }
            }
            if (cut) continue;
            if (d.one.player.distanceToSqr(d.two.player) > WIDE * WIDE) d.end(null, Asks.text("duel.far"));
            else if (d.t > LONGEST) d.end(d.one.left / d.one.most == d.two.left / d.two.most ? null : d.one.left / d.one.most > d.two.left / d.two.most ? d.one : d.two, null);
            else if (d.t % 20 == 1 || d.t == READY) {
                d.show();
                if (d.t == READY) for (Side s : new Side[]{d.one, d.two}) {
                    s.player.sendOverlayMessage(Asks.text("duel.go").withColor(0xFFE08A));
                    Chimes.tell(s.player, Chimes.WHISTLE, 1, 1.4F);
                }
            }
        }
    }
}
