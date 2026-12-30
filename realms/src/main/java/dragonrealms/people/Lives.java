package dragonrealms.people;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What is worth remembering of who lives at every spot. People are not kept with the chunks: whoever was there comes back out of this and of the spot,
 * so nobody is ever lost or seen twice.
 */
public final class Lives extends SavedData {
    /** One spot. The person of a number is always the same one; the next number is somebody else. */
    static final class Life {
        static final Codec<Life> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("number").forGetter(l -> l.number), Codec.LONG.optionalFieldOf("died", 0L).forGetter(l -> l.died),
                ItemStack.CODEC.listOf().optionalFieldOf("pockets").forGetter(l -> java.util.Optional.ofNullable(l.pockets).map(p -> p.stream().filter(s -> !s.isEmpty()).toList())), Codec.LONG.optionalFieldOf("filled", 0L).forGetter(l -> l.filled),
                Codec.LONG.optionalFieldOf("day", -1L).forGetter(l -> l.day), Codec.INT.listOf().optionalFieldOf("sold", List.of()).forGetter(l -> l.sold),
                Till.Book.CODEC.optionalFieldOf("till").forGetter(l -> l.till.empty() ? java.util.Optional.empty() : java.util.Optional.of(l.till))).apply(i, Life::new));
        /** which one of all who have lived here */
        int number;
        /** game time at which the last one died, 0 if somebody lives */
        long died;
        /** what is left in the pockets, null if nobody has touched them; and the day when they were filled */
        List<ItemStack> pockets;
        long filled;
        /** day of the stock of the shop, and how many of each thing have been sold in it */
        long day;
        List<Integer> sold;
        /** what they have bought themselves */
        Till.Book till;

        private Life(int number, long died, java.util.Optional<List<ItemStack>> pockets, long filled, long day, List<Integer> sold, java.util.Optional<Till.Book> till) {
            this.till = till.orElseGet(Till.Book::new);
            this.number = number;
            this.died = died;
            this.pockets = pockets.<List<ItemStack>>map(ArrayList::new).orElse(null);
            this.filled = filled;
            this.day = day;
            this.sold = new ArrayList<>(sold);
        }

        Life() {
            this(0, 0, java.util.Optional.empty(), 0, -1, List.of(), java.util.Optional.empty());
        }

        /** Somebody else from now on. */
        void next() {
            this.number++;
            this.died = 0;
            this.pockets = null;
            this.day = -1;
            this.sold = new ArrayList<>();
            this.till = new Till.Book();
        }
    }

    private record Entry(BlockPos spot, Life life) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("spot").forGetter(Entry::spot), Life.CODEC.fieldOf("life").forGetter(Entry::life)).apply(i, Entry::new));
    }

    private static final Codec<Lives> CODEC = Entry.CODEC.listOf().xmap(Lives::new, l -> l.all.entrySet().stream().map(e -> new Entry(e.getKey(), e.getValue())).toList());
    public static final SavedDataType<Lives> TYPE = new SavedDataType<>(DragonRealms.id("lives"), Lives::new, CODEC, null);

    private final Map<BlockPos, Life> all = new HashMap<>();

    public Lives() {
    }

    private Lives(List<Entry> entries) {
        for (Entry entry : entries) this.all.put(entry.spot, entry.life);
    }

    static Lives of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** To read; to change it, call {@link #setDirty} afterwards. */
    Life at(BlockPos spot) {
        return this.all.computeIfAbsent(spot.immutable(), _ -> new Life());
    }
}
