package dragonrealms.faith.rig;

/** What one creature is doing, on the client: the move of now, the one before it while it fades, and how much it walks. */
public final class Animator {
    private static final float BLEND = 4;

    public Rig.Move move, before;
    public float time, timeO, beforeTime, weight, weightO, fade, fadeO, walk, walkO, walkTime, walkTimeO;

    public void play(Rig.Move next) {
        // a move that follows another one takes over from the pose where it was
        this.before = this.move;
        this.beforeTime = this.time;
        this.fade = this.fadeO = this.weight;
        this.move = next;
        this.time = this.timeO = 0;
        this.weight = this.weightO = 0;
    }

    public void tick(float tempo, float speed, float stride) {
        this.timeO = this.time;
        this.weightO = this.weight;
        this.fadeO = this.fade;
        this.walkO = this.walk;
        this.walkTimeO = this.walkTime;
        this.fade = Math.max(0, this.fade - 1 / BLEND);
        if (this.move != null) {
            this.time += tempo;
            boolean over = !this.move.loop && !this.move.hold && this.time >= this.move.length;
            this.weight = Math.min(1, this.weight + 1 / BLEND);
            if (over) this.play(null);
        }
        this.walk += (Math.clamp(speed * 9, 0F, 1F) - this.walk) * 0.35F;
        this.walkTime += speed * stride;
    }
}
