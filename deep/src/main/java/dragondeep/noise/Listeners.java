package dragondeep.noise;

import dragondeep.Config;
import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.mob.Creatures;
import dragondeep.mob.Listener;
import dragondeep.mob.LampMoth;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import olympus.Tasks;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Who comes when somebody has been too loud, and who comes when somebody has been silent for long. */
public final class Listeners {
    /** ticks between the bell that announces them and the moment when they stand up */
    private static final int WARNING = 70;
    /** the time of the world until which nobody comes any more, for each player */
    private static final Map<UUID, Long> REST = new HashMap<>();

    private Listeners() {
    }

    static void clear() {
        REST.clear();
    }

    /** Those who hear come from afar, announced, and never twice within a while. */
    static void wake(ServerPlayer player, Vec3 at) {
        ServerLevel level = player.level();
        long now = level.getGameTime();
        List<ServerPlayer> near = level.getPlayers(p -> p.distanceToSqr(player) < 80 * 80);
        if (level.getDifficulty() == Difficulty.PEACEFUL || Figures.arriving(level, player.blockPosition(), 80) || Noise.calm(level, player.blockPosition()) || near.stream().anyMatch(p -> REST.getOrDefault(p.getUUID(), 0L) > now)) return;
        if (!level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(48), m -> m.is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES)).isEmpty()) return;
        // the fights of a dungeon are loud enough as they are
        if (!level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(24), m -> m.entityTags().contains(dragondungeons.seal.Seals.MOB)).isEmpty()) return;
        near.forEach(p -> REST.put(p.getUUID(), now + Config.REST.get() * 20L));
        for (ServerPlayer p : near) {
            p.sendOverlayMessage(Component.translatable("message.dragon_deep.noise.heard").withStyle(ChatFormatting.RED));
            level.playSound(null, p.getX(), p.getY(), p.getZ(), Content.HEARD.get(), SoundSource.HOSTILE, 1.4F, 1);
        }
        int hero = near.stream().mapToInt(p -> dragonheroes.Stat.level(dragonheroes.Hero.of(p))).max().orElse(1), n = Math.min(4, 1 + near.size() + (hero >= 30 ? 1 : 0));
        for (int i = 0; i < n; i++) {
            Vec3 spot = spot(level, player.position(), 20, 30);
            if (spot == null) continue;
            Payloads.fx(level, FxKind.TELL_CIRCLE, Theme.SOUL, spot, 1.4F, WARNING + i * 12);
            Tasks.later(level, WARNING + i * 12, () -> {
                Listener one = Creatures.LISTENER.get().create(level, EntitySpawnReason.EVENT);
                if (one == null) return;
                one.snapTo(spot.x, spot.y, spot.z, level.getRandom().nextFloat() * 360, 0);
                one.called(at);
                level.addFreshEntity(one);
                one.rise();
            });
        }
    }

    /** Firm ground around a place, on about the same height. */
    public static @Nullable Vec3 spot(ServerLevel level, Vec3 round, double from, double to) {
        RandomSource dice = level.getRandom();
        for (int i = 0; i < 40; i++) {
            double a = dice.nextDouble() * Math.PI * 2, r = from + dice.nextDouble() * (to - from);
            BlockPos.MutableBlockPos p = BlockPos.containing(round.x + Math.cos(a) * r, round.y + 8, round.z + Math.sin(a) * r).mutable();
            if (!level.isLoaded(p)) continue;
            for (int down = 0; down < 20; down++, p.move(0, -1, 0))
                if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir() && level.getBlockState(p.below()).isSolidRender()) return Vec3.atBottomCenterOf(p);
        }
        return null;
    }

    /** A minute without a sound: the light comes to look. */
    static void welcome(ServerPlayer player) {
        ServerLevel level = player.level();
        if (level.getEntitiesOfClass(LampMoth.class, player.getBoundingBox().inflate(24)).size() < 4) for (int i = 0; i < 3; i++) {
            Vec3 at = player.position().add(level.getRandom().nextGaussian() * 9, 4 + level.getRandom().nextInt(4), level.getRandom().nextGaussian() * 9);
            LampMoth moth = Creatures.LAMP_MOTH.get().create(level, EntitySpawnReason.EVENT);
            if (moth == null || !level.getBlockState(BlockPos.containing(at)).isAir()) continue;
            moth.snapTo(at.x, at.y, at.z, 0, 0);
            level.addFreshEntity(moth);
        }
        player.heal(player.getMaxHealth() * 0.1F);
        if (dragondeep.Visitor.mark(player, "still")) player.sendSystemMessage(Component.translatable("message.dragon_deep.noise.still").withStyle(ChatFormatting.DARK_AQUA));
        dragonheroes.Chronicle.learn(player, "echo.silence");
        dragonheroes.Gestas.did(player, "echo_silence", 1);
    }
}
