package dragonelements.tomb.draw;

/** Chance from a seed, the same in the game and outside of it. */
public final class Dice {
    private long state;

    public Dice(long seed) {
        this.state = seed;
    }

    private long next() {
        long z = this.state += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    public int below(int n) {
        return (int) ((this.next() >>> 33) % n);
    }

    /** both ends included */
    public int between(int a, int b) {
        return a + this.below(b - a + 1);
    }

    public double roll() {
        return (this.next() >>> 11) * 0x1.0p-53;
    }

    public double roll(double a, double b) {
        return a + this.roll() * (b - a);
    }

    public boolean one(int in) {
        return this.below(in) == 0;
    }

    @SafeVarargs
    public final <T> T of(T... all) {
        return all[this.below(all.length)];
    }

    public Dice fork() {
        return new Dice(this.next());
    }
}
