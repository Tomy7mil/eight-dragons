package dragonelements.arcane;

import dragonelements.DragonElements;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * The bond between arcane dragons and mages. Mana and the power of the arcane school belong to Dragon Grimoires, which is built after
 * this mod: they are looked up by name, and without it nothing here does anything.
 */
@EventBusSubscriber(modid = DragonElements.ID)
public final class Mana {
    private static final Identifier MANA = Identifier.parse("dragon_grimoires:mana"), MAX = Identifier.parse("dragon_grimoires:max_mana"),
            REGEN = Identifier.parse("dragon_grimoires:mana_regen"), POWER = Identifier.parse("dragon_grimoires:arcane_power");
    /** what a near dragon gives */
    private static final Identifier SOURCE = DragonElements.id("arcane_dragon");
    public static final double REACH = 12;
    /** how much of the arcane power of its rider the dragon makes its own, and the most that it can add */
    private static final float SHARED = 0.35F, MOST = 0.5F;

    private Mana() {
    }

    @Nullable
    private static AttributeInstance attribute(LivingEntity who, Identifier name) {
        Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.get(name).orElse(null);
        return attribute == null ? null : who.getAttribute(attribute);
    }

    /** Factor of the breath of a dragon for the arcane power of whoever rides it, 1 without a rider. */
    static float bond(@Nullable LivingEntity rider) {
        AttributeInstance power = rider == null ? null : attribute(rider, POWER);
        return power == null ? 1 : 1 + Math.clamp((float) (power.getValue() - 1) * SHARED, 0F, MOST);
    }

    /** Mana that a dragon of this stage gives each second. */
    public static double given(int stage, boolean riding) {
        return (1 + 0.8 * stage) * (riding ? 1 : 0.5);
    }

    @SuppressWarnings("unchecked")
    static void gain(LivingEntity who, float mana) {
        if (!(who instanceof ServerPlayer player)) return;
        AttachmentType<Float> type = (AttachmentType<Float>) NeoForgeRegistries.ATTACHMENT_TYPES.getOptional(MANA).orElse(null);
        AttributeInstance max = attribute(player, MAX);
        if (type != null && max != null) player.setData(type, Math.min((float) max.getValue(), player.getData(type) + mana));
    }

    /** Once a second: the best of the tame arcane dragons around, and never two of them. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || (player.tickCount + player.getId()) % 20 != 0) return;
        AttributeInstance regen = attribute(player, REGEN);
        if (regen == null) return;
        ArcaneDragonEntity source = null;
        double best = 0;
        for (ArcaneDragonEntity dragon : player.level().getEntitiesOfClass(ArcaneDragonEntity.class, player.getBoundingBox().inflate(REACH), d -> d.isAlive() && d.isTame() && !d.isModelDead() && d.getTarget() != player)) {
            double gives = given(dragon.getDragonStage(), player.getRootVehicle() == dragon);
            if (gives <= best) continue;
            best = gives;
            source = dragon;
        }
        AttributeModifier old = regen.getModifier(SOURCE);
        if (source == null) {
            if (old != null) regen.removeModifier(SOURCE);
            return;
        }
        if (old == null || old.amount() != best) regen.addOrUpdateTransientModifier(new AttributeModifier(SOURCE, best, AttributeModifier.Operation.ADD_VALUE));
        // letters that go from the dragon to its friend; somebody who rides has them out of the way of the eyes
        if (player.tickCount % 3 == 0 && player.getRootVehicle() != source) {
            Vec3 to = player.position().add(0, player.getBbHeight() * 0.7, 0), from = source.position().add(0, source.getBbHeight() * 0.7, 0).subtract(to);
            for (int i = 0; i < 4; i++) ((ServerLevel) player.level()).sendParticles(ParticleTypes.ENCHANT, to.x, to.y, to.z, 0, from.x * (0.4 + i * 0.2), from.y * (0.4 + i * 0.2), from.z * (0.4 + i * 0.2), 1);
        }
    }
}
