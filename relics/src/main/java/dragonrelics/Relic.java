package dragonrelics;

import com.iafenvoy.iceandfire.element.DragonElement;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static dragonrelics.Tier.*;

/**
 * Every relic: where it is worn, how rare it is and its numbers. The classes in <code>effect</code> look the numbers up;
 * what does not need code is an attribute. A number grows with each level: {@link #a} and {@link #b} give it for the wearer.
 */
public final class Relic {
    public static final int MAX_LEVEL = 5;
    public static final List<Relic> ALL = new ArrayList<>();
    private static final Map<String, Relic> BY_ID = new LinkedHashMap<>();
    private static final Operation ADD = Operation.ADD_VALUE, BASE = Operation.ADD_MULTIPLIED_BASE;
    private static final String RING = "ring", NECKLACE = "necklace", BRACELET = "bracelet", BELT = "belt", CHARM = "charm", BACK = "back", HEAD = "head", HANDS = "hands", FEET = "feet";

    /** A number of the ability: what it is at level I and what each level adds. What is counted is rounded down. */
    public record Value(float base, float step, boolean percent, boolean whole) {
        static final Value NONE = new Value(0, 0, false, false);

        public float at(int level) {
            float value = this.base + this.step * (level - 1);
            return this.whole ? (int) (value + 0.01F) : value;
        }

        public String text(int level) {
            float v = this.at(level) * (this.percent ? 100 : 1);
            return (Math.abs(v - Math.round(v)) < 0.05F ? String.valueOf(Math.round(v)) : String.format(java.util.Locale.ROOT, "%.1f", v).replace('.', ',')) + (this.percent ? " %" : "");
        }
    }

    public record Bonus(Identifier attribute, float base, float step, Operation operation) {
        public Optional<? extends Holder<Attribute>> holder() {
            return BuiltInRegistries.ATTRIBUTE.get(this.attribute);
        }
    }

    // ---- the four pieces of each element
    public static final Relic FIRE_RING = relic("fire_ring", RING, RARE).of(DragonElement.FIRE).a(4, 1);
    public static final Relic FIRE_BRACELET = relic("fire_bracelet", BRACELET, RARE).of(DragonElement.FIRE).pa(0.10F, 0.025F);
    public static final Relic FIRE_NECKLACE = relic("fire_necklace", NECKLACE, EPIC).of(DragonElement.FIRE).a(6, 1.5F).cooldown(60, 0);
    public static final Relic FIRE_BELT = relic("fire_belt", BELT, EPIC).of(DragonElement.FIRE).a(3, 0.75F).active(18, 1);
    public static final Relic ICE_RING = relic("ice_ring", RING, RARE).of(DragonElement.ICE).a(2, 0.5F);
    public static final Relic ICE_BRACELET = relic("ice_bracelet", BRACELET, RARE).of(DragonElement.ICE).a(5, 1);
    public static final Relic ICE_NECKLACE = relic("ice_necklace", NECKLACE, EPIC).of(DragonElement.ICE).pa(0.10F, 0.025F);
    public static final Relic ICE_BELT = relic("ice_belt", BELT, EPIC).of(DragonElement.ICE).a(8, 2).active(20, 1);
    public static final Relic LIGHTNING_RING = relic("lightning_ring", RING, RARE).of(DragonElement.LIGHTNING).a(4, 1);
    public static final Relic LIGHTNING_BRACELET = relic("lightning_bracelet", BRACELET, RARE).of(DragonElement.LIGHTNING).pa(0.03F, 0.005F);
    public static final Relic LIGHTNING_NECKLACE = relic("lightning_necklace", NECKLACE, EPIC).of(DragonElement.LIGHTNING).a(8, 2);
    public static final Relic LIGHTNING_BELT = relic("lightning_belt", BELT, EPIC).of(DragonElement.LIGHTNING).a(8, 1).b(6, 1).active(10, 0.5F);
    public static final Relic WATER_RING = relic("water_ring", RING, RARE).of(DragonElement.WATER).pa(0.08F, 0.02F);
    public static final Relic WATER_BRACELET = relic("water_bracelet", BRACELET, RARE).of(DragonElement.WATER).a(6, 1.5F).cooldown(20, 2);
    public static final Relic WATER_NECKLACE = relic("water_necklace", NECKLACE, EPIC).of(DragonElement.WATER).a(1, 0.25F).gives("water_movement_efficiency", 0.4F, 0.1F, ADD);
    public static final Relic WATER_BELT = relic("water_belt", BELT, EPIC).of(DragonElement.WATER).a(7, 1.5F).b(3, 0.75F).active(18, 1);
    public static final Relic PLANT_RING = relic("plant_ring", RING, RARE).of(DragonElement.PLANT).pa(0.12F, 0.02F);
    public static final Relic PLANT_BRACELET = relic("plant_bracelet", BRACELET, RARE).of(DragonElement.PLANT).a(3, 0.75F);
    public static final Relic PLANT_NECKLACE = relic("plant_necklace", NECKLACE, EPIC).of(DragonElement.PLANT).a(1, 0.25F);
    public static final Relic PLANT_BELT = relic("plant_belt", BELT, EPIC).of(DragonElement.PLANT).a(1.5F, 0.35F).active(30, 1.5F);
    public static final Relic EARTH_RING = relic("earth_ring", RING, RARE).of(DragonElement.EARTH).a(3, 0.75F);
    public static final Relic EARTH_BRACELET = relic("earth_bracelet", BRACELET, RARE).of(DragonElement.EARTH).pa(0.30F, 0.05F).b(3, 1).cooldown(10, 0.5F);
    public static final Relic EARTH_NECKLACE = relic("earth_necklace", NECKLACE, EPIC).of(DragonElement.EARTH).pa(0.12F, 0.02F);
    public static final Relic EARTH_BELT = relic("earth_belt", BELT, EPIC).of(DragonElement.EARTH).a(7, 1.5F).active(20, 1);
    public static final Relic WIND_RING = relic("wind_ring", RING, RARE).of(DragonElement.WIND).pa(0.15F, 0.03F);
    public static final Relic WIND_BRACELET = relic("wind_bracelet", BRACELET, RARE).of(DragonElement.WIND).pa(0.06F, 0.01F);
    public static final Relic WIND_NECKLACE = relic("wind_necklace", NECKLACE, EPIC).of(DragonElement.WIND).pa(0.60F, 0.10F);
    public static final Relic WIND_BELT = relic("wind_belt", BELT, EPIC).of(DragonElement.WIND).a(5, 1).active(12, 0.5F);

