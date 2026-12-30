package dragonrelics.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrelics.Config;
import dragonrelics.DragonRelics;
import dragonrelics.Tier;
import dragonrelics.gear.Gear;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import java.util.List;
import java.util.Optional;

/** Weapons and armour in chests may have a temper already; monsters that were hard to bring down may leave one too. */
@EventBusSubscriber(modid = DragonRelics.ID)
public class GearLoot extends LootModifier {
    /** @param text part of the name of loot tables, the first that fits counts @param odds of common, rare, epic and legendary for each piece of gear in it */
    public record Place(String text, List<Float> odds) {
        static final Codec<Place> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("text").forGetter(Place::text), Codec.FLOAT.listOf(4, 4).fieldOf("odds").forGetter(Place::odds)).apply(i, Place::new));
    }

    public static final MapCodec<GearLoot> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).and(Place.CODEC.listOf().fieldOf("places").forGetter(m -> m.places)).apply(i, GearLoot::new));
    private static final SoundEvent CHIME = SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.parse("dragon_heroes:ui.perk"));

    private final List<Place> places;

    public GearLoot(Optional<Holder<LootItemCondition>> condition, int priority, List<Place> places) {
        super(condition, priority);
        this.places = places;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        String table = context.getQueriedLootTableId().toString();
        for (Place place : this.places) {
            if (!table.contains(place.text)) continue;
            float factor = Config.CHEST_CHANCE.get().floatValue();
            for (ItemStack stack : loot) if (Gear.of(stack) == null && Gear.flags(stack) != 0) {
                Tier tier = Gear.roll(new float[]{place.odds.get(0) * factor, place.odds.get(1) * factor, place.odds.get(2) * factor, place.odds.get(3) * factor}, context.getRandom());
                if (tier != null) Gear.temper(stack, tier, context.getRandom());
            }
            break;
        }
        return loot;
    }

    @Override
    public MapCodec<GearLoot> codec() {
        return CODEC;
    }

    // ---- monsters

    /** How much more likely a monster is to leave something, for whoever gives them levels. */
    public static java.util.function.ToDoubleFunction<LivingEntity> harder = e -> 1;

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (!event.isRecentlyHit() || !(dead instanceof Enemy) || !(dead.level() instanceof ServerLevel level) || !level.getGameRules().get(GameRules.MOB_DROPS)) return;
        RandomSource random = level.getRandom();
        float health = dead.getMaxHealth(), factor = Config.CREATURE_CHANCE.get().floatValue() * (float) harder.applyAsDouble(dead);
        // what the dead had on may be better than it looked
        for (ItemEntity drop : event.getDrops()) if (Gear.of(drop.getItem()) == null && Gear.flags(drop.getItem()) != 0 && random.nextFloat() < 0.35F * factor) {
            ItemStack better = drop.getItem().copy();
            drop.setItem(Gear.temper(better, tier(health, random), random));
        }
        boolean boss = health >= 200;
        int count = boss ? 1 + (random.nextFloat() < 0.4F * factor ? 1 : 0) : random.nextFloat() < Math.clamp(health / 20 * 0.012F, 0.008F, 0.10F) * factor ? 1 : 0;
        if (factor <= 0) count = 0;
        for (int i = 0; i < count; i++) {
            Tier tier = tier(health, random);
            ItemStack stack = Gear.make(level, boss ? 1 + random.nextInt(2) : health >= 60 ? random.nextInt(3) : random.nextInt(4) == 0 ? 1 : 0, tier);
            if (stack.isEmpty()) continue;
            ItemEntity drop = new ItemEntity(level, dead.getX(), dead.getY(0.5), dead.getZ(), stack);
            drop.setDefaultPickUpDelay();
            event.getDrops().add(drop);
            if (tier == Tier.LEGENDARY) {
                drop.setGlowingTag(true);
                level.playSound(null, dead.getX(), dead.getY(), dead.getZ(), CHIME, SoundSource.PLAYERS, 1.4F, 1);
            }
        }
    }

    private static Tier tier(float health, RandomSource random) {
        float at = random.nextFloat();
        float legendary = health >= 400 ? 0.30F : health >= 200 ? 0.12F : health >= 60 ? 0.02F : 0.004F, epic = health >= 400 ? 0.55F : health >= 200 ? 0.45F : health >= 60 ? 0.14F : 0.035F, rare = health >= 200 ? 0.5F : health >= 60 ? 0.44F : 0.24F;
        return at < legendary ? Tier.LEGENDARY : at < legendary + epic ? Tier.EPIC : at < legendary + epic + rare ? Tier.RARE : Tier.COMMON;
    }
}
