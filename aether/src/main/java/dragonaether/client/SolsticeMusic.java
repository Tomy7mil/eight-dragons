package dragonaether.client;

import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.boss.Solstice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import org.jspecify.annotations.Nullable;

/** What is heard while one fights with the Solstice: a clock, and over it everything that a clock can say. It comes slowly and goes slowly. */
@EventBusSubscriber(modid = DragonAether.ID, value = Dist.CLIENT)
public final class SolsticeMusic extends AbstractTickableSoundInstance {
    private static final double FAR = 52;
    private static @Nullable SolsticeMusic plays;

    private boolean leaves;

    private SolsticeMusic() {
        super(Content.MUSIC_BOSS.get(), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.looping = true;
        this.delay = 0;
        this.volume = 0.01F;
        this.relative = true;
        this.attenuation = Attenuation.NONE;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        this.volume = Math.clamp(this.volume + (this.leaves ? -0.02F : 0.02F), 0F, 0.9F);
        if (this.leaves && this.volume <= 0.01F) this.stop();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            plays = null;
            return;
        }
        if (mc.player.tickCount % 5 != 0) return;
        boolean fight = false;
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof Solstice it && !it.isDeadOrDying() && it.state() != Solstice.State.DYING && it.distanceTo(mc.player) < FAR) fight = true;
        if (fight && (plays == null || plays.leaves || plays.isStopped())) {
            mc.getMusicManager().stopPlaying();
            mc.getSoundManager().play(plays = new SolsticeMusic());
        } else if (!fight && plays != null) {
            plays.leaves = true;
            if (plays.isStopped()) plays = null;
        }
    }

    @SubscribeEvent
    public static void onMusic(SelectMusicEvent event) {
        if (plays != null && !plays.leaves) event.overrideMusic(null);
    }
}
