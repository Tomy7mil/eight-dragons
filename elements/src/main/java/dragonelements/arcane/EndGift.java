package dragonelements.arcane;

import com.iafenvoy.iceandfire.data.DragonColor;
import com.mojang.serialization.Codec;
import dragonelements.DragonElements;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * What the dragon of the End leaves to everybody who fought it, each time that one is killed: an egg of an arcane dragon, scales of its colour,
 * blood and a heart. It is the only way to get the first of these eggs. Those who fell in the fight get theirs too, wherever they are,
 * or as soon as they are in the world again.
 */
@EventBusSubscriber(modid = DragonElements.ID)
public final class EndGift {
    private static final String FALLEN = "dragon_elements:fallen", GIVEN = "dragon_elements:given";
    /** the island is about this wide: whoever is on it takes part */
    private static final double REACH = 192;
    public static final int SCALES = 12, BLOOD = 8, HEARTS = 1;

    /** Gifts for those who are not here to take them. */
    static final class Owed extends SavedData {
        private static final Codec<Owed> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).xmap(Owed::new, o -> Map.copyOf(o.gifts));
        private static final SavedDataType<Owed> TYPE = new SavedDataType<>(DragonElements.id("arcane_gifts"), Owed::new, CODEC, null);
        private final Map<UUID, Integer> gifts = new HashMap<>();

        Owed() {
        }

        private Owed(Map<UUID, Integer> gifts) {
            this.gifts.putAll(gifts);
        }

        static Owed of(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(TYPE);
        }

        void add(UUID who) {
            this.gifts.merge(who, 1, Integer::sum);
            this.setDirty();
        }

        int take(UUID who) {
            Integer count = this.gifts.remove(who);
            if (count == null) return 0;
            this.setDirty();
            return count;
        }
    }

    private EndGift() {
    }

    private static Set<UUID> fallen(EnderDragon dragon) {
        String names = dragon.getPersistentData().getStringOr(FALLEN, "");
        return names.isEmpty() ? new LinkedHashSet<>() : Arrays.stream(names.split(",")).map(UUID::fromString).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** Somebody dies while a dragon lives: it remembers them. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
        for (EnderDragon dragon : level.getDragons()) {
            if (dragon.dragonDeathTime > 0 || !near(player, dragon)) continue;
            Set<UUID> fallen = fallen(dragon);
            if (fallen.add(player.getUUID())) dragon.getPersistentData().putString(FALLEN, fallen.stream().map(UUID::toString).collect(Collectors.joining(",")));
        }
    }

    private static boolean near(ServerPlayer player, EnderDragon dragon) {
        double x = player.getX() - dragon.getX(), z = player.getZ() - dragon.getZ();
        return x * x + z * z < REACH * REACH;
    }

    /** In the last light of the dying dragon, once. */
    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof EnderDragon dragon) || dragon.dragonDeathTime < 170 || !(dragon.level() instanceof ServerLevel level) || dragon.getPersistentData().getBooleanOr(GIVEN, false)) return;
        dragon.getPersistentData().putBoolean(GIVEN, true);
        Set<UUID> fallen = fallen(dragon);
        for (ServerPlayer player : level.players()) {
            if (!near(player, dragon) || player.isSpectator() || !player.isAlive()) continue;
            fallen.remove(player.getUUID());
            give(player, "gift");
        }
        for (UUID who : fallen) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(who);
            if (player != null && player.isAlive() && !player.isSpectator()) give(player, "gift.fallen");
            else {
                Owed.of(level.getServer()).add(who);
                if (player != null) player.sendSystemMessage(text("gift.waits"));
            }
        }
    }

    /** Those who were away when their dragon fell. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 60 != 20 || !player.isAlive() || player.isSpectator()) return;
        for (int i = Owed.of(player.level().getServer()).take(player.getUUID()); i > 0; i--) give(player, "gift.fallen");
    }

    public static void give(ServerPlayer player, String said) {
        DragonColor color = ArcaneElement.SET.colors.get(player.getRandom().nextInt(ArcaneElement.SET.colors.size()));
        keepSafe(player, color.getEggItem(), 1);
        keepSafe(player, color.getScaleItem(), SCALES);
        keepSafe(player, ArcaneElement.SET.blood.get(), BLOOD);
        keepSafe(player, ArcaneElement.SET.heart.get(), HEARTS);
        player.sendSystemMessage(text(said));
        player.sendSystemMessage(Component.translatable("message." + DragonElements.ID + ".gift.hatch").withStyle(ChatFormatting.GRAY));
        ServerLevel level = player.level();
        level.sendParticles(new StarParticleType(1.2F), player.getX(), player.getY(0.6), player.getZ(), 40, 0.5, 0.7, 0.5, 0.06);
        level.playSound(null, player.blockPosition(), ArcaneElement.CHIME, SoundSource.PLAYERS, 1.2F, 0.9F);
    }

    private static Component text(String key) {
        return Component.translatable("message." + DragonElements.ID + "." + key).withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    /** Into the bag, or at their feet, where it waits only for them: it does not fall, burn or vanish. */
    private static void keepSafe(LivingEntity to, ItemLike what, int count) {
        ItemStack stack = new ItemStack(what);
        for (int left = count; left > 0; ) {
            ItemStack part = stack.copyWithCount(Math.min(left, stack.getMaxStackSize()));
            left -= part.getCount();
            if (to instanceof ServerPlayer player && player.getInventory().add(part) && part.isEmpty()) continue;
            ItemEntity item = new ItemEntity(to.level(), to.getX(), to.getY() + 0.4, to.getZ(), part, 0, 0, 0);
            item.setUnlimitedLifetime();
            item.setPermanentlyInvulnerable(true);
            item.setNoGravity(true);
            item.setGlowingTag(true);
            item.setTarget(to.getUUID());
            to.level().addFreshEntity(item);
        }
    }
}
