package dragonrelics.network;

/** What an effect looks like. Point a is always where it starts; b, scale and life are explained for each. */
public enum FxKind {
    /** wave along the floor; scale: radius */
    SHOCKWAVE,
    /** something bursts; scale: radius */
    BURST,
    /** crystals, rocks or thorns of the element come out of the floor in rings; scale: radius */
    SPIKES,
    /** a breaking wave runs away from a on all sides; scale: radius */
    WAVE,
    /** lightning from a to b; scale: thickness */
    BOLT,
    /** a small ball flies from a to b during its life */
    SHOT,
    /** breath from a creature: b is the direction, scale the reach */
    BREATH,
    /** a creature is gone from a and shows up in b */
    BLINK,
    /** cone of light from a towards b; scale: length */
    GAZE,
    /** chain from a creature to b */
    CHAIN,
    /** clock around a creature that turns backwards */
    REWIND,
    /** rings of sound around a; scale: radius */
    ROAR,
    /** garden on the floor; scale: radius */
    GARDEN,
    /** wings and feathers of fire around a creature */
    REBIRTH,
    /** metal feathers fly from a in all directions; scale: how many */
    FEATHERS,
    /** arc of a blade in front of a towards b */
    SLASH,
    /** arrow of light falls on a */
    ARROW,
    /** shield around a creature that lights up for a moment */
    SHIELD,
    /** hearts of light rise around a creature */
    MEND,
    /** a trail stays where a creature runs: from a to b */
    TRAIL
}
