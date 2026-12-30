package dragonheroes.tomb;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonheroes.DragonHeroes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A second copy of every tomb of a dimension, apart from its block: whatever happens to the stone, what it kept is not lost. */
final class Graves extends SavedData {
    record Grave(BlockPos pos, UUID owner, String name, String race, int experience, List<TombBlockEntity.Kept> things) {
        static final Codec<Grave> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("pos").forGetter(Grave::pos), UUIDUtil.CODEC.fieldOf("owner").forGetter(Grave::owner), Codec.STRING.fieldOf("name").forGetter(Grave::name),
                Codec.STRING.fieldOf("race").forGetter(Grave::race), Codec.INT.fieldOf("experience").forGetter(Grave::experience), TombBlockEntity.Kept.CODEC.listOf().fieldOf("things").forGetter(Grave::things)).apply(i, Grave::new));
    }

    private static final Codec<Graves> CODEC = Grave.CODEC.listOf().xmap(Graves::new, g -> List.copyOf(g.graves.values()));
    private static final SavedDataType<Graves> TYPE = new SavedDataType<>(DragonHeroes.id("graves"), Graves::new, CODEC, null);

    private final Map<BlockPos, Grave> graves = new HashMap<>();

    Graves() {
    }

    private Graves(List<Grave> graves) {
        for (Grave grave : graves) this.graves.put(grave.pos, grave);
    }

    static Graves of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    @Nullable
    Grave at(BlockPos pos) {
        return this.graves.get(pos);
    }

    java.util.Collection<Grave> all() {
        return List.copyOf(this.graves.values());
    }

    void keep(Grave grave) {
        this.graves.put(grave.pos, grave);
        this.setDirty();
    }

    void drop(BlockPos pos) {
        if (this.graves.remove(pos) != null) this.setDirty();
    }
}
