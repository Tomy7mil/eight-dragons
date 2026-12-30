package dragonbeasts;

/** What the body shows while a trick is prepared and done. The client has the drawing of each one, for whatever body it is. */
public enum Pose {
    /** nothing, or back to what it was */
    NONE,
    /** arms open to the front, then they close */
    GRAB,
    /** the head goes back and it cries out */
    HOWL,
    /** one knee on the ground, the weapon forward */
    AIM,
    /** both arms over the head, then down */
    OVERHEAD,
    /** the arm and the body turn back, then across */
    SWEEP,
    /** it gathers itself to leap, then it is stretched out in the air */
    CROUCH,
    /** the same, but away from its prey */
    BACK,
    /** once around itself, and again */
    SPIN,
    /** head over heels */
    ROLL,
    /** hands or front raised, as for a spell */
    CAST,
    /** the arm goes back over the shoulder, then forward */
    THROW,
    /** it trembles from head to foot */
    SHAKE,
    /** the front of a beast rises, then falls */
    REAR,
    /** a beast lowers its head and scrapes, then it runs like that */
    LOW,
    /** it grows and trembles */
    SWELL,
    /** what is soft becomes flat, then long */
    SQUASH,
    /** what flies turns its nose to where it will be */
    DIVE,
    /** its move has been broken */
    STAGGER;

    public static final Pose[] ALL = values();
}
