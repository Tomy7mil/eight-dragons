package olympus.boss;

import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import olympus.Olympus;

import java.util.HashMap;
import java.util.Map;

/** How many times each player has beaten each boss. The player's own game knows it too, for the book. */
public final class Defeated {
    public static final DeferredRegister<AttachmentType<?>> REGISTER = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Olympus.ID);
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<Map<String, Integer>>> DATA = REGISTER.register("defeated",
            () -> AttachmentType.<Map<String, Integer>>builder(() -> Map.of()).serialize(Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("bosses"))
                    .sync((holder, to) -> holder == to, ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT)).copyOnDeath().build());

    private Defeated() {
    }

    public static int count(Player player, BossKind kind) {
        return player.getData(DATA).getOrDefault(kind.id(), 0);
    }

    static void add(ServerPlayer player, BossKind kind) {
        set(player, kind, count(player, kind) + 1);
    }

    public static void set(ServerPlayer player, BossKind kind, int times) {
        Map<String, Integer> now = new HashMap<>(player.getData(DATA));
        if (times <= 0) now.remove(kind.id());
        else now.put(kind.id(), times);
        player.setData(DATA, now);
        BossTrigger.fire(player);
    }

    /** @return how many of those that one of the two books tells about */
    public static int total(Player player, boolean north) {
        int n = 0;
        for (BossKind kind : BossKind.values()) if (kind.north() == north && count(player, kind) > 0) n++;
        return n;
    }

    /** @return how many different bosses the player has beaten */
    public static int total(Player player) {
        return player.getData(DATA).size();
    }
}