    // ---- rings
    public static final Relic BLOOD_RING = relic("blood_ring", RING, RARE).pa(0.04F, 0.01F);
    public static final Relic MAGNET_RING = relic("magnet_ring", RING, COMMON).a(5, 1);
    public static final Relic GREED_RING = relic("greed_ring", RING, RARE).na(1, 0.34F).pb(0.10F, 0.05F);
    public static final Relic MANA_RING = relic("mana_ring", RING, COMMON).a(5, 2).gives("dragon_grimoires:max_mana", 25, 10, ADD).gives("dragon_grimoires:mana_regen", 1, 0.5F, ADD);
    public static final Relic ECHO_RING = relic("echo_ring", RING, EPIC).pa(0.12F, 0.02F);
    public static final Relic TWIN_SEAL = relic("twin_seal", RING, EPIC).pa(0.40F, 0.05F);
    public static final Relic TITAN_SEAL = relic("titan_seal", RING, RARE).pa(0.08F, 0.02F).b(3, 1);
    public static final Relic HAWK_RING = relic("hawk_ring", RING, RARE).pa(0.15F, 0.03F).pb(0.15F, 0.04F);
    public static final Relic SHADOW_RING = relic("shadow_ring", RING, EPIC).a(2, 0.5F).pb(0.12F, 0.03F);
    public static final Relic RIDER_RING = relic("rider_ring", RING, EPIC).pa(0.15F, 0.03F).pb(0.15F, 0.03F);
    public static final Relic VOID_RING = relic("void_ring", RING, LEGENDARY).cooldown(180, 20);

