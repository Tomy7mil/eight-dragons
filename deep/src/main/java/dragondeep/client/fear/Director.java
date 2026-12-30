package dragondeep.client.fear;

import dragondeep.Config;
import dragondeep.DragonDeep;
import dragondeep.noise.Airs;
import dragondeep.noise.Payloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Decides what is heard in the Echo that is not there: a bed for each land, long silences, phrases of one to three things that belong together, steps that come back late, and once in a long while a fright.
 * How much of it there is follows the tension of {@link Senses}. Everything here gives way at once to the sound of a real creature, and nothing here sounds like one.
 */
@EventBusSubscriber(modid = DragonDeep.ID, value = Dist.CLIENT)
public final class Director {
    /** at most so many things at a time, without the beds; steps are short and have a little more room */
    private static final int MANY = 11, STEPS = 20;
    /** a creature that is closer than this is real enough: nothing is heard any more that could be taken for one */
    static final double REAL = 26;

    private record Later(int[] in, boolean step, Runnable what) {
    }

    static final Senses FEEL = new Senses();
    static final RandomSource DICE = RandomSource.create();
    private static final Beds BEDS = new Beds();
    private static final List<Heard> HEARD = new ArrayList<>();
    private static final List<Later> PLAN = new ArrayList<>();
    private static final List<Runnable> NEXT = new ArrayList<>();
    /** ticks: until the next phrase, of a real sound to which all gives way, of the silence before a fright */
    private static int quiet = 300, tells, hush;
    /** how much of the beds and of the rest is heard now */
    private static float giveBeds = 1, giveRest = 1, hold = 1;
    private static int phrase;
    private static boolean slow;
    /** ticks since the game was started */
    static int clock;

    private Director() {
    }

