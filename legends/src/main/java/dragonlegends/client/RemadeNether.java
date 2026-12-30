package dragonlegends.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.effects.EvokerFangsModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EvokerFangsRenderState;
import net.minecraft.world.item.DyeColor;

import static dragonlegends.client.Remade.body;
import static dragonlegends.client.Remade.skin;

/** New bodies for the Nether, the raiders, the guardians of the deep, and those that somebody has built. */
public final class RemadeNether {
    private RemadeNether() {
    }

    static void all() {
        one("blaze", "blaze/blaze");
        one("piglin", "piglin/piglin");
        one("piglin_baby", "piglin/piglin_baby");
        one("piglin_brute", "piglin/piglin_brute");
        for (String s : new String[]{"hoglin", "hoglin_baby", "zoglin", "zoglin_baby"}) one(s, "hoglin/" + s);
        for (String s : new String[]{"strider", "strider_baby"}) one(s, "strider/" + s);
        skin("strider/strider_cold", "strider_cold");
        skin("strider/strider_cold_baby", "strider_cold_baby");
        // the ghast that shoots is the same one with its eyes open: see NetherLife
        one("ghast", "ghast/ghast");
        skin("ghast/ghast_shooting", "ghast");
        one("happy_ghast", "ghast/happy_ghast");
        one("happy_ghast_baby", "ghast/happy_ghast_baby");
        one("breeze", "breeze/breeze");
        body("breeze#wind", "breeze_wind");
        skin("breeze/breeze_wind", "breeze_wind");
        for (String s : new String[]{"pillager", "vindicator", "evoker", "illusioner", "ravager", "vex", "evoker_fangs"}) one(s, "illager/" + s);
        skin("illager/vex_charging", "vex_charging");
        one("guardian", "guardian/guardian");
        one("elder_guardian", "guardian/guardian_elder");
        one("shulker", "shulker/shulker");
        for (DyeColor c : DyeColor.values()) skin("shulker/shulker_" + c.getName(), "shulker_" + c.getName());
        // the eyes of the tree shine only while it is awake: the game's own layer sees to that, with our picture
        one("creaking", "creaking/creaking");
        body("creaking#eyes", "creaking");
        skin("creaking/creaking_eyes", "creaking_lit");
        one("iron_golem", "iron_golem/iron_golem");
        for (String s : new String[]{"low", "medium", "high"}) skin("iron_golem/iron_golem_crackiness_" + s, "iron_golem_cracks_" + s);
        one("snow_golem", "snow_golem/snow_golem");
        one("allay", "allay/allay");
        // copper: one body, and three more for its statues; four ages of the metal
        for (String s : new String[]{"copper_golem", "copper_golem_running", "copper_golem_sitting", "copper_golem_star"}) body(s + "#main", s);
        for (String s : new String[]{"", "_exposed", "_weathered", "_oxidized"}) {
            skin("copper_golem/copper_golem" + s, "copper_golem" + s);
            skin("copper_golem/copper_golem_eyes" + s, "copper_golem" + s + "_lit");
        }
    }

    /** a body and a skin, all by one name */
    private static void one(String name, String old) {
        body(name + "#main", name);
        skin(old, name);
    }

    /** What shines in the teeth that come out of the ground; their renderer is not one of those for the living. */
    public static void fangs(EvokerFangsModel model, EvokerFangsRenderState state, PoseStack pose, SubmitNodeCollector collector) {
        if (Remade.is(model)) Sculpture.glow(collector, model, state, pose, Sculpture.skin("evoker_fangs_glow"), 0.9F, 0xFFFFFF);
    }
}
