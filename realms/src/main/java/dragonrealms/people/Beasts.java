package dragonrealms.people;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

/** What the people of the realms have to fear besides monsters. */
public final class Beasts {
    private Beasts() {
    }

    /** A dragon of nobody that is up to something: those that sleep on their hoard, or fly by, are better left alone. */
    public static boolean dragon(Mob mob) {
        return mob instanceof DragonBaseEntity dragon && !dragon.isTame() && !dragon.isModelDead() && !dragon.isSleeping() && dragon.getTarget() != null;
    }

    /** What a guard goes for: monsters, and bad people who have been found out. */
    static boolean foe(Mob mob, Citizen guard) {
        return mob instanceof Enemy && !(mob instanceof Person) || mob instanceof Citizen other && other.outlaw(guard);
    }

    static boolean danger(Mob mob) {
        return mob.isAlive() && (mob instanceof Enemy && !(mob instanceof Person) || dragon(mob));
    }
}