    /** Called once when the client starts. */
    public static void start() {
        Payloads.loud = Payloads.loud.andThen(level -> Senses.loud = level);
        Airs.air = (kind, at) -> {
            Senses.air = kind;
            Senses.door = at;
        };
        Airs.together = Scenes::together;
        Sights.start();
        // Mods > The Echo > Config: where one finds how much of all this there is
        net.neoforged.fml.ModList.get().getModContainerById(DragonDeep.ID).ifPresent(mod -> mod.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class, (container, parent) -> new net.neoforged.neoforge.client.gui.ConfigurationScreen(container, parent)));
    }

    // ---- what the others ask

    /** How loud something of ours may be now. */
    static float give(boolean bed) {
        return (bed ? giveBeds : giveRest) * hold;
    }

    /** What a real creature leaves of us, also when everything else holds its breath. */
    static float aside() {
        return giveRest;
    }

    static double eerie() {
        return Config.EERIENESS.get();
    }

    static Minecraft mc() {
        return Minecraft.getInstance();
    }

    static LocalPlayer you() {
        return Minecraft.getInstance().player;
    }

    /** Whether something may begin now that could be taken for a creature. */
    static boolean bodies() {
        return FEEL.foe > REAL && FEEL.hondura > 90 && !FEEL.fight && tells <= 0;
    }

    static boolean calm() {
        return FEEL.here ? Senses.air == Airs.Kind.CALM : !FEEL.threshold();
    }

    static Heard play(Heard sound) {
        HEARD.removeIf(h -> h.isStopped() || clock - h.born > 30 && !mc().getSoundManager().isActive(h));
        if (HEARD.size() >= (sound.isStep() ? STEPS : MANY) && !sound.isAlone()) return sound;
        HEARD.add(sound);
        long began = Journal.ON ? System.nanoTime() : 0;
        mc().getSoundManager().play(sound);
        String name = sound.getIdentifier().getPath();
        if (name.startsWith("fear.") && mc().getSoundManager().getSoundEvent(DragonDeep.id("fear.under." + name.substring(5))) != null) mc().getSoundManager().play(Heard.beneath(sound));
        if (Journal.ON) Journal.began(System.nanoTime() - began);
        Journal.write(sound);
        return sound;
    }

    static void later(int ticks, Runnable what) {
        PLAN.add(new Later(new int[]{ticks}, false, what));
    }

    static void laterStep(int ticks, Runnable what) {
        PLAN.add(new Later(new int[]{ticks}, true, what));
    }

    /** At the beginning of the next tick: sounds may not begin while the game goes through those that play. */
    static void next(Runnable what) {
        NEXT.add(what);
    }

    /** What had been planned does not happen, and it stays silent for a while. */
    static void still(int ticks) {
        PLAN.removeIf(l -> !l.step);
        phrase = 0;
        quiet = Math.max(quiet, ticks);
    }

    static void drop(int fade) {
        HEARD.forEach(h -> h.leave(fade));
    }

    /** The air goes away, within a second, and stays away for so many ticks: nobody notices at once what is missing. */
    static void fadeAway(int ticks) {
        slow = hush <= 0;
        hush = Math.max(hush, ticks);
    }

    /** It comes back. */
    static void release() {
        hush = Math.min(hush, 1);
    }

    /** Everything holds its breath for so many ticks. */
    static void hush(int ticks) {
        hush = ticks;
        slow = false;
        mc().getMusicManager().stopPlaying();
    }

    static boolean hushed() {
        return hush > 0;
    }

    static String state() {
        return String.format(java.util.Locale.ROOT, "tension %.2f give %.2f/%.2f figure %.0f noise %.2f dark %.2f alone %.2f weak %.2f foe %.0f fight %s air %s land %s quiet %d tells %d hush %d beds [%s] things %d", FEEL.tension, give(true), give(false), FEEL.figure, FEEL.noise, FEEL.dark, FEEL.alone, FEEL.weak, FEEL.foe, FEEL.fight, Senses.air, FEEL.land, quiet, tells, hush, BEDS.now(),
                HEARD.size());
    }

    // ---- time

    private static void forget() {
        FEEL.forget();
        BEDS.forget();
        HEARD.clear();
        PLAN.clear();
        NEXT.clear();
        Steps.forget();
        Scenes.forget();
        Frights.forget();
        Omens.forget();
        Sights.forget();
        Senses.loud = -1;
        Senses.air = Airs.Kind.OPEN;
        quiet = 300;
        phrase = tells = hush = 0;
        hold = giveBeds = giveRest = 1;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        long began = Journal.ON ? System.nanoTime() : 0;
        tick();
        if (Journal.ON && FEEL.here) Journal.cost(System.nanoTime() - began, HEARD.stream().filter(h -> !h.isStopped()).toList().size() + BEDS.many());
    }

    private static void tick() {
        Minecraft mc = mc();
        LocalPlayer player = mc.player;
        if (mc.level == null || player == null) {
            if (FEEL.since > 0) forget();
            return;
        }
        if (mc.isPaused()) return;
        clock++;
        boolean was = FEEL.here;
        FEEL.tick(mc, player, mc.level);
        if (was != FEEL.here) {
            still(200);
            quiet = 200;
            Scenes.arrive();
            Steps.forget();
            Sights.forget();
        }
        boolean lives = !player.isDeadOrDying(), on = lives && (FEEL.here || FEEL.threshold());
        if (tells > 0) tells--;
        if (hush > 0 && --hush == 0) quiet = Math.max(quiet, 160);
        // quickly down, slowly up again
        hold = hush <= 0 && lives && FEEL.stares ? Math.max(0.2F, hold - 0.05F) : Math.clamp(hold + (!lives || hush > 0 && !slow ? -0.22F : hush > 0 ? -0.05F : 0.008F), 0, 1);
        boolean aside = tells > 0 || FEEL.fight;
        giveBeds += Math.clamp((aside ? 0.5F : 1) - giveBeds, -0.12F, 0.014F);
        giveRest += Math.clamp((aside ? 0.1F : FEEL.here ? 1 : 0.55F) - giveRest, -0.2F, 0.02F);
        boolean spirit = player.isSpectator();
        float dread = !on || calm() || eerie() <= 0 ? 0 : FEEL.here ? (float) (0.62 * Math.min(1.2, 0.5 + eerie() * 0.5) * Math.pow(FEEL.tension, 1.4)) : 0.12F * (float) Math.clamp(1.2 - Math.sqrt(Senses.door.distToCenterSqr(player.position())) / Airs.DOOR, 0, 1);
        float wet = player.isUnderWater() ? 0.45F : 1;
        String land = !on || !FEEL.here ? null : Senses.air == Airs.Kind.CALM ? "haven" : FEEL.hondura < 64 ? "cradle" : FEEL.land;
        BEDS.tick(mc, land, (Senses.air == Airs.Kind.HALL ? 0.3F : 0.9F) * wet, dread * wet);
        List<Runnable> now = List.copyOf(NEXT);
        NEXT.clear();
        now.forEach(Runnable::run);
        if (!on || calm() || Senses.air == Airs.Kind.HALL || eerie() <= 0 || spirit) {
            if (!PLAN.isEmpty()) PLAN.clear();
            for (Heard h : HEARD) if (!h.isStopped()) h.leave(on ? 40 : 4);
            HEARD.clear();
            quiet = Math.max(quiet, 200);
            return;
        }
        // what a real creature could be taken for does not go on when a real one comes
        if (FEEL.fight && !PLAN.isEmpty()) {
            PLAN.clear();
            drop(12);
        }
        List<Later> due = new ArrayList<>();
        PLAN.removeIf(l -> --l.in[0] <= 0 && due.add(l));
        due.forEach(l -> l.what.run());
        Steps.tick(player);
        Omens.tick(player);
        Frights.tick(player);
        if (hush > 0 || Frights.busy()) return;
        Scenes.heart(player);
        if (quiet < 760 && !FEEL.fight && tells <= 0 && !FEEL.stares) Scenes.crumbs();
        // nothing begins before our own voice has come back after a real one: it would be lost
        if (--quiet > 0 || FEEL.fight || tells > 0 || FEEL.stares || giveRest < 0.5F) return;
        if (phrase <= 0) phrase = 1 + (DICE.nextFloat() < 0.25F + FEEL.tension * 0.6F ? 1 : 0) + (DICE.nextFloat() < FEEL.tension - 0.3F ? 1 : 0);
        int takes = Scenes.next();
        if (--phrase > 0) quiet = takes + 50 + DICE.nextInt(130);
        else {
            // between two phrases: some twenty seconds when one is at ease, ten in fear; and now and then nothing at all for a long time
            double pause = (520 - 300 * FEEL.tension) * (0.5 + DICE.nextDouble() * 1.1) / Math.pow(eerie(), 0.7);
            quiet = takes + (int) (pause * (DICE.nextInt(9) == 0 ? 3.2 : 1) * (FEEL.here ? 1 : 1.7));
        }
    }

    // ---- what the game plays

    /** What announces a real creature or a real blow is never covered by anything of ours. Above, in the city of the warden, that is also the click of the sensors; down here they click all the time. */
    private static boolean tells(SoundInstance sound, String name) {
        if (sound.getSource() == SoundSource.HOSTILE || name.startsWith("noise.") || name.equals("light.out") || name.contains("warden") || name.contains("sculk_shrieker") || !FEEL.here && name.contains("sculk_sensor")) {
            LocalPlayer you = you();
            return sound.isRelative() || you != null && you.distanceToSqr(sound.getX(), sound.getY(), sound.getZ()) < 32 * 32;
        }
        return false;
    }

    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        SoundInstance sound = event.getOriginalSound();
        if (sound instanceof Heard || !FEEL.here && !FEEL.threshold()) return;
        String name = event.getName();
        if (Journal.ON) Journal.other(sound);
        if (sound.getIdentifier().getNamespace().equals(DragonDeep.ID)) {
            if (name.startsWith("fear.bed.")) return;
        }
        if (!tells(sound, name)) return;
        tells = Math.max(tells, name.startsWith("noise.") ? 120 : 50);
        Frights.away();
        if (Journal.ON) Journal.line("gives way to " + sound.getIdentifier());
    }

    @SubscribeEvent
    public static void onStep(PlayLevelSoundEvent.AtEntity event) {
        if (event.getEntity() != you() || event.getSound() == null || !FEEL.here && !FEEL.threshold()) return;
        String name = event.getSound().value().location().getPath();
        if (name.endsWith(".step")) Steps.own(event.getSound().value(), event.getNewVolume(), event.getNewPitch());
    }

    /** how much is left of the tune of the Echo when one walks away from under the bell; below nothing: it has gone and the volume of music has to be given back */
    private static float tune = 1;

    /** The tune of the Echo belongs to the places where one can breathe: it is heard under a bell of calm, and goes out behind whoever walks away. Music that somebody else has chosen is left alone. */
    @SubscribeEvent
    public static void onMusic(SelectMusicEvent event) {
        if (!FEEL.here) {
            loose();
            return;
        }
        if (hush > 0 || Frights.busy()) {
            event.overrideMusic(null);
            loose();
            return;
        }
        if (event.getMusic() == null || !event.getMusic().sound().value().location().equals(DragonDeep.id("music.echo"))) {
            loose();
            return;
        }
        if (Senses.air == Airs.Kind.CALM) {
            if (tune < 1) mc().getSoundManager().updateCategoryVolume(SoundSource.MUSIC, tune = Math.min(1, tune + 0.01F));
            return;
        }
        if (event.getPlayingMusic() == null) {
            event.overrideMusic(null);
            loose();
            return;
        }
        // seven seconds
        tune = Math.max(0, tune - 0.007F);
        mc().getSoundManager().updateCategoryVolume(SoundSource.MUSIC, tune * tune);
        if (tune <= 0) event.overrideMusic(null);
    }

    private static void loose() {
        if (tune >= 1) return;
        tune = 1;
        mc().getSoundManager().updateCategoryVolume(SoundSource.MUSIC, 1);
    }
}
