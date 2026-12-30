package dragonheroes.tomb;

import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.world.phys.Vec3;
import dragonheroes.Config;
import dragonheroes.Content;
import dragonheroes.DragonHeroes;
import dragonheroes.Runes;
import dragonheroes.Traits;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import org.jspecify.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** When somebody dies, what would lie around goes into a grave. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Tombs {
    /** What somebody had a moment ago. */
    private static final class Before {
        final Map<String, ItemStack> places = new HashMap<>();
        int experience, orbs;
    }

    private static final Map<UUID, Before> BEFORE = new HashMap<>();
    private static final int MOST = 8;

    private Tombs() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Config.TOMB.get()) return;
        Before before = new Before();
        Map<String, ItemStack> places = before.places;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) places.put("i " + i, stack.copy());
        }
        var curios = CuriosApi.getCuriosInventoryOrNull(player);
        if (curios != null) curios.getCurios().forEach((id, handler) -> {
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack stack = handler.getStacks().getStackInSlot(i);
                if (!stack.isEmpty()) places.put("c " + id + " " + i, stack.copy());
            }
        });
        int level = player.experienceLevel;
        double points = level <= 16 ? level * level + 6 * level : level <= 31 ? 2.5 * level * level - 40.5 * level + 360 : 4.5 * level * level - 162.5 * level + 2220;
        before.experience = (int) points + (int) (player.experienceProgress * player.getXpNeededForNextLevel());
        BEFORE.put(player.getUUID(), before);
    }

    /** This comes before the drops: whether it goes to the grave or lies around is decided there. Whoever would drop none (rules, other mods) puts none in the grave. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onExperience(LivingExperienceDropEvent event) {
        Before before = event.getEntity() instanceof ServerPlayer player ? BEFORE.get(player.getUUID()) : null;
        if (before == null) return;
        before.orbs = event.getDroppedExperience();
        event.setDroppedExperience(0);
    }

    /** After everybody else: the slots of other mods have been emptied into the drops by now. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Before before = BEFORE.remove(player.getUUID());
        if (before == null) return;
        if (event.isCanceled() || !bury(player, before, event)) ExperienceOrb.award(player.level(), player.position(), before.orbs);
    }

    private static boolean bury(ServerPlayer player, Before before, LivingDropsEvent event) {
        List<TombBlockEntity.Kept> things = new ArrayList<>();
        Map<String, ItemStack> places = before.places;
        for (var drop : event.getDrops()) {
            ItemStack stack = drop.getItem().copy();
            if (stack.isEmpty()) continue;
            String place = places.entrySet().stream().filter(e -> ItemStack.matches(e.getValue(), stack)).map(Map.Entry::getKey).findFirst().orElse("");
            places.remove(place);
            things.add(new TombBlockEntity.Kept(stack, place));
        }
        if (things.isEmpty()) return false;
        ServerLevel level = player.level();
        BlockPos from = player.blockPosition(), ground = Runes.ground(player);
        BlockPos pos = place(level, ground != null && from.getY() < level.getMinY() + 2 ? ground : from);
        level.setBlock(pos, Content.TOMB.get().defaultBlockState().setValue(TombBlock.FACING, player.getDirection().getOpposite()), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(pos) instanceof TombBlockEntity tomb)) return false;
        var race = Traits.race(player);
        tomb.fill(player, race == null ? "" : race.id(), things, before.orbs > 0 ? before.experience : 0);
        level.sendBlockUpdated(pos, tomb.getBlockState(), tomb.getBlockState(), Block.UPDATE_CLIENTS);
        // only now that all is safe in the grave
        event.getDrops().clear();
        List<Runes.Mark> marks = new ArrayList<>(player.getData(Content.TOMBS));
        marks.add(new Runes.Mark(level.dimension().identifier().toString(), pos, things.size()));
        player.setData(Content.TOMBS, List.copyOf(marks.subList(Math.max(0, marks.size() - MOST), marks.size())));
        player.sendSystemMessage(Component.translatable("message." + DragonHeroes.ID + ".tomb", pos.getX(), pos.getY(), pos.getZ()).withColor(0xC8D8E8));
        return true;
    }

    /** The closest place that can hold it, better one with ground below. */
    private static BlockPos place(ServerLevel level, BlockPos from) {
        from = from.atY(Math.clamp(from.getY(), level.getMinY() + 1, level.getMaxY() - 1));
        BlockPos best = null;
        double score = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-4, -4, -4), from.offset(4, 4, 4))) {
            if (level.isOutsideBuildHeight(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (!state.canBeReplaced() || state.hasBlockEntity()) continue;
            double s = pos.distSqr(from) + (level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP) ? 0 : 20) + (state.getFluidState().isEmpty() ? 0 : 6);
            if (s < score) {
                score = s;
                best = pos.immutable();
            }
        }
        if (best != null) return best;
        // walled in: the first height above where there is room
        for (BlockPos.MutableBlockPos up = from.mutable(); up.getY() < level.getMaxY(); up.move(0, 1, 0)) if (level.getBlockState(up).canBeReplaced()) return up.immutable();
        return from;
    }

    /** Close to one of their tombs: if the stone is gone, by whatever means, it stands again with all that it kept. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 40 != 10) return;
        List<Runes.Mark> marks = player.getData(Content.TOMBS);
        if (marks.isEmpty()) return;
        ServerLevel level = player.level();
        String dimension = level.dimension().identifier().toString();
        Graves graves = Graves.of(level);
        List<Runes.Mark> now = new ArrayList<>(marks);
        for (Runes.Mark mark : marks) {
            BlockPos pos = mark.pos();
            if (!mark.dimension().equals(dimension) || player.distanceToSqr(Vec3.atCenterOf(pos)) > 64 * 64 || !level.isLoaded(pos)) continue;
            Graves.Grave grave = graves.at(pos);
            if (level.getBlockEntity(pos) instanceof TombBlockEntity tomb) {
                // from before there were copies
                if (grave == null) tomb.copy();
                continue;
            }
            now.remove(mark);
            if (grave == null) continue;
            BlockPos to = place(level, pos);
            graves.drop(pos);
            level.setBlock(to, Content.TOMB.get().defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(to) instanceof TombBlockEntity tomb) tomb.fill(grave);
            else graves.keep(grave);
            level.sendBlockUpdated(to, level.getBlockState(to), level.getBlockState(to), Block.UPDATE_CLIENTS);
            now.add(new Runes.Mark(dimension, to, grave.things().size()));
        }
        if (!now.equals(marks)) player.setData(Content.TOMBS, List.copyOf(now));
    }

    /** Where somebody lies in this world, for the maps: whose it is and the name on the stone. */
    public record Stone(BlockPos pos, UUID owner, String name) {
    }

    public static java.util.List<Stone> stones(ServerLevel level) {
        return Graves.of(level).all().stream().map(g -> new Stone(g.pos(), g.owner(), g.name())).toList();
    }

    static void forget(ServerLevel level, @Nullable UUID owner, BlockPos pos) {
        ServerPlayer player = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        if (player == null) return;
        String dimension = level.dimension().identifier().toString();
        player.setData(Content.TOMBS, player.getData(Content.TOMBS).stream().filter(m -> !(m.pos().equals(pos) && m.dimension().equals(dimension))).toList());
    }
}
