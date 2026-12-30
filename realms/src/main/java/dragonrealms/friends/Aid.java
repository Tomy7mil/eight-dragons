package dragonrealms.friends;

import dragonheroes.Chimes;
import dragonrealms.bond.Kinship;
import dragonrealms.date.Company;
import dragonrealms.people.Act;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Somebody is badly hurt: a friend kneels down and dresses the wound. It takes a moment of peace, helps up to a part of the health, and not again right away. */
final class Aid {
    private static final int TAKES = 70, AGAIN = 2400;
    /** below that share one is hurt; and as far as the bandage goes */
    private static final float HURT = 0.6F, HELPS = 0.75F;

    private static final class Care {
        final ServerPlayer by, who;
        final Vec3 at, there;
        final float health;
        int t;

        Care(ServerPlayer by, ServerPlayer who) {
            this.by = by;
            this.who = who;
            this.at = by.position();
            this.there = who.position();
            this.health = who.getHealth();
        }
    }

    private static final List<Care> ALL = new ArrayList<>();
    private static final Map<UUID, Integer> DRESSED = new HashMap<>();

    private Aid() {
    }

    static void clear() {
        ALL.clear();
        DRESSED.clear();
    }

    static boolean hurt(ServerPlayer who) {
        return who.getHealth() < who.getMaxHealth() * HURT;
    }

    static dragonrealms.people.Talk.Choice choice(ServerPlayer player, ServerPlayer other) {
        Integer until = DRESSED.get(other.getUUID());
        Component bar = until != null && until > player.level().getServer().getTickCount() ? Asks.text("aid.again") : Friends.fights(other) || Friends.fights(player) ? Asks.text("aid.fight") : null;
        // family helps without asking
        if (Kinship.family(player, other)) return Friends.choice("aid", Asks.text("aid"), bar, bar == null, false, () -> {
            begin(player, other);
            return null;
        });
        return Friends.ask(player, other, "aid", Asks.text("aid"), bar, Aid::begin);
    }

    static void begin(ServerPlayer by, ServerPlayer who) {
        if (!hurt(who) || ALL.stream().anyMatch(c -> c.by == by || c.who == who) || by.distanceToSqr(who) > 16) return;
        ALL.add(new Care(by, who));
        by.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, who.position().add(0, 0.7, 0));
        Company.gesture(by, Act.KNEEL_AID, TAKES + 6);
        for (ServerPlayer p : new ServerPlayer[]{by, who}) p.sendOverlayMessage(Asks.text("aid.still").withColor(0xE9D8B0));
    }

    static void gone(ServerPlayer player) {
        ALL.removeIf(c -> c.by == player || c.who == player);
    }

    static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % 200 == 0) DRESSED.values().removeIf(until -> until < now);
        for (Care c : List.copyOf(ALL)) {
            c.t++;
            boolean cut = c.by.hasDisconnected() || c.who.hasDisconnected() || !c.by.isAlive() || !c.who.isAlive() || c.by.level() != c.who.level() || c.by.position().distanceToSqr(c.at) > 1 || c.who.position().distanceToSqr(c.there) > 2.2 || c.by.hurtTime > 5 || c.who.getHealth() < c.health - 0.5F;
            if (cut) {
                ALL.remove(c);
                if (!c.by.hasDisconnected()) {
                    Company.still(c.by);
                    c.by.sendOverlayMessage(Asks.text("aid.cut").withColor(0xE9D8B0));
                }
                continue;
            }
            ServerLevel level = c.by.level();
            if (c.t % 20 == 5) level.playSound(null, c.who, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.5F, 1.3F);
            if (c.t < TAKES) continue;
            ALL.remove(c);
            Company.still(c.by);
            float to = c.who.getMaxHealth() * HELPS;
            if (c.who.getHealth() < to) c.who.setHealth(Math.min(to, c.who.getHealth() + c.who.getMaxHealth() * 0.4F));
            c.who.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, true, false, true));
            c.who.clearFire();
            DRESSED.put(c.who.getUUID(), now + AGAIN);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.who.getX(), c.who.getY(0.6), c.who.getZ(), 8, 0.3, 0.4, 0.3, 0);
            Chimes.tell(c.who, Chimes.TRUST_UP, 0.6F, 1);
        }
    }
}
