package dragonaether.mob;

import com.iafenvoy.iceandfire.registry.IafItems;
import dragonaether.DragonAether;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import org.jspecify.annotations.Nullable;
import org.xiyu.spartanweaponryunofficial.util.Config;
import org.xiyu.spartanweaponryunofficial.util.MobWeapons;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** What silver is for the cowlings: who wears a piece of it is one of them; who takes theirs before their eyes is not. */
@EventBusSubscriber(modid = DragonAether.ID)
public final class Silver {
    /** what they pick up and look at, and with what one can trade */
    public static final TagKey<Item> LOVED = TagKey.create(Registries.ITEM, DragonAether.id("cowling_loved")), CURRENCY = TagKey.create(Registries.ITEM, DragonAether.id("cowling_currency")), WORN = TagKey.create(Registries.ITEM, DragonAether.id("cowling_safe_armor")),
            FOOD = TagKey.create(Registries.ITEM, DragonAether.id("cowling_food")), WARM = TagKey.create(Registries.ITEM, DragonAether.id("cowling_repellents")),
            ARMS = TagKey.create(Registries.ITEM, DragonAether.id("cowling_spawn_weapons")), BRUTE_ARMS = TagKey.create(Registries.ITEM, DragonAether.id("cowling_brute_spawn_weapons"));
    public static final TagKey<Block> FEARED = TagKey.create(Registries.BLOCK, DragonAether.id("cowling_repellents"));
    static final TagKey<Block> GUARDED = TagKey.create(Registries.BLOCK, DragonAether.id("guarded_by_cowlings"));

    private Silver() {
    }

    /** Helmet, breastplate, leggings and boots of silver. */
    static List<Supplier<? extends Item>> plates() {
        return List.of(IafItems.SILVER_HELMET, IafItems.SILVER_CHESTPLATE, IafItems.SILVER_LEGGINGS, IafItems.SILVER_BOOTS);
    }

    /** Now and then one has an arm of Spartan Weaponry instead, as often as a piglin has a golden one. */
    static void arms(Mob mob, TagKey<Item> which, DifficultyInstance difficulty) {
        MobWeapons.tryReplaceMainHand(mob, which, difficulty, Config.INSTANCE.disableSpawningPiglinWithWeapon.get(), Config.INSTANCE.piglinWithMeleeSpawnChanceNormal.get().floatValue(), Config.INSTANCE.piglinWithMeleeSpawnChanceHard.get().floatValue());
    }

    /** The closest block of some kind around a creature, or null. */
    static @Nullable BlockPos near(LivingEntity who, int wide, int high, Predicate<BlockState> what) {
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(who.blockPosition(), wide, high, wide)) if (what.test(who.level().getBlockState(p))) return p.immutable();
        return null;
    }

    public static boolean worn(LivingEntity who) {
        for (EquipmentSlot slot : EquipmentSlot.VALUES) if (slot.isArmor() && who.getItemBySlot(slot).is(WORN)) return true;
        return false;
    }

    /** Those who see it are angry for a while. */
    public static void taken(ServerLevel level, Player player, BlockPos pos) {
        if (player.isCreative() || player.isSpectator()) return;
        // as the game does it for gold, but only those of the Aether care
        boolean seen = false;
        for (Cowling cowling : level.getEntitiesOfClass(Cowling.class, player.getBoundingBox().inflate(16))) if (PiglinAi.isIdle(cowling) && BehaviorUtils.canSee(cowling, player)) {
            PiglinAi.setAngerTarget(level, cowling, player);
            seen = true;
        }
        if (seen && player instanceof ServerPlayer p) p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.dragon_aether.cowlings_angry"));
    }

    @SubscribeEvent
    public static void onDig(BreakBlockEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getState().is(GUARDED)) taken(level, event.getPlayer(), event.getPos());
    }

    @SubscribeEvent
    public static void onOpen(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel() instanceof ServerLevel level && !event.getEntity().isSecondaryUseActive() && level.getBlockEntity(event.getPos()) != null && level.getBlockState(event.getPos()).is(GUARDED)) taken(level, event.getEntity(), event.getPos());
    }
}