    // ---- necklaces
    public static final Relic FANG_NECKLACE = relic("fang_necklace", NECKLACE, COMMON).pa(0.10F, 0.03F).gives("attack_damage", 1, 0.5F, ADD);
    public static final Relic PHOENIX_AMULET = relic("phoenix_amulet", NECKLACE, LEGENDARY).pa(0.40F, 0.10F).cooldown(600, 60);
    public static final Relic HYDRA_NECKLACE = relic("hydra_necklace", NECKLACE, EPIC).a(1, 0.2F).gives("max_health", 2, 0.5F, ADD);
    public static final Relic GORGON_MEDALLION = relic("gorgon_medallion", NECKLACE, LEGENDARY).a(3, 0.5F).active(45, 3);
    public static final Relic SIREN_TEAR = relic("siren_tear", NECKLACE, EPIC).a(6, 1).active(40, 2);
    public static final Relic TREASURE_NECKLACE = relic("treasure_necklace", NECKLACE, RARE).a(12, 4).gives("luck", 0.5F, 0.25F, ADD);
    public static final Relic SOUL_GEM = relic("soul_gem", NECKLACE, LEGENDARY).pa(0.20F, 0.04F).b(2, 0.5F);
    public static final Relic MANA_PENDANT = relic("mana_pendant", NECKLACE, RARE).pa(0.15F, 0.03F).gives("dragon_grimoires:max_mana", 20, 10, ADD);

    // ---- bracelets
    public static final Relic THORN_BRACELET = relic("thorn_bracelet", BRACELET, COMMON).pa(0.20F, 0.05F).gives("armor", 1, 0.25F, ADD);
    public static final Relic BERSERK_BRACELET = relic("berserk_bracelet", BRACELET, EPIC).pa(0.20F, 0.04F);
    public static final Relic ARCHER_BRACELET = relic("archer_bracelet", BRACELET, EPIC).pa(0.50F, 0.05F);
    public static final Relic SMITH_BRACELET = relic("smith_bracelet", BRACELET, RARE).a(20, -3);
    public static final Relic HOOK_BRACELET = relic("hook_bracelet", BRACELET, EPIC).a(16, 2).active(8, 0.5F);
    public static final Relic RUNE_BRACELET = relic("rune_bracelet", BRACELET, EPIC).pa(0.08F, 0.02F);

    // ---- belts
    public static final Relic ALCHEMIST_BELT = relic("alchemist_belt", BELT, RARE).pa(0.25F, 0.10F).pb(0.20F, 0.05F);
    public static final Relic GIANT_BELT = relic("giant_belt", BELT, RARE).a(0.5F, 0.125F).gives("max_health", 4, 1, ADD).gives("knockback_resistance", 0.1F, 0.025F, ADD);
    public static final Relic TOOL_BELT = relic("tool_belt", BELT, COMMON).pa(0.02F, 0.005F).gives("block_interaction_range", 1, 0.25F, ADD).gives("block_break_speed", 0.10F, 0.05F, BASE);
    public static final Relic SERPENT_BELT = relic("serpent_belt", BELT, EPIC).pa(0.10F, 0.03F).gives("submerged_mining_speed", 0.4F, 0.1F, ADD).gives("oxygen_bonus", 2, 1, ADD);
    public static final Relic FEAST_BELT = relic("feast_belt", BELT, COMMON).pa(0.20F, 0.05F).b(2, 1);

    // ---- charms
    public static final Relic DRAGON_HEART = relic("dragon_heart", CHARM, LEGENDARY).pa(0.10F, 0.02F).b(1, 0.25F).gives("max_health", 6, 2, ADD);
    public static final Relic SOUL_LANTERN = relic("soul_lantern", CHARM, EPIC).a(2, 0.5F).nb(2, 0.5F);
    public static final Relic PIXIE_LAMP = relic("pixie_lamp", CHARM, RARE).a(2, 0.5F).b(12, -1.5F);
    public static final Relic DRAGON_EYE = relic("dragon_eye", CHARM, RARE).pa(0.08F, 0.02F).b(48, 12);
    public static final Relic DRAGON_WHISTLE = relic("dragon_whistle", CHARM, RARE).pa(0.10F, 0.025F).active(30, 3);
    public static final Relic HOURGLASS = relic("hourglass", CHARM, LEGENDARY).a(4, 0.5F).active(90, 7.5F);
    public static final Relic LUCKY_DIE = relic("lucky_die", CHARM, COMMON).pa(0.10F, 0.03F).gives("luck", 1, 0.5F, ADD);
    public static final Relic MIRROR_CHARM = relic("mirror_charm", CHARM, EPIC).pa(0.20F, 0.04F);
    public static final Relic BLOOD_VIAL = relic("blood_vial", CHARM, EPIC).pa(0.15F, 0.03F).pb(0.05F, 0).active(45, 2);

