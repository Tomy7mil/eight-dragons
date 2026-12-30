package dragondeep.item;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragongrimoires.SpellEvent;
import dragonrelics.gear.Gear;
import dragonrelics.gear.Vein;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import olympus.Theme;
import olympus.Wrath;
import olympus.net.FxKind;
import olympus.net.Payloads;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What pure notes do to the gear that players have already, up to three in each thing, on top of all that it can do. A weapon: every fourth blow rings, and goes through armour. A piece of
 * armour: less noise, and a full suit softens a terrible blow now and then. A wand or a book: stronger spells.
 */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class Tuning {
    public static final int MOST = 3;
    /** every so many blows ring; how much of the blow comes again with the first note, and with each one more */
    private static final int BEAT = 4;
    private static final float RINGS = 0.16F, MORE = 0.07F, AROUND = 0.5F;
    /** noise that each note in the armour takes away, and power that each one in a wand or a book gives */
    private static final float HUSH = 0.045F, POWER = 0.03F;
    /** what a full suit takes from a blow that would cost so much of a life, and ticks until it can do so again */
    private static final float SOFT = 0.35F, TERRIBLE = 0.3F;
    private static final int REST = 1200;

    private static final class Beat {
        int blows;
        long rests;
    }

    private static final Map<UUID, Beat> BEATS = new HashMap<>();
    /** a blow that rings does not ring again */
    private static boolean ringing;

    private Tuning() {
    }

    public static int of(ItemStack stack) {
        return stack.getOrDefault(Content.TUNED, 0);
    }

    /** Weapons, bows, armour, shields, wands and books: all that can be tempered, but for plain tools. */
    public static boolean fits(ItemStack stack) {
        return (Gear.flags(stack) & ~Vein.TOOL) != 0;
    }

    private static int worn(Player player, boolean pieces) {
        int n = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            int notes = of(player.getItemBySlot(slot));
            n += pieces ? Math.min(1, notes) : notes;
        }
        return n;
    }

    /** What is left of the noise that somebody makes, with what they wear. */
    public static float hush(Player player) {
        return Math.max(0.3F, (1 - HUSH * worn(player, false)) * dragondeep.compat.Relics.hush(player));
    }

    // ---- weapons

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHit(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (ringing || !(source.getEntity() instanceof ServerPlayer player) || !(event.getEntity().level() instanceof ServerLevel level) || event.getInflictedDamage() <= 0.5F || event.getEntity() == player) return;
        ItemStack weapon = source.getWeaponItem();
        int notes = weapon == null ? 0 : of(weapon);
        if (notes == 0 || (Gear.flags(weapon) & Vein.ARMOR) != 0) return;
        Beat beat = BEATS.computeIfAbsent(player.getUUID(), _ -> new Beat());
        if (++beat.blows < BEAT) return;
        beat.blows = 0;
        LivingEntity target = event.getEntity();
        float again = event.getInflictedDamage() * (RINGS + MORE * (notes - 1));
        Vec3 at = target.getBoundingBox().getCenter();
        level.playSound(null, at.x, at.y, at.z, Content.CRYSTAL_RING.get(), SoundSource.PLAYERS, 1, 0.7F + notes * 0.15F);
        Payloads.fx(level, FxKind.IMPACT, Theme.SOUL, at, 1.2F + notes * 0.3F, 12);
        ringing = true;
        try {
            DamageSource sound = level.damageSources().sonicBoom(player);
            for (LivingEntity e : Wrath.near(player, level, at.subtract(0, 1, 0), 2 + notes * 0.5, 2.5)) {
                if (e != target && !(e instanceof net.minecraft.world.entity.monster.Enemy)) continue;
                int was = e.damageCooldownTime;
                e.damageCooldownTime = 0;
                e.hurtServer(level, sound, e == target ? again : again * AROUND);
                e.damageCooldownTime = Math.max(was, e.damageCooldownTime);
            }
        } finally {
            ringing = false;
        }
    }

    // ---- armour

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onStruck(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() < player.getMaxHealth() * TERRIBLE || worn(player, true) < 4) return;
        Beat beat = BEATS.computeIfAbsent(player.getUUID(), _ -> new Beat());
        long now = player.level().getGameTime();
        if (beat.rests > now) return;
        beat.rests = now + REST;
        event.setNewDamage(event.getNewDamage() * (1 - SOFT));
        player.level().playSound(null, player, Content.CALM_BELL_RING.get(), SoundSource.PLAYERS, 0.9F, 1.5F);
        Payloads.fx(player.level(), FxKind.HEAL, Theme.SOUL, player.position().add(0, 1, 0), 1.6F, 18);
    }

    // ---- wands and books

    @SubscribeEvent
    public static void onCast(SpellEvent.Prepare event) {
        ServerPlayer caster = event.caster();
        int notes = Math.max(of(caster.getMainHandItem()), of(caster.getOffhandItem()));
        if ((Gear.flags(caster.getMainHandItem()) & Vein.FOCUS) == 0 && (Gear.flags(caster.getOffhandItem()) & Vein.FOCUS) == 0) notes = 0;
        int book = CuriosApi.getCuriosInventory(caster).map(c -> c.findFirstCurio(s -> of(s) > 0 && (Gear.flags(s) & Vein.FOCUS) != 0).map(r -> of(r.stack())).orElse(0)).orElse(0);
        event.power *= 1 + POWER * (notes + book);
    }

    // ---- what is said about it

    public static void tell(ItemStack stack, java.util.List<Component> lines) {
        int notes = of(stack);
        if (notes == 0) return;
        int flags = Gear.flags(stack);
        String kind = (flags & Vein.ARMOR) != 0 ? "armor" : (flags & Vein.FOCUS) != 0 ? "focus" : "weapon";
        int number = Math.round(100 * (kind.equals("armor") ? HUSH * notes : kind.equals("focus") ? POWER * notes : RINGS + MORE * (notes - 1)));
        lines.add(Math.min(1, lines.size()), Component.translatable("tooltip.dragon_deep.tuned", "♪".repeat(notes)).withStyle(ChatFormatting.AQUA));
        lines.add(Math.min(2, lines.size()), Component.literal(" ").append(Component.translatable("tooltip.dragon_deep.tuned." + kind, number)).withStyle(ChatFormatting.DARK_AQUA));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BEATS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        BEATS.clear();
    }
}
