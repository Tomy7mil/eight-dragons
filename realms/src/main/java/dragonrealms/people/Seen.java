package dragonrealms.people;

/** Somebody who is drawn as a person: the entity says who it is and what its body is doing, and the renderer of people does the rest. */
public interface Seen {
    Guise guise();

    Act act();
}
