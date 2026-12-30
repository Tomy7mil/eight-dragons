package olympus.net;

/** What the server asks the clients to draw. a and b are points or directions; scale and extra are said by each one. */
public enum FxKind {
    /** warnings on the floor: circle (scale: radius), ring (extra: inner radius), cone (b: direction, scale: length, extra: half angle), lane (b: direction, scale: length, extra: half width) */
    TELL_CIRCLE, TELL_RING, TELL_CONE, TELL_LANE,
    /** a ring that runs over the floor up to scale */
    SHOCKWAVE,
    /** the trail of a weapon: b direction, scale: length, extra: 0 left to right, 1 right to left, 2 from above, 3 from below */
    SLASH,
    IMPACT, BOLT, STRIKE, PILLAR, RUBBLE, ROAR, SUMMON, WAVE, HANDS, GAZE, BREATH, BEAM, TIME_STOP, DEATH, PETRIFY, HEAL, TETHER, CHARGE, ERUPT,
    /** a chain from a to b, or to the neck of the entity if there is one; scale: how much it hangs */
    CHAIN,
    /** one of the pictures of {@link olympus.Sign}: it stands in the air over a; scale: its size, extra: which one. With b not zero it lies on the floor */
    SIGN,
    /** the spear that never misses has chosen this entity; a: where it will come from */
    AIM,
    /** somebody goes under the ground here */
    BURROW,
    /** as CHARGE, but without the sun of the gods on the floor: for those who are no gods */
    GATHER
}
