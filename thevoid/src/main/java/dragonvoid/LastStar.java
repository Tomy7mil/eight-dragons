package dragonvoid;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.function.Consumer;

/** The light that was at the bottom of its face. Worn as a charm it does for somebody what it did for all the worlds in there: it does not go out. */
@EventBusSubscriber(modid = DragonVoid.ID)
public class LastStar extends Item implements ICurioItem {
    /** twenty minutes */
    public static final int REST = 24000;

    public LastStar(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
        return true;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        for (int i = 0; i < 3; i++) out.accept(Component.translatable("tooltip.dragon_void.star." + i).withStyle(i == 2 ? ChatFormatting.DARK_GRAY : ChatFormatting.GRAY));
    }

    /** After what others wear against death (this mod is loaded after theirs), and before those who note down a death. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        shine(event);
        if (!event.isCanceled()) Hall.mercy(event);
    }

    private static void shine(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        ItemStack star = CuriosApi.getCuriosInventory(player).flatMap(i -> i.findFirstCurio(s -> s.is(Content.STAR.get()))).map(r -> r.stack()).orElse(ItemStack.EMPTY);
        if (star.isEmpty() || player.getCooldowns().isOnCooldown(star)) return;
        event.setCanceled(true);
        player.getCooldowns().addCooldown(star, REST);
        player.setHealth(player.getMaxHealth() * 0.5F);
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 2));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        ServerLevel level = player.level();
        level.playSound(null, player, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 1.4F);
        Payloads.fx(level, FxKind.STRIKE, Theme.FROST, player.position(), 3, 24);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(5), e -> e != player && e instanceof net.minecraft.world.entity.monster.Enemy)) {
            Vec3 away = e.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            e.push(away.x * 1.1, 0.35, away.z * 1.1);
            e.syncVelocity = true;
        }
        player.sendOverlayMessage(Component.translatable("message.dragon_void.star").withColor(0xE8EEFF));
    }
}
