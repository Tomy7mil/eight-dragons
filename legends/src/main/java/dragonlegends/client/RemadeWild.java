package dragonlegends.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.npc.BabyVillagerModel;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.villager.VillagerData;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** New bodies for animals and the people of the villages. */
public final class RemadeWild {
    private RemadeWild() {
    }

    /** a body that has the name of its layer */
    private static void body(String name) {
        Remade.body(name + "#main", name);
    }

    private static void grown(String... names) {
        for (String n : names) {
            body(n);
            body(n + "_baby");
        }
    }

    /** skins that are called as in the game */
    private static void skins(String folder, String... names) {
        for (String n : names) Remade.skin(folder + "/" + n, n);
    }

    /** the same, with those of the young */
    private static void family(String folder, String... names) {
        for (String n : names) skins(folder, n, n + "_baby");
    }

    static void all() {
        pets();
        farm();
        wilds();
        waters();
        gear();
        body("villager");
        body("villager_baby");
        body("wandering_trader");
        skins("wandering_trader", "wandering_trader");
    }

    private static void pets() {
        grown("wolf", "cat", "ocelot", "horse", "donkey", "mule", "zombie_horse", "skeleton_horse");
        for (String coat : new String[]{"", "_ashen", "_black", "_chestnut", "_rusty", "_snowy", "_spotted", "_striped", "_woods"}) family("wolf", "wolf" + coat, "wolf" + coat + "_tame", "wolf" + coat + "_angry");
        family("wolf", "wolf_collar");
        // the band around the neck of a cat is a part of its body now, that only this skin shows
        Remade.body("cat#collar", "cat");
        Remade.body("cat_baby#collar", "cat_baby");
        family("cat", "ocelot", "cat_collar", "cat_all_black", "cat_black", "cat_british_shorthair", "cat_calico", "cat_jellie", "cat_persian", "cat_ragdoll", "cat_red", "cat_siamese", "cat_tabby", "cat_white");
        family("horse", "donkey", "mule", "horse_zombie", "horse_skeleton", "horse_white", "horse_creamy", "horse_chestnut", "horse_brown", "horse_black", "horse_gray", "horse_darkbrown",
                "horse_markings_white", "horse_markings_whitefield", "horse_markings_whitedots", "horse_markings_blackdots");
        // the horse of the dread knights borrows the bones of the skeleton horse
        Remade.skin("iceandfire:textures/entity/dread/dread_knight_horse.png", "dread_horse");
        body("parrot");
        skins("parrot", "parrot_red_blue", "parrot_blue", "parrot_green", "parrot_yellow_blue", "parrot_grey");
    }

    private static void farm() {
        grown("cow", "warm_cow", "cold_cow", "mooshroom", "pig", "sheep", "goat", "chicken");
        body("cold_pig");
        body("cold_chicken");
        family("cow", "cow_temperate", "cow_warm", "cow_cold", "mooshroom_red", "mooshroom_brown");
        family("pig", "pig_temperate", "pig_warm", "pig_cold");
        family("chicken", "chicken_temperate", "chicken_warm", "chicken_cold");
        family("goat", "goat");
        // the wool is a body of its own; what the shears leave takes the dye on the body itself
        Remade.body("sheep#wool", "sheep_wool");
        Remade.body("sheep_baby#wool", "sheep_wool_baby");
        Remade.body("sheep#wool_undercoat", "sheep");
        family("sheep", "sheep", "sheep_wool");
        skins("sheep", "sheep_wool_undercoat");
    }

