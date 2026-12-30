package dragondeep.world;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.block.Shy;
import dragondeep.block.VineBlock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;

/**
 * The Echo was lighter once. A piece of it that was made in those days is made over when it is read again: most of the lanterns, windows and beads that nobody had set up are dead,
 * and its light, which is kept in the file as well, is reckoned anew. What players have built and lit is left as it is.
 */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class Dusk {
    /** above this height a stone that watches still shines: nobody finds the way by it */
    private static final int HIGH = 96;

    private Dusk() {
    }

    @SubscribeEvent
    public static void onLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && DragonDeep.here(level) && event.getChunk() instanceof LevelChunk chunk && !chunk.hasData(Content.DUSK)) chunk.setData(Content.DUSK, true);
    }

    /** Works on what has been read from the file, before the game makes blocks of it. */
    public static void darken(CompoundTag chunk) {
        if (chunk.getCompoundOrEmpty("neoforge:attachments").contains(Content.DUSK.getId().toString())) return;
        chunk.remove("isLightOn");
        int x = chunk.getIntOr("xPos", 0), z = chunk.getIntOr("zPos", 0);
        // where something has been built the lights show the way to it
        boolean built = chunk.getCompoundOrEmpty("structures").getCompoundOrEmpty("References").keySet().stream().anyMatch(k -> k.startsWith("dragon_"));
        ListTag sections = chunk.getListOrEmpty("sections");
        for (int i = 0; i < sections.size(); i++) {
            CompoundTag section = sections.getCompoundOrEmpty(i);
            section.remove("BlockLight");
            section.remove("SkyLight");
            if (built) continue;
            int y = section.getByteOr("Y", (byte) 0), dice = Math.floorMod((x * 31 + z) * 31 + y * 17 + (x ^ z), 24);
            ListTag palette = section.getCompoundOrEmpty("block_states").getListOrEmpty("palette");
            for (int k = 0; k < palette.size(); k++) {
                Tag was = palette.get(k);
                BlockState state = BlockState.CODEC.parse(NbtOps.INSTANCE, was).result().orElse(null);
                if (state == null) continue;
                BlockState is = darker(state, y << 4, dice);
                if (is != state) palette.set(k, BlockState.CODEC.encodeStart(NbtOps.INSTANCE, is).result().orElse(was));
            }
        }
    }

    private static BlockState darker(BlockState s, int y, int dice) {
        if (s.is(Content.LIGHT_VINE.get())) return s.setValue(VineBlock.LIT, false);
        boolean dead = s.is(Content.PALE_LANTERN.get()) ? dice % 8 != 0 : s.is(Content.EMBER_STAR.get()) ? dice % 6 != 0 : s.is(Content.STAR.get()) && (y < HIGH || dice % 4 != 0);
        // what is steady has been set up by somebody
        return !dead || s.getValue(Shy.STEADY) ? s : s.setValue(Shy.LIT, false).setValue(Shy.STEADY, true);
    }
}
