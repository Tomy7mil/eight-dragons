package dragonlegends.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.zombie.BabyZombieVillagerModel;
import net.minecraft.client.model.monster.zombie.ZombieVillagerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.CreeperRenderState;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PhantomRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.client.renderer.entity.state.ZombieVillagerRenderState;
import net.minecraft.client.renderer.entity.state.ZombifiedPiglinRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.npc.villager.VillagerData;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Function;

/** New bodies for the dead that walk, crawlers, and what else comes with the dark. */
public final class RemadeNight {
    private RemadeNight() {
    }

    static void all() {
        for (String s : new String[]{"zombie", "husk", "drowned", "frostbite"}) {
            body(s, "zombie/" + s);
            body(s + "_baby", "zombie/" + s + "_baby");
        }
        body("zombie_villager", "zombie_villager/zombie_villager");
        body("zombie_villager_baby", "zombie_villager/zombie_villager_baby");
        body("zombified_piglin", "piglin/zombified_piglin");
        body("zombified_piglin_baby", "piglin/zombified_piglin_baby");
        body("creeper", "creeper/creeper");
        body("spider", "spider/spider");
        body("cave_spider", "spider/cave_spider");
        body("enderman", "enderman/enderman");
        body("phantom", "phantom/phantom");
        body("witch", "witch/witch");
        body("silverfish", "silverfish/silverfish");
        body("endermite", "endermite/endermite");
        body("slime", "slime/slime");
        Remade.body("slime#outer", "slime_outer");
        body("magma_cube", "slime/magmacube");
        body("sulfur_cube", "sulfur_cube/sulfur_cube_outer");
        Remade.body("sulfur_cube#inner", "sulfur_cube_inner");
        body("sulfur_cube_small", "sulfur_cube/sulfur_cube_outer_small");
        Remade.body("sulfur_cube_small#inner", "sulfur_cube_small_inner");
    }

    private static void body(String name, String skin) {
        Remade.body(name + "#main", name);
        Remade.skin(skin, name);
    }

    /** @return the skin of a second body that a layer draws around or inside the first, if that body is one of ours */
    public static Identifier second(EntityModel<?> model, Identifier old, String skin) {
        return Remade.is(model) ? Sculpture.skin(skin) : old;
    }

    // ---- light

    /** @return how strongly the fire inside shines now, or not a number when it only beats as it does in others */
    static float heart(LivingEntityRenderState state) {
        if (state instanceof CreeperRenderState creeper) {
            // the fuse: dark until it burns. One that lightning has struck never goes out altogether
            float burning = creeper.swelling <= 0 ? 0 : (0.25F + 1.4F * creeper.swelling) * (0.85F + 0.15F * Mth.sin(state.ageInTicks * 2.1F));
            return creeper.isPowered ? Math.max(burning, 0.4F + 0.15F * Mth.sin(state.ageInTicks * 0.3F)) : burning;
        }
        if (state instanceof EndermanRenderState enderman) return enderman.isCreepy ? 0.95F + 0.15F * Mth.sin(state.ageInTicks * 0.7F) : 0;
        return Float.NaN;
    }

    // ---- small life of their own

    /** The joints that the game does not know. */
    private static final class Joints {
        @Nullable
        final ModelPart jaw, rightArm, leftArm, rightRag, leftRag, rightFang, leftFang;
        final List<ModelPart> cloth, strands, flasks, leaves, feelers, tip;

        Joints(ModelPart root) {
            Function<String, @Nullable ModelPart> find = root.createPartLookup();
            this.jaw = find.apply("jaw");
            this.rightArm = find.apply("right_arm");
            this.leftArm = find.apply("left_arm");
            this.rightRag = find.apply("hang_r");
            this.leftRag = find.apply("hang_l");
            this.rightFang = find.apply("jaw_r");
            this.leftFang = find.apply("jaw_l");
            this.cloth = some(find, "sway", 4);
            ModelPart apron = find.apply("sway_apron");
            if (apron != null) this.cloth.add(apron);
            this.strands = some(find, "kelp", 5);
            this.strands.addAll(some(find, "hair", 7));
            this.flasks = some(find, "flask", 3);
            this.leaves = some(find, "leaf", 28);
            this.feelers = new ArrayList<>();
            for (String s : new String[]{"feeler1", "feeler-1"}) if (find.apply(s) != null) this.feelers.add(find.apply(s));
            this.tip = new ArrayList<>();
            for (String s : new String[]{"hat5", "hat6"}) if (find.apply(s) != null) this.tip.add(find.apply(s));
        }

        private static List<ModelPart> some(Function<String, @Nullable ModelPart> find, String name, int most) {
            List<ModelPart> out = new ArrayList<>();
            for (int i = 0; i < most; i++) if (find.apply(name + i) != null) out.add(find.apply(name + i));
            return out;
        }
    }

    private static final Map<ModelPart, Joints> JOINTS = new WeakHashMap<>();

