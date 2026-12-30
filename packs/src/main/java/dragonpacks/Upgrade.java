package dragonpacks;

import java.util.Locale;

/** What can be put into the small slots of a pack; one of each kind. */
public enum Upgrade {
    /** pulls what lies around */
    MAGNET(true),
    /** what is picked up goes to its like in the pack */
    COLLECTOR(true),
    /** eats out of the pack */
    FEEDER(true),
    /** a key drinks the potion that is needed most */
    POTION_BELT(false),
    /** torches in the hand never run out while there are more in the pack */
    TORCH_KEEPER(true),
    /** opens a crafting table */
    WORKBENCH(false),
    /** the pack stands fire and lava */
    FIRE_LINING(false),
    /** the pack stays on the back after death */
    SOUL_CHARM(false);

    /** whether it can be turned off */
    public final boolean switchable;

    Upgrade(boolean switchable) {
        this.switchable = switchable;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
