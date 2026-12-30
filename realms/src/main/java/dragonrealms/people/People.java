package dragonrealms.people;

import dragonrealms.DragonRealms;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/** What this part adds to the game: the people and the things of their trades. */
public final class People {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, DragonRealms.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonRealms.ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Citizen>> CITIZEN = TYPES.register("citizen",
            id -> EntityType.Builder.<Citizen>of(Citizen::new, MobCategory.MISC).sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(8).updateInterval(3).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<Body>> BODY = TYPES.register("body",
            id -> EntityType.Builder.<Body>of(Body::new, MobCategory.MISC).sized(1.5F, 0.45F).clientTrackingRange(6).updateInterval(3).fireImmune().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredItem<SpawnEggItem> EGG = ITEMS.registerItem("citizen_spawn_egg", p -> new SpawnEggItem(p.spawns(CITIZEN.get())));
    public static final DeferredItem<Item> BROOM = ITEMS.registerItem("broom", Item::new, p -> blow(p, 1, -2.4)), MUG = ITEMS.registerItem("mug", Item::new, p -> p.stacksTo(16).food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).alwaysEdible().build(),
            Consumables.defaultDrink().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.REGENERATION, 120))).build())), LUTE = ITEMS.registerItem("lute", Item::new, p -> p.stacksTo(1)), OPEN_BOOK = ITEMS.registerSimpleItem("open_book"), HAMMER = ITEMS.registerItem("smith_hammer", Item::new, p -> blow(p, 5, -3));

    private People() {
    }

    private static Item.Properties blow(Item.Properties p, double damage, double speed) {
        return p.stacksTo(1).attributes(ItemAttributeModifiers.builder().add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, speed, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build());
    }

    /**
     * One more of those who fight for a realm, who has no spot: comes from somewhere near, out of sight if there is such a place, and goes away unseen a minute after
     * {@link Citizen#calm}. Never saved. Null if there is nowhere to stand.
     */
    @Nullable
    public static Citizen reinforce(ServerLevel level, Realm realm, Job job, Vec3 near) {
        var dice = level.getRandom();
        BlockPos best = null;
        for (int i = 0; i < 40; i++) {
            double turn = dice.nextDouble() * Math.PI * 2, far = 12 + dice.nextInt(13);
            BlockPos around = BlockPos.containing(near.x + Math.cos(turn) * far, near.y, near.z + Math.sin(turn) * far), at = null;
            for (int dy = 0; dy < 12 && at == null; dy++) {
                if (level.isLoaded(around) && Room.stands(level, around.above(dy))) at = around.above(dy);
                else if (level.isLoaded(around) && Room.stands(level, around.below(dy))) at = around.below(dy);
            }
            if (at == null) continue;
            boolean better = Routine.unseen(level, Vec3.atBottomCenterOf(at));
            if (best == null || better) best = at;
            if (better) break;
        }
        Citizen citizen = best == null ? null : CITIZEN.get().create(level, EntitySpawnReason.REINFORCEMENT);
        if (citizen == null) return null;
        citizen.setPos(best.getX() + 0.5, best.getY(), best.getZ() + 0.5);
        citizen.become(Guise.born(job, realm.race(), realm.faith(), realm.kind(), realm.seed(), dice.nextLong() | 1));
        citizen.town = Town.of(level, realm);
        citizen.home = best;
        citizen.guest = true;
        citizen.leaves = level.getGameTime() + 6000;
        citizen.town.put(citizen, citizen);
        level.addFreshEntity(citizen);
        return citizen;
    }

    public static void register(IEventBus bus) {
        GuardArms.register(bus);
        TYPES.register(bus);
        ITEMS.register(bus);
        ModLoadingContext.get().getActiveContainer().registerConfig(ModConfig.Type.LOCAL, PeopleConfig.SPEC, "dragon_realms-people.toml");
        bus.addListener(EntityAttributeCreationEvent.class, event -> event.put(CITIZEN.get(), Citizen.attributes().build()));
    }
}
