package dragonvoid;

import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import olympus.Tasks;

import java.util.ArrayList;
import java.util.List;

/** The way there and the way back. */
public final class Passage {
    /** how near one has to stand to be taken along */
    public static final double NEAR = 16;

    private Passage() {
    }

    /** Nobody is taken out of a fight, half dead, or while they fall. */
    static boolean calm(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && !p.isSleeping() && p.getHealth() >= p.getMaxHealth() * 0.6F && p.tickCount - p.getLastHurtByMobTimestamp() > 120 && p.hurtTime == 0 && (p.onGround() || p.isInWater() || p.isPassenger() || p.isCreative())
                && p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(24), m -> m.getTarget() == p && m.isAlive()).isEmpty();
    }

    static List<ServerPlayer> with(ServerPlayer lead) {
        List<ServerPlayer> all = new ArrayList<>(List.of(lead));
        for (ServerPlayer p : lead.level().players()) if (p != lead && p.isAlive() && !p.isSpectator() && p.distanceTo(lead) <= NEAR) all.add(p);
        return all;
    }

    /** It takes them: first their sight, then the floor. */
    public static void take(ServerPlayer lead) {
        ServerLevel there = lead.level().getServer().getLevel(DragonVoid.VOID);
        if (there == null || DragonVoid.here(lead.level())) return;
        Hall.prepare(there);
        List<ServerPlayer> all = with(lead);
        for (ServerPlayer p : all) {
            Fate.set(p, Fate.of(p).due(0));
            PacketDistributor.sendToPlayer(p, new Net.Taken(50));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(Content.TAKE, SoundSource.HOSTILE, p.getX(), p.getY(), p.getZ(), 2, 1, p.getRandom().nextLong()));
            p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 45, 6, false, false));
        }
        Tasks.later(lead.level(), 40, () -> {
            int n = 0;
            for (ServerPlayer p : all) if (p.isAlive() && !p.hasDisconnected() && !DragonVoid.here(p.level())) go(p, there, n++);
        });
    }

    private static void go(ServerPlayer p, ServerLevel there, int n) {
        // who is carried goes home, or into the basket: this is no place for children
        dragonrealms.bond.Nest.tuck(p);
        p.stopRiding();
        p.ejectPassengers();
        Fate.set(p, Fate.of(p).left(GlobalPos.of(p.level().dimension(), p.blockPosition()), p.getYRot()));
        Vec3 at = Place.arrival(n);
        p.teleport(new TeleportTransition(there, at, Vec3.ZERO, 180, 0, TeleportTransition.PLACE_PORTAL_TICKET));
        p.fallDistance = 0;
    }

    /** Back to where it took them. @param thrown it has beaten them */
    public static void back(ServerPlayer p, boolean thrown) {
        Fate fate = Fate.of(p);
        var server = p.level().getServer();
        ServerLevel home = fate.from().map(g -> server.getLevel(g.dimension())).orElse(null);
        Vec3 at;
        if (home == null || DragonVoid.here(home)) {
            home = server.overworld();
            at = Vec3.atBottomCenterOf(home.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, home.getRespawnData().pos()));
        } else at = Vec3.atBottomCenterOf(fate.from().get().pos());
        // told only now: in there nothing else should speak
        var deed = server.getAdvancements().get(DragonVoid.id("root"));
        if (deed != null) p.getAdvancements().award(deed, "done");
        p.stopRiding();
        p.setDeltaMovement(Vec3.ZERO);
        p.teleport(new TeleportTransition(home, at, Vec3.ZERO, fate.yaw(), 0, TeleportTransition.PLACE_PORTAL_TICKET));
        p.fallDistance = 0;
        // nothing that waited there may use the moment
        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 4, false, false));
        if (thrown) {
            Fate.set(p, Fate.of(p).fell());
            shard(p);
            PacketDistributor.sendToPlayer(p, Net.Words.of(90, "fell"));
            p.sendSystemMessage(Component.translatable("message.dragon_void.fell").withColor(0xE9D8B0));
        }
    }

    /** The splinter, if they have none. */
    static void shard(ServerPlayer p) {
        if (p.getInventory().contains(s -> s.is(Content.SHARD.get()))) return;
        p.getInventory().placeItemBackInInventory(new ItemStack(Content.SHARD.get()), net.minecraft.util.Prediction.SERVER_ONLY);
    }
}
