package dragonskills.effect;

import com.iafenvoy.iceandfire.element.DragonElement;
import dragonskills.DragonSkills;
import dragonskills.Progress;
import dragonskills.Skill;
import net.minecraft.util.Prediction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import org.jspecify.annotations.Nullable;

/** Eating well, and fishing. The ovens are in the mixins, the harvest with the blocks. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class CookSkills {
    static final TagKey<Item> COOKED = TagKey.create(Registries.ITEM, DragonSkills.id("cooked"));
    private static final String FLESH = "_dragon_flesh";

    private CookSkills() {
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        FoodProperties food = event.getItem().get(DataComponents.FOOD);
        if (event.getItem().has(DataComponents.POTION_CONTENTS) && event.getEntity() instanceof ServerPlayer player && Skill.GOOD_DRINK.has(player)) stretch(player, event.getItem());
        if (food == null || !(event.getEntity() instanceof ServerPlayer player)) return;
        feed(player, food, Skill.HEARTY_EATER.percent(player));
        DragonElement flesh = flesh(event.getItem());
        if (event.getItem().is(COOKED)) {
            if (Skill.HOME_COOKING.has(player)) player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * Math.round(Skill.HOME_COOKING.value(player)), 1));
            if (Skill.DRAGON_CHEF.has(player)) player.addEffect(new MobEffectInstance(DragonSkills.BANQUET, 1200 * Math.round(Skill.DRAGON_CHEF.value(player)), 0, false, false, true));
        }
        if (flesh != null && Skill.DRAGON_STEW.has(player)) stew(player, flesh, 20 * Math.round(Skill.DRAGON_STEW.value(player)));
        if (Skill.FEAST.has(player)) share(player, food);
    }

    /** What came out of a bottle lasts longer. */
    private static void stretch(ServerPlayer player, ItemStack bottle) {
        float more = 1 + Skill.GOOD_DRINK.percent(player);
        for (MobEffectInstance drunk : bottle.get(DataComponents.POTION_CONTENTS).getAllEffects()) {
            if (drunk.getEffect().value().isInstantaneous() || !drunk.getEffect().value().isBeneficial() || drunk.isInfiniteDuration()) continue;
            player.addEffect(new MobEffectInstance(drunk.getEffect(), Math.round(drunk.getDuration() * more), drunk.getAmplifier(), drunk.isAmbient(), drunk.isVisible(), drunk.showIcon()));
        }
    }

    private static void feed(ServerPlayer player, FoodProperties food, float share) {
        if (share <= 0) return;
        FoodData data = player.getFoodData();
        float more = food.nutrition() * share;
        data.setFoodLevel(Math.min(20, data.getFoodLevel() + (int) more + (player.getRandom().nextFloat() < more % 1 ? 1 : 0)));
        data.setSaturation(Math.min(data.getFoodLevel(), data.getSaturationLevel() + food.saturation() * share));
    }

    private static void share(ServerPlayer player, FoodProperties food) {
        for (LivingEntity near : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(10), e -> e != player && e.isAlive())) {
            if (near instanceof ServerPlayer friend) feed(friend, food, Skill.FEAST.percent(player));
            else if (Combat.owner(near) == player && near.getHealth() < near.getMaxHealth()) near.heal(Math.round(Skill.FEAST.second(player) * 100));
            else continue;
            player.level().sendParticles(ParticleTypes.HEART, near.getX(), near.getY(1.1), near.getZ(), 3, 0.3, 0.2, 0.3, 0);
        }
    }

    @Nullable
    private static DragonElement flesh(ItemStack stack) {
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return path.endsWith(FLESH) ? DragonElement.byName(path.substring(0, path.length() - FLESH.length())) : null;
    }

    private static void stew(ServerPlayer player, DragonElement element, int ticks) {
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, ticks));
        player.addEffect(new MobEffectInstance(switch (element) {
            case FIRE -> MobEffects.FIRE_RESISTANCE;
            case ICE -> MobEffects.RESISTANCE;
            case LIGHTNING -> MobEffects.SPEED;
            case WATER -> MobEffects.WATER_BREATHING;
            case PLANT -> MobEffects.REGENERATION;
            case EARTH -> MobEffects.HASTE;
            case WIND -> MobEffects.JUMP_BOOST;
            // arcane flesh, and whatever else may come: a shield
            default -> MobEffects.ABSORPTION;
        }, ticks));
    }

    @SubscribeEvent
    public static void onFish(ItemFishedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Progress.gain(player, "fish", 8);
        if (event.getHookEntity() == null || !Skill.GOOD_LINE.roll(player)) return;
        for (ItemStack fish : event.getDrops()) if (fish.getMaxStackSize() > 1) player.getInventory().placeItemBackInInventory(fish.copy(), Prediction.SERVER_ONLY);
    }

    /** What a cook near an oven adds to a tick of it: extra progress, and fuel that burns slower. */
    public static int cooksFaster(ServerLevel level, BlockPos pos) {
        Player cook = SmithSkills.best(level, pos, 10, Skill.LIVELY_STOVE);
        return cook == null ? 0 : ArcherSkills.extras(level.getGameTime(), Skill.LIVELY_STOVE.percent(cook));
    }

    public static boolean savesFuel(ServerLevel level, BlockPos pos) {
        Player cook = SmithSkills.best(level, pos, 10, Skill.STACKED_WOOD);
        // 20 % more time out of the same fuel is one tick of every six that does not burn
        return cook != null && ArcherSkills.extra(level.getGameTime(), Skill.STACKED_WOOD.percent(cook) / (1 + Skill.STACKED_WOOD.percent(cook)));
    }
}
