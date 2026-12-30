package dragongrimoires.spell;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.School;
import dragongrimoires.network.FxKind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The armours of magma, frost, sparks, thorns and diamond: they answer to blows and bother whoever comes near. One of each element at a time. */
@EventBusSubscriber(modid = DragonGrimoires.ID)
final class Wards {
    private record Ward(float power, long until) {
    }

    private static final Map<UUID, Map<School, Ward>> ACTIVE = new HashMap<>();
    /** the answer is damage too, and must not be answered by the ward of somebody else for ever */
    private static boolean answering;

    private Wards() {
    }

    static void put(ServerPlayer player, School school, float power, int ticks) {
        ACTIVE.computeIfAbsent(player.getUUID(), id -> new EnumMap<>(School.class)).put(school, new Ward(power, player.level().getGameTime() + ticks));
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (answering || !(event.getEntity() instanceof ServerPlayer player) || !(event.getSource().getEntity() instanceof LivingEntity attacker) || !Magic.canHit(player, attacker)) return;
        Map<School, Ward> wards = ACTIVE.get(player.getUUID());
        if (wards == null || attacker.distanceToSqr(player) > 144) return;
        ServerLevel level = player.level();
        Vec3 at = attacker.getBoundingBox().getCenter();
        answering = true;
        try {
            wards.forEach((school, ward) -> {
                float damage = switch (school) {
                    case PLANT -> 3 + event.getInflictedDamage() * 0.4F;
                    case FIRE -> 4;
                    case LIGHTNING -> 5;
                    default -> 3;
                };
                Magic.hurt(player, player, attacker, school, damage * ward.power);
                switch (school) {
                    case FIRE -> Magic.ignite(player, attacker, 100);
                    case ICE -> Magic.chill(player, attacker, 120);
                    case LIGHTNING -> Magic.fx(level, FxKind.BOLT, school, player.getBoundingBox().getCenter(), at, 0.06F, 8, 0);
                    case EARTH -> Magic.fracture(player, attacker, 160);
                    default -> {
                    }
                }
                Magic.fx(level, FxKind.IMPACT, school, at, Vec3.ZERO, 0.7F, 10, 0);
            });
        } finally {
            answering = false;
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Map<School, Ward> wards = ACTIVE.get(player.getUUID());
        if (wards == null) return;
        long now = player.level().getGameTime();
        wards.values().removeIf(w -> w.until <= now);
        if (wards.isEmpty() || !player.isAlive()) {
            ACTIVE.remove(player.getUUID());
            return;
        }
        Vec3 middle = player.getBoundingBox().getCenter();
        if (player.tickCount % 10 == 0 && wards.get(School.FIRE) instanceof Ward ward)
            for (LivingEntity e : Magic.targets(player, middle, 2.6)) {
                Magic.hurt(player, player, e, School.FIRE, 1.2F * ward.power);
                Magic.ignite(player, e, 60);
            }
        if (player.tickCount % 20 == 0 && wards.containsKey(School.ICE)) for (LivingEntity e : Magic.targets(player, middle, 3.5)) Magic.chill(player, e, 40);
        if (player.tickCount % 15 == 0 && wards.get(School.LIGHTNING) instanceof Ward ward) {
            List<LivingEntity> near = Magic.targets(player, middle, 4.5);
            for (LivingEntity e : near.subList(0, Math.min(2, near.size()))) {
                Magic.hurt(player, player, e, School.LIGHTNING, 2.2F * ward.power);
                Magic.fx(player.level(), FxKind.BOLT, School.LIGHTNING, middle, e.getBoundingBox().getCenter(), 0.05F, 7, 0);
            }
            if (!near.isEmpty()) Magic.sound(player.level(), middle, SoundEvents.TRIDENT_THUNDER.value(), 0.25F, 2);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }
}
