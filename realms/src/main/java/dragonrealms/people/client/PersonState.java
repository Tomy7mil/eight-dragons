package dragonrealms.people.client;

import dragonrealms.people.Act;
import dragonrealms.people.Age;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One drawing of somebody. */
final class PersonState extends AvatarRenderState {
    /** who draws it: the game would take it for a player */
    PersonRenderer<?> by;
    /** only until it is drawn */
    @Nullable
    LivingEntity who;
    Recipe recipe;
    Skins.Skin painted;
    Age age = Age.ADULT;
    Act act = Act.IDLE, before = Act.IDLE;
    /** ticks since the act began, and how much of it shows already */
    float actTime = 100, actWeight = 1;
    boolean blinks, speaks, angry, covered;
    /** a block that is carried on both arms */
    final BlockModelRenderState load = new BlockModelRenderState();
    boolean loaded;
    /** from where the game has a baby to the arms that carry it */
    Vec3 shift = Vec3.ZERO;
    /** how far the feet of a body that stands are under the surface of the water */
    float surface = 1.3F;
    /** how much of it is a dive, and how steep in degrees */
    float under, steep;
    /** any number that is always the same for this one */
    int number;
    /** what they are saying, and for how long it can still be read */
    @Nullable
    Component line;
    float lineLeft;
    /** what they are at, for those who go with them */
    @Nullable
    Component tag;
    /** the same of anybody at whom one looks from close by, in a sentence */
    @Nullable
    Component doing;
    float doingSeen;
    /** what the one who works out the poses keeps for this drawing */
    @Nullable
    Object solved;
}
