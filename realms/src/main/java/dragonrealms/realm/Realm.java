package dragonrealms.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonheroes.Race;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.function.Function;

/**
 * A place where people live. It says all about itself: spots carry a copy, and that is how the world gets to know it.
 *
 * @param centre the middle of the main square, on the ground; also what tells one from another
 * @param race   lineage of nearly all who live there (towns and cities have some of others)
 * @param seed   for names and everything else that must come out the same again
 */
public record Realm(Kind kind, Race race, Faith faith, BlockPos centre, long seed) {
    private static <E extends Enum<E>> Codec<E> byName(E[] all, Function<E, String> id) {
        return Codec.STRING.xmap(s -> java.util.Arrays.stream(all).filter(e -> id.apply(e).equals(s)).findFirst().orElse(all[0]), id);
    }

    public static final Codec<Realm> CODEC = RecordCodecBuilder.create(i -> i.group(byName(Kind.values(), Kind::id).fieldOf("kind").forGetter(Realm::kind), byName(Race.values(), Race::id).fieldOf("race").forGetter(Realm::race),
            byName(Faith.values(), Faith::id).fieldOf("faith").forGetter(Realm::faith), BlockPos.CODEC.fieldOf("centre").forGetter(Realm::centre), Codec.LONG.fieldOf("seed").forGetter(Realm::seed)).apply(i, Realm::new));

    /** Within its limits, whatever the height. */
    public boolean contains(Vec3 at) {
        double dx = at.x - this.centre.getX() - 0.5, dz = at.z - this.centre.getZ() - 0.5;
        return dx * dx + dz * dz <= (double) this.kind.radius * this.kind.radius && Math.abs(at.y - this.centre.getY()) < 80;
    }

    public String name() {
        return Names.realm(this);
    }
}
