package dragongrimoires.client;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.ModContent;
import dragongrimoires.item.RobeItem;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = DragonGrimoires.ID, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void registerRenderers(RegisterEvent event) {
        // spell entities are drawn by ClientMagic together with the other effects
        event.register(ClientRegistries.ENTITY_RENDERER, helper -> helper.register(ModContent.SPELL_ENTITY.getId(), NoopRenderer::new));
        event.register(ClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, helper -> helper.register(DragonGrimoires.id("scroll"), ItemLooks.Scroll.TYPE));
        event.register(ClientRegistries.ITEM_TINT_SOURCE_TYPE, helper -> helper.register(DragonGrimoires.id("gem"), ItemLooks.Gem.CODEC));
    }

    /** Called by the mod itself, on clients only. */
    public static void register(IEventBus bus) {
        var screens = DependentDeferredRegister.createMenuScreens(DragonGrimoires.ID);
        screens.registerScreen(ModContent.SORCERY_MENU, SorceryScreen::new);
        screens.register(bus);
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(DragonGrimoires.ID);
        renderers.registerRenderer(ModContent.SORCERY_TABLE_ENTITY, context -> new SorceryTableRenderer());
        renderers.register(bus);
    }

    @SubscribeEvent
    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        ModContent.ROBES.forEach((name, pieces) -> event.registerItem(new RobeExtensions(!name.equals("apprentice")), pieces.values().stream().map(i -> (Item) i.get()).toArray(Item[]::new)));
    }

    private static final class RobeExtensions implements IClientItemExtensions {
        private final boolean ornate;
        private final Map<ArmorType, HumanoidModel<HumanoidRenderState>> models = new EnumMap<>(ArmorType.class);

        RobeExtensions(boolean ornate) {
            this.ornate = ornate;
        }

        @Override
        public Model getHumanoidArmorModel(ItemStack stack, EquipmentClientInfo.LayerType layer, Model original) {
            return stack.getItem() instanceof RobeItem robe ? this.models.computeIfAbsent(robe.type, type -> new HumanoidModel<>(mesh(type, this.ornate).getRoot().bake(128, 64))) : original;
        }
    }

    /** Hat with a bent tip, robe with wide sleeves and a skirt, trousers and boots. One 128x64 texture for all of it. */
    private static MeshDefinition mesh(ArmorType type, boolean ornate) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();
        PartPose rightArm = PartPose.offset(-5, 2, 0), leftArm = PartPose.offset(5, 2, 0), rightLeg = PartPose.offset(-1.9F, 12, 0), leftLeg = PartPose.offset(1.9F, 12, 0);
        CubeListBuilder none = CubeListBuilder.create();
        PartDefinition head = root.addOrReplaceChild("head", none, PartPose.ZERO);
        head.addOrReplaceChild("hat", none, PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", none, PartPose.ZERO);
        PartDefinition ra = root.addOrReplaceChild("right_arm", none, rightArm), la = root.addOrReplaceChild("left_arm", none, leftArm);
        PartDefinition rl = root.addOrReplaceChild("right_leg", none, rightLeg), ll = root.addOrReplaceChild("left_leg", none, leftLeg);
        switch (type) {
            case HELMET -> {
                head.addOrReplaceChild("brim", CubeListBuilder.create().texOffs(0, 0).addBox(-8, -7, -8, 16, 1, 16), PartPose.rotation(-0.08F, 0, 0));
                PartDefinition cone = head.addOrReplaceChild("cone1", CubeListBuilder.create().texOffs(0, 17).addBox(-4.5F, -5, -4.5F, 9, 5, 9), PartPose.offsetAndRotation(0, -6.8F, 0, -0.1F, 0, 0));
                cone = cone.addOrReplaceChild("cone2", CubeListBuilder.create().texOffs(36, 17).addBox(-3, -4, -3, 6, 4, 6), PartPose.offsetAndRotation(0, -4.8F, 0.3F, -0.22F, 0, 0.1F));
                cone = cone.addOrReplaceChild("cone3", CubeListBuilder.create().texOffs(60, 17).addBox(-2, -4, -2, 4, 4, 4), PartPose.offsetAndRotation(0, -3.7F, 0.3F, -0.45F, 0, 0.2F));
                cone.addOrReplaceChild("cone4", CubeListBuilder.create().texOffs(76, 17).addBox(-1, -4, -1, 2, 4, 2), PartPose.offsetAndRotation(0, -3.6F, 0.2F, -0.7F, 0, 0.3F));
                if (ornate) head.addOrReplaceChild("gem", CubeListBuilder.create().texOffs(84, 17).addBox(-1.5F, -10.5F, -5.6F, 3, 3, 1), PartPose.ZERO);
            }
            case CHESTPLATE -> {
                body.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(0, 32).addBox(-4, 0, -2, 8, 12, 4, new CubeDeformation(0.55F)), PartPose.ZERO);
                body.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(64, 0).addBox(-5, -1.2F, -3, 10, 3, 6, new CubeDeformation(0.15F)), PartPose.ZERO);
                // the skirt is split in two and hangs from the legs, so it moves when walking
                body.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(96, 32).addBox(-5, 0, 0, 10, 20, 1), PartPose.offsetAndRotation(0, 0.5F, 2.7F, 0.1F, 0, 0));
                for (int side = 0; side < 2; side++) {
                    boolean mirror = side == 1;
                    PartDefinition arm = mirror ? la : ra, leg = mirror ? ll : rl;
                    float x = mirror ? -1 : -3;
                    arm.addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(24, 32).mirror(mirror).addBox(x, -2, -2, 4, 8, 4, new CubeDeformation(0.5F)), PartPose.ZERO);
                    arm.addOrReplaceChild("cuff", CubeListBuilder.create().texOffs(40, 32).mirror(mirror).addBox(x - 0.5F, 5, -2.5F, 5, 4, 6, new CubeDeformation(0.45F)), PartPose.ZERO);
                    if (ornate) arm.addOrReplaceChild("shoulder", CubeListBuilder.create().texOffs(96, 0).mirror(mirror).addBox(x - (mirror ? 0 : 1), -3.4F, -3, 5, 3, 6, new CubeDeformation(0.2F)), PartPose.rotation(0, 0, mirror ? 0.16F : -0.16F));
                    leg.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(62, 32).mirror(mirror).addBox(mirror ? -2.2F : -2.8F, -0.6F, -2.9F, 5, 10, 6, new CubeDeformation(0.25F)), PartPose.ZERO);
                }
            }
            case LEGGINGS -> {
                body.addOrReplaceChild("belt", CubeListBuilder.create().texOffs(44, 48).addBox(-4, 8, -2, 8, 4, 4, new CubeDeformation(0.3F)), PartPose.ZERO);
                rl.addOrReplaceChild("trousers", CubeListBuilder.create().texOffs(0, 48).addBox(-2, 0, -2, 4, 12, 4, new CubeDeformation(0.22F)), PartPose.ZERO);
                ll.addOrReplaceChild("trousers", CubeListBuilder.create().texOffs(0, 48).mirror().addBox(-2, 0, -2, 4, 12, 4, new CubeDeformation(0.22F)), PartPose.ZERO);
            }
            default -> {
                for (int side = 0; side < 2; side++) {
                    PartDefinition leg = side == 1 ? ll : rl;
                    leg.addOrReplaceChild("boot", CubeListBuilder.create().texOffs(16, 48).mirror(side == 1).addBox(-2, 6, -2, 4, 6, 4, new CubeDeformation(0.45F)), PartPose.ZERO);
                    leg.addOrReplaceChild("toe", CubeListBuilder.create().texOffs(32, 48).mirror(side == 1).addBox(-1.5F, 9.8F, -4.6F, 3, 2, 3, new CubeDeformation(0.2F)), PartPose.rotation(-0.05F, 0, 0));
                }
            }
        }
        return mesh;
    }
}
