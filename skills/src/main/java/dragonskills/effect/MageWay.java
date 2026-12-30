package dragonskills.effect;

import dragonskills.Skill;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.Map;
import java.util.WeakHashMap;

/** The weaver, who lives on mana, and the cataclysm, that sets the elements against each other. */
final class MageWay {
    private static final Identifier REGEN = Identifier.parse("dragon_grimoires:mana_regen");
    private static final int CHAIN = 120, CHARGE = 100, CLOAK = 80, MARK = 80, MEMORY = 160;

    private record Touch(String element, long at) {
    }

    /** the element of the last spell that hit somebody */
    private static final Map<LivingEntity, Touch> TOUCHED = new WeakHashMap<>();

    private MageWay() {
    }

    static void forget() {
        TOUCHED.clear();
    }

    /** "fire" out of dragon_grimoires:fire_magic. */
    private static String element(DamageSource source) {
        String name = source.typeHolder().unwrapKey().map(k -> k.identifier().getPath()).orElse("");
        return name.endsWith("_magic") ? name.substring(0, name.length() - 6) : name;
    }

    static float given(ServerPlayer player, LivingEntity target, DamageSource source, Ways.Blow blow, Memory memory, long now) {
        if (blow == Ways.Blow.SPELL) {
            float sum = now - memory.castAt <= CHAIN ? memory.chain * Skill.SPELL_CHAIN.percent(player) : 0;
            Touch last = TOUCHED.get(target);
            if (last != null && now - last.at <= MEMORY && !last.element.equals(element(source))) sum += Skill.REACTION.percent(player);
            return sum;
        }
        if (blow != Ways.Blow.MELEE || !memory.on(Skill.SPELLBLADE, now)) return 0;
        memory.last(Skill.SPELLBLADE, 0);
        Ways.sparks(player.level(), ParticleTypes.ENCHANTED_HIT, target, 12);
        return Skill.SPELLBLADE.percent(player);
    }

    static float burst(ServerLevel level, ServerPlayer player, LivingEntity target, Ways.Blow blow) {
        if (blow != Ways.Blow.SPELL || !Skill.WILD_SPARK.roll(player)) return 1;
        Ways.sparks(level, ParticleTypes.ENCHANTED_HIT, target, 20);
        level.playSound(null, target, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8F, 1.5F);
        return 1.5F;
    }

    static void afterHit(ServerLevel level, ServerPlayer player, LivingEntity target, DamageSource source, Ways.Blow blow, Memory memory, long now) {
        if (blow == Ways.Blow.MELEE && Skill.MANA_THIRST.has(player) && memory.may(Skill.MANA_THIRST, now, 8)) MageSkills.give(player, Skill.MANA_THIRST.value(player));
        if (blow != Ways.Blow.SPELL) return;
        String element = element(source);
        TOUCHED.put(target, new Touch(element, now));
        if (!target.isAlive() || !Skill.ELEMENT_BRAND.roll(player)) return;
        if (element.equals("fire")) target.igniteForSeconds(MARK / 20F);
        else if (element.equals("plant")) target.addEffect(new MobEffectInstance(target.isInvertedHealAndHarm() ? MobEffects.WITHER : MobEffects.POISON, MARK, 0), player);
        else {
            Holder<MobEffect> mark = element.equals("ice") || element.equals("earth") || element.equals("wind") ? MobEffects.SLOWNESS : MobEffects.WEAKNESS;
            target.addEffect(new MobEffectInstance(mark, MARK, 0), player);
        }
    }

    /** What a blow teaches in mana. */
    static void hurt(ServerPlayer player) {
        if (Skill.PAIN_TEACHES.has(player)) MageSkills.give(player, Skill.PAIN_TEACHES.value(player));
    }

    /** Whoever falls to a spell takes the others along. */
    static void killed(ServerLevel level, ServerPlayer player, LivingEntity dead) {
        if (!Skill.CATACLYSM.has(player)) return;
        float power = Math.min(20, dead.getMaxHealth() * Skill.CATACLYSM.percent(player));
        level.sendParticles(ParticleTypes.EXPLOSION, dead.getX(), dead.getY(0.5), dead.getZ(), 3, 0.6, 0.4, 0.6, 0);
        level.sendParticles(ParticleTypes.WITCH, dead.getX(), dead.getY(0.5), dead.getZ(), 40, 1.4, 0.6, 1.4, 0.1);
        level.playSound(null, dead, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
        for (LivingEntity e : Ways.foes(player, dead.position(), 4)) if (e != dead) Ways.strike(level, player, e, power);
    }

    // ---- told by Dragon Grimoires

    /** @param channelled one pulse of a spell that goes on and on; again: the same spell once more, at half strength */
    static void onCast(ServerPlayer player, boolean channelled, Runnable again) {
        Memory memory = Memory.of(player);
        ServerLevel level = player.level();
        long now = level.getGameTime();
        if (!channelled || now - memory.castAt > 40) memory.chain = now - memory.castAt <= CHAIN ? Math.min(4, memory.chain + 1) : 0;
        memory.castAt = now;
        if (Skill.RUNE_CLOAK.has(player)) memory.last(Skill.RUNE_CLOAK, now + CLOAK);
        if (Skill.SPELLBLADE.has(player)) memory.last(Skill.SPELLBLADE, now + CHARGE);
        if (Skill.KIND_MAGIC.has(player) && memory.may(Skill.KIND_MAGIC, now, 20)) for (LivingEntity friend : Ways.allies(player, 10)) if (friend.getHealth() < friend.getMaxHealth()) {
            friend.heal(Skill.KIND_MAGIC.value(player));
            level.sendParticles(ParticleTypes.HEART, friend.getX(), friend.getY(1.1), friend.getZ(), 1, 0.2, 0.1, 0.2, 0);
        }
        if (channelled) return;
        if (Skill.TIME_WEAVER.roll(player)) {
            memory.freeAt = now;
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY(0.6), player.getZ(), 24, 0.4, 0.6, 0.4, 0.05);
            level.playSound(null, player, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.8F);
        }
        if (Skill.ARCANE_ECHO.has(player) && memory.every(Skill.ARCANE_ECHO, 5)) again.run();
    }

    /** Within the tick of a lucky spell, what it asks for afterwards is nothing. */
    static boolean free(ServerPlayer player) {
        return Memory.of(player).freeAt == player.level().getGameTime();
    }

    static void tick(ServerPlayer player, Memory memory) {
        BuiltInRegistries.ATTRIBUTE.get(REGEN).ifPresent(regen -> Ways.lend(player, regen, Skill.MEDITATION, memory.idle >= 40 ? Skill.MEDITATION.percent(player) : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }
}
