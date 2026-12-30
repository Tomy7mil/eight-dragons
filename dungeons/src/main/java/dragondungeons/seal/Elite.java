package dragondungeons.seal;

import dragondungeons.DragonDungeons;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import olympus.Tasks;
import olympus.Theme;
import olympus.Wrath;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.Locale;

/** What makes one of them worse than the rest. */
enum Elite {
    FURIOUS(0xFF5030), ARMORED(0xC8D0E0), SWIFT(0xA0FFD0), VAMPIRIC(0xE02060), VOLATILE(0xFFB020), CHILLING(0x80D8FF);

    private final int color;

    Elite(int color) {
        this.color = color;
    }

    static Elite any(RandomSource dice) {
        return values()[dice.nextInt(values().length)];
    }

    static void modify(Mob mob, Holder<Attribute> attribute, String name, double more) {
        AttributeInstance a = mob.getAttribute(attribute);
        if (a != null && more != 0) a.addOrReplacePermanentModifier(new AttributeModifier(DragonDungeons.id(name), more, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    private String tag() {
        return DragonDungeons.ID + "." + this.name().toLowerCase(Locale.ROOT);
    }

    void make(Mob mob, boolean champion) {
        mob.addTag(this.tag());
        Component name = Component.translatable("elite." + DragonDungeons.ID + "." + this.name().toLowerCase(Locale.ROOT), mob.getType().getDescription());
        mob.setCustomName((champion ? Component.translatable("elite." + DragonDungeons.ID + ".champion", name) : name).copy().withColor(this.color));
        modify(mob, Attributes.MAX_HEALTH, "elite", 0.6);
        if (!champion) modify(mob, Attributes.SCALE, "elite", 0.18);
        switch (this) {
            case FURIOUS -> {
                modify(mob, Attributes.ATTACK_DAMAGE, "elite", 0.35);
                modify(mob, Attributes.MOVEMENT_SPEED, "elite", 0.12);
            }
            case ARMORED -> {
                AttributeInstance armor = mob.getAttribute(Attributes.ARMOR);
                if (armor != null) armor.addOrReplacePermanentModifier(new AttributeModifier(DragonDungeons.id("elite"), 10, AttributeModifier.Operation.ADD_VALUE));
            }
            case SWIFT -> modify(mob, Attributes.MOVEMENT_SPEED, "elite", 0.35);
            default -> {
            }
        }
    }

    static void struck(LivingEntity attacker, LivingEntity target, float damage) {
        if (attacker.entityTags().contains(VAMPIRIC.tag())) {
            attacker.heal(damage * 1.5F);
            if (attacker.level() instanceof ServerLevel level) Payloads.fx(level, FxKind.HEAL, Theme.BLOOD, attacker.position(), Vec3.ZERO, 1, 0, 16, attacker.getId());
        }
        if (attacker.entityTags().contains(CHILLING.tag())) target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1), attacker);
    }

    /** The volatile ones take whoever stays near with them. */
    static void died(LivingEntity dead) {
        if (!dead.entityTags().contains(VOLATILE.tag()) || !(dead.level() instanceof ServerLevel level)) return;
        Vec3 at = dead.position();
        float damage = (dead.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? (float) dead.getAttributeValue(Attributes.ATTACK_DAMAGE) : 6) * 1.2F;
        Payloads.fx(level, FxKind.TELL_CIRCLE, Theme.FIRE, at, 3, 24);
        Tasks.later(level, 24, () -> {
            Payloads.fx(level, FxKind.ERUPT, Theme.FIRE, at, 3, 20);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1, 1.2F);
            for (LivingEntity e : Wrath.near(dead, level, at, 3, 2)) if (e instanceof net.minecraft.world.entity.player.Player) Wrath.hit(Theme.FIRE, dead, dead, e, damage, 0.6, 0.3);
        });
    }
}
