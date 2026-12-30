package dragonelements.earth;

import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Layers of rock, like the ones of the mesas, or grey ones for the mountains; and crystals. */
final class Strata {
    private static final Block[] MESA = {Blocks.TERRACOTTA, Blocks.DYED_TERRACOTTA.orange(), Blocks.DYED_TERRACOTTA.orange(), Blocks.DYED_TERRACOTTA.yellow(), Blocks.TERRACOTTA, Blocks.DYED_TERRACOTTA.white(),
            Blocks.DYED_TERRACOTTA.lightGray(), Blocks.TERRACOTTA, Blocks.DYED_TERRACOTTA.red(), Blocks.DYED_TERRACOTTA.red(), Blocks.DYED_TERRACOTTA.brown(), Blocks.DYED_TERRACOTTA.orange()};
    private static final Block[] MOUNTAIN = {Blocks.STONE, Blocks.ANDESITE, Blocks.STONE, Blocks.TUFF, Blocks.TUFF, Blocks.STONE, Blocks.GRANITE, Blocks.ANDESITE, Blocks.DEEPSLATE, Blocks.STONE, Blocks.DIORITE, Blocks.TUFF};

    private Strata() {
    }

    static BlockState at(boolean mesa, double x, int y, double z) {
        Block[] layers = mesa ? MESA : MOUNTAIN;
        return layers[Math.floorMod(y + Mth.floor(1.4 * Math.sin(x * 0.11) + 1.4 * Math.cos(z * 0.13)), layers.length)].defaultBlockState();
    }

    /** One crystal: six sides, a sharp point, light in its core. */
    record Crystal(double x, double y, double z, double dx, double dy, double dz, double length, double radius) {
        static Crystal of(double x, double y, double z, double dx, double dy, double dz, double length, double radius) {
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            return new Crystal(x, y, z, dx / d, dy / d, dz / d, length, radius);
        }

        /** Depth under the skin of the crystal, or less than 0 outside of it. */
        double depth(double px, double py, double pz) {
            double ax = px - this.x, ay = py - this.y, az = pz - this.z, t = ax * this.dx + ay * this.dy + az * this.dz;
            if (t < -2 || t > this.length) return -1;
            double ox = ax - t * this.dx, oy = ay - t * this.dy, oz = az - t * this.dz;
            double size = this.radius * Math.min(1, (this.length - t) / (this.radius * 1.9)) + 0.3;
            if (ox * ox + oy * oy + oz * oz > size * size * 1.4) return -1;
            // two axes across it
            double ux = -this.dz, uz = this.dx, un = Math.hypot(ux, uz);
            if (un < 0.05) {
                ux = 1;
                uz = 0;
            } else {
                ux /= un;
                uz /= un;
            }
            double vx = this.dy * uz, vy = this.dz * ux - this.dx * uz, vz = -this.dy * ux;
            double u = ox * ux + oz * uz, v = ox * vx + oy * vy + oz * vz;
            double hex = Math.max(Math.abs(v), Math.max(Math.abs(v * 0.5 + u * 0.866), Math.abs(v * 0.5 - u * 0.866)));
            return size - hex;
        }
    }

    static BlockState crystal(double depth, int dice) {
        if (depth < 0.95) return (dice % 7 < 3 ? Blocks.STAINED_GLASS.purple() : dice % 7 == 3 ? Blocks.STAINED_GLASS.magenta() : Blocks.AMETHYST_BLOCK).defaultBlockState();
        return (dice % 3 == 0 ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.AMETHYST_BLOCK).defaultBlockState();
    }
}
