package dragonrealms.roam;

/** Why people have left home. New ones only at the end. */
public enum Purpose {
    HUNT, WOOD, MINE, GATHER, DELVE, EXPLORE,
    /** these are sent by a place to another one: see {@link Parties#send} */
    TRADE, ENVOY, WAR,
    /** free adventurers who belong nowhere */
    WANDER
}
