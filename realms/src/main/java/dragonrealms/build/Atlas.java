package dragonrealms.build;

import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The map of a place, to be sent to those who look at it. All coordinates count from its centre.
 *
 * @param radius from the centre to the rim
 * @param pixels {@link #side} by side of them, x first, four in a byte: ask {@link #pixel}
 * @param gate   the threshold of the main gate, or null if the place has no walls
 */
public record Atlas(int radius, List<House> houses, byte[] pixels, @Nullable BlockPos gate) {
    /** what the ground is, two blocks by two */
    public static final int GREEN = Guide.GREEN, STREET = Guide.STREET, WALL = Guide.WALL, WATER = Guide.WATER;

    /**
     * What a building covers. The secret ways are not on the map.
     *
     * @param x    its western edge @param z its northern edge @param w from west to east @param d from north to south
     * @param kind as in {@code building.dragon_realms.<kind>}
     * @param doorX where one stands before its door @param doorZ the same
     */
    public record House(int x, int z, int w, int d, String kind, int doorX, int doorZ) {
        public static final StreamCodec<ByteBuf, House> STREAM_CODEC = StreamCodec.of((buf, h) -> {
            for (int i : new int[]{h.x, h.z, h.w, h.d, h.doorX, h.doorZ}) buf.writeShort(i);
            ByteBufCodecs.STRING_UTF8.encode(buf, h.kind);
        }, buf -> {
            int x = buf.readShort(), z = buf.readShort(), w = buf.readShort(), d = buf.readShort(), a = buf.readShort(), b = buf.readShort();
            return new House(x, z, w, d, ByteBufCodecs.STRING_UTF8.decode(buf), a, b);
        });
    }

    public static final StreamCodec<ByteBuf, Atlas> STREAM_CODEC = StreamCodec.of((buf, a) -> {
        ByteBufCodecs.VAR_INT.encode(buf, a.radius);
        House.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, a.houses);
        ByteBufCodecs.BYTE_ARRAY.encode(buf, a.pixels);
        buf.writeBoolean(a.gate != null);
        if (a.gate != null) BlockPos.STREAM_CODEC.encode(buf, a.gate);
    }, buf -> new Atlas(ByteBufCodecs.VAR_INT.decode(buf), House.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf), ByteBufCodecs.BYTE_ARRAY.decode(buf), buf.readBoolean() ? BlockPos.STREAM_CODEC.decode(buf) : null));

    /** The map of a place, or null while it is being worked out (ask again a second later) and for places that nobody knows the drawing of. */
    @Nullable
    public static Atlas of(ServerLevel level, Realm realm) {
        Guide guide = Guides.of(level, realm);
        return guide == null ? null : of(guide);
    }

    static Atlas of(Guide guide) {
        List<House> houses = new ArrayList<>();
        for (Guide.Lodge l : guide.lodges) {
            // only what has walls: the yard is green
            int x0 = 999, z0 = 999, x1 = -999, z1 = -999;
            for (int i = l.cells().nextSetBit(0); i >= 0; i = l.cells().nextSetBit(i + 1)) {
                int a = i / l.d(), b = i % l.d(), x = l.x() + turnX(l, a, b), z = l.z() + turnZ(l, a, b);
                x0 = Math.min(x0, x);
                x1 = Math.max(x1, x);
                z0 = Math.min(z0, z);
                z1 = Math.max(z1, z);
            }
            if (x0 > x1) continue;
            BlockPos door = l.door() == null ? new BlockPos((x0 + x1) / 2, 0, (z0 + z1) / 2) : l.door();
            houses.add(new House(x0, z0, x1 - x0 + 1, z1 - z0 + 1, l.id(), door.getX(), door.getZ()));
        }
        Outline walls = Outline.of(guide.kind, guide.seed);
        if (walls != null) return new Atlas(guide.radius, List.copyOf(houses), guide.map, walls.plan(walls.gates.getFirst().side(), 1, walls.gates.getFirst().out()));
        var out = CityShape.gate(guide.seed);
        return new Atlas(guide.radius, List.copyOf(houses), guide.map, guide.kind.walled() ? new BlockPos(out.getStepX() * CityShape.wall(guide.kind), 1, out.getStepZ() * CityShape.wall(guide.kind)) : null);
    }

    private static int turnX(Guide.Lodge l, int x, int z) {
        return switch (l.turn()) {
            case NONE -> x;
            case CLOCKWISE_90 -> -z;
            case CLOCKWISE_180 -> -x;
            case COUNTERCLOCKWISE_90 -> z;
        };
    }

    private static int turnZ(Guide.Lodge l, int x, int z) {
        return switch (l.turn()) {
            case NONE -> z;
            case CLOCKWISE_90 -> x;
            case CLOCKWISE_180 -> -z;
            case COUNTERCLOCKWISE_90 -> -x;
        };
    }

    /** pixels in a row */
    public int side() {
        return this.radius + 1;
    }

    /** @param i from the west @param j from the north; the first one covers the blocks -radius and -radius + 1 */
    public int pixel(int i, int j) {
        int at = i * this.side() + j;
        return this.pixels[at >> 2] >> (at & 3) * 2 & 3;
    }
}
