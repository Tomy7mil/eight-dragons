package dragonrealms.people;

/** What the body of somebody is doing; how it looks is for the client to say. Walking and fighting come by themselves. */
public enum Act {
    IDLE, HAMMER, HOE, SWEEP, MINE, STIR, READ, CAST, PRAY, PREACH,
    /** on a seat: arms at rest, with a plate, with a mug */
    SIT, EAT, DRINK,
    /** on the floor, with a hand out */
    BEG, WAVE, TALK, LISTEN, LAUGH, CARVE,
    /** arms in the air and running */
    ALARM,
    /** hides the head between the arms */
    COWER, GUARD,
    /** draws a bow */
    AIM,
    // ---- new ones only at the end: worlds and packets know them by their number
    /** close to somebody who stands right in front: arms around them, a kiss on the cheek, or a hand to hold at the left side */
    HUG, KISS_CHEEK, HOLD_HANDS,
    /** a child that plays: hops, spins and runs about */
    PLAY,
    /** a crate, a sack or a baby on both arms, also while walking */
    CARRY, CHEER,
    /** the back against a wall, a foot on it */
    LEAN,
    BOW, POINT, DANCE,
    /** on a knee beside somebody on the floor, both hands on the wound */
    KNEEL_AID,
    /** knocked down: sits hurt on the floor, a hand on the side */
    DOWN,
    /** bends down once and takes something */
    PICK_UP,
    /** looks at what happens over there, neck stretched, perhaps a hand over the eyes; or with a hand before the mouth */
    LOOK, GASP,
    /** counts coins, writes on a board, rocks a baby */
    COUNT, WRITE, ROCK,
    /** down on the heels, over a flower, a cat or something on the floor */
    CROUCH,
    /** plays the lute that is in the main hand */
    LUTE,
    /** at a table: shakes the fist by the ear and throws */
    DICE,
    /** takes grain out of the bowl on the other arm and scatters it */
    FEED,
    /** once, 26 ticks: throws what is in a bucket forwards */
    SPLASH, HANDS_UP,
    /** bent, the hands close to the chest, also while walking */
    SNEAK,
    // ---- evenings for two, see package date
    /** on a chair: tells something, laughs, does not know where to look, lifts the mug to somebody */
    CHAT_SEATED, LAUGH_SEATED, SHY_SEATED, TOAST,
    /** with crossed legs on the grass: the same, and eating */
    PICNIC, PICNIC_TALK, PICNIC_LAUGH, PICNIC_SHY, PICNIC_TOAST,
    /** on the grass, leaning back on the hands, eyes on the sky; and with the head on the shoulder of who sits at the left */
    LOUNGE, NESTLE,
    /** two who dance, one hand held high and the other one on the back; and on one knee with a ring */
    WALTZ, KNEEL_ASK,
    /** the left hand is held by somebody */
    LEFT_HAND,
    /** the eyes on the floor and a hand at the neck; both hands at the heart */
    SHY, TOUCHED,
    // ---- between friends, see package friends
    CLAP,
    /** once, 30 ticks: a hand high against that of who stands in front */
    HIGH_FIVE,
    /** the one of two dancers who follows */
    WALTZ_LED;

    public boolean seated() {
        return this == SIT || this == EAT || this == DRINK || this == DICE || this.ordinal() >= CHAT_SEATED.ordinal() && this.ordinal() <= NESTLE.ordinal();
    }

    /** Work that two can do side by side. */
    boolean hand() {
        return this == HAMMER || this == HOE || this == SWEEP || this == MINE || this == STIR || this == CARVE;
    }

    /** Both hands are taken: things in them are not drawn. */
    public boolean both() {
        return this == HUG || this == WALTZ || this == WALTZ_LED || this == CLAP || this == CARRY || this == ROCK || this == KNEEL_AID || this == DOWN;
    }

    private static final Act[] ALL = values();

    public static Act of(int i) {
        return i < 0 || i >= ALL.length ? IDLE : ALL[i];
    }
}