    // ---- on the back
    public static final Relic AMPHITHERE_CAPE = relic("amphithere_cape", BACK, EPIC).na(1, 0.34F);
    public static final Relic HIPPOGRYPH_CAPE = relic("hippogryph_cape", BACK, RARE).pa(0.40F, 0.10F).gives("jump_strength", 0.10F, 0.03F, BASE).gives("movement_speed", 0.04F, 0.01F, BASE);
    public static final Relic SHADOW_CAPE = relic("shadow_cape", BACK, EPIC).a(4, 1).pb(0.30F, 0.05F).active(35, 2);
    public static final Relic DRAGON_MANTLE = relic("dragon_mantle", BACK, LEGENDARY).a(6, 1).pb(0.15F, 0.03F).active(40, 2).gives("armor", 2, 0.5F, ADD);
    public static final Relic SPIDER_CAPE = relic("spider_cape", BACK, RARE).pa(0.60F, 0.10F);
    public static final Relic TROLL_CAPE = relic("troll_cape", BACK, COMMON).pa(0.08F, 0.02F).gives("knockback_resistance", 0.2F, 0.05F, ADD);
    public static final Relic STYMPHALIAN_CAPE = relic("stymphalian_cape", BACK, EPIC).na(6, 1).b(3, 0.75F).cooldown(4, 0.25F).gives("armor", 1, 0.5F, ADD);

    // ---- on the head
    public static final Relic DRAGON_CROWN = relic("dragon_crown", HEAD, LEGENDARY).pa(0.15F, 0.03F).pb(0.03F, 0.005F);
    public static final Relic ARCANE_CIRCLET = relic("arcane_circlet", HEAD, EPIC).pa(0.08F, 0.02F).gives("dragon_grimoires:max_mana", 40, 10, ADD).gives("dragon_grimoires:mana_regen", 1, 0.25F, ADD);
    public static final Relic MINER_LAMP = relic("miner_lamp", HEAD, COMMON).a(5, 1);
    public static final Relic DREAD_CROWN = relic("dread_crown", HEAD, LEGENDARY).na(3, 0.5F).b(3, 0.5F).active(60, 4);
    public static final Relic LAUREL_CROWN = relic("laurel_crown", HEAD, RARE).pa(0.15F, 0.05F).b(4, 1);
    public static final Relic RAM_HORNS = relic("ram_horns", HEAD, EPIC).a(6, 1.5F).active(10, 0.5F);
    public static final Relic CYCLOPS_EYE = relic("cyclops_eye", HEAD, EPIC).pa(0.10F, 0.02F);

    // ---- gloves
    public static final Relic FORGE_GLOVES = relic("forge_gloves", HANDS, COMMON).pa(0.20F, 0.05F);
    public static final Relic THIEF_GLOVES = relic("thief_gloves", HANDS, RARE).pa(0.06F, 0.015F);
    public static final Relic DUELIST_GLOVES = relic("duelist_gloves", HANDS, RARE).pa(0.10F, 0.03F).gives("attack_speed", 0.06F, 0.02F, BASE);
    public static final Relic RAIN_GLOVES = relic("rain_gloves", HANDS, EPIC).a(3, 0.5F).active(30, 1.5F);
    public static final Relic GARDENER_GLOVES = relic("gardener_gloves", HANDS, COMMON).a(3, -0.4F);
    public static final Relic STONE_FISTS = relic("stone_fists", HANDS, COMMON).a(3, 1).gives("attack_knockback", 0.3F, 0.1F, ADD);
    public static final Relic DRAGON_CLAWS = relic("dragon_claws", HANDS, LEGENDARY).a(0.5F, 0.1F).gives("attack_damage", 1, 0.5F, ADD);

    // ---- on the feet
    public static final Relic WATER_STRIDERS = relic("water_striders", FEET, RARE).pa(0.15F, 0.05F);
    public static final Relic SEVEN_LEAGUE_BOOTS = relic("seven_league_boots", FEET, EPIC).pa(0.20F, 0.05F).gives("step_height", 0.6F, 0, ADD);
    public static final Relic WIND_ANKLETS = relic("wind_anklets", FEET, RARE).a(6, 0.75F).active(4, 0.25F);
    public static final Relic FROST_BOOTS = relic("frost_boots", FEET, RARE).a(2, 0.5F);
    public static final Relic EMBER_BOOTS = relic("ember_boots", FEET, EPIC).a(1.5F, 0.5F);
    public static final Relic GOAT_SANDALS = relic("goat_sandals", FEET, COMMON).a(1.5F, 0.5F).gives("safe_fall_distance", 2, 0.5F, ADD);
    public static final Relic SILENT_BOOTS = relic("silent_boots", FEET, COMMON).pa(0.20F, 0.05F).gives("sneaking_speed", 0.15F, 0.05F, ADD);
    public static final Relic QUAKE_BOOTS = relic("quake_boots", FEET, EPIC).a(4, 1);

