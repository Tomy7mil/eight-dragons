package dragondeep.world;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.Learnt;
import dragondeep.block.ShellBlock;
import dragondeep.mob.Creatures;
import dragondeep.mob.Hondura;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import olympus.Tasks;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The place where Hondura sleeps, and what she kept there. */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class Cradle {
    /** what is heard, line by line, and how long each one stays in the air */
    private static final int LINES = 6, PAUSE = 74;
    /** when a shell is silent again */
    private static final Map<BlockPos, Long> SPEAKS = new HashMap<>();

    private Cradle() {
    }

    /** She has fallen: what she kept can be heard again. */
    public static void silence(ServerLevel level, BlockPos home, List<ServerPlayer> winners) {
        BlockPos at = home;
        // on what she lay on, in the first free place
        for (int y = 3; y >= -3; y--) {
            BlockState there = level.getBlockState(home.above(y));
            if ((there.isAir() || there.canBeReplaced()) && level.getBlockState(home.above(y - 1)).isSolidRender()) {
                at = home.above(y);
                break;
            }
        }
        BlockState there = level.getBlockState(at);
        if (there.isAir() || there.canBeReplaced()) level.setBlockAndUpdate(at, Content.SHELL.get().defaultBlockState().setValue(ShellBlock.VOICE, ShellBlock.KEPT));
        Vec3 c = Vec3.atBottomCenterOf(at);
        Payloads.fx(level, FxKind.PILLAR, Theme.SOUL, c, 1.4F, 60);
        level.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y + 0.6, c.z, 30, 0.6, 0.6, 0.6, 0.05);
        for (ServerPlayer player : winners) {
            // whoever fought knows her, and not only who struck last
            dragonheroes.Chronicle.learn(player, "boss.hondura");
            dragonheroes.Chronicle.learn(player, "echo.cradle");
            Learnt.deed(player, "hondura");
            dragonheroes.Gestas.did(player, "echo_hush", 1);
            player.sendSystemMessage(Component.translatable("message.dragon_deep.hondura.kept").withStyle(ChatFormatting.AQUA));
        }
    }

    /** Everybody who stands around hears it. */
    public static void listen(ServerLevel level, BlockPos pos) {
        long now = level.getGameTime();
        if (SPEAKS.getOrDefault(pos, 0L) > now) return;
        SPEAKS.put(pos.immutable(), now + LINES * PAUSE);
        level.playSound(null, pos, Content.WHISPER.get(), SoundSource.BLOCKS, 1.4F, 1.1F);
        for (int i = 0; i < LINES; i++) {
            int line = i;
            Tasks.later(level, 16 + i * PAUSE, () -> {
                Component text = Component.translatable("shell.dragon_deep.kept." + line).withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC);
                for (ServerPlayer p : around(level, pos)) p.sendSystemMessage(text);
                level.playSound(null, pos, line == 2 ? SoundEvents.NOTE_BLOCK_HAT.value() : Content.WHISPER.get(), SoundSource.BLOCKS, 0.8F, line == 2 ? 1.6F : 1.05F + line * 0.03F);
                level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 6, 0.2, 0.3, 0.2, 0.01);
                if (line == LINES - 1) around(level, pos).forEach(Learnt::kept);
            });
        }
    }

    private static List<ServerPlayer> around(ServerLevel level, BlockPos pos) {
        return level.getPlayers(p -> !p.isSpectator() && p.blockPosition().closerThan(pos, 20));
    }

    /** She comes back to whoever lays a heart down where she slept. @return whether she does */
    public static boolean call(ServerLevel level, BlockPos pos, ServerPlayer by) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || SPEAKS.getOrDefault(pos, 0L) > level.getGameTime() || !level.getEntitiesOfClass(Hondura.class, new AABB(pos).inflate(60)).isEmpty()) return false;
        Hondura her = Creatures.HONDURA.get().create(level, EntitySpawnReason.TRIGGERED);
        if (her == null || !level.noCollision(her.getDimensions(her.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos)).deflate(0.6).move(0, 0.8, 0))) {
            by.sendOverlayMessage(Component.translatable("message.dragon_deep.hondura.room").withStyle(ChatFormatting.RED));
            return false;
        }
        level.playSound(null, pos, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 4, 0.6F);
        around(level, pos).forEach(p -> p.sendOverlayMessage(Component.translatable("message.dragon_deep.hondura.called").withStyle(ChatFormatting.AQUA)));
        SPEAKS.put(pos.immutable(), level.getGameTime() + 60);
        Tasks.later(level, 50, () -> {
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            Payloads.fx(level, FxKind.SHOCKWAVE, Theme.SOUL, Vec3.atBottomCenterOf(pos), 14, 26);
            her.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, by.getYRot() + 180, 0);
            her.settle(pos);
            level.addFreshEntity(her);
        });
        return true;
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        SPEAKS.clear();
    }
}
