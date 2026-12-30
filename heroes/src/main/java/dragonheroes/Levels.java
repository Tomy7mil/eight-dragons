package dragonheroes;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * Some common monsters have a level, and the others are as they always were ({@link #plain}). It is about that of the heroes who are near when they appear, and more of it far from where the world begins and in other dimensions.
 * The level is measured between them and the players: it lowers what players and those who go with them do to it, and raises what it does to them. Its health stays what it is, so that
 * guards, golems and other monsters notice nothing, and nothing that asks how big a creature is has to know about it. Bosses, dragons and the warden have none.
 */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Levels {
    /** what has no level although it is a monster, and what has one although it is none */
    private static final TagKey<EntityType<?>> NEVER = TagKey.create(Registries.ENTITY_TYPE, DragonHeroes.id("no_level")), ALSO = TagKey.create(Registries.ENTITY_TYPE, DragonHeroes.id("with_level"));
    public static final int MOST = 100;
    /** the first level of each colour of the rim */
    private static final int[] FROM = {1, 10, 20, 35, 50, 70}, COLOR = {0xD8D8D8, 0x62D86A, 0x4FA8FF, 0xB56CFF, 0xFFA02E, 0xFF3B3B};
    /** how much longer one stands for each level over the first */
    private static final double LASTS = 0.06;
    /** how much harder it strikes for each level over the first */
    private static final float STRIKES = 0.034F;
    /**
     * What a common blow takes at least, as a share of a life, of somebody of the same level in whatever armour: armour, enchantments, skills and relics are multiplied with each other,
     * and in the end a hero of fifty yawned before ten zombies.
     */
    private static final float FELT = 0.085F;
    /** share of the one and of the other for those who go with a player */
    private static final float FRIENDS_LAST = 1, FRIENDS_STRIKE = 0.75F;
    /** what is left of {@link #FELT} for whoever has shields of mana, relics and the like, which come after armour */
    private static final float THROUGH = 0.6F;
    /** a level never makes one blow worse than this share of a life */
    private static final float CAP = 0.3F;
    /** players who are far below it are struck as by one that is only so many levels above them */
    private static final int ABOVE = 5;
    private static final double NEAR = 96;

    private Levels() {
    }

    // ---- who has one

    public static boolean fits(Entity e) {
        return e instanceof Mob mob && (mob instanceof Enemy || mob.is(ALSO)) && !mob.is(NEVER) && !mob.is(Tags.EntityTypes.BOSSES) && !(mob instanceof DragonBaseEntity) && !(mob instanceof OwnableEntity pet && pet.getOwnerReference() != null);
    }

    /** @return 0 for whoever has none */
    public static int of(Entity e) {
        return e instanceof Mob mob && mob.hasData(Content.LEVEL) ? mob.getData(Content.LEVEL) : 0;
    }

    /** @return whether it has been decided that this one has none, although it is of those that may have one */
    public static boolean plain(Mob mob) {
        return mob.hasData(Content.LEVEL) && mob.getData(Content.LEVEL) == 0;
    }

    public static int tier(int level) {
        int tier = 0;
        while (tier + 1 < FROM.length && level >= FROM[tier + 1]) tier++;
        return tier;
    }

    /** White, green, blue, purple, orange and red. */
    public static int color(int level) {
        return COLOR[tier(level)];
    }

    // ---- how much it is

    static int hero(Player player) {
        Hero hero = Hero.of(player);
        return hero.born() ? Stat.level(hero) : 1;
    }

    /** What the heroes around are worth, or 0 if there is nobody. */
    private static float heroes(ServerLevel level, Entity at) {
        float sum = 0;
        int n = 0;
        for (ServerPlayer player : level.players()) if (!player.isSpectator() && player.distanceToSqr(at) < NEAR * NEAR) {
            sum += hero(player);
            n++;
        }
        return n == 0 ? 0 : sum / n;
    }

    private static int roll(ServerLevel level, Entity mob, float heroes) {
        RandomSource dice = level.getRandom();
        float luck = dice.nextFloat(), share = luck < 0.15F ? Mth.lerp(dice.nextFloat(), 0.45F, 0.7F) : luck < 0.75F ? Mth.lerp(dice.nextFloat(), 0.7F, 1) : luck < 0.96F ? Mth.lerp(dice.nextFloat(), 1, 1.2F) : Mth.lerp(dice.nextFloat(), 1.25F, 1.5F);
        // a world where one step is eight, like the Nether, is a Nether also here: the Aether
        boolean nether = level.dimension() == Level.NETHER || level.dimensionType().coordinateScale() == 8;
        double far = Math.sqrt(mob.blockPosition().distSqr(level.getRespawnData().pos())) * (nether ? 8 : 1);
        float more = (float) Math.min(4, far / 2000) + (nether ? 3 : level.dimension() == Level.END ? 5 : level.dimension() != Level.OVERWORLD ? 4 : mob.getY() < 0 ? 2 : 0);
        // the first steps in a world are as they always were
        return Math.clamp(Math.round(heroes * share + more * Math.min(1, heroes / 15)), 1, MOST);
    }

    /** Gives it one if somebody is there to measure it with, and a new one if it is from long ago. */
    static void settle(ServerLevel level, Mob mob, boolean again) {
        int had = of(mob);
        if (!Config.LEVELS.get()) {
            if (had > 0) set(mob, 0);
            return;
        }
        if (had > 0 && !again || plain(mob) || !fits(mob)) return;
        float heroes = heroes(level, mob);
        if (heroes == 0 || had > heroes * 0.5F) return;
        if (had == 0 && level.getRandom().nextFloat() >= Config.SHARE.get()) {
            mob.setData(Content.LEVEL, 0);
            return;
        }
        set(mob, roll(level, mob, heroes));
    }

    public static void set(Mob mob, int level) {
        if (level <= 0) mob.removeData(Content.LEVEL);
        else mob.setData(Content.LEVEL, level);
        float l = Math.min(60, Math.max(0, level - 1)) / 60F;
        more(mob, Attributes.MOVEMENT_SPEED, 0.14 * l, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        more(mob, Attributes.FOLLOW_RANGE, 0.35 * l, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        more(mob, Attributes.KNOCKBACK_RESISTANCE, 0.35 * l, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void more(Mob mob, net.minecraft.core.Holder<Attribute> what, double much, AttributeModifier.Operation how) {
        AttributeInstance a = mob.getAttribute(what);
        if (a == null) return;
        a.removeModifier(DragonHeroes.id("level"));
        if (much > 0) a.addPermanentModifier(new AttributeModifier(DragonHeroes.id("level"), much, how));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof Mob mob) settle(level, mob, event.loadedFromDisk());
    }

    /** Those who were there before anybody came. */
    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Mob mob && (mob.tickCount + mob.getId()) % 40 == 0 && mob.level() instanceof ServerLevel level && !mob.hasData(Content.LEVEL)) settle(level, mob, false);
    }

    // ---- what it means

    private static double raised(Mob mob, net.minecraft.core.Holder<Attribute> what) {
        AttributeInstance a = mob.getAttribute(what);
        return a == null || a.getBaseValue() <= 0 ? 1 : Math.max(1, a.getValue() / a.getBaseValue());
    }

    /** The first levels weigh less than the later ones, for heroes do not have their skills and their steel yet: all of it from level 45 on. */
    private static double weight(int level) {
        return Math.min(1, 0.25 + level / 60.0) * (level - 1) * Config.STRENGTH.get();
    }

    /** How many times as long it stands. What a dungeon, a red moon or a grudge has given it already counts for that. */
    public static float lasts(Mob mob) {
        int level = of(mob);
        return level < 2 ? 1 : (float) Math.max(1, (1 + LASTS * weight(level)) / raised(mob, Attributes.MAX_HEALTH));
    }

    /**
     * What it may lose at once before it braces itself, as a share of its health: see {@link Giants}. Heroes of the same level are not alike: with the right blade one fells
     * in a single blow what takes another one ten. So that neither is bored and neither despairs, the faster it goes the less of each blow arrives.
     */
    static float calm(int level) {
        return (float) (1 / (1 + level / 7.0 * Math.min(2, Config.STRENGTH.get())));
    }

    private static float strikes(Mob mob, int level) {
        return level < 2 ? 1 : (float) Math.max(1, (1 + STRIKES * weight(level)) / raised(mob, Attributes.ATTACK_DAMAGE));
    }

    @Nullable
    private static ServerPlayer lead(@Nullable Entity e) {
        return e instanceof ServerPlayer player ? player : e == null ? null : Allies.owner(e);
    }

    /** by the one who is struck: how much a level has added to the blow that is on its way */
    private static LivingEntity struck;
    private static float added = 1, felt;

    /** What a blow of this one takes at least: more from somebody whose level is lower than its own, and next to nothing from those who have hardly begun. */
    private static float felt(Mob mob, int level, int hero, float amount) {
        double plain = Math.max(1, mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? mob.getAttributeValue(Attributes.ATTACK_DAMAGE) : 4);
        float power = (float) Math.clamp(amount / (plain * 1.5), 0.25, 2.2);
        return (float) (FELT * Math.min(1, Config.STRENGTH.get()) * power * Math.pow(Math.clamp(level / (double) hero, 0.2, 1.8), 1.3) * Math.clamp((hero - 8) / 30.0, 0, 1));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onStrike(LivingIncomingDamageEvent event) {
        struck = shielded = null;
        if (event.getEntity().level().isClientSide() || !(event.getSource().getEntity() instanceof Mob mob) || mob == event.getEntity()) return;
        int level = of(mob);
        if (level < 2) return;
        LivingEntity target = event.getEntity();
        ServerPlayer lead = lead(target);
        if (lead == null) return;
        int hero = hero(lead);
        float times = strikes(mob, Math.min(level, hero + ABOVE));
        if (target != lead) times = 1 + (times - 1) * FRIENDS_STRIKE;
        felt = felt(mob, level, hero, event.getAmount()) * (target == lead ? 1 : FRIENDS_STRIKE);
        event.setAmount(event.getAmount() * times);
        struck = target;
        added = times;
    }

    /** Before all that may still save somebody: what the level has added stops at a share of a life. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onStruck(LivingDamageEvent.Pre event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide()) return;
        if (struck == e) {
            struck = null;
            if (event.getNewDamage() <= 0) return;
            event.setNewDamage(Math.max(Math.min(event.getNewDamage(), Math.max(event.getNewDamage() / added, CAP * e.getMaxHealth())), Math.min(felt, CAP) * e.getMaxHealth()));
            through(e, Math.min(felt, CAP));
        }
    }

    private static LivingEntity shielded;
    private static float least;

    /** What this blow takes at least, as a share of a life: a part of that arrives behind any shield. */
    static void through(LivingEntity e, float share) {
        shielded = e;
        least = share * THROUGH * e.getMaxHealth();
    }

    /** After shields of mana and relics, a part of it still arrives. It never kills somebody who would have lived without it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onShielded(LivingDamageEvent.Pre event) {
        LivingEntity e = event.getEntity();
        if (shielded != e) return;
        shielded = null;
        float now = event.getNewDamage(), all = Math.min(least, e.getHealth() + e.getAbsorptionAmount() - 1);
        if (now > 0 && all > now) event.setNewDamage(all);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide() || of(mob) < 2 || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Entity by = event.getSource().getEntity();
        ServerPlayer lead = lead(by);
        if (lead == null) return;
        float times = lasts(mob);
        event.setNewDamage(event.getNewDamage() / (by == lead ? times : 1 + (times - 1) * FRIENDS_LAST));
    }

    // ---- what it is worth

    /** For runes and the like: more for the harder ones, though not as much more as they last. */
    public static float worth(LivingEntity dead) {
        return dead instanceof Mob mob && of(mob) > 1 ? 1 + (lasts(mob) - 1) * 0.5F : 1;
    }

    @SubscribeEvent
    public static void onExperience(LivingExperienceDropEvent event) {
        int level = of(event.getEntity());
        if (level > 1) event.setDroppedExperience(Math.round(event.getDroppedExperience() * (1 + level / 40F)));
    }
}