    // ---- only in the Echo (the module deep), where the slippers do what they do
    public static final Relic MOSS_SLIPPERS = relic("moss_slippers", FEET, RARE).pa(0.30F, 0.05F).gives("sneaking_speed", 0.20F, 0.05F, ADD).gives("safe_fall_distance", 3, 1, ADD);
    public static final Relic RESONANT_HEART = relic("resonant_heart", NECKLACE, EPIC).pa(0.35F, 0.05F).b(14, 4).gives("max_health", 2, 0.5F, ADD);
    public static final Relic DEEP_VOICE = relic("deep_voice", CHARM, LEGENDARY).a(16, 4).active(45, 3);

    public final String id, slot;
    public final Tier tier;
    /** its set, if it is part of one */
    @Nullable
    public DragonElement element;
    public Value a = Value.NONE, b = Value.NONE;
    /** seconds */
    private Value cooldown = Value.NONE;
    /** used with a key instead of working by itself */
    public boolean active;
    public final List<Bonus> bonuses = new ArrayList<>();

    private Relic(String id, String slot, Tier tier) {
        this.id = id;
        this.slot = slot;
        this.tier = tier;
    }

    private static Relic relic(String id, String slot, Tier tier) {
        Relic relic = new Relic(id, slot, tier);
        ALL.add(relic);
        BY_ID.put(id, relic);
        return relic;
    }

    @Nullable
    public static Relic get(String id) {
        return BY_ID.get(id);
    }

    private Relic of(DragonElement element) {
        this.element = element;
        return this;
    }

    private Relic a(float base, float step) {
        this.a = new Value(base, step, false, false);
        return this;
    }

    /** Something that is counted: arrows, souls, jumps. */
    private Relic na(float base, float step) {
        this.a = new Value(base, step, false, true);
        return this;
    }

    private Relic nb(float base, float step) {
        this.b = new Value(base, step, false, true);
        return this;
    }

    private Relic pa(float base, float step) {
        this.a = new Value(base, step, true, false);
        return this;
    }

    private Relic b(float base, float step) {
        this.b = new Value(base, step, false, false);
        return this;
    }

    private Relic pb(float base, float step) {
        this.b = new Value(base, step, true, false);
        return this;
    }

    /** @param less seconds that each level takes away */
    private Relic cooldown(float seconds, float less) {
        this.cooldown = new Value(seconds, -less, false, false);
        return this;
    }

    private Relic active(float seconds, float less) {
        this.active = true;
        return this.cooldown(seconds, less);
    }

    private Relic gives(String attribute, float base, float step, Operation operation) {
        this.bonuses.add(new Bonus(Identifier.parse(attribute), base, step, operation));
        return this;
    }

    public int worn(LivingEntity player) {
        return Worn.of(player).level(this);
    }

    public boolean on(LivingEntity player) {
        return this.worn(player) > 0;
    }

    /** First number of the ability for this wearer, 0 without the relic. */
    public float a(LivingEntity player) {
        int level = this.worn(player);
        return level == 0 ? 0 : this.a.at(level);
    }

    public float b(LivingEntity player) {
        int level = this.worn(player);
        return level == 0 ? 0 : this.b.at(level);
    }

    public boolean hasCooldown() {
        return this.cooldown != Value.NONE;
    }

    /** In seconds, before what makes it shorter for a player. */
    public float cooldown(int level) {
        return this.cooldown.at(level);
    }

    public MutableComponent title() {
        return Component.translatable("item." + DragonRelics.ID + "." + this.id);
    }

    public MutableComponent ability() {
        return Component.translatable("relic." + DragonRelics.ID + "." + this.id);
    }

    public MutableComponent description(int level) {
        return Component.translatable("relic." + DragonRelics.ID + "." + this.id + ".desc", this.a.text(level), this.b.text(level), this.cooldown.text(level));
    }
}
