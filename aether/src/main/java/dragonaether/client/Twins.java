package dragonaether.client;

import dragonaether.DragonAether;
import dragonaether.mob.Aurochs;
import dragonaether.mob.Cowling;
import dragonaether.mob.CowlingBrute;
import dragonaether.mob.Creatures;
import dragonaether.mob.HoarSkeleton;
import dragonaether.mob.IceBlaze;
import dragonaether.mob.IceSlime;
import dragonaether.mob.Skyray;
import dragonaether.mob.Snowstrider;
import dragonaether.mob.ZombifiedAurochs;
import dragonaether.mob.ZombifiedCowling;
import dragonlegends.client.Remade;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.blaze.BlazeModel;
import net.minecraft.client.model.monster.slime.MagmaCubeModel;
import net.minecraft.client.model.monster.strider.AdultStriderModel;
import net.minecraft.client.model.monster.strider.BabyStriderModel;
import net.minecraft.client.model.monster.strider.StriderModel;
import net.minecraft.client.renderer.entity.AbstractCubeMobRenderer;
import net.minecraft.client.renderer.entity.AbstractHoglinRenderer;
import net.minecraft.client.renderer.entity.AbstractSkeletonRenderer;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.PiglinRenderer;
import net.minecraft.client.renderer.entity.ZombifiedPiglinRenderer;
import net.minecraft.client.renderer.entity.layers.SimpleEquipmentLayer;
import net.minecraft.client.renderer.entity.state.GhastRenderState;
import net.minecraft.client.renderer.entity.state.HoglinRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PiglinRenderState;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.entity.state.StriderRenderState;
import net.minecraft.client.renderer.entity.state.ZombifiedPiglinRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.hoglin.HoglinBase;

import java.util.function.BiConsumer;

/**
 * The creatures of the Aether are drawn by those who draw their twins: the game itself makes them walk, strike, hold what they carry, wear armour, and fall over when it is over.
 * Only the body and its skin are ours, made by tools/aether_art/beings.py with the bones of the other one.
 */
final class Twins {
    private static final ModelLayerLocation COWLING = body("cowling", ModelLayers.PIGLIN), COWLING_BABY = body("cowling_baby", ModelLayers.PIGLIN_BABY), BRUTE = body("cowling_brute", ModelLayers.PIGLIN_BRUTE), DEAD = body("zombified_cowling", ModelLayers.ZOMBIFIED_PIGLIN),
            DEAD_BABY = body("zombified_cowling_baby", ModelLayers.ZOMBIFIED_PIGLIN_BABY), AUROCHS = body("aurochs", ModelLayers.HOGLIN), AUROCHS_BABY = body("aurochs_baby", ModelLayers.HOGLIN_BABY), DEAD_AUROCHS = body("zombified_aurochs", ModelLayers.ZOGLIN), DEAD_AUROCHS_BABY = body("zombified_aurochs_baby", ModelLayers.ZOGLIN_BABY),
            BLAZE = body("ice_blaze", ModelLayers.BLAZE), HOAR = body("hoar_skeleton", ModelLayers.WITHER_SKELETON), RAY = body("skyray", ModelLayers.GHAST), SLIME = body("ice_slime", ModelLayers.MAGMA_CUBE), STRIDER = body("snowstrider", ModelLayers.STRIDER), STRIDER_BABY = body("snowstrider_baby", ModelLayers.STRIDER_BABY);

    private Twins() {
    }

    private static ModelLayerLocation body(String name, ModelLayerLocation twin) {
        ModelLayerLocation layer = new ModelLayerLocation(DragonAether.id(name), "main");
        Remade.guest(layer, DragonAether.ID + ":" + name, twin);
        return layer;
    }

    /** The fields above say who has which body: they only have to be there before the first of them is asked for. */
    static void bodies() {
    }

    private static Identifier skin(String name) {
        return DragonAether.id("textures/entity/" + name + ".png");
    }

