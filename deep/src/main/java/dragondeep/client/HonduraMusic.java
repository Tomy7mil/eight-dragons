package dragondeep.client;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.mob.Hondura;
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

/** What is heard while one fights with Hondura: one heart, that beats faster when she does. It comes slowly and goes slowly. */
@EventBusSubscriber(modid = DragonDeep.ID, value = Dist.CLIENT)
public final class HonduraMusic extends AbstractTickableSoundInstance {
    private static final double FAR = 52;
    private static @Nullable HonduraMusic plays;

    private boolean leaves;

    private HonduraMusic() {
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
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof Hondura her && !her.isDeadOrDying() && her.state() != Hondura.State.ASLEEP && her.distanceTo(mc.player) < FAR) fight = true;
        if (fight && (plays == null || plays.leaves || plays.isStopped())) {
            mc.getMusicManager().stopPlaying();
            mc.getSoundManager().play(plays = new HonduraMusic());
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
