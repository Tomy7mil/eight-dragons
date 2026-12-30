package dragondeep.client.fear;

import dragondeep.Config;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Few, and earned: everything holds its breath, and then there is one single thing. Never while somebody fights, is hurt, falls or stands at an edge, and minutes apart. */
final class Frights {
    /** ticks between two of them at the least: four minutes */
    private static final int APART = 4800;
    private static int busy, wait = APART / 2, last = -1;

    private Frights() {
    }

    static void forget() {
        busy = 0;
        wait = APART / 2;
    }

    /** Not so soon: something else is to be seen. */
    static void later(int ticks) {
        wait = Math.max(wait, ticks);
    }

    /** For trying it out: it need not wait any longer, but all the rest still holds. */
    static void soon() {
        wait = 0;
    }

    static boolean busy() {
        return busy > 0;
    }

    /** Something real is there: this is no time for games. */
    static void away() {
        if (busy > 0) {
            busy = 0;
            wait = 600;
        }
    }

    static void tick(LocalPlayer you) {
        if (busy > 0) busy--;
        if (--wait > 0 || !Config.FRIGHTS.get() || !Director.FEEL.here || Director.FEEL.since < 2400) return;
        // the more afraid one is, the sooner; whoever is at ease is left alone
        if (you.tickCount % 20 != 0 || Director.FEEL.tension < 0.52F || Director.DICE.nextFloat() > (Director.FEEL.tension - 0.45F) * 0.32F || !fair(you)) return;
        begin(you, -1);
    }

