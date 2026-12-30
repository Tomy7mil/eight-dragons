package dragonlegends.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonlegends.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Creatures of the game with a body sculpted anew. The new body has the bones of the old one, by the same names and in the same places, so the game itself makes it walk, fight and wear
 * armour. What it is, how strong it is and how it behaves does not change here.
 */
public final class Remade {
    /** the body of the game, and the one that takes its place; the skin is called the same */
    private static final Map<String, String> BODIES = new HashMap<>();
    /** the skins of the game by their paths, and how strongly the light in them shines */
    private static final Map<String, Identifier> SKINS = new HashMap<>();
    private static final Set<ModelPart> OURS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<Identifier, Boolean> LIT = new HashMap<>();

    static {
        for (String s : new String[]{"skeleton", "wither_skeleton", "stray", "bogged", "parched"}) {
            body(s + "#main", s);
            skin("skeleton/" + s, s);
        }
        RemadeNight.all();
        RemadeNether.all();
        RemadeWild.all();
    }

    /** @param layer the body of the game, like zombie_baby#main; @param rig the new one, made by tools/legend_art */
    static void body(String layer, String rig) {
        BODIES.put(layer, rig);
    }

    /** @param old the skin of the game, like zombie/husk, or the whole address of one of another mod that borrows a body of the game; @param skin the new one. With the endings _glow, _eyes and _heart it may have lights of its own */
    static void skin(String old, String skin) {
        SKINS.put(old.indexOf(':') > 0 ? old : "textures/entity/" + old + ".png", Sculpture.skin(skin));
    }

    private Remade() {
    }

    /** a body of another mod: its rig with the name of that mod before it, and the body of the game that it is as large as */
    private record Guest(String rig, ModelLayerLocation like) {
    }

    private static final Map<ModelLayerLocation, Guest> GUESTS = new HashMap<>();

    /** A creature of another mod that has the bones of one of the game: it gets its light, its jaw and all the rest as those of here do. Its skin lies beside the rig, and it is always drawn like this. */
    public static void guest(ModelLayerLocation layer, String rig, ModelLayerLocation like) {
        GUESTS.put(layer, new Guest(rig, like));
    }

    /** The body of the game from which a new one takes its size. */
    public static ModelLayerLocation like(ModelLayerLocation layer) {
        Guest guest = GUESTS.get(layer);
        return guest == null ? layer : guest.like;
    }

    /** @return the new body for this layer, or nothing */
    @Nullable
    public static ModelPart bake(ModelLayerLocation layer) {
        Guest guest = GUESTS.get(layer);
        if (guest != null) return adopt(Sculpture.bake(guest.rig));
        if (!Config.BODIES.get() || !layer.model().getNamespace().equals("minecraft")) return null;
        String name = BODIES.get(layer.model().getPath() + "#" + layer.layer());
        if (name == null) return null;
        ModelPart root = adopt(Sculpture.bake(name));
        WildLife.born(name, root);
        return root;
    }

    static ModelPart adopt(ModelPart root) {
        OURS.add(root);
        // the allay, the vex and the frog keep only what hangs from the bone of that name
        if (root.hasChild("root")) OURS.add(root.getChild("root"));
        return root;
    }

    public static boolean is(EntityModel<?> model) {
        return OURS.contains(model.root());
    }

    public static Identifier skin(EntityModel<?> model, Identifier old) {
        return skin(model.root(), old);
    }

    /** the same for what is no creature: statues */
    public static Identifier skin(ModelPart root, Identifier old) {
        return OURS.contains(root) ? SKINS.getOrDefault(old.getNamespace().equals("minecraft") ? old.getPath() : old.toString(), old) : old;
    }

    /** What lives in a body apart from what the game moves: a jaw. */
    public static void live(ModelPart root, float age, boolean fierce) {
        if (!OURS.contains(root) || !root.hasChild("head") || !root.getChild("head").hasChild("jaw")) return;
        // teeth that chatter now and then, and a mouth that is open when it attacks
        float chatter = Math.max(0, Mth.sin(age * 0.045F) - 0.86F) * 2.2F * Math.abs(Mth.sin(age * 1.4F));
        root.getChild("head").getChild("jaw").xRot = fierce ? 0.3F + 0.09F * Mth.sin(age * 0.5F) : 0.03F + chatter;
    }

    /** The light in its eyes. */
    private static final class Glow<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
        private final LivingEntityRenderer<?, S, M> owner;

        Glow(LivingEntityRenderer<?, S, M> owner) {
            super(owner);
            this.owner = owner;
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
            M model = this.getParentModel();
            if (state.isInvisible || !is(model)) return;
            Identifier skin = skin(model, this.owner.getTextureLocation(state));
            shine(collector, model, state, pose, skin, "_glow", 0.9F);
            shine(collector, model, state, pose, skin, "_eyes", 0.95F + 0.2F * Mth.sin(state.ageInTicks * 0.09F));
            float heart = RemadeNight.heart(state);
            shine(collector, model, state, pose, skin, "_heart", Float.isNaN(heart) ? 0.65F + 0.3F * Mth.sin(state.ageInTicks * 0.16F) : heart);
        }

        private static <S extends LivingEntityRenderState> void shine(SubmitNodeCollector collector, EntityModel<? super S> model, S state, PoseStack pose, Identifier skin, String which, float much) {
            Identifier at = skin.withPath(p -> p.replace(".png", which + ".png"));
            if (LIT.computeIfAbsent(at, id -> Minecraft.getInstance().getResourceManager().getResource(id).isPresent())) Sculpture.glow(collector, model, state, pose, at, state.deathTime > 0 ? much * 0.25F : much, 0xFFFFFF);
        }
    }

    /** When the game has made its renderers. */
    static <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void dress(LivingEntityRenderer<?, S, M> renderer) {
        if (is(renderer.getModel())) renderer.addLayer(new Glow<>(renderer));
    }
}
