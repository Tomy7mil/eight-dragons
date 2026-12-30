package dragonaether.client;

import dragonaether.DragonAether;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * A creature of the Aether has the voice of its twin, only lower, and under it another voice of the game: under that of a cowling there is cattle. The list of sounds can only choose one or the other, not
 * play both. So whenever a sound of ours begins, the one beneath it begins with it: "layer." and "layer2." in front of the name, if the list has such an entry. What they are, and how loud and how low, is
 * written in tools/aether_art/noises.py.
 */
@EventBusSubscriber(modid = DragonAether.ID, value = Dist.CLIENT)
public final class Layers {
    private static final String[] UNDER = {"layer.", "layer2."};

    private Layers() {
    }

    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        SoundInstance over = event.getSound();
        if (over == null || over instanceof Under || !over.getIdentifier().getNamespace().equals(DragonAether.ID) || !over.canPlaySound()) return;
        SoundManager sounds = Minecraft.getInstance().getSoundManager();
        for (String under : UNDER) {
            Identifier name = DragonAether.id(under + over.getIdentifier().getPath());
            if (sounds.getSoundEvent(name) == null) return;
            // its loudness is only known once a sound has been chosen; the game chooses again afterwards
            if (!over.resolveAndSelectSound(sounds)) return;
            sounds.play(new Under(name, over));
        }
    }

    /** What lies under another sound: at the same place, as loud and as high as that one is just now. */
    private static final class Under extends AbstractTickableSoundInstance {
        private final SoundInstance over;
        private final float high;
        private final int far;

        Under(Identifier name, SoundInstance over) {
            super(SoundEvent.createVariableRangeEvent(name), over.getSource(), SoundInstance.createUnseededRandom());
            this.over = over;
            this.high = over.getPitch() / Math.max(0.01F, over.getSound().getPitch().sample(this.random));
            this.far = Math.round(over.getSound().getAttenuationDistance(over.getVolume()));
            this.looping = over.isLooping();
            this.relative = over.isRelative();
            this.attenuation = over.getAttenuation();
            this.follow();
        }

        private void follow() {
            this.x = this.over.getX();
            this.y = this.over.getY();
            this.z = this.over.getZ();
            this.volume = Math.min(1, this.over.getVolume() / Math.max(0.01F, this.over.getSound().getVolume().sample(this.random)));
            this.pitch = this.high;
        }

        /** A ghast is heard five times as far as others, and so is what lies under it. */
        @Override
        public boolean resolveAndSelectSound(SoundManager sounds) {
            if (!super.resolveAndSelectSound(sounds)) return false;
            Sound s = this.sound;
            this.sound = new Sound(s.getLocation(), s.getVolume(), s.getPitch(), s.getWeight(), s.getType(), s.shouldStream(), s.shouldPreload(), this.far);
            return true;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            this.follow();
            if (this.over instanceof TickableSoundInstance it && it.isStopped()) this.stop();
        }
    }
}