    private static void wilds() {
        grown("fox", "rabbit", "panda", "polar_bear", "llama", "camel", "bee", "armadillo", "sniffer");
        family("fox", "fox", "fox_sleep", "fox_snow", "fox_snow_sleep");
        family("rabbit", "rabbit_brown", "rabbit_white", "rabbit_black", "rabbit_gold", "rabbit_salt", "rabbit_white_splotched", "rabbit_toast", "rabbit_caerbannog");
        skins("panda", "panda", "panda_brown", "panda_lazy", "panda_worried", "panda_playful", "panda_weak", "panda_aggressive", "panda_baby", "brown_panda_baby", "lazy_panda_baby", "worried_panda_baby", "playful_panda_baby", "weak_panda_baby", "aggressive_panda_baby");
        family("bear", "polarbear");
        Remade.body("trader_llama#main", "llama");
        Remade.body("trader_llama_baby#main", "llama_baby");
        family("llama", "llama_brown", "llama_creamy", "llama_gray", "llama_white");
        skins("camel", "camel", "camel_baby", "camel_husk");
        family("bee", "bee", "bee_angry", "bee_nectar", "bee_angry_nectar");
        body("bat");
        skins("bat", "bat");
        family("armadillo", "armadillo");
        skins("sniffer", "sniffer", "snifflet");
    }

    private static void waters() {
        grown("squid", "glow_squid", "dolphin", "axolotl", "turtle", "nautilus");
        family("squid", "squid", "glow_squid");
        family("dolphin", "dolphin");
        family("axolotl", "axolotl_lucy", "axolotl_wild", "axolotl_gold", "axolotl_cyan", "axolotl_blue");
        family("turtle", "turtle");
        family("nautilus", "nautilus");
        body("zombie_nautilus");
        body("zombie_nautilus_coral");
        skins("nautilus", "zombie_nautilus", "zombie_nautilus_coral");
        body("frog");
        body("tadpole");
        skins("frog", "frog_temperate", "frog_cold", "frog_warm");
        skins("tadpole", "tadpole");
        body("cod");
        for (String size : new String[]{"salmon", "salmon_small", "salmon_large"}) Remade.body(size + "#main", "salmon");
        skins("fish", "cod", "salmon", "tropical_a", "tropical_b");
        for (String part : new String[]{"#main", "#pattern"}) {
            Remade.body("tropical_fish_small" + part, "tropical_small");
            Remade.body("tropical_fish_large" + part, "tropical_large");
        }
        for (int i = 1; i <= 6; i++) skins("fish", "tropical_a_pattern_" + i, "tropical_b_pattern_" + i);
        body("pufferfish_small");
        body("pufferfish_medium");
        body("pufferfish_big");
    }

    private static void gear() {
        Remade.body("llama#decor", "llama_decor");
        Remade.body("llama_baby#decor", "llama_decor_baby");
        for (String dye : new String[]{"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"})
            Remade.skin("equipment/llama_body/" + dye, "llama_" + dye + "_carpet");
        Remade.skin("equipment/llama_body/trader_llama", "llama_trader");
        Remade.skin("equipment/llama_body/trader_llama_baby", "llama_trader_baby");
        for (String horse : new String[]{"horse", "donkey", "mule", "skeleton_horse", "zombie_horse"}) {
            Remade.body(horse + "#saddle", "horse_saddle");
            Remade.skin("equipment/" + horse + "_saddle/saddle", "horse_saddle");
        }
        for (String camel : new String[]{"camel", "camel_husk"}) {
            Remade.body(camel + "#saddle", "camel_saddle");
            Remade.skin("equipment/" + camel + "_saddle/saddle", "camel_saddle");
        }
        for (String s : new String[]{"pig", "nautilus"}) {
            Remade.body(s + "#saddle", s + "_saddle");
            Remade.skin("equipment/" + s + "_saddle/saddle", s + "_saddle");
        }
        body("horse_armor");
        Remade.body("undead_horse_armor#main", "horse_armor");
        for (String s : new String[]{"iron", "gold", "diamond", "copper", "netherite", "leather", "leather_overlay"}) Remade.skin("equipment/horse_body/" + s, "horse_armor_" + s);
        body("nautilus_armor");
        for (String s : new String[]{"iron", "gold", "diamond", "copper", "netherite"}) Remade.skin("equipment/nautilus_body/" + s, "nautilus_armor_" + s);
        body("wolf_armor");
        Remade.skin("equipment/wolf_body/armadillo_scute", "wolf_armor_scute");
        Remade.skin("equipment/wolf_body/armadillo_scute_overlay", "wolf_armor_scute_overlay");
        skins("wolf", "wolf_armor_crackiness_low", "wolf_armor_crackiness_medium", "wolf_armor_crackiness_high");
    }

