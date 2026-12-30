package dragonheroes;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Choosing talents, and what they do besides attributes. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Talents {
    /** levels for each one, and the most there can be */
    public static final int EVERY = 10, MOST = 12;
    private static final int PHOENIX_WAIT = 24000;

    /** @param owned in the order they were chosen; offer: the three that wait for a choice */
    public record Chosen(List<String> owned, List<String> offer) {
        static final Chosen NONE = new Chosen(List.of(), List.of());
        static final MapCodec<Chosen> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.listOf().fieldOf("owned").forGetter(Chosen::owned), Codec.STRING.listOf().optionalFieldOf("offer", List.of()).forGetter(Chosen::offer)).apply(i, Chosen::new));
        static final StreamCodec<ByteBuf, Chosen> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(64)), Chosen::owned, ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(8)), Chosen::offer, Chosen::new);
    }

    private Talents() {
    }

    /** How many a hero of this level may have. */
    public static int allowed(Hero hero) {
        return hero.born() ? Math.min(MOST, Stat.level(hero) / EVERY) : 0;
    }

    /** Those that count: whoever is born again has to climb once more to wake up the old ones. */
    public static List<Talent> of(Player player) {
        List<Talent> all = new ArrayList<>();
        int allowed = allowed(Hero.of(player));
        for (String id : player.getData(Content.TALENTS).owned()) {
            Talent talent = Talent.byId(id);
            if (talent != null && all.size() < allowed) all.add(talent);
        }
        return all;
    }

    public static boolean has(Player player, Talent talent) {
        List<String> owned = player.getData(Content.TALENTS).owned();
        int at = owned.indexOf(talent.id());
        return at >= 0 && at < allowed(Hero.of(player));
    }

    /** Three to choose from as soon as there is room for one more, in silence: a dot on the sheet says so. */
    static void look(ServerPlayer player) {
        Chosen now = player.getData(Content.TALENTS);
        if (!now.offer().isEmpty() || now.owned().size() >= allowed(Hero.of(player))) return;
        List<String> left = new ArrayList<>();
        for (Talent talent : Talent.values()) if (!now.owned().contains(talent.id()) && fits(talent)) left.add(talent.id());
        if (left.isEmpty()) return;
        Collections.shuffle(left, new Random(player.getUUID().getLeastSignificantBits() ^ player.level().getSeed() + now.owned().size() * 7919L));
        player.setData(Content.TALENTS, new Chosen(now.owned(), List.copyOf(left.subList(0, Math.min(3, left.size())))));
    }

    private static boolean fits(Talent talent) {
        return talent != Talent.MANA_FONT && talent != Talent.ARCANE_WORD || net.neoforged.fml.ModList.get().isLoaded("dragon_grimoires");
    }

    static void choose(ServerPlayer player, String id) {
        Chosen now = player.getData(Content.TALENTS);
        Talent talent = Talent.byId(id);
        if (talent == null || !now.offer().contains(id) || now.owned().contains(id) || now.owned().size() >= allowed(Hero.of(player))) return;
        List<String> owned = new ArrayList<>(now.owned());
        owned.add(id);
        player.setData(Content.TALENTS, new Chosen(List.copyOf(owned), List.of()));
        Chimes.tell(player, Chimes.MASTER);
        Fx.level(player);
        look(player);
    }

    static void apply(ServerPlayer player) {
        for (Talent talent : Talent.values()) if (!talent.boosts.isEmpty()) Growth.give(player, "talent/" + talent.id(), talent.boosts, has(player, talent) ? 1 : 0);
        boolean night = has(player, Talent.NIGHT_CHILD) && player.level().dimensionType().hasSkyLight() && player.level().isDarkOutside();
        Growth.give(player, "talent/night", NIGHT, night ? 1 : 0);
    }

    private static final List<Boost> NIGHT = List.of(Boost.total("attack_damage", 0.1), Boost.base("movement_speed", 0.06));

    // ---- numbers that others ask for

    static float runes(ServerPlayer player) {
        return has(player, Talent.RUNE_EATER) ? 0.2F : 0;
    }

    static float learns(ServerPlayer player) {
        return has(player, Talent.KEEN_MIND) ? 0.15F : 0;
    }

    static float heals(ServerPlayer player) {
        return has(player, Talent.HEALER) ? 0.2F : 0;
    }

    /** What is left of the waits of gift and trade. */
    static float haste(ServerPlayer player) {
        return has(player, Talent.HOURGLASS) ? 0.8F : 1;
    }

    static float given(ServerLevel level, ServerPlayer player, LivingEntity target, DamageSource source) {
        if (player.getData(Content.TALENTS).owned().isEmpty()) return 1;
        float factor = 1;
        if (has(player, Talent.BERSERK) && player.getHealth() < player.getMaxHealth() * 0.4F) factor *= 1.25F;
        if (has(player, Talent.GLASS)) factor *= 1.18F;
        if (has(player, Talent.EAGLE) && source.is(DamageTypeTags.IS_PROJECTILE)) factor *= 1.12F;
        if (has(player, Talent.DRAGON_BANE) && (target instanceof DragonBaseEntity || target.is(Tags.EntityTypes.BOSSES) || target.getMaxHealth() >= 200)) factor *= 1.12F;
        if (has(player, Talent.GRAVE_BANE) && target.is(EntityTypeTags.UNDEAD)) factor *= 1.15F;
        boolean duel = has(player, Talent.DUELIST), crowd = has(player, Talent.CROWD_BREAKER);
        if (duel || crowd) {
            int foes = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8), e -> e != target && e.isAlive() && !Allies.spared(player, e)).size();
            if (duel && foes == 0) factor *= 1.15F;
            if (crowd) factor *= 1 + Math.min(5, foes) * 0.05F;
        }
        return factor;
    }

    static float taken(ServerPlayer player, DamageSource source) {
        if (player.getData(Content.TALENTS).owned().isEmpty()) return 1;
        float factor = 1;
        if (has(player, Talent.GLASS)) factor *= 1.1F;
        if (has(player, Talent.BULWARK) && (player.isCrouching() || player.getKnownMovement().horizontalDistanceSqr() < 0.0005)) factor *= 0.82F;
        if (has(player, Talent.SALAMANDER) && (source.is(DamageTypeTags.IS_FIRE) || DragonElement.of(source) == DragonElement.FIRE)) factor *= 0.6F;
        if (has(player, Talent.WINTER_BORN) && (source.is(DamageTypeTags.IS_FREEZING) || DragonElement.of(source) == DragonElement.ICE)) factor *= 0.6F;
        return factor;
    }

    static float hunger(Player player) {
        return has(player, Talent.CAMEL) ? 0.6F : 1;
    }

    // ---- things that happen

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 3 || !player.isAlive()) return;
        look(player);
        if (player.tickCount % 160 < 20 && player.getHealth() < player.getMaxHealth() && has(player, Talent.SUN_CHILD) && player.level().isBrightOutside() && player.level().canSeeSky(player.blockPosition())) player.heal(1);
        if (has(player, Talent.WINTER_BORN) && player.getTicksFrozen() > 0) player.setTicksFrozen(0);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel) || !(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() == player) return;
        if (has(player, Talent.FEAST_OF_WAR)) player.heal(Math.min(6, 2 + event.getEntity().getMaxHealth() * 0.04F));
        if (has(player, Talent.HUNTER_RUSH)) player.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1, false, false, true));
    }

    /** Out of the ashes, once a day. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeadly(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || event.getNewDamage() < player.getHealth() + player.getAbsorptionAmount() || !has(player, Talent.PHOENIX)) return;
        long now = player.level().getGameTime();
        if (now < player.getData(Content.PHOENIX)) return;
        player.setData(Content.PHOENIX, now + PHOENIX_WAIT);
        event.setNewDamage(0);
        player.setHealth(player.getMaxHealth() * 0.35F);
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 3));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0));
        ServerLevel level = player.level();
        for (LivingEntity e : Gifts.foes(level, player, player.position(), 6, _ -> true)) {
            e.igniteForSeconds(6);
            net.minecraft.world.phys.Vec3 away = e.position().subtract(player.position()).normalize();
            e.push(away.x * 1.2, 0.5, away.z * 1.2);
            e.syncVelocity = true;
        }
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(0.5), player.getZ(), 90, 0.5, 0.8, 0.5, 0.25);
        level.playSound(null, player, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.3F);
        if (Fx.OLYMPUS) OlympusLink.fx(level, "ERUPT", "FIRE", player.position(), 4, 26);
        player.sendOverlayMessage(Talent.PHOENIX.title().withColor(Talent.PHOENIX.color));
    }

    private static boolean pricking;

    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (pricking || !(event.getEntity() instanceof ServerPlayer player) || !event.getSource().isDirect() || !(event.getSource().getEntity() instanceof LivingEntity foe) || foe == player || event.getInflictedDamage() <= 0 || !has(player, Talent.THORNS)) return;
        pricking = true;
        try {
            foe.hurtServer(player.level(), player.damageSources().thorns(player), event.getInflictedDamage() * 0.2F + 1);
        } finally {
            pricking = false;
        }
    }

    @SubscribeEvent
    public static void onLook(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player player && has(player, Talent.SOFT_STEP)) event.modifyVisibility(0.7);
    }
}
