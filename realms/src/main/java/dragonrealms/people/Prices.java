package dragonrealms.people;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import dragonrealms.faith.Clergy;
import dragonrealms.realm.Faith;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PotionIngredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What people pay for things, in emeralds. A few are written down here; everything else follows from what it is made of, and what cannot be made from what kind of thing it is. So also the things of
 * another part that comes along some day have a price.
 * <p>
 * And no money comes out of nothing: it is worked out as well what each thing can cost at the least, from all that lies in the shops and all that can be made of it, and nobody ever pays more than a
 * part of that.
 */
public final class Prices {
    /** Nobody sells for less than this part of the price, whatever friends they are and however well one haggles. */
    static final float LEAST = 0.55F;
    /** And nobody pays more than this part of the least that something can cost: also with a gift now and then on top of what one buys. */
    static final float MOST = 0.75F;
    /** of what lies in the shops, this part of its price is what it is worth to those who buy */
    private static final float SHELF = 0.34F;

    /** "thing*count@emeralds": what somebody pays who really wants it. What was bought before is paid as before. */
    private static final String PAID = """
            bone_meal*20@1 wheat_seeds*48@1 beetroot_seeds*48@1 melon_seeds*40@1 pumpkin_seeds*40@1 torchflower_seeds*4@1 pitcher_pod*4@1 string*10@1 leather*5@1 rabbit_hide*8@1 sugar_cane*24@1 cactus*16@1 beef*8@1 porkchop*8@1 chicken*10@1 mutton*8@1 rabbit*6@1 wheat*24@1 potato*24@1 carrot*22@1
            beetroot*22@1 pumpkin*10@1 melon*8@1 melon_slice*60@1 apple*14@1 sweet_berries*30@1 glow_berries*24@1 cocoa_beans*24@1 bamboo*64@1 kelp*48@1 vine*40@1 nether_wart*10@1 cod*10@1 salmon*8@1 tropical_fish*5@1 pufferfish*5@1 egg*14@1 brown_egg*14@1 blue_egg*14@1 sugar*18@1
            brown_mushroom*10@1 red_mushroom*10@1 honey_bottle*4@1 honeycomb*7@1 milk_bucket*2@1 cooked_beef*6@1 cooked_porkchop*6@1 cooked_mutton*7@1 cooked_chicken*8@1 cooked_rabbit*6@1 cooked_cod*8@1 cooked_salmon*7@1 white_wool*9@1 rotten_flesh*48@1 ink_sac*6@1 glow_ink_sac*3@1
            feather*14@1 bone*20@1 spider_eye*10@1 gunpowder*8@1 slime_ball*7@1 phantom_membrane*2@1 rabbit_foot@1 turtle_scute*2@1 armadillo_scute*3@1 nautilus_shell@1 prismarine_shard*14@1 prismarine_crystals*8@1 shulker_shell@3 cobweb*8@1 magma_cream*4@1 ender_pearl@1 blaze_rod*2@1 breeze_rod@1
            ghast_tear@2 dragon_breath*2@1 echo_shard@2 chorus_fruit*16@1 experience_bottle*3@1 totem_of_undying@6 nether_star@14 heart_of_the_sea@6 wither_skeleton_skull@4 creeper_head@3 zombie_head@3 skeleton_skull@3 piglin_head@3 trident@8 golden_apple@3 enchanted_golden_apple@14 goat_horn@1
            diamond@3 gold_ingot*3@2 iron_ingot*5@1 copper_ingot*18@1 raw_iron*6@1 raw_gold*2@1 raw_copper*20@1 coal*20@1 charcoal*24@1 flint*20@1 netherite_scrap@7 ancient_debris@7 lapis_lazuli*14@1 amethyst_shard*9@1 quartz*14@1 redstone*24@1 glowstone_dust*14@1 emerald_ore@1 obsidian*4@1
            crying_obsidian*3@1 cobblestone*64@1 cobbled_deepslate*64@1 stone*56@1 blackstone*48@1 netherrack*64@1 end_stone*32@1 sand*48@1 red_sand*40@1 gravel*56@1 dirt*128@1 clay_ball*32@1 glass*16@1 snowball*64@1 ice*16@1 ice_ball*48@1 oak_log*20@1 spruce_log*20@1 birch_log*20@1 jungle_log*20@1
            acacia_log*20@1 dark_oak_log*20@1 cherry_log*18@1 mangrove_log*18@1 pale_oak_log*16@1 poplar_log*20@1 crimson_stem*18@1 warped_stem*18@1 paper*24@1 book*4@1 saddle@2 name_tag@2 lead*3@1 bell@4 honey_block@1 sponge@2 wet_sponge@2 disc_fragment_5@1 trial_key@2 ominous_trial_key@4 ominous_bottle@1
            heavy_core@10 elytra@24 dragon_head@6 dried_ghast@3 sniffer_egg@5 wind_charge*4@1 resin_clump*20@1 pointed_dripstone*32@1 white_dye*30@1 green_dye*24@1 cobblestone_slab*128@1
            iceandfire:silver_ingot*3@1 iceandfire:raw_silver*4@1 iceandfire:sapphire_gem@3 iceandfire:manuscript@2 iceandfire:dragonbone@4 iceandfire:witherbone*3@1 iceandfire:wither_shard*5@1 iceandfire:pixie_dust*3@2 iceandfire:ectoplasm*2@1 iceandfire:sickly_dragon_meal*2@1 iceandfire:hippogryph_talon@2
            iceandfire:cockatrice_eye@3 iceandfire:troll_tusk@2 iceandfire:hydra_fang@3 iceandfire:hydra_heart@7 iceandfire:deathworm_chitin_yellow*3@2 iceandfire:deathworm_chitin_white*3@2 iceandfire:deathworm_chitin_red*3@2 iceandfire:stymphalian_bird_feather*2@1 iceandfire:amphithere_feather@1
            iceandfire:shiny_scales*2@1 iceandfire:siren_tear@4 iceandfire:hippocampus_fin@2 iceandfire:sea_serpent_fang@2 iceandfire:deathworm_tounge@4 iceandfire:deathworm_egg@4 iceandfire:deathworm_egg_giant@10 iceandfire:rotten_egg@1 iceandfire:dread_shard*2@1 iceandfire:dread_key@5 iceandfire:hippogryph_egg@10
            iceandfire:pixie_wings@2 iceandfire:cannoli*2@1 iceandfire:dragon_ice*8@1 iceandfire:stymphalian_feather_bundle@4
            olympus_wrath:obol*2@1 olympus_wrath:harpy_feather*3@2 olympus_wrath:bronze_shard@1 olympus_wrath:satyr_horn@1 olympus_wrath:tablet_fragment@1 olympus_wrath:shade_essence*3@2 olympus_wrath:empusa_ember*3@2 olympus_wrath:automaton_core@1 olympus_wrath:arachne_silk@1 olympus_wrath:ichor@6
            olympus_wrath:hel_rime*3@2 olympus_wrath:silver_arm_ring@2 olympus_wrath:nectar@2 olympus_wrath:marble*40@1 olympus_wrath:stygian_marble*36@1 olympus_wrath:runestone*36@1
            dragon_dungeons:dungeon_shard*2@3 dragon_dungeons:dungeon_key@4 dragon_dungeons:escape_rope@1 dragon_dungeons:treasure_map_1@2 dragon_dungeons:treasure_map_2@5 dragon_dungeons:rare_casket@6
            dragon_realms:lute@2 dragon_realms:broom*3@1 dragon_relics:relic_dust@1 dragon_grimoires:fire_gem@2 dragon_grimoires:ice_gem@2 dragon_grimoires:lightning_gem@2 dragon_grimoires:water_gem@2 dragon_grimoires:plant_gem@2 dragon_grimoires:earth_gem@2 dragon_grimoires:wind_gem@2 dragon_grimoires:arcane_gem@3
            dragon_aether:aetherite_scrap@8 dragon_aether:celestial_debris@8 dragon_aether:ice_blaze_rod*2@1 dragon_aether:skyray_tear@2 dragon_aether:hoar_bone*8@1 dragon_aether:starstone_dust*10@1 dragon_aether:rime_cream*4@1 dragon_aether:ice_flint*16@1 dragon_aether:ice_shard*24@1 dragon_aether:frost_wart*10@1
            dragon_aether:aetherrack*64@1 dragon_aether:whitestone*56@1 dragon_aether:sky_basalt_block*40@1 dragon_aether:dawn_stem*18@1 dragon_aether:dusk_stem*18@1 dragon_aether:sky_basalt*24@1 dragon_aether:aetherite_upgrade_smithing_template@6 netherite_upgrade_smithing_template@5
            dragon_deep:resonant_shard@1 dragon_deep:hush_silk*3@2 dragon_deep:lamp_fruit*8@1 dragon_deep:echo_stone*48@1 dragon_deep:lamp_stem*18@1 dragon_deep:pure_note@6 dragon_deep:crystal_cluster*3@1 dragon_deep:singing_crystal*4@1 dragon_deep:titan_bone*8@1""";

