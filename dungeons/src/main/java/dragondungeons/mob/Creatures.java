package dragondungeons.mob;

import dragondungeons.DragonDungeons;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import olympus.rig.Rig;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Registers the creatures of the dungeons. Their strength is that of the first floor; the waves raise it. */
public final class Creatures {
    public record Entry(DeferredHolder<EntityType<?>, ? extends EntityType<? extends Creature>> type, float width, Supplier<AttributeSupplier.Builder> attributes) {
    }

    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, DragonDungeons.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonDungeons.ID);
    public static final List<Entry> ALL = new ArrayList<>();
    /** in the order of the list, for the creative tab */
    public static final List<DeferredItem<SpawnEggItem>> EGGS = new ArrayList<>();

    // the crypt
    public static final DeferredHolder<EntityType<?>, EntityType<BoneGuard>> BONE_GUARD = add("bone_guard", BoneGuard::new, 0.8F, 2, false, 30, 5, 4, 0.22, 0.4);
    public static final DeferredHolder<EntityType<?>, EntityType<Ghoul>> GHOUL = add("ghoul", Ghoul::new, 0.9F, 1.1F, false, 22, 4, 0, 0.32, 0);
    public static final DeferredHolder<EntityType<?>, EntityType<Necromancer>> NECROMANCER = add("necromancer", Necromancer::new, 0.7F, 2.2F, false, 30, 5, 0, 0.23, 0);
    // the frost
    public static final DeferredHolder<EntityType<?>, EntityType<FrostKnight>> FROST_KNIGHT = add("frost_knight", FrostKnight::new, 1.1F, 2.5F, false, 60, 8, 8, 0.2, 0.8);
    public static final DeferredHolder<EntityType<?>, EntityType<IceWraith>> ICE_WRAITH = add("ice_wraith", IceWraith::new, 0.8F, 2, false, 24, 5, 0, 0.24, 0);
    // the roots
    public static final DeferredHolder<EntityType<?>, EntityType<Thornling>> THORNLING = add("thornling", Thornling::new, 0.6F, 0.7F, false, 8, 2, 0, 0.32, 0);
    public static final DeferredHolder<EntityType<?>, EntityType<RootShaman>> ROOT_SHAMAN = add("root_shaman", RootShaman::new, 0.8F, 2.2F, false, 32, 4, 2, 0.23, 0.1);
    // the sand
    public static final DeferredHolder<EntityType<?>, EntityType<RoyalMummy>> ROYAL_MUMMY = add("royal_mummy", RoyalMummy::new, 0.8F, 2.1F, false, 34, 6, 3, 0.21, 0.4);
    public static final DeferredHolder<EntityType<?>, EntityType<Scorpion>> SCORPION = add("scorpion", Scorpion::new, 1.6F, 1.1F, false, 34, 5, 6, 0.26, 0.4);
    // the forge
    public static final DeferredHolder<EntityType<?>, EntityType<SlagGolem>> SLAG_GOLEM = add("slag_golem", SlagGolem::new, 1.5F, 2.6F, true, 66, 9, 8, 0.18, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<ForgeImp>> FORGE_IMP = add("forge_imp", ForgeImp::new, 0.6F, 1.2F, true, 20, 4, 0, 0.32, 0);
    // the void
    public static final DeferredHolder<EntityType<?>, EntityType<VoidStalker>> VOID_STALKER = add("void_stalker", VoidStalker::new, 0.7F, 2.7F, false, 30, 6, 0, 0.28, 0.1);
    public static final DeferredHolder<EntityType<?>, EntityType<Watcher>> WATCHER = add("watcher", Watcher::new, 1.1F, 1.1F, false, 26, 6, 0, 0.24, 0.2);
    // the abyss
    public static final DeferredHolder<EntityType<?>, EntityType<AbyssalGuard>> ABYSSAL_GUARD = add("abyssal_guard", AbyssalGuard::new, 0.8F, 2.1F, false, 34, 6, 5, 0.25, 0.2);
    // the tower
    public static final DeferredHolder<EntityType<?>, EntityType<LivingArmor>> LIVING_ARMOR = add("living_armor", LivingArmor::new, 0.9F, 2.2F, false, 46, 8, 10, 0.24, 0.6);
    public static final DeferredHolder<EntityType<?>, EntityType<Gargoyle>> GARGOYLE = add("gargoyle", Gargoyle::new, 1, 1.7F, false, 34, 6, 8, 0.24, 0.5);
    public static final DeferredHolder<EntityType<?>, EntityType<RogueMage>> ROGUE_MAGE = add("rogue_mage", RogueMage::new, 0.7F, 2, false, 28, 5, 0, 0.27, 0);
    public static final DeferredHolder<EntityType<?>, EntityType<Mimic>> MIMIC = add("mimic", Mimic::new, 0.9F, 0.9F, false, 40, 7, 4, 0.3, 0.4);

    public static final DeferredHolder<EntityType<?>, EntityType<Sprout>> SPROUT = TYPES.register("sprout",
            id -> EntityType.Builder.<Sprout>of(Sprout::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).noSave().fireImmune().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    private Creatures() {
    }

    private static <T extends Creature> DeferredHolder<EntityType<?>, EntityType<T>> add(String name, EntityType.EntityFactory<T> factory, float width, float height, boolean fireproof, double health, double damage, double armor, double speed, double firm) {
        DeferredHolder<EntityType<?>, EntityType<T>> type = TYPES.register(name, id -> {
            EntityType.Builder<T> builder = EntityType.Builder.of(factory, MobCategory.MONSTER).sized(width, height).clientTrackingRange(8).updateInterval(2);
            return (fireproof ? builder.fireImmune() : builder).build(ResourceKey.create(Registries.ENTITY_TYPE, id));
        });
        ALL.add(new Entry(type, width, () -> Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ATTACK_DAMAGE, damage).add(Attributes.ARMOR, armor).add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.FLYING_SPEED, 0.55).add(Attributes.FOLLOW_RANGE, 28).add(Attributes.KNOCKBACK_RESISTANCE, firm)));
        EGGS.add(ITEMS.registerItem(name + "_spawn_egg", p -> new SpawnEggItem(p.spawns(type.get()))));
        return type;
    }

    public static void register(IEventBus bus) {
        Rig.home(DragonDungeons.ID, DragonDungeons.class);
        TYPES.register(bus);
        ITEMS.register(bus);
        bus.addListener(EntityAttributeCreationEvent.class, event -> ALL.forEach(e -> event.put(e.type.get(), e.attributes.get().build())));
    }
}
