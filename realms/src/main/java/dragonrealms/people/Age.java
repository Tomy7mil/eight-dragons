package dragonrealms.people;

/** How old somebody is, as far as the body shows it. Children belong to the families of package bond, and nobody can harm them. */
public enum Age {
    ADULT(1, 1), TEEN(0.87F, 1.07F), CHILD(0.70F, 1.24F), SMALL(0.52F, 1.42F),
    /** a bundle, in a cradle or on the arms */
    BABY(0.42F, 1.5F);

    /** how tall next to a grown one of the same family, and how much bigger the head is next to the body */
    public final float height, head;

    Age(float height, float head) {
        this.height = height;
        this.head = head;
    }

    public boolean child() {
        return this != ADULT;
    }

    public String id() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }
}
