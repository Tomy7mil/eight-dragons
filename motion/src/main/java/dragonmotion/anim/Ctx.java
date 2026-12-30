package dragonmotion.anim;

/** What a character is doing right now: all the engine knows. Weights go from 0 to 1 and are already smoothed. */
public final class Ctx {
    public enum Use {NONE, EAT, DRINK, BLOCK, BOW, CROSSBOW, THROW, SPYGLASS, HORN, BRUSH, SPEAR, AIM, READ, OTHER}

    /** Ticks. */
    public float time;
    /** Blocks per second; the part of a step cycle already done; how much of a walk it is, also while turning in place. */
    public float speed, phase, moving, stepping;
    /** Direction of the movement relative to the body: 1 forward, 1 to the right. */
    public float forward = 1, side;
    public float sprint, crouch, crawl, swim, underwater, tread, climb, climbPhase, air, elytra, fly;
    /** Blocks per tick, positive up; ticks in the air; blocks fallen. */
    public float rising, airTime, fallen;
    /** Springs: push of the acceleration forward and sideways, speed of turning, and the squash of a landing. */
    public float push, sway, turn, squash;
    public float rideHorse, rideBoat, rideDragon, rideOther, rowLeft, rowRight;
    /** Degrees relative to the body, positive right and down. */
    public float lookYaw, lookPitch;
    public float hurt, hurtSide, weak, cast;
    /** First person: gesture of a spell (THRUST, CHANNEL, SKY, SLAM), how far it is prepared and released, and the hand it comes from. */
    public String castPose;
    public float castCharge, castRelease;
    public boolean castOff;
    /** Combat stance. */
    public float guard;
    public WeaponKind main = WeaponKind.NONE, off = WeaponKind.NONE;
    /** Weight of the pose of each hand (0 main, 1 other), falls to 0 while the item changes. */
    public final float[] hold = {1, 1};
    public boolean dual;
    public Use use = Use.NONE;
    public float useWeight, useTicks, useProgress;
    public boolean useOff;
    public Move move;
    /** 0 to 1 wind-up, 1 to 2 strike, 2 to 3 recovery. */
    public float moveTime, moveWeight;
    /** Pose the strike started from, so that chained strikes flow into each other. */
    public Pose moveFrom, moveFromEyes;
    public boolean moveOff;
    /** Work with the tool, or a hand that reaches out once to place or touch something. */
    public float mining, poke, miningPhase;
    public boolean miningOff;
    /** Something small to do when nothing happens. */
    public int gesture = -1;
    public float gestureTime, gestureWeight;
    public boolean leftHanded;
    /** First person: how far the hands are behind the view, in degrees, to the right and down. */
    public float lagYaw, lagPitch;
    /** First person: how much farther to the sides the hands rest in a wide window. */
    public float wide = 1;
    /** Strength of each part, from the settings. */
    public float walkStrength = 1, idleStrength = 1;

    /** Nothing in this hand (0 is the main one). */
    boolean free(int side) {
        return (side == 0 ? this.main : this.off) == WeaponKind.NONE;
    }

    /** A bow or crossbow needs both hands, and so do big weapons: what the other one holds is put away for as long. */
    public boolean stowed(int side) {
        if (side == 1 && this.main.twoHanded()) return true;
        return this.useWeight > 0.4F && side == (this.useOff ? 0 : 1) && (this.use == Use.BOW || this.use == Use.CROSSBOW);
    }
}
