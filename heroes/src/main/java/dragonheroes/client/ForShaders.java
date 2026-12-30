package dragonheroes.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * With a shader pack Iris only draws what it knows. The light of our own (the marks on the ground before a blow, the trails of the weapons, spells, relics, signs) was left out without a word.
 * So every way of drawing that is ours is announced the first time that it is used.
 */
public final class ForShaders {
    private static final boolean IRIS = ModList.get().isLoaded("iris");
    private static final Set<RenderPipeline> TOLD = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final List<String> OURS = List.of("dragon_", "olympus_", "realms_");
    private static Method assign;
    /** light that is added, and colour that covers: a mark on the ground has to keep its colour also on grass in the sun */
    private static Object shines, covers;
    private static boolean broken;

    private ForShaders() {
    }

    /** From the mixin, for each way of drawing a body or an effect. */
    public static void take(EntityRenderPipelineVariant variant, RenderPipeline pipeline) {
        if (!IRIS || broken || pipeline == null || TOLD.contains(pipeline)) return;
        TOLD.add(pipeline);
        // those of the game and of NeoForge it announces itself, and it stops the game if somebody was faster
        if (OURS.stream().noneMatch(variant.name()::startsWith)) return;
        try {
            if (assign == null) {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi"), program = Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
                shines = program.getField("EMISSIVE_ENTITIES").get(null);
                covers = program.getField("ENTITIES_TRANSLUCENT").get(null);
                assign = api.getMethod("assignPipeline", RenderPipeline.class, program);
            }
            Object iris = assign.getDeclaringClass().getMethod("getInstance").invoke(null);
            assign.invoke(iris, pipeline, variant.additive() ? shines : covers);
        } catch (java.lang.reflect.InvocationTargetException e) {
            // it knows this one already
            LogUtils.getLogger().debug("Iris does not take {}", variant.name(), e.getCause());
        } catch (ReflectiveOperationException | LinkageError e) {
            broken = true;
            LogUtils.getLogger().warn("This build of Iris cannot be told about the effects of the mod: with a shader pack they may not be seen", e);
        }
    }
}