    private static Object recipes;
    /** for one of each, by {@link #key} */
    private static Map<String, Float> worth = Map.of(), cost = Map.of();
    private static Set<Item> sold = Set.of();

    private Prices() {
    }

    /** Whether it lies in some shop on some day. */
    static boolean sold(Item item) {
        return sold.contains(item);
    }

    /** The smallest price that this one can come down to. */
    static int least(int price) {
        return Math.max(1, (int) Math.ceil(price * LEAST - 0.001F));
    }

    /** Things of one name that are not one thing: potions go by what is in them, scrolls by how strong they are. */
    static String key(ItemStack stack) {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion != null) return id + "#" + potion.potion().map(p -> p.getRegisteredName()).orElse("-");
        return id.getNamespace().equals("dragon_grimoires") && id.getPath().equals("spell_scroll") ? id + "#" + Wares.scroll(stack) : id.toString();
    }

    private static String key(Holder<Item> item) {
        return item.getRegisteredName();
    }

    // ---- what is asked

    /** What one of these is worth to somebody who takes such things, as it is: worn, enchanted, changed. */
    static float worth(ServerLevel level, ItemStack stack) {
        learn(level);
        return plain(stack) * fresh(stack) + extra(stack);
    }

    /** The most that anybody pays for one: less than it could cost. Without an end for what nobody sells and what cannot be made of anything that is sold. */
    static float most(ServerLevel level, ItemStack stack) {
        learn(level);
        Float least = cost.get(key(stack));
        return least == null ? Float.MAX_VALUE : least * MOST * fresh(stack) + extra(stack);
    }

    /** The least that one can cost, or no end; for the trials. */
    static float cost(ServerLevel level, ItemStack stack) {
        learn(level);
        return cost.getOrDefault(key(stack), Float.MAX_VALUE);
    }

    private static float plain(ItemStack stack) {
        Float known = worth.get(key(stack));
        return known != null ? known : guess(stack);
    }

    /** What use has left of it. */
    private static float fresh(ItemStack stack) {
        return !stack.isDamaged() ? 1 : 0.25F + 0.75F * (1 - stack.getDamageValue() / (float) stack.getMaxDamage());
    }

    /** What enchantments add: little for the first ones, which cost hardly anything, and more for much. */
    private static float extra(ItemStack stack) {
        float sum = 0, rare = 0;
        for (ItemEnchantments all : new ItemEnchantments[]{stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY), stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY)}) for (var e : all.entrySet()) {
            if (e.getKey().is(EnchantmentTags.CURSE)) rare -= 1;
            else {
                sum += e.getIntValue();
                if (e.getKey().is(EnchantmentTags.TREASURE)) rare += 2;
            }
        }
        return Math.max(0, 0.25F * (float) Math.pow(sum, 1.3) + rare);
    }

    // ---- where it comes from

    /** Everything is worked out once, when the world begins, and again when the recipes are other ones. */
    static synchronized void learn(ServerLevel level) {
        Object now = level.getServer().getRecipeManager();
        if (now == recipes) return;
        List<Made> made = made(level);
        Map<String, Float> costs = new HashMap<>();
        Set<Item> shops = new java.util.HashSet<>();
        Map<String, Float> shelf = new HashMap<>();
        for (Wares.Priced p : Wares.everything()) {
            shops.add(p.stack().getItem());
            costs.merge(key(p.stack()), least(p.price()) / (float) p.stack().getCount(), Math::min);
            shelf.merge(key(p.stack()), p.price() * SHELF / p.stack().getCount(), Math::min);
        }
        // the counter of the temples, for those of the faith
        for (Faith faith : Faith.values()) for (MerchantOffer o : Clergy.offers(faith, 99)) if (o.getBaseCostA().is(Items.EMERALD) && o.getCostB().isEmpty()) {
            shops.add(o.getResult().getItem());
            costs.merge(key(o.getResult()), o.getBaseCostA().getCount() * LEAST / o.getResult().getCount(), Math::min);
        }
        costs.put(key(new ItemStack(Items.EMERALD)), 1F);
        List<Made> bought = new ArrayList<>(made);
        bought.addAll(villagers(level));
        bought.addAll(emptied());
        settle(bought, costs, 1, Map.of());
        // what they pay: what is written down first, then what can be made of it, and last what is guessed
        Map<String, Float> values = new HashMap<>();
        for (Wares.Priced p : Wares.priced(PAID)) values.merge(key(p.stack()), p.price() / (float) p.stack().getCount(), Math::max);
        values.put(key(new ItemStack(Items.EMERALD)), 1F);
        Map<String, Float> written = Map.copyOf(values);
        settle(made, values, 1.05F, written);
        Set<String> results = new java.util.HashSet<>();
        for (Made m : made) results.add(m.result);
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack one = new ItemStack(item);
            if (!results.contains(key(one))) values.putIfAbsent(key(one), guess(one));
        }
        settle(made, values, 1.05F, written);
        // what lies in the shops for more is worth more, but nobody pays for a bowl what no wood is worth
        shelf.forEach((k, v) -> values.merge(k, v, (made_, on) -> written.containsKey(k) || !results.contains(k) ? Math.max(made_, on) : Math.clamp(on, made_, made_ * 2)));
        sold = shops;
        cost = costs;
        worth = values;
        recipes = now;
    }

    /** Something that can be made: of which things, one of each group, and how many come out of it. @param fine whether the work on it counts for much, as with arms and armour */
    private record Made(String result, int count, boolean fine, List<List<String>> of) {
    }

    /** Works out one from the other until nothing changes any more. @param kept what stays as it is */
    private static void settle(List<Made> made, Map<String, Float> all, float work, Map<String, Float> kept) {
        for (int round = 0; round < 40; round++) {
            boolean moved = false;
            for (Made m : made) {
                if (kept.containsKey(m.result)) continue;
                float sum = 0;
                for (List<String> group : m.of) {
                    float least = Float.MAX_VALUE;
                    for (String k : group) least = Math.min(least, all.getOrDefault(k, Float.MAX_VALUE));
                    sum = least == Float.MAX_VALUE ? least : sum == Float.MAX_VALUE ? sum : sum + least;
                }
                if (sum == Float.MAX_VALUE) continue;
                float one = sum / m.count * (work > 1 && m.fine ? 1.5F : work);
                Float before = all.get(m.result);
                if (before != null && before <= one * 1.0001F) continue;
                all.put(m.result, one);
                moved = true;
            }
            if (!moved) return;
        }
    }

    /** All recipes. Those which only change a thing, such as a trim or a colour, make nothing. */
    private static List<Made> made(ServerLevel level) {
        List<Made> all = new ArrayList<>();
        ContextMap context = SlotDisplayContext.fromLevel(level);
        List<Holder<Potion>> potions = new ArrayList<>(BuiltInRegistries.POTION.listElements().map(h -> (Holder<Potion>) h).toList());
        for (RecipeHolder<?> holder : level.getServer().getRecipeManager().getRecipes()) {
            if (holder.value() instanceof BrewingRecipe brew) {
                // three bottles out of one thing
                ItemStack out = brew.getOutput().create();
                List<String> in = keys(brew.getInput(), potions), with = keys(brew.getReagent(), potions);
                if (!out.isEmpty()) all.add(new Made(key(out), 3, false, List.of(in, in, in, with)));
                continue;
            }
            List<Ingredient> parts = holder.value().placementInfo().ingredients();
            if (parts.isEmpty()) continue;
            List<List<String>> of = parts.stream().map(i -> i.items().map(Prices::key).toList()).toList();
            for (RecipeDisplay display : holder.value().display()) for (ItemStack out : display.result().resolveForStacks(context)) if (!out.isEmpty()) all.add(new Made(key(out), out.getCount(), out.isDamageableItem(), of));
        }
        all.removeIf(m -> m.of.stream().anyMatch(group -> group.contains(m.result)));
        return all;
    }

    /** A bottle that has been drunk and a bucket that has been poured out are left over: they have been paid for as well. */
    private static List<Made> emptied() {
        List<Made> all = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack one = new ItemStack(item);
            var left = one.get(DataComponents.USE_REMAINDER);
            ItemStack rest = left != null ? left.convertInto().create() : one.getItem() instanceof net.minecraft.world.item.BucketItem && item != Items.BUCKET ? new ItemStack(Items.BUCKET) : ItemStack.EMPTY;
            if (!rest.isEmpty()) all.add(new Made(key(rest), 1, false, List.of(List.of(key(one)))));
        }
        return all;
    }

    /** The villagers of the game sell things as well, and so do those who wander: as if one made them of emeralds. A bit less than they ask, for those whom they like. */
    private static List<Made> villagers(ServerLevel level) {
        List<Made> all = new ArrayList<>();
        var ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        for (var trade : level.registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE).listElements().toList()) {
            JsonElement read = VillagerTrade.CODEC.encodeStart(ops, trade.value()).result().orElse(null);
            if (read == null) continue;
            JsonObject o = read.getAsJsonObject();
            List<List<String>> of = new ArrayList<>();
            boolean known = true;
            for (String part : new String[]{"wants", "additional_wants"}) if (o.get(part) instanceof JsonObject w) {
                boolean money = w.get("id").getAsString().equals("minecraft:emerald");
                int n = w.has("count") ? w.get("count").isJsonPrimitive() ? w.get("count").getAsInt() : 1 : 1;
                if (money) n = Math.max(1, (int) (n * 0.75F));
                for (int i = 0; i < n; i++) of.add(List.of(w.get("id").getAsString()));
            } else known &= !part.equals("wants");
            if (!known || !(o.get("gives") instanceof JsonObject g) || g.get("id").getAsString().equals("minecraft:emerald")) continue;
            ItemStack out = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(g.get("id").getAsString())));
            // what is brewed or written differs from one to the next
            if (!out.isEmpty() && !out.has(DataComponents.POTION_CONTENTS)) all.add(new Made(key(out), g.has("count") ? g.get("count").getAsInt() : 1, false, of));
        }
        return all;
    }

    private static List<String> keys(PotionIngredient part, List<Holder<Potion>> potions) {
        List<String> all = new ArrayList<>();
        part.ingredient().items().forEach(item -> {
            if (part.potions().isEmpty()) all.add(key(item));
            else for (Holder<Potion> p : potions) {
                ItemStack one = PotionContents.createItemStack(item.value(), p);
                if (part.test(one)) all.add(key(one));
            }
        });
        return all;
    }

    // ---- what nobody has written down

    /** From what kind of thing it is, how rare it is and what it can do. */
    private static float guess(ItemStack stack) {
        Set<Goods> kinds = Goods.of(stack);
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        int rare = new ItemStack(stack.getItem()).getRarity().ordinal();
        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion != null) {
            boolean plain = potion.potion().isEmpty() || potion.potion().get().value().getEffects().isEmpty();
            float one = plain ? 0.08F : potion.potion().get().getRegisteredName().matches(".*(long|strong)_.*") ? 1.1F : 0.8F;
            return stack.is(Items.TIPPED_ARROW) ? 0.05F + one / 8 : stack.is(Items.LINGERING_POTION) ? one + 0.4F : one;
        }
        if (path.equals("spell_scroll")) return new float[]{0.6F, 0.6F, 2, 5, 9, 12}[Math.clamp(Wares.scroll(stack), 0, 5)];
        if (path.startsWith("dragonegg")) return 22;
        if (path.startsWith("dragonscales")) return 1;
        if (path.startsWith("sea_serpent_scales")) return 0.8F;
        if (path.endsWith("_dragon_blood")) return 5;
        if (path.endsWith("_dragon_heart")) return 11;
        if (path.startsWith("dragon_skull")) return 9;
        if (path.endsWith("_dragon_flesh")) return 0.6F;
        if (path.startsWith("summoning_crystal")) return 6;
        if (path.contains("troll_leather") || path.startsWith("troll_leather")) return stack.isDamageableItem() ? 5 : 1.2F;
        if (path.startsWith("music_disc") || path.startsWith("disc_")) return 3 + rare;
        if (path.endsWith("_skull") || path.endsWith("_head")) return 3 + rare;
        if (path.endsWith("smithing_template")) return 2 + rare;
        if (stack.isDamageableItem()) return gear(stack, rare);
        var food = stack.get(DataComponents.FOOD);
        if (food != null) return 0.02F * food.nutrition() * (1 + rare);
        if (kinds.contains(Goods.MAGIC)) return new float[]{0.6F, 2, 6, 12}[rare];
        if (kinds.contains(Goods.SEED) || kinds.contains(Goods.CROP)) return 0.03F + rare;
        if (kinds.contains(Goods.WOOD)) return 0.015F;
        if (kinds.contains(Goods.STONE) || kinds.contains(Goods.BUILD)) return 0.016F + rare * 0.5F;
        return new float[]{0.12F, 1.2F, 3, 6}[rare];
    }

    private static float gear(ItemStack stack, int rare) {
        ItemAttributeModifiers all = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        double[] sum = new double[2];
        for (var m : all.modifiers()) {
            if (m.attribute().is(Attributes.ATTACK_DAMAGE)) sum[0] += m.modifier().amount();
            if (m.attribute().is(Attributes.ARMOR) || m.attribute().is(Attributes.ARMOR_TOUGHNESS)) sum[1] += m.modifier().amount();
        }
        return (float) (0.4 + Math.max(0, sum[0] - 3) * 0.55 + sum[1] * 0.6 + stack.getMaxDamage() / 700.0 + new float[]{0, 1.5F, 4, 8}[rare]);
    }

    /** Whether there is more to it than to another one of its kind: then one is asked before it goes. */
    static boolean special(ItemStack stack) {
        for (DataComponentType<?> part : stack.getComponentsPatch().keySet()) {
            if (part == DataComponents.DAMAGE || part == DataComponents.POTION_CONTENTS || part == DataComponents.REPAIR_COST || part == DataComponents.LORE || part == DataComponents.OMINOUS_BOTTLE_AMPLIFIER || part == DataComponents.SUSPICIOUS_STEW_EFFECTS) continue;
            Identifier id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(part);
            if (id != null && id.getNamespace().equals("dragon_grimoires") && Wares.scroll(stack) > 0) continue;
            return true;
        }
        return false;
    }
}
