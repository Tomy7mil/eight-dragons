package dragonheroes;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** A whole night of sleep is worth something the next day, and one in an inn more. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Rest {
    private static final int BED = 12000, INN = 20000;
    private static final Set<UUID> GUESTS = new HashSet<>();

    /** The first level of it learns and gathers 15 % more, the one of an inn 25 %. */
    public static class Rested extends MobEffect {
        Rested() {
            super(MobEffectCategory.BENEFICIAL, 0xF0C878);
            this.addAttributeModifier(Attributes.MOVEMENT_SPEED, DragonHeroes.id("rested"), 0.03, Operation.ADD_MULTIPLIED_BASE);
            this.addAttributeModifier(Attributes.MAX_HEALTH, DragonHeroes.id("rested"), 2, Operation.ADD_VALUE);
        }
    }

    private Rest() {
    }

    static void inn(ServerPlayer player) {
        GUESTS.add(player.getUUID());
    }

    static float learns(ServerPlayer player) {
        MobEffectInstance rested = player.getEffect(Content.RESTED);
        return rested == null ? 0 : rested.getAmplifier() > 0 ? 0.25F : 0.15F;
    }

    static float runes(ServerPlayer player) {
        return learns(player);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onWake(PlayerWakeUpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        boolean inn = GUESTS.remove(player.getUUID());
        // woken up by somebody, or by oneself: no rest
        if (event.updateLevel() || !player.isSleepingLongEnough()) return;
        int ticks = Math.round((inn ? INN : BED) * (1 + Dealings.percent(player, "guest")));
        player.addEffect(new MobEffectInstance(Content.RESTED, ticks, inn ? 1 : 0, true, false, true));
        if (inn) Dealings.teach(player, "sleep", 6);
        player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message." + DragonHeroes.ID + (inn ? ".rested.inn" : ".rested")).withColor(0xF0C878));
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        GUESTS.clear();
    }
}