    // ---- skins that depend on more than the name of the old one

    /** Three sizes of the pufferfish share one picture in the game; ours have one each. */
    public static Identifier puffer(EntityModel<?> model, Identifier old, int size) {
        return Remade.is(model) ? Sculpture.skin(size == 0 ? "pufferfish_small" : size == 1 ? "pufferfish_medium" : "pufferfish_big") : old;
    }

    private static final Set<String> LANDS = Set.of("plains", "desert", "jungle", "savanna", "snow", "swamp", "taiga");
    private static final Set<String> TRADES = Set.of("armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman", "fletcher", "leatherworker", "librarian", "mason", "nitwit", "shepherd", "toolsmith", "weaponsmith");
    /** trades with something on the head, under which no other hat fits */
    private static final Set<String> HATS = Set.of("armorer", "butcher", "farmer", "fisherman", "fletcher", "librarian", "mason", "nitwit", "shepherd");
    private static final String[] LEVELS = {"stone", "iron", "gold", "emerald", "diamond"};
    private static final Map<String, VillagerModel> CLOTHES = new HashMap<>();

    /** People of different lands do not look the same: skin, hair and eyes. */
    public static Identifier villager(EntityModel<?> model, Identifier old, VillagerRenderState state) {
        if (!Remade.is(model)) return old;
        String land = land(state.villagerData);
        return Sculpture.skin("villager_" + land + (state.isBaby ? "_baby" : ""));
    }

    private static String land(@Nullable VillagerData data) {
        return data == null ? "plains" : name(data.type(), LANDS, "plains");
    }

    /** What other mods add gets the clothes of the plains and no sign. */
    private static String name(Holder<?> holder, Set<String> known, String otherwise) {
        return holder.unwrapKey().map(k -> k.identifier().getPath()).filter(known::contains).orElse(otherwise);
    }

    /** The clothes of the land, the signs of the trade and the badge of a master, on the living. */
    public static void dress(PoseStack pose, SubmitNodeCollector collector, int light, VillagerRenderState state) {
        VillagerData data = state.villagerData;
        if (state.isInvisible || data == null) return;
        String land = land(data), trade = name(data.profession(), TRADES, "");
        if (state.isBaby) {
            wear(pose, collector, light, state, "v_baby_" + land, true, true, 1);
            return;
        }
        wear(pose, collector, light, state, "v_" + land, !HATS.contains(trade), false, 1);
        if (trade.isEmpty()) return;
        wear(pose, collector, light, state, "v_" + trade, true, false, 2);
        if (!trade.equals("nitwit")) wear(pose, collector, light, state, "v_level_" + LEVELS[Math.clamp(data.level(), 1, LEVELS.length) - 1], true, false, 3);
    }

    private static void wear(PoseStack pose, SubmitNodeCollector collector, int light, VillagerRenderState state, String what, boolean hat, boolean baby, int order) {
        VillagerModel model = CLOTHES.computeIfAbsent(hat ? what : what + "#", n -> {
            ModelPart root = Remade.adopt(Sculpture.bake(what));
            // villagers are a little smaller than their model
            if (!baby) root.setInitialPose(SMALL);
            if (!baby) root.loadPose(SMALL);
            if (!hat) root.getChild("head").getChild("hat").visible = false;
            return baby ? new BabyVillagerModel(root) : new VillagerModel(root);
        });
        collector.order(order).submitModel(model, state, pose, RenderTypes.entityCutout(Sculpture.skin(what)), light, LivingEntityRenderer.getOverlayCoords(state, 0), -1, null, state.outlineColor);
    }

    private static final net.minecraft.client.model.geom.PartPose SMALL = net.minecraft.client.model.geom.PartPose.ZERO.scaled(0.9375F).translated(0, 24.016F * (1 - 0.9375F), 0);
}
