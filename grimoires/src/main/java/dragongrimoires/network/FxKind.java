package dragongrimoires.network;

/** Visual effects the server can ask clients to play. */
public enum FxKind {
    /** a: centre, scale: radius */
    IMPACT(true),
    /** a: centre, b: normal, scale: radius */
    SIGIL(true),
    /** jagged lightning from a to b, scale: thickness */
    BOLT,
    /** lightning from the sky to a, scale: radius */
    STRIKE(true),
    /** ice crystal growing at a, leaning towards b, scale: height */
    SPIKE(true),
    /** fire wings on the entity */
    WINGS,
    /** storm step from a to b */
    BLINK,
    /** shock wave on the ground at a, scale: radius */
    SHOCKWAVE(true),
    /** bubble around the entity, scale: radius */
    BUBBLE,
    /** thorny vines around the entity */
    VINES,
    /** life that flows from a to the entity, scale: how much */
    DRAIN,
    /** fang of rock that comes out at a, leaning towards b, scale: height */
    FANG(true),
    /** crystals that turn around the entity, scale: radius */
    BULWARK,
    /** wind that turns around the entity, scale: radius */
    MANTLE,
    /** the wind falls on a and flattens everything, scale: radius */
    DOWNBURST(true),
    /** ray from a to b, scale: thickness */
    RAY(true),
    /** column that comes out of the ground at a, scale: radius */
    PILLAR(true),
    /** light that heals the entity, scale: its height */
    HEAL,
    /** what an armour of magic leaves around the entity, scale: radius */
    AURA,
    /** ball of runes at a, or around the entity, scale: radius */
    DOME(true),
    /** ring at a that opens facing b, scale: radius */
    RING(true),
    /** hole in the air at a facing b, scale: radius */
    PORTAL,
    /** the entity turns into mist */
    MIST,
    /** the ground opens from a to b, scale: width */
    RIFT(true),
    /** a crystal falls on a */
    SHARDFALL(true),
    /** cut through a in the direction of b, scale: length */
    SLASH;

    /** its size grows with the area of the spell */
    public final boolean grows;

    FxKind() {
        this(false);
    }

    FxKind(boolean grows) {
        this.grows = grows;
    }
}