    /** Whoever is startled may take a step that they did not mean to take: not at an edge, not in the air, not in the water, not hurt and not on something that runs. */
    static boolean fair(LocalPlayer you) {
        if (!Director.bodies() || Director.FEEL.sinceHurt < 900 || you.getHealth() < you.getMaxHealth() * 0.6F || !you.onGround() || you.isPassenger() || you.isInWater() || you.isInLava() || you.isOnFire() || you.isSprinting() || you.isUsingItem()) return false;
        ClientLevel level = Director.mc().level;
        for (int i = 0; i < 8; i++) for (int r = 1; r <= 3; r++) {
            BlockPos p = BlockPos.containing(you.getX() + Math.cos(i * Math.PI / 4) * r, you.getY() + 0.5, you.getZ() + Math.sin(i * Math.PI / 4) * r);
            boolean firm = false;
            for (int down = 0; down < 4 && !firm; down++) {
                BlockState s = level.getBlockState(p.below(down));
                if (!s.getFluidState().isEmpty() && s.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)) return false;
                firm = !s.getCollisionShape(level, p.below(down)).isEmpty();
            }
            if (!firm) return false;
        }
        return true;
    }

    /** what: 0 something beside one, 1 a blow, 2 a scream; below nothing: as it comes */
    static void begin(LocalPlayer you, int what) {
        int kind = what;
        if (kind < 0) for (int i = 0; i < 4 && (kind < 0 || kind == last); i++) {
            int roll = Director.DICE.nextInt(20);
            kind = roll < 9 ? 0 : roll < 13 ? 1 : 2;
        }
        BlockPos block = kind == 1 ? block(you) : null;
        if (kind == 1 && block == null) kind = 0;
        last = kind;
        int silence = 56 + Director.DICE.nextInt(60), way = kind;
        wait = (int) (APART * (1 + Director.DICE.nextDouble()) / Math.max(0.5, Director.eerie()));
        busy = silence + 170;
        Director.still(0);
        Director.drop(5);
        Director.hush(silence + (way == 2 ? 40 : 60));
        if (Journal.ON) Journal.line("FRIGHT begins, silence for " + silence);
        Director.laterStep(silence, () -> {
            if (busy <= 0 || !Director.bodies() || Director.FEEL.sinceHurt < 200) {
                if (Journal.ON) Journal.line("FRIGHT called off");
                return;
            }
            switch (way) {
                case 1 -> blow(you, block);
                case 2 -> scream(you);
                default -> beside(you);
            }
            // now one may breathe
            Director.FEEL.sinceFright = 0;
            Director.FEEL.tension *= 0.3F;
            Director.still(1100 + Director.DICE.nextInt(1000));
            if (Journal.ON) Journal.line("FRIGHT " + new String[]{"beside", "blow", "scream"}[way]);
        });
    }

    private static void beside(LocalPlayer you) {
        double side = Director.DICE.nextBoolean() ? 55 : -55;
        double a = Math.toRadians(you.getYRot() + 180 + side);
        Vec3 at = you.getEyePosition().add(-Math.sin(a) * 1.1, 0, Math.cos(a) * 1.1);
        // one time in four it is nothing but a step
        SoundEvent step = Director.DICE.nextInt(4) == 0 ? Steps.ground(at) : null;
        if (step != null) Director.play(new Heard(step, at.add(0, -1.5, 0), 1, 0.72F).says("step.more").alone());
        else Director.play(Heard.of("near", at, 0.95F, 0.92F + Director.DICE.nextFloat() * 0.12F).alone());
    }

    /** A block beside one's head, or null. */
    private static BlockPos block(LocalPlayer you) {
        BlockPos head = BlockPos.containing(you.getEyePosition());
        BlockPos best = null;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            BlockPos p = head.offset(dx, 0, dz);
            if (Senses.sees(Vec3.atCenterOf(p)) > 0.6 || !Director.mc().level.getBlockState(p).isSolidRender()) continue;
            if (best == null || p.distToCenterSqr(you.getEyePosition()) < best.distToCenterSqr(you.getEyePosition())) best = p;
        }
        return best;
    }

    private static void blow(LocalPlayer you, BlockPos block) {
        ClientLevel level = Director.mc().level;
        BlockState state = level.getBlockState(block);
        Vec3 at = Vec3.atCenterOf(block);
        Director.play(Heard.of("blow", at, 1, 0.94F + Director.DICE.nextFloat() * 0.1F).alone());
        state.getSounds(level).breakSound().map(Holder::value).ifPresent(s -> Director.play(new Heard(s, at, 0.32F, 0.6F).says(null).alone()));
        // dust falls out of the joints
        Vec3 eyes = you.getEyePosition();
        Direction face = Direction.getApproximateNearest(eyes.x - at.x, 0, eyes.z - at.z);
        for (int i = 0; i < 16; i++) level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x + face.getStepX() * 0.55 + (face.getStepX() == 0 ? Director.DICE.nextDouble() - 0.5 : 0), at.y + Director.DICE.nextDouble() - 0.4, at.z + face.getStepZ() * 0.55 + (face.getStepZ() == 0 ? Director.DICE.nextDouble() - 0.5 : 0), face.getStepX() * 0.06, 0.02, face.getStepZ() * 0.06);
    }

    /** From behind, once round the whole vault. */
    private static void scream(LocalPlayer you) {
        double start = Math.toRadians(you.getYRot() + 90 + 100), turn = (Director.DICE.nextBoolean() ? 1 : -1) * Math.PI * 1.9 / 110;
        Director.play(Heard.of("scream", you.getEyePosition().add(0, 6, 0), 1, 0.88F + Director.DICE.nextFloat() * 0.14F).walks(i -> {
            double a = start + turn * i;
            return you.getEyePosition().add(Math.cos(a) * 20, 7, Math.sin(a) * 20);
        }).dull(0.3F).alone());
        // the vault says it again, each time further round and further away
        for (int k = 1; k < 3; k++) {
            int n = k;
            java.util.function.Function<Integer, Vec3> way = i -> {
                double a = start + turn * (i + 40 * n);
                return you.getEyePosition().add(Math.cos(a) * (20 + 8 * n), 9, Math.sin(a) * (20 + 8 * n));
            };
            Director.laterStep(17 * n, () -> Director.play(Heard.of("scream", way.apply(0), 0.36F / n, 0.9F).walks(way).says(null).dull(0.3F + 0.22F * n).alone()));
        }
    }
}
