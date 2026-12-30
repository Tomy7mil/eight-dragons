package dragonheroes.tale;

import dragonheroes.DragonHeroes;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;

/** What happens in the story, in the order in which it is told on the screen. */
public record News(List<Bit> bits) implements CustomPacketPayload {
    /** a mission is done; several at once; a chapter ends; one begins; there is something new to do; the book knows the player already; the story is offered; somebody is ahead */
    public static final int DONE = 0, SUM = 1, END = 2, OPEN = 3, FRESH = 4, KNOWN = 5, OFFER = 6, AHEAD = 7;

    /** @param what mission or chapter; of several, with commas @param by who did it, if it was another player @param n runes, or how many */
    public record Bit(int kind, String what, String by, int n) {
        static final StreamCodec<ByteBuf, Bit> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Bit::kind, ByteBufCodecs.stringUtf8(2048), Bit::what, ByteBufCodecs.stringUtf8(64), Bit::by, ByteBufCodecs.VAR_INT, Bit::n, Bit::new);
    }

    public static final Type<News> TYPE = new Type<>(DragonHeroes.id("tale_news"));
    public static final StreamCodec<ByteBuf, News> CODEC = Bit.CODEC.apply(ByteBufCodecs.list(32)).map(News::new, News::bits);

    @Override
    public Type<News> type() {
        return TYPE;
    }

    /** What a player does with the story: see {@link Tales#act}. */
    public record Act(String what, String id) implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(DragonHeroes.id("tale_act"));
        public static final StreamCodec<ByteBuf, Act> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Act::what, ByteBufCodecs.stringUtf8(96), Act::id, Act::new);

        @Override
        public Type<Act> type() {
            return TYPE;
        }
    }

    /** Another player who follows the story. @param done how many missions */
    public record Mate(UUID id, String name, int done, String chapter) {
        static final StreamCodec<ByteBuf, Mate> CODEC = StreamCodec.composite(net.minecraft.core.UUIDUtil.STREAM_CODEC, Mate::id, ByteBufCodecs.stringUtf8(64), Mate::name, ByteBufCodecs.VAR_INT, Mate::done, ByteBufCodecs.stringUtf8(16), Mate::chapter, Mate::new);
    }

    /** What only the server knows of a page: how something is made, and how far the others are. */
    public record Page(String mission, List<ItemStack> recipe, List<Mate> mates) implements CustomPacketPayload {
        public static final Type<Page> TYPE = new Type<>(DragonHeroes.id("tale_page"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Page> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(96), Page::mission, ItemStack.OPTIONAL_LIST_STREAM_CODEC, Page::recipe, Mate.CODEC.apply(ByteBufCodecs.list(64)), Page::mates, Page::new);

        @Override
        public Type<Page> type() {
            return TYPE;
        }
    }
}