    static void renderers(BiConsumer<Identifier, EntityRendererProvider<?>> register) {
        register.accept(Creatures.COWLING.getId(), (EntityRendererProvider<Cowling>) context -> cast(new PiglinRenderer(context, COWLING, COWLING_BABY, ModelLayers.PIGLIN_ARMOR, ModelLayers.PIGLIN_BABY_ARMOR) {
            private static final Identifier BIG = skin("cowling"), SMALL = skin("cowling_baby");

            @Override
            public Identifier getTextureLocation(PiglinRenderState state) {
                return state.isBaby ? SMALL : BIG;
            }
        }));
        register.accept(Creatures.COWLING_BRUTE.getId(), (EntityRendererProvider<CowlingBrute>) context -> cast(new PiglinRenderer(context, BRUTE, BRUTE, ModelLayers.PIGLIN_BRUTE_ARMOR, ModelLayers.PIGLIN_BRUTE_ARMOR) {
            private static final Identifier SKIN = skin("cowling_brute");

            @Override
            public Identifier getTextureLocation(PiglinRenderState state) {
                return SKIN;
            }
        }));
        register.accept(Creatures.ZOMBIFIED_COWLING.getId(), (EntityRendererProvider<ZombifiedCowling>) context -> cast(new ZombifiedPiglinRenderer(context, DEAD, DEAD_BABY, ModelLayers.ZOMBIFIED_PIGLIN_ARMOR, ModelLayers.ZOMBIFIED_PIGLIN_BABY_ARMOR) {
            private static final Identifier BIG = skin("zombified_cowling"), SMALL = skin("zombified_cowling_baby");

            @Override
            public Identifier getTextureLocation(ZombifiedPiglinRenderState state) {
                return state.isBaby ? SMALL : BIG;
            }
        }));
        register.accept(Creatures.AUROCHS.getId(), (EntityRendererProvider<Aurochs>) context -> new Cattle<>(context, AUROCHS, AUROCHS_BABY, "aurochs"));
        register.accept(Creatures.ZOMBIFIED_AUROCHS.getId(), (EntityRendererProvider<ZombifiedAurochs>) context -> new Cattle<>(context, DEAD_AUROCHS, DEAD_AUROCHS_BABY, "zombified_aurochs"));
        register.accept(Creatures.ICE_BLAZE.getId(), (EntityRendererProvider<IceBlaze>) Breath::new);
        register.accept(Creatures.HOAR_SKELETON.getId(), (EntityRendererProvider<HoarSkeleton>) Bones::new);
        register.accept(Creatures.SKYRAY.getId(), (EntityRendererProvider<Skyray>) Ray::new);
        register.accept(Creatures.ICE_SLIME.getId(), (EntityRendererProvider<IceSlime>) Cube::new);
        register.accept(Creatures.SNOWSTRIDER.getId(), (EntityRendererProvider<Snowstrider>) Stilts::new);
    }

    @SuppressWarnings("unchecked")
    private static <T extends net.minecraft.world.entity.Entity> net.minecraft.client.renderer.entity.EntityRenderer<T, ?> cast(net.minecraft.client.renderer.entity.EntityRenderer<?, ?> renderer) {
        return (net.minecraft.client.renderer.entity.EntityRenderer<T, ?>) renderer;
    }

    private static final class Cattle<T extends Mob & HoglinBase> extends AbstractHoglinRenderer<T> {
        private final Identifier big, small;

        Cattle(EntityRendererProvider.Context context, ModelLayerLocation adult, ModelLayerLocation baby, String name) {
            super(context, adult, baby, 0.7F);
            this.big = skin(name);
            this.small = skin(name + "_baby");
        }

        @Override
        public Identifier getTextureLocation(HoglinRenderState state) {
            return state.isBaby ? this.small : this.big;
        }

        @Override
        public void extractRenderState(T mob, HoglinRenderState state, float partial) {
            super.extractRenderState(mob, state, partial);
            state.isConverting = mob instanceof Aurochs aurochs && aurochs.isConverting();
        }

        @Override
        protected boolean isShaking(HoglinRenderState state) {
            return super.isShaking(state) || state.isConverting;
        }
    }

    private static final class Breath extends MobRenderer<IceBlaze, LivingEntityRenderState, BlazeModel> {
        private static final Identifier SKIN = skin("ice_blaze");

        Breath(EntityRendererProvider.Context context) {
            super(context, new BlazeModel(context.bakeLayer(BLAZE)), 0.5F);
        }

        @Override
        protected int getBlockLightLevel(IceBlaze blaze, BlockPos pos) {
            return 15;
        }

        @Override
        public Identifier getTextureLocation(LivingEntityRenderState state) {
            return SKIN;
        }

        @Override
        public LivingEntityRenderState createRenderState() {
            return new LivingEntityRenderState();
        }
    }

    private static final class Bones extends AbstractSkeletonRenderer<HoarSkeleton, SkeletonRenderState> {
        private static final Identifier SKIN = skin("hoar_skeleton");

        Bones(EntityRendererProvider.Context context) {
            super(context, HOAR, ModelLayers.WITHER_SKELETON_ARMOR);
        }

        @Override
        public Identifier getTextureLocation(SkeletonRenderState state) {
            return SKIN;
        }

        @Override
        public SkeletonRenderState createRenderState() {
            return new SkeletonRenderState();
        }
    }

    private static final class Cube extends AbstractCubeMobRenderer<IceSlime, SlimeRenderState, MagmaCubeModel> {
        private static final Identifier SKIN = skin("ice_slime");

        Cube(EntityRendererProvider.Context context) {
            super(context, new MagmaCubeModel(context.bakeLayer(SLIME)));
        }

        @Override
        protected int getBlockLightLevel(IceSlime slime, BlockPos pos) {
            return 15;
        }

