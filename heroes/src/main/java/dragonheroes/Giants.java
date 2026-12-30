package dragonheroes;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * The one place where everything that makes a hero strong meets: attributes, skills, talents, weapon mastery, tempered gear, relics, spells and dragons.
 * Whatever is enormous hardens under a hail of blows. What a hero, with all that is theirs, would have taken from it in the last seconds decides how much of the next blow arrives:
 * all of it up to {@link #CALM} of its health a second, and beyond that ten times the strength is {@code 10^}{@link #BEYOND} times as fast.
 * So being stronger always helps, a hero of the right level takes a minute or two for a boss, and one with everything half a minute instead of three seconds.
 * What the others do counts half, also what companions do, so that friends are worth what they were. Nobody has to add up bonuses: it is the same for a sword, a bow, a spell or a dragon.
 */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Giants {
    /** who stands as firm as can be: the bosses of a story. Other bosses, dragons and everything enormous stand four times less firm. */
    private static final TagKey<EntityType<?>> FIRM = TagKey.create(Registries.ENTITY_TYPE, DragonHeroes.id("firm"));
    private static final float LOOSE = 4;
    /** the gods, and the two that even they were afraid of: strength alone gets even less far with them */
    private static final TagKey<EntityType<?>> GODS = TagKey.create(Registries.ENTITY_TYPE, DragonHeroes.id("gods")), TITANS = TagKey.create(Registries.ENTITY_TYPE, DragonHeroes.id("titans"));
    /** no gods, but they brace themselves almost as early as gods do when somebody comes in dragonsteel; beyond that they are as firm as other bosses */
    private static final TagKey<EntityType<?>> WARY = TagKey.create(Registries.ENTITY_TYPE, DragonHeroes.id("wary"));
    /** share of the health that a second of blows may take before it hardens */
    private static final float CALM = 0.0046F;
    private static final float BEYOND = 0.2F, BEYOND_GODS = 0.15F, BEYOND_TITANS = 0.1F;
    /** how much of what the others do counts for each one: two are about a third faster than one, as they were with the health that a second one adds */
    private static final float OTHERS = 0.5F;
    /** ticks after which about a third of a blow is still remembered */
    private static final float MEMORY = 100;
    /** the same for common monsters with a level, which are no walls */
    private static final float MEMORY_SMALL = 30, BEYOND_SMALL = 0.45F;
    /** bosses, and whatever has at least this much health */
    private static final float HUGE = 250;
    private static final float STEP = 0.002F;
    /** how much sooner a god hardens against the mightiest of heroes, and what the blows of companions are worth against the bosses of Olympus: they help, but it is not their fight */
    private static final float EARNEST = 0.72F, EARNEST_TITANS = 0.58F, EARNEST_WARY = 0.65F, HELP = 1;
    private static final UUID NOBODY = new UUID(0, 0);

    private static final class Wounds {
        /** share of its health that would have been lost lately */
        float recent;
        int at;
        /** {@link #might} of who does it */
        float might;
    }

    private static final Map<LivingEntity, Map<UUID, Wounds>> WOUNDS = new WeakHashMap<>();

    private Giants() {
    }

    /** Bosses of other places, the great beasts and grown dragons that nobody rides: they have no level, they are simply harder than they were. */
    private static final TagKey<EntityType<?>> MIGHTY = TagKey.create(Registries.ENTITY_TYPE, DragonHeroes.id("mighty"));
    private static final float STANDS = 1.45F, STRIKES = 1.3F;

    static boolean mighty(LivingEntity e) {
        return e.is(MIGHTY) || e instanceof com.iafenvoy.iceandfire.entity.DragonBaseEntity dragon && !dragon.isTame() && dragon.getDragonStage() >= 3;
    }

    @SubscribeEvent
    public static void onStrike(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide() || !(event.getSource().getEntity() instanceof LivingEntity giant) || !Config.MIGHTIER.get() || !mighty(giant) || !(e instanceof ServerPlayer) && Allies.owner(e) == null) return;
        event.setAmount(event.getAmount() * STRIKES);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onStands(LivingDamageEvent.Pre event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide() || !Config.MIGHTIER.get() || !mighty(e) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Entity by = event.getSource().getEntity();
        if (by instanceof ServerPlayer || by != null && Allies.owner(by) != null) event.setNewDamage(event.getNewDamage() / STANDS);
    }

    /** when each of those who fight it struck it for the last time, and how hard */
    private record Blow(int at, float amount) {
    }

    private static final Map<LivingEntity, Map<UUID, Blow>> BLOWS = new WeakHashMap<>();
    private static final int PAUSE = 10;

    /**
     * For half a second after a blow the game lets nothing through that is weaker. Alone that is right, but beside a hero with a greatsword all arrows and spells of the others were lost.
     * So against something enormous everybody has a half second of their own.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTurn(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        LivingEntity e = event.getEntity();
        Entity by = event.getSource().getEntity();
        if (e.level().isClientSide() || by == null || event.getAmount() <= 0 || !huge(e) || event.getSource().is(DamageTypeTags.BYPASSES_COOLDOWN)) return;
        Map<UUID, Blow> all = BLOWS.computeIfAbsent(e, _ -> new HashMap<>());
        Blow own = all.get(by.getUUID());
        int since = own == null ? PAUSE : e.tickCount - own.at;
        // somebody else has struck it, or nobody
        if (e.damageCooldownTime > PAUSE) {
            if (since >= PAUSE || since < 0) e.damageCooldownTime = 0;
            else {
                e.damageCooldownTime = 2 * PAUSE - since;
                e.lastHurt = own.amount;
                if (event.getAmount() <= own.amount) return;
            }
        }
        all.put(by.getUUID(), new Blow(e.damageCooldownTime > PAUSE ? own.at : e.tickCount, event.getAmount()));
    }

    static boolean huge(LivingEntity e) {
        return !(e instanceof Player) && (e.is(Tags.EntityTypes.BOSSES) || e.getMaxHealth() >= HUGE);
    }

    /** Beasts strike for whom they follow; people who go along are friends, who count as such. */
    private static UUID whose(DamageSource source) {
        Entity by = source.getEntity();
        if (by instanceof LivingEntity friend && Allies.owner(by) instanceof ServerPlayer lead && Allies.companion.test(lead, friend)) return by.getUUID();
        if (by instanceof OwnableEntity pet && pet.getOwnerReference() != null) return pet.getOwnerReference().getUUID();
        return by == null ? NOBODY : by.getUUID();
    }

    /** what may be remembered before anything is held back */
    private static float calm(LivingEntity e) {
        if (!huge(e)) return Levels.calm(Levels.of(e));
        return CALM * (MEMORY / 20) * (e.is(TITANS) ? 0.75F : e.is(FIRM) ? 1 : LOOSE);
    }

    private static float memory(LivingEntity e) {
        return huge(e) ? MEMORY : MEMORY_SMALL;
    }

    private static float beyond(LivingEntity e) {
        return !huge(e) ? BEYOND_SMALL : e.is(TITANS) ? BEYOND_TITANS : e.is(GODS) ? BEYOND_GODS : BEYOND;
    }

    /** how much it cares about what somebody wears before it decides how hard to be */
    private static float earnest(LivingEntity e) {
        return e.is(TITANS) || e.is(GODS) ? EARNEST : e.is(WARY) ? EARNEST_WARY : 0;
    }

    private static float share(float recent, float calm, float beyond) {
        return recent <= calm ? 1 : (float) Math.pow(recent / calm, beyond - 1);
    }

    /**
     * Gods measure themselves with who comes. Up to level 20 they fight as they always did, and from there on more and more in earnest, until level 130.
     * @return from 0 to 1
     */
    private static float might(@Nullable Player hero) {
        return hero == null ? 0 : Math.clamp((Stat.level(Hero.of(hero)) - 20) / 110F, 0, 1);
    }

    private static final net.minecraft.world.entity.EquipmentSlot[] WORN = {net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};

    /**
     * What a god sees who looks at somebody: how far they have come, and how much of what they carry has been forged with the breath of dragons. A weapon of dragonsteel and a whole
     * armour of it are all there is; bones and scales of dragons are a beginning. Whoever comes in iron or diamond finds them as they always were.
     */
    static float measure(@Nullable Player hero) {
        if (hero == null) return 0;
        float steel = 0;
        for (var slot : WORN) {
            var item = hero.getItemBySlot(slot);
            if (item.isEmpty()) continue;
            String name = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem()).getPath();
            // the light ones, those of archers and those of mages do not say it in their names
            steel += (name.contains("dragonsteel") || name.contains("_mail_") || name.contains("_archmage_") ? 1 : name.contains("dragonbone") || name.startsWith("armor_") && !name.contains("metal") ? 0.35F : 0) * (slot == net.minecraft.world.entity.EquipmentSlot.MAINHAND ? 0.4F : 0.15F);
        }
        return Math.max(might(hero), Math.min(1, steel));
    }

    /** @return what is left of a blow, and remembers it */
    static float arrives(LivingEntity e, UUID by, float might, float amount) {
        Map<UUID, Wounds> all = WOUNDS.computeIfAbsent(e, _ -> new HashMap<>());
        Wounds wounds = all.computeIfAbsent(by, _ -> new Wounds());
        wounds.might = might;
        float calm = calm(e) * (1 - (e.is(TITANS) ? EARNEST_TITANS : earnest(e)) * might), beyond = beyond(e), others = 0;
        for (Wounds w : all.values()) {
            w.recent *= (float) Math.exp(-Math.max(0, e.tickCount - w.at) / memory(e));
            w.at = e.tickCount;
            if (w != wounds) others += w.recent * OTHERS;
        }
        float left = Math.min(2, amount / e.getMaxHealth()), done = 0;
        // a great blow hardens it while it goes in
        while (left > 0) {
            float step = Math.min(STEP, left);
            wounds.recent += step;
            done += step * share(wounds.recent + others, calm, beyond);
            left -= step;
        }
        return done * e.getMaxHealth();
    }

    /** Whoever draws a string or speaks a spell strikes seldom and wears little: each one of them has to count for more, or a sword would always be the better way. Measured with all four ways. */
    private static float afar(DamageSource source) {
        if (source.typeHolder().unwrapKey().map(k -> k.identifier().getNamespace().equals("dragon_grimoires")).orElse(false)) return 1.45F;
        return source.is(DamageTypeTags.IS_PROJECTILE) ? 1.25F : 1;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingDamageEvent.Pre event) {
        LivingEntity e = event.getEntity();
        if (!(e.level() instanceof ServerLevel level) || event.getNewDamage() <= 0 || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !(huge(e) ? Config.GIANTS.get() : Levels.of(e) > 1)) return;
        boolean huge = huge(e);
        Entity by = event.getSource().getEntity();
        ServerPlayer lead = by instanceof ServerPlayer player ? player : by == null ? null : Allies.owner(by);
        // what lies about and burns does not make a common monster brace itself
        if (!huge && lead == null) return;
        float before = event.getNewDamage(), now = arrives(e, whose(event.getSource()), measure(lead), before);
        if (lead != null && by != lead && by instanceof LivingEntity friend && e.is(FIRM) && Allies.companion.test(lead, friend)) now *= HELP;
        if (huge && by instanceof ServerPlayer) now *= afar(event.getSource());
        event.setNewDamage(now);
        // sparks off its hide tell that it is braced
        if (huge && now < before * 0.5F && before > 2) level.sendParticles(ParticleTypes.WAX_OFF, e.getX(), e.getY(0.6), e.getZ(), 5, e.getBbWidth() * 0.35, e.getBbHeight() * 0.2, e.getBbWidth() * 0.35, 0.5);
    }

    /** what a common blow of theirs takes at least, as a share of the whole life of whoever is struck: from the weakest of heroes to the mightiest */
    private enum Weight {
        TITAN(0.14F, 0.31F), GOD(0.12F, 0.28F), FIRM(0.1F, 0.19F), BOSS(0.07F, 0.15F);

        final float least, most;

        Weight(float least, float most) {
            this.least = least;
            this.most = most;
        }

        @Nullable
        static Weight of(LivingEntity e) {
            return e.is(TITANS) ? TITAN : e.is(GODS) ? GOD : e.is(Giants.FIRM) ? FIRM : e.is(Tags.EntityTypes.BOSSES) || mighty(e) ? BOSS : null;
        }
    }

    /** What a common blow of a boss is. The dragon of the End has no number for it, and that of the wither is not that of its skulls: asked for what is not there, the game stops. */
    public static java.util.function.ToDoubleFunction<LivingEntity> usual = e -> Math.max(e.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? e.getAttributeValue(Attributes.ATTACK_DAMAGE) : 10, e.is(Tags.EntityTypes.BOSSES) ? 8 : 1);

    /** no blow takes more than this of a life in this way */
    private static final float MOST = 0.42F;
    /** companions have nobody who tells them when to jump aside */
    private static final float FRIENDS = 0.8F;

    /**
     * Armour, enchantments, skills, relics and faith are multiplied with each other, and in the end one could stand before a titan and yawn. So a blow of a boss is always felt:
     * it takes no less than a share of one's life, more for a great blow and less for a spark. Whoever is not that strong loses more than that anyway and notices nothing of it.
     * What is dodged, blocked or cannot harm somebody at all still does nothing. It comes first, so that whatever saves somebody at the last moment still can.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onStruck(LivingDamageEvent.Pre event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide() || !(event.getSource().getEntity() instanceof LivingEntity giant) || giant == e || event.getNewDamage() <= 0 || !Config.STRIKES.get()) return;
        Weight kind = Weight.of(giant);
        if (kind == null) return;
        boolean hero = e instanceof ServerPlayer;
        ServerPlayer lead = hero ? (ServerPlayer) e : Allies.owner(e);
        if (lead == null || !hero && !Allies.companion.test(lead, e)) return;
        float weight = Mth.lerp(might(lead), kind.least, kind.most);
        var blow = event.getContainer();
        double own = usual.applyAsDouble(giant) * switch (e.level().getDifficulty()) {
            case HARD -> 1.5;
            case EASY -> 0.75;
            default -> 1;
        };
        // how great this one is among theirs
        double power = Math.min(2.2, (blow.getOriginalDamage() - blow.getBlockedDamage() - blow.getReduction(DamageContainer.Reduction.INVULNERABILITY)) / Math.max(1, own));
        float least = (float) Math.min(MOST, weight * power) * e.getMaxHealth() * (hero ? 1 : FRIENDS);
        if (least > event.getNewDamage()) event.setNewDamage(least);
        Levels.through(e, least / e.getMaxHealth());
    }

    /** Heads that grow again and the like: whoever is held back must not lose against them, so they are held back as much. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHeal(LivingHealEvent event) {
        LivingEntity e = event.getEntity();
        // whoever follows somebody is healed by them
        if (e.level().isClientSide() || !WOUNDS.containsKey(e) || !Config.GIANTS.get() || e instanceof OwnableEntity pet && pet.getOwnerReference() != null) return;
        float most = 0, all = 0, might = 0;
        for (Wounds w : WOUNDS.get(e).values()) {
            float recent = w.recent * (float) Math.exp(-Math.max(0, e.tickCount - w.at) / memory(e));
            most = Math.max(most, recent);
            all += recent;
            might = Math.max(might, w.might);
        }
        event.setAmount(event.getAmount() * share(most + (all - most) * OTHERS, calm(e) * (1 - earnest(e) * might), beyond(e)));
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        WOUNDS.clear();
        BLOWS.clear();
    }
}
