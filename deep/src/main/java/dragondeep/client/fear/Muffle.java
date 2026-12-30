package dragondeep.client.fear;

import com.mojang.blaze3d.audio.Channel;
import com.mojang.logging.LogUtils;
import dragondeep.DragonDeep;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import org.jspecify.annotations.Nullable;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

import java.lang.reflect.Field;

/** Whatever is far away or behind a wall has lost its bright notes. The device of sound can do that by itself; one that cannot leaves the sound as it is. */
@EventBusSubscriber(modid = DragonDeep.ID, value = Dist.CLIENT)
final class Muffle {
    private static @Nullable Field source;
    private static boolean broken;

    private Muffle() {
    }

    /** Called on the thread of the sounds, a moment after the sound has begun. */
    @SubscribeEvent
    static void onSource(PlaySoundSourceEvent event) {
        if (broken || !(event.getSound() instanceof Heard heard) || heard.dull <= 0) return;
        try {
            long context = ALC10.alcGetCurrentContext();
            if (context == 0 || !ALC10.alcIsExtensionPresent(ALC10.alcGetContextsDevice(context), "ALC_EXT_EFX")) return;
            if (source == null) {
                source = Channel.class.getDeclaredField("source");
                source.setAccessible(true);
            }
            int filter = EXTEfx.alGenFilters();
            EXTEfx.alFilteri(filter, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
            EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAIN, 1 - 0.15F * heard.dull);
            EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAINHF, (float) Math.pow(0.012, heard.dull));
            AL10.alSourcei(source.getInt(event.getChannel()), EXTEfx.AL_DIRECT_FILTER, filter);
            // the source keeps what it was given
            EXTEfx.alDeleteFilters(filter);
            int error = AL10.alGetError();
            if (error != AL10.AL_NO_ERROR) throw new IllegalStateException("OpenAL error " + error);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            broken = true;
            LogUtils.getLogger().warn("Sounds behind walls stay as bright as the others: {}", e.toString());
        }
    }
}