        @Override
        public Identifier getTextureLocation(SlimeRenderState state) {
            return SKIN;
        }

        @Override
        public SlimeRenderState createRenderState() {
            return new SlimeRenderState();
        }
    }

    /** With a saddle that is as wide as that of a strider, for it is one. */
    private static final class Stilts extends AgeableMobRenderer<Snowstrider, StriderRenderState, StriderModel> {
        private static final Identifier BIG = skin("snowstrider"), SMALL = skin("snowstrider_baby"), WARM = skin("snowstrider_warm");

        Stilts(EntityRendererProvider.Context context) {
            super(context, new AdultStriderModel(context.bakeLayer(STRIDER)), new BabyStriderModel(context.bakeLayer(STRIDER_BABY)), 0.5F);
            this.addLayer(new SimpleEquipmentLayer<>(this, context.getEquipmentRenderer(), EquipmentClientInfo.LayerType.STRIDER_SADDLE, state -> state.saddle, new AdultStriderModel(context.bakeLayer(ModelLayers.STRIDER_SADDLE)), null));
        }

        @Override
        public Identifier getTextureLocation(StriderRenderState state) {
            return state.isBaby ? SMALL : state.isSuffocating ? WARM : BIG;
        }

        @Override
        protected float getShadowRadius(StriderRenderState state) {
            return super.getShadowRadius(state) * (state.isBaby ? 0.5F : 1);
        }

        @Override
        public StriderRenderState createRenderState() {
            return new StriderRenderState();
        }

        @Override
        public void extractRenderState(Snowstrider bird, StriderRenderState state, float partial) {
            super.extractRenderState(bird, state, partial);
            state.saddle = bird.getItemBySlot(EquipmentSlot.SADDLE).copy();
            state.isSuffocating = bird.isSuffocating();
            state.isRidden = bird.isVehicle();
        }

        @Override
        protected boolean isShaking(StriderRenderState state) {
            return super.isShaking(state) || state.isSuffocating;
        }
    }

    // ---- the ray: as big as a ghast, with arms that hang from it like those, and wings

    static final class RayState extends GhastRenderState {
        /** how much it turns */
        float lean;
    }

    private static final class RayModel extends EntityModel<RayState> {
        private final ModelPart body, calm, fury;
        private final ModelPart[][] wings = new ModelPart[2][];
        private final ModelPart[] tail;

        RayModel(ModelPart root) {
            super(root);
            this.body = root.getChild("body");
            this.calm = this.body.getChild("calm");
            this.fury = this.body.getChild("fury");
            this.wings[0] = chain(this.body, "wing_r");
            this.wings[1] = chain(this.body, "wing_l");
            this.tail = chain(this.body, "tail");
        }

        private static ModelPart[] chain(ModelPart from, String name) {
            java.util.List<ModelPart> parts = new java.util.ArrayList<>();
            for (int i = 0; from.hasChild(name + i); i++) parts.add(from = from.getChild(name + i));
            return parts.toArray(ModelPart[]::new);
        }

        @Override
        public void setupAnim(RayState state) {
            super.setupAnim(state);
            float age = state.ageInTicks;
            // slow strokes that run from the shoulder to the tip
            for (int side = 0; side < 2; side++) for (int i = 0; i < this.wings[side].length; i++) this.wings[side][i].zRot += (side == 0 ? 1 : -1) * (0.05F + (0.13F + 0.05F * i) * Mth.sin(age * 0.085F - i * 0.75F));
            for (int i = 0; i < this.tail.length; i++) {
                this.tail[i].yRot += 0.12F * Mth.sin(age * 0.07F - i * 0.7F) - state.lean * 0.1F;
                this.tail[i].xRot += 0.07F * Mth.sin(age * 0.085F - i * 0.6F);
            }
            this.body.zRot += state.lean * 0.35F;
            this.body.xRot += state.isCharging ? -0.12F : 0.04F * Mth.sin(age * 0.085F + 1);
            this.calm.visible = !state.isCharging;
            this.fury.visible = state.isCharging;
        }
    }

    private static final class Ray extends MobRenderer<Skyray, RayState, RayModel> {
        private static final Identifier SKIN = skin("skyray");

        Ray(EntityRendererProvider.Context context) {
            super(context, new RayModel(context.bakeLayer(RAY)), 1.5F);
        }

        @Override
        public Identifier getTextureLocation(RayState state) {
            return SKIN;
        }

        @Override
        public RayState createRenderState() {
            return new RayState();
        }

        @Override
        public void extractRenderState(Skyray ray, RayState state, float partial) {
            super.extractRenderState(ray, state, partial);
            state.isCharging = ray.isCharging();
            state.lean = Math.clamp(Mth.wrapDegrees(ray.yBodyRot - ray.yBodyRotO) / 12, -1F, 1F);
        }
    }
}
