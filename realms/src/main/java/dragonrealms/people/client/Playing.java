package dragonrealms.people.client;

import dragonmotion.anim.Pose;
import dragonrealms.people.Act;
import net.minecraft.world.item.ItemStack;

/** The acts of people for the body of a player, who can sit, dance and embrace as they do. */
public final class Playing {
    private static final PersonState STATE = new PersonState();
    private static final Pose TO = new Pose();

    private Playing() {
    }

    /** @param time ticks since it began; share: how much of it shows already */
    public static void pose(Pose pose, Act act, float time, float share, float age, int number, float scale, ItemStack held) {
        PersonState s = STATE;
        s.by = null;
        s.number = number;
        s.scale = scale;
        s.ageInTicks = age;
        s.walkAnimationSpeed = 0;
        s.act = act;
        s.rightHandItemStack = held;
        s.leftHandItemStack = ItemStack.EMPTY;
        TO.set(pose);
        Acts.apply(TO, act, s, time);
        pose.blend(TO, share);
    }
}
