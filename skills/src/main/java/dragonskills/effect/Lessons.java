package dragonskills.effect;

import dragonskills.DragonSkills;
import dragonskills.Progress;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.StatAwardEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.brewing.PlayerBrewedPotionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.AnvilCraftEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEnchantItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** What teaches besides fighting, casting and the trades that have a class of their own: living in the world. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class Lessons {
    /** travelled centimetres for a point of experience */
    private static final Map<Identifier, Integer> RIDDEN = Map.of(Stats.HORSE_ONE_CM, 6000, Stats.PIG_ONE_CM, 3000, Stats.STRIDER_ONE_CM, 4000, Stats.BOAT_ONE_CM, 12000, Stats.HAPPY_GHAST_ONE_CM, 12000, Stats.NAUTILUS_ONE_CM, 6000),
            ROAMED = Map.of(Stats.SWIM_ONE_CM, 4000, Stats.WALK_UNDER_WATER_ONE_CM, 4000, Stats.CLIMB_ONE_CM, 1500, Stats.AVIATE_ONE_CM, 40000, Stats.SPRINT_ONE_CM, 30000);

    private Lessons() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onStat(StatAwardEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getStat().getType() != Stats.CUSTOM || !(event.getStat().getValue() instanceof Identifier what)) return;
        int value = event.getValue();
        Integer ridden = RIDDEN.get(what), roamed = ROAMED.get(what);
        if (ridden != null) Memory.of(player).save("ride", value / (float) ridden, player);
        else if (roamed != null) Memory.of(player).save("roam", value / (float) roamed, player);
        else if (what.equals(Stats.DAMAGE_BLOCKED_BY_SHIELD)) Progress.gain(player, "block", Math.min(4, 0.5F + value * 0.03F));
        else if (what.equals(Stats.TARGET_HIT)) Progress.gain(player, "target", 1);
        else if (what.equals(Stats.RAID_WIN)) Progress.gain(player, "deed", 60);
    }

    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() != null && event.getSource().getEntity() != player && event.getInflictedDamage() > 0)
            Progress.gain(player, "hurt", Math.min(3, event.getInflictedDamage() * 0.25F));
    }

    // ---- at the table, the anvil and the stand

    @SubscribeEvent
    public static void onEnchant(PlayerEnchantItemEvent event) {
        int levels = 0;
        for (EnchantmentInstance e : event.getEnchantments()) levels += e.level();
        Progress.gain(event.getEntity(), "enchant", 5 + 1.5F * levels);
    }

    @SubscribeEvent
    public static void onAnvil(AnvilCraftEvent.Post event) {
        Progress.gain(event.getEntity(), "anvil", 5);
    }

    @SubscribeEvent
    public static void onBrew(PlayerBrewedPotionEvent event) {
        Progress.gain(event.getEntity(), "brew", 2);
    }

    // ---- blocks

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) Memory.of(player).save("build", 0.07F, player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BreakBlockEvent event) {
        if (event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player)) return;
        if (event.getState().is(BlockTags.LOGS)) Memory.of(player).save("dig", 0.25F, player);
        else if (event.getState().getDestroySpeed(event.getLevel(), event.getPos()) >= 0.4F) Memory.of(player).save("dig", 0.06F, player);
    }

    // ---- animals

    @SubscribeEvent
    public static void onGameEvent(VanillaGameEvent event) {
        if (!event.getVanillaEvent().is(GameEvent.SHEAR.unwrapKey().orElseThrow()) || !(event.getCause() instanceof ServerPlayer player)) return;
        boolean hive = event.getLevel().getBlockState(BlockPos.containing(event.getEventPosition())).is(BlockTags.BEEHIVES);
        Progress.gain(player, hive ? "honey" : "tend", hive ? 5 : 2);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMilk(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getHand() == InteractionHand.MAIN_HAND && !event.isCanceled() && event.getItemStack().is(Items.BUCKET)
                && (event.getTarget() instanceof AbstractCow || event.getTarget() instanceof Goat) && !((AgeableMob) event.getTarget()).isBaby()) Progress.gain(player, "tend", 1.5F);
    }

    /** Honey in a bottle. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHive(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.isCanceled() && event.getItemStack().is(Items.GLASS_BOTTLE)) {
            var state = event.getLevel().getBlockState(event.getPos());
            if (state.is(BlockTags.BEEHIVES) && state.getOptionalValue(net.minecraft.world.level.block.BeehiveBlock.HONEY_LEVEL).orElse(0) >= 5) Progress.gain(player, "honey", 5);
        }
    }

    // ---- the world

    /** Something that a player had never seen: a place, a land, a taste. @return whether it was new */
    private static boolean first(ServerPlayer player, String what) {
        List<String> seen = player.getData(DragonSkills.SEEN);
        if (seen.contains(what) || seen.size() > 2000) return false;
        List<String> now = new ArrayList<>(seen);
        now.add(what);
        player.setData(DragonSkills.SEEN, List.copyOf(now));
        return true;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative() || player.isSpectator() || !player.isAlive()) return;
        if (player.tickCount % 20 == 7) Memory.of(player).pay(player);
        if (player.tickCount % 100 != 37) return;
        ServerLevel level = player.level();
        level.getBiome(player.blockPosition()).unwrapKey().ifPresent(b -> {
            if (first(player, "b:" + b.identifier())) Progress.gain(player, "explore", 8);
        });
        if (first(player, "d:" + level.dimension().identifier())) Progress.gain(player, "explore", level.dimension() == net.minecraft.world.level.Level.OVERWORLD ? 1 : 30);
        BlockPos pos = player.blockPosition();
        var places = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (Structure structure : level.structureManager().getAllStructuresAt(pos).keySet()) {
            Identifier id = places.getKey(structure);
            if (id == null || player.getData(DragonSkills.SEEN).contains("s:" + id)) continue;
            StructureStart start = level.structureManager().getStructureAt(pos, structure);
            if (start != null && first(player, "s:" + id)) Progress.gain(player, "explore", 20);
        }
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().has(DataComponents.FOOD) && !player.isCreative() && first(player, "f:" + BuiltInRegistries.ITEM.getKey(event.getItem().getItem()))) Progress.gain(player, "taste", 3);
    }

    @SubscribeEvent
    public static void onDeed(AdvancementEvent.AdvancementEarnEvent event) {
        var display = event.getAdvancement().value().display();
        if (display.isEmpty() || event.getAdvancement().value().isRoot() || !(event.getEntity() instanceof ServerPlayer player)) return;
        AdvancementType type = display.get().type();
        Progress.gain(player, "deed", type == AdvancementType.CHALLENGE ? 40 : type == AdvancementType.GOAL ? 15 : 6);
    }

    /** A night, not a nap. */
    @SubscribeEvent
    public static void onWake(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.updateLevel() && player.isSleepingLongEnough()) Progress.gain(player, "sleep", 8);
    }
}
