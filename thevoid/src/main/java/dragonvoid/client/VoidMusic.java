package dragonvoid.client;

import dragonvoid.Content;
import dragonvoid.DragonVoid;
import dragonvoid.mob.TheVoid;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import org.jspecify.annotations.Nullable;

/** One piece while one fights with it, and another one when it is over. */
@EventBusSubscriber(modid = DragonVoid.ID, value = Dist.CLIENT)
final class VoidMusic extends AbstractTickableSoundInstance {
    private static @Nullable VoidMusic plays;
    private final float most;
    private final SoundEvent of;
    private boolean leaves;

    private VoidMusic(SoundEvent sound, boolean loops, float most) {
        // this fight has music also for whoever has switched off that of the game
        super(sound, Minecraft.getInstance().options.getSoundSourceVolume(SoundSource.MUSIC) < 0.02F ? SoundSource.HOSTILE : SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.of = sound;
        this.looping = loops;
        this.delay = 0;
        this.volume = 0.01F;
        this.most = most;
        this.relative = true;
        this.attenuation = Attenuation.NONE;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        this.volume = Math.clamp(this.volume + (this.leaves ? -0.03F : 0.05F), 0F, this.most);
        if (this.leaves && this.volume <= 0.01F) this.stop();
    }

    void leave() {
        this.leaves = true;
    }

    static VoidMusic dawn() {
        VoidMusic music = new VoidMusic(Content.DAWN.get(), false, 1);
        Minecraft.getInstance().getMusicManager().stopPlaying();
        Minecraft.getInstance().getSoundManager().play(music);
        return music;
    }

    /** Which of the two themes belongs to what it does now; none while it tears itself open. */
    private static @Nullable SoundEvent theme(Minecraft mc) {
        if (Gloom.here()) for (Entity e : mc.level.entitiesForRendering()) if (e instanceof TheVoid it && it.state() != TheVoid.State.DYING && it.state() != TheVoid.State.ASLEEP && it.tickCount > 60) {
            String move = it.playing();
            if ("shed".equals(move) || "emerge".equals(move) && it.animator.time < 80) return null;
            return it.bare() ? Content.HUNT.get() : Content.MUSIC.get();
        }
        return null;
    }

    static void look() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            plays = null;
            return;
        }
        if (mc.player.tickCount % 5 != 0) return;
        SoundEvent theme = theme(mc);
        if (plays != null && (theme == null || plays.of != theme)) {
            plays.leaves = true;
            if (theme == null && !plays.isStopped()) return;
            plays = null;
        }
        if (theme != null && (plays == null || plays.leaves || plays.isStopped())) {
            mc.getMusicManager().stopPlaying();
            mc.getSoundManager().play(plays = new VoidMusic(theme, true, 0.85F));
        }
    }

    @SubscribeEvent
    public static void onMusic(SelectMusicEvent event) {
        if (Gloom.here() || Minecraft.getInstance().gui.screen() instanceof Finale) event.overrideMusic(null);
    }
}
