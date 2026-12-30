package dragondeep.client.fear;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.logging.LogUtils;
import dragondeep.DragonDeep;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import org.slf4j.Logger;

import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * For whoever tries out the sounds: with -Ddragon_deep.fear=true each decision of the director is written into the log, and /miedo shows how it feels, plays a scene or a fright, and counts what has been heard.
 * Without that word there is neither a line nor a command.
 */
@EventBusSubscriber(modid = DragonDeep.ID, value = Dist.CLIENT)
final class Journal {
    static final boolean ON = Boolean.getBoolean("dragon_deep.fear");
    private static final Logger LOG = LogUtils.getLogger();
    private static final Map<String, Integer> COUNT = new TreeMap<>();

    private Journal() {
    }

    private static long spent, worst, game, inside;
    private static int ticks, many, begins;
    private static final int[] SLOW = new int[4];

    /** What the game itself needs to begin a sound: it waits for the thread of the sounds, with every sound that there is. */
    static void began(long nanos) {
        begins++;
        game += nanos;
        inside += nanos;
    }

    /** What a tick of the director costs without that, and how much is heard at a time. */
    static void cost(long all, int things) {
        long nanos = all - inside;
        inside = 0;
        ticks++;
        spent += nanos;
        worst = Math.max(worst, nanos);
        many = Math.max(many, things);
        for (int i = 0; i < SLOW.length; i++) if (nanos > 50_000L * (1 << 2 * i)) SLOW[i]++;
    }

    static void line(String what) {
        long began = System.nanoTime();
        LOG.info("FEAR {} {} | {}", Director.FEEL.since, what, Director.state());
        inside += System.nanoTime() - began;
    }

    static void scene(Scenes.Scene scene) {
        if (!ON) return;
        COUNT.merge("scene " + scene.name().toLowerCase(Locale.ROOT), 1, Integer::sum);
        line("scene " + scene);
    }

    /** What the game plays itself, to know what lies beside ours. */
    static void other(net.minecraft.client.resources.sounds.SoundInstance sound) {
        var you = Director.you();
        if (you != null) LOG.info("GAME {} {} {} away {}", Director.clock, sound.getSource(), sound.getIdentifier(), sound.isRelative() ? 0 : Math.round(Math.sqrt(you.distanceToSqr(sound.getX(), sound.getY(), sound.getZ()))));
    }

    static void write(Heard sound) {
        if (!ON) return;
        String name = sound.named();
        COUNT.merge(name.replaceAll("=.*", ""), 1, Integer::sum);
        var you = Director.you();
        long began = System.nanoTime();
        LOG.info("HEARD {} {} volume {} away {} up {} sees {}", Director.FEEL.since, name, String.format(Locale.ROOT, "%.3f", sound.loud()), String.format(Locale.ROOT, "%.1f", sound.at().distanceTo(you.getEyePosition())), String.format(Locale.ROOT, "%.1f", sound.at().y - you.getEyeY()),
                String.format(Locale.ROOT, "%.2f", Senses.sees(sound.at())));
        inside += System.nanoTime() - began;
    }

    @SubscribeEvent
    static void register(RegisterClientCommandsEvent event) {
        if (!ON) return;
        var root = Commands.literal("miedo").executes(c -> say(c, Director.state())).then(Commands.literal("cuenta").executes(c -> {
            LOG.info("COST {} ticks, {} us each, the worst {} us, over 50 us {}, over 200 us {}, over 800 us {}, over 3.2 ms {}; the game begins a sound in {} us ({} sounds); at most {} at once", ticks, spent / Math.max(1, ticks) / 1000, worst / 1000, SLOW[0], SLOW[1], SLOW[2], SLOW[3], game / Math.max(1, begins) / 1000, begins, many);
            LOG.info("COUNT {}", COUNT);
            return say(c, COUNT.toString());
        })).then(Commands.literal("tension").executes(c -> {
            Director.FEEL.tension = 0.8F;
            Frights.soon();
            Director.FEEL.since = Math.max(Director.FEEL.since, 6000);
            return say(c, Director.state());
        }));
        root.then(Commands.literal("pasos").executes(c -> {
            Steps.now();
            return say(c, "...");
        }));
        for (Scenes.Scene scene : Scenes.Scene.values()) root.then(Commands.literal(scene.name().toLowerCase(Locale.ROOT)).executes(c -> say(c, scene + " " + Scenes.play(scene))));
        String[] frights = {"susto", "golpe", "grito"};
        for (int i = 0; i < frights.length; i++) {
            int kind = i;
            root.then(Commands.literal(frights[i]).executes(c -> {
                boolean fair = Frights.fair(Director.you());
                Frights.begin(Director.you(), kind);
                return say(c, frights[kind] + ", fair: " + fair);
            }));
        }
        event.getDispatcher().register(root);
    }

    private static int say(CommandContext<CommandSourceStack> c, String what) {
        c.getSource().sendSuccess(() -> Component.literal(what), false);
        return 1;
    }
}
