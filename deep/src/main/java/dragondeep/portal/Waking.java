package dragondeep.portal;

import dragondeep.Content;
import dragondeep.DragonDeep;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.List;

/** What happens between the moment when a heart touches a frame and the moment when it is a door. It goes on where it was if the world is closed meanwhile. */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class Waking {
    /** ticks: first the sculk runs over the stone, then the light rises from the middle */
    static final int LENGTH = 190, LIGHT = 80;

    private Waking() {
    }

    public static void begin(ServerLevel level, Frame frame, ServerPlayer by) {
        Gates.of(level.getServer()).add(new Gates.Gate(level.dimension().identifier().toString(), frame, null, LENGTH, by.getGameProfile().name()));
        Vec3 at = Vec3.atCenterOf(frame.middle());
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 3, 0.6F);
    }

    /** Whether this very frame is on its way already. */
    public static boolean busy(ServerLevel level, Frame frame) {
        return Gates.of(level.getServer()).all().stream().anyMatch(g -> g.waking > 0 && g.world.equals(level.dimension().identifier().toString()) && g.above.corner().equals(frame.corner()));
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        Gates gates = Gates.of(event.getServer());
        for (Gates.Gate gate : List.copyOf(gates.all())) {
            if (gate.waking == 0) continue;
            ServerLevel level = event.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(gate.world)));
            if (level == null || !level.isLoaded(gate.above.middle())) continue;
            gate.waking--;
            gates.setDirty();
            step(level, gate.above, LENGTH - gate.waking);
        }
    }

    private static void step(ServerLevel level, Frame frame, int t) {
        Vec3 middle = Vec3.atCenterOf(frame.middle());
        // a heart that begins to beat, faster and faster
        int pause = Math.max(9, 34 - t / 6);
        if (t % pause == 1) {
            level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 5, 0.6F + t * 0.002F);
            Payloads.fx(level, FxKind.HEAL, Theme.SOUL, middle, frame.height() * 0.6F, 14);
        }
        List<BlockPos> border = frame.border();
        int rising = LENGTH - LIGHT;
        if (t <= rising) {
            // from below up on both sides
            double done = t / (double) rising;
            for (BlockPos p : border) {
                double way = way(frame, p);
                if (way > done || way < done - 1.6 / rising) continue;
                if (!Frame.stone(level.getBlockState(p))) level.setBlockAndUpdate(p, Blocks.REINFORCED_DEEPSLATE.defaultBlockState());
                creep(level, frame, p);
                Vec3 c = Vec3.atCenterOf(p);
                level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, c.x, c.y, c.z, 7, 0.5, 0.5, 0.5, 0.02);
                if (level.getRandom().nextInt(3) == 0) level.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y + 0.6, c.z, 1, 0.3, 0.2, 0.3, 0.02);
                if (level.getRandom().nextInt(4) == 0) level.playSound(null, p, SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.BLOCKS, 1.2F, 0.7F + (float) done * 0.5F);
            }
            return;
        }
        if (t == rising + 1) level.playSound(null, middle.x, middle.y, middle.z, Content.PORTAL_OPEN.get(), SoundSource.BLOCKS, 6, 1);
        double done = (t - rising) / (LIGHT - 6.0), last = (t - 1 - rising) / (LIGHT - 6.0);
        for (BlockPos p : frame.inside()) {
            double far = Math.max(Math.abs(p.get(frame.wide()) - frame.middle().get(frame.wide())) / (frame.width() / 2.0), Math.abs(p.getY() - frame.middle().getY()) / (frame.height() / 2.0));
            if (far > done && t < LENGTH || far <= last && t < LENGTH || level.getBlockState(p).is(Content.PORTAL.get())) continue;
            if (!Frame.yields(level.getBlockState(p))) continue;
            level.setBlock(p, EchoPortalBlock.at(p, frame.wide()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        if (t < LENGTH) return;
        level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.BLOCKS, 4, 0.5F);
        level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 5, 0.5F);
        Payloads.fx(level, FxKind.SHOCKWAVE, Theme.SOUL, Vec3.atBottomCenterOf(frame.at(frame.width() / 2, 0)), 18, 30);
        for (ServerPlayer player : level.players()) if (player.distanceToSqr(middle) < 64 * 64) dragondeep.Learnt.open(player);
    }

    /** from 0 in the middle of the lower edge to 1 in the middle of the upper one */
    private static double way(Frame frame, BlockPos p) {
        double half = frame.width() / 2.0, side = Math.abs(p.get(frame.wide()) - frame.corner().get(frame.wide()) + 0.5 - half), up = p.getY() - frame.corner().getY(), whole = half * 2 + frame.height();
        return (up == 0 ? side : up >= frame.height() - 1 ? half + up + half - side : half + up) / whole;
    }

    /** Veins on both faces of the stone. */
    private static void creep(ServerLevel level, Frame frame, BlockPos p) {
        for (Direction d : Direction.values()) {
            if (d.getAxis() == frame.wide() && frame.has(p.relative(d)) || level.getRandom().nextInt(3) == 0) continue;
            BlockPos on = p.relative(d);
            if (frame.has(on)) continue;
            BlockState there = level.getBlockState(on);
            if (!there.isAir() && !there.is(Blocks.SCULK_VEIN)) continue;
            BlockState vein = there.is(Blocks.SCULK_VEIN) ? there : Blocks.SCULK_VEIN.defaultBlockState();
            level.setBlockAndUpdate(on, vein.setValue(MultifaceBlock.getFaceProperty(d.getOpposite()), true));
        }
    }
}
