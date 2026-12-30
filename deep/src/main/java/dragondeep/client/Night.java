package dragondeep.client;

import dragondeep.Content;
import dragondeep.DragonDeep;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** The dark of the Echo, as a client sees it. There is no light but the one that somebody brings. */
public final class Night {
    /** how bright the air is at most, without and with eyes for the dark */
    private static final float BLACK = 0.004F, SEEN = 0.21F;
    /** what a shader pack is told: beyond some forty blocks nothing is left, a torch does not reach a third of that */
    private static final float SHADER = 0.3F;

    private Night() {
    }

    /** another world without a sky that a shader pack has to be told about */
    public static java.util.function.BooleanSupplier also = () -> false;

    public static boolean here() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && (DragonDeep.here(level) || also.getAsBoolean());
    }

    /** How well somebody sees in the dark now, from 0 to 1. */
    private static float eyes(LivingEntity who, float partial) {
        return who.hasEffect(MobEffects.NIGHT_VISION) && !who.hasEffect(MobEffects.DARKNESS) ? Math.clamp(GameRenderer.nightVisionScale(who, partial), 0, 1) : 0;
    }

    public static float shader() {
        if (!here() || !(Minecraft.getInstance().getCameraEntity() instanceof LivingEntity who)) return 0;
        // what stands there is as high as a tower, and has to be seen from the other side of the floor
        if (also.getAsBoolean()) return 0.2F;
        // also for eyes that see in the dark the sky of the pack is covered, far beyond what one can make out
        return Math.max(0.11F, SHADER * (1 - eyes(who, 1)));
    }

    /** ticks since the light in the hand has begun to fail, or -1 */
    private static int fails = -1;

    public static void fail(int since) {
        fails = since;
    }

    public static void tick() {
        if (fails >= 0 && ++fails > dragondeep.noise.Dread.FAILS) fails = -1;
    }

    /** Whether the light in the hand is out now: a shader pack lights by what one holds and has to be told. */
    public static boolean out() {
        return fails >= 0 && dragondeep.noise.Dread.flame(fails) == 0;
    }

    /** The air has no light of its own: far away there is nothing. Who sees in the dark sees the hue of each land, but not the glare that the game makes of any fog then. */
    static void fog(ViewportEvent.ComputeFogColor event) {
        if (!(event.getCamera().entity() instanceof LivingEntity who) || !DragonDeep.here(who.level())) return;
        float most = Math.max(event.getRed(), Math.max(event.getGreen(), event.getBlue()));
        if (most <= 0) return;
        float eyes = eyes(who, (float) event.getPartialTick()), less = (BLACK + (SEEN - BLACK) * eyes) / most;
        event.setRed(event.getRed() * less);
        event.setGreen(event.getGreen() * less);
        event.setBlue(event.getBlue() * less);
    }

    /** Where the ground ends ash comes up from below and shines a little: whoever has no light, or walks faster than it reaches, sees that there is nothing before them. */
    static void edges(ClientLevel level, LocalPlayer player) {
        if (player.isSpectator() || player.isInWater() || player.tickCount % 2 != 0) return;
        RandomSource dice = level.getRandom();
        int feet = (int) Math.floor(player.getY() + 0.01);
        for (int i = 0; i < 7; i++) {
            double a = Math.atan2(player.getZ() - player.zo, player.getX() - player.xo) + dice.nextGaussian() * 1.3, r = 1.5 + dice.nextDouble() * 6.5;
            int x = (int) Math.floor(player.getX() + Math.cos(a) * r), z = (int) Math.floor(player.getZ() + Math.sin(a) * r);
            int from = deep(level, x, feet + 1, z);
            if (from < 0) continue;
            // only along the edge itself, on the side of whoever could fall
            int bx = x - (int) Math.round(Math.cos(a)), bz = z - (int) Math.round(Math.sin(a));
            if (bx == x && bz == z || deep(level, bx, feet + 1, bz) >= 0) continue;
            level.addParticle(Content.MOTE.get(), x + dice.nextDouble(), feet - 0.6 - dice.nextDouble(), z + dice.nextDouble(), 0, 0.045 + dice.nextDouble() * 0.02, 0);
            return;
        }
    }

    /** @return how deep one falls there, or -1 when it does no harm */
    private static int deep(ClientLevel level, int x, int y, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y, z);
        for (int down = 0; down < 6; down++, p.move(0, -1, 0)) if (!level.getFluidState(p).isEmpty() || !level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return -1;
        return 6;
    }
}
