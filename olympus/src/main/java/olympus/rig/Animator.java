package olympus.rig;

/** What one creature is doing, on the client: the move of now, the one before it while it fades, and how much it walks. */
public final class Animator {
    /** ticks in which one move becomes the next */
    public float blend = 4;
    public Rig.Move move, before;
    public float time, timeO, beforeTime, weight, weightO, fade, fadeO, walk, walkO, walkTime, walkTimeO;

    /** how far what hangs from it is blown back and to its left, in degrees, and how fast that changes */
    public float back, backO, side, sideO;
    private float backward, sideward;

    /** What hangs follows with its own weight: it stays behind when the body runs, flies out when it turns, and rises when it falls. */
    public void sway(float forward, float left, float down, float turn) {
        this.backO = this.back;
        this.sideO = this.side;
        this.backward = (this.backward + (Math.clamp(forward * 70 + Math.max(0, down) * 40, -24F, 52F) - this.back) * 0.14F) * 0.8F;
        this.sideward = (this.sideward + (Math.clamp(turn * 1.6F - left * 60, -34F, 34F) - this.side) * 0.14F) * 0.8F;
        this.back += this.backward;
        this.side += this.sideward;
    }

    public void play(Rig.Move next) {
        // a move that follows another one takes over from the pose where it was
        this.before = this.move;
        this.beforeTime = this.time;
        this.fade = this.fadeO = this.weight;
        this.move = next;
        this.time = this.timeO = 0;
        this.weight = this.weightO = 0;
    }

    /** Forgets everything: its moves belong to another body. */
    public void clear() {
        this.move = this.before = null;
        this.time = this.timeO = this.beforeTime = this.weight = this.weightO = this.fade = this.fadeO = 0;
    }

    public void tick(float tempo, float speed, float stride) {
        this.timeO = this.time;
        this.weightO = this.weight;
        this.fadeO = this.fade;
        this.walkO = this.walk;
        this.walkTimeO = this.walkTime;
        this.fade = Math.max(0, this.fade - 1 / this.blend);
        if (this.move != null) {
            this.time += tempo;
            boolean over = !this.move.loop && !this.move.hold && this.time >= this.move.length;
            this.weight = Math.min(1, this.weight + 1 / this.blend);
            if (over) this.play(null);
        }
        this.walk += (Math.clamp(speed * 9, 0F, 1F) - this.walk) * 0.35F;
        this.walkTime += speed * stride;
    }
}
