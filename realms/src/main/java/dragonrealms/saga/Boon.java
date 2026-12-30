package dragonrealms.saga;

/** What the knacks of somebody add up to. The rest of the game only asks for these and never for single knacks: {@link Saga#boon}. All are shares: 0.2 is a fifth more. */
public enum Boon {
    DAMAGE, HEALTH, ARMOR, SPEED, BLOCK, SHOT, SPELL, HEAL, STEALTH,
    /** how fast they dig and fell, and how much comes out of it */
    MINE, CHOP, YIELD,
    /** how good the things are that they make, and what they get for them */
    MAKE, PRICE,
    /** how much they carry, how far they walk in a day, and how many follow them */
    CARRY, WALK, LEAD,
    /** how long they stand before they run */
    COURAGE,
    /** how often a blow is a lucky one, and how often one that is meant for them goes past */
    CRIT, EVADE,
    /** how much sooner the next blow or spell comes */
    HASTE,
    /** poison on what they strike with */
    VENOM,
    /** how much faster wounds close by themselves */
    MEND,
    /** how much more they learn from what they do, and how easily people take to them */
    LEARN, CHARM
}