    /** When a body has just gone back to its resting pose. */
    public static void live(ModelPart root, LivingEntityRenderState state) {
        Joints j = JOINTS.computeIfAbsent(root, Joints::new);
        float age = state.ageInTicks, walk = Math.min(1, state.walkAnimationSpeed), step = state.walkAnimationPos;
        if (j.jaw != null) {
            boolean fierce = state instanceof ZombieRenderState z && z.isAggressive || state instanceof ZombifiedPiglinRenderState p && p.isAggressive;
            // the dead moan slowly, and shout when they have seen somebody
            if (state instanceof PhantomRenderState p) j.jaw.xRot += 0.14F * Mth.cos(p.flapTime * 7.448451F * Mth.DEG_TO_RAD);
            else j.jaw.xRot += fierce ? 0.2F + 0.08F * Mth.sin(age * 0.45F) : 0.07F * Mth.sin(age * 0.07F);
        }
        if (j.rightFang != null && j.leftFang != null) {
            float bite = Math.max(0, Mth.sin(age * 0.09F) - 0.55F) * Mth.sin(age * 1.1F) * 0.5F;
            j.rightFang.zRot += 0.05F + bite;
            j.leftFang.zRot -= 0.05F + bite;
        }
        for (int i = 0; i < j.cloth.size(); i++) {
            ModelPart c = j.cloth.get(i);
            // what hangs in front swings forward with the legs, what hangs behind stays behind
            float swing = 0.03F * Mth.sin(age * 0.06F + i) + walk * (0.22F + 0.12F * Mth.sin(step * 1.3324F + i));
            c.xRot += c.z < 0 ? -swing : swing;
        }
        for (int i = 0; i < j.strands.size(); i++) {
            ModelPart s = j.strands.get(i);
            s.zRot += 0.05F * Mth.sin(age * 0.07F + i * 1.7F) + walk * 0.12F * Mth.sin(step * 0.6662F + i);
        }
        for (int i = 0; i < j.flasks.size(); i++) j.flasks.get(i).xRot += 0.04F * Mth.sin(age * 0.09F + i * 2) + walk * 0.3F * Mth.sin(step * 0.6662F + i);
        for (ModelPart t : j.tip) t.xRot += 0.05F * Mth.sin(age * 0.05F) + walk * 0.12F * Mth.sin(step * 0.6662F);
        for (int i = 0; i < j.feelers.size(); i++) {
            j.feelers.get(i).yRot += 0.25F * Mth.sin(age * 0.31F + i * 2.4F);
            j.feelers.get(i).xRot += 0.18F * Mth.sin(age * 0.23F + i * 1.3F);
        }
        if (!j.leaves.isEmpty()) {
            // its leaves tremble as it walks, and stand on end as it swells
            float open = state instanceof CreeperRenderState c ? c.swelling : 0;
            for (int i = 0; i < j.leaves.size(); i++) {
                ModelPart l = j.leaves.get(i);
                float much = 1 + 1.3F * open + (0.05F + 0.25F * walk) * Mth.sin(age * 0.2F + i * 1.9F) * 0.5F;
                l.xRot *= much;
                l.zRot *= much;
            }
        }
    }

    /** When the game has moved the arms: rags hang straight down from them. */
    public static void hang(ModelPart root) {
        Joints j = JOINTS.computeIfAbsent(root, Joints::new);
        if (j.rightRag != null && j.rightArm != null) j.rightRag.xRot = 0.07F - j.rightArm.xRot;
        if (j.leftRag != null && j.leftArm != null) j.leftRag.xRot = 0.07F - j.leftArm.xRot;
    }

    // ---- villagers that came back: the clothes of their land, the signs of their trade, the badge of a master

    private static final Set<String> LANDS = Set.of("plains", "desert", "jungle", "savanna", "snow", "swamp", "taiga");
    private static final Set<String> TRADES = Set.of("armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman", "fletcher", "leatherworker", "librarian", "mason", "nitwit", "shepherd", "toolsmith", "weaponsmith");
    /** trades with something on the head, under which no other hat fits */
    private static final Set<String> HATS = Set.of("armorer", "butcher", "farmer", "fisherman", "fletcher", "librarian", "mason", "nitwit", "shepherd");
    private static final String[] LEVELS = {"stone", "iron", "gold", "emerald", "diamond"};
    private static final Map<String, ZombieVillagerModel<ZombieVillagerRenderState>> CLOTHES = new HashMap<>();

    public static void dress(PoseStack pose, SubmitNodeCollector collector, int light, ZombieVillagerRenderState state) {
        VillagerData data = state.getVillagerData();
        if (state.isInvisible || data == null) return;
        String land = name(data.type(), LANDS, "plains"), trade = name(data.profession(), TRADES, "");
        if (state.isBaby) {
            wear(pose, collector, light, state, "zv_baby_" + land, true, true, 1);
            return;
        }
        wear(pose, collector, light, state, "zv_" + land, !HATS.contains(trade), false, 1);
        if (trade.isEmpty()) return;
        wear(pose, collector, light, state, "zv_" + trade, true, false, 2);
        if (!trade.equals("nitwit")) wear(pose, collector, light, state, "zv_level_" + LEVELS[Math.clamp(data.level(), 1, LEVELS.length) - 1], true, false, 3);
    }

    /** What other mods add gets the clothes of the plains and no sign. */
    private static String name(Holder<?> holder, Set<String> known, String otherwise) {
        return holder.unwrapKey().map(k -> k.identifier().getPath()).filter(known::contains).orElse(otherwise);
    }

    private static void wear(PoseStack pose, SubmitNodeCollector collector, int light, ZombieVillagerRenderState state, String what, boolean hat, boolean baby, int order) {
        ZombieVillagerModel<ZombieVillagerRenderState> model = CLOTHES.computeIfAbsent(hat ? what : what + "#", n -> {
            ModelPart root = Remade.adopt(Sculpture.bake(what));
            if (!hat) root.getChild("head").getChild("hat").visible = false;
            return baby ? new BabyZombieVillagerModel<>(root) : new ZombieVillagerModel<>(root);
        });
        collector.order(order).submitModel(model, state, pose, RenderTypes.entityCutout(Sculpture.skin(what)), light, LivingEntityRenderer.getOverlayCoords(state, 0), -1, null, state.outlineColor);
    }
}
