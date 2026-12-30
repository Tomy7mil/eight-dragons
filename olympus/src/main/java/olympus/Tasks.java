package olympus;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.List;

/** What the weapons of the players do some ticks after they were used. */
@EventBusSubscriber(modid = Olympus.ID)
public final class Tasks {
    private record Task(ServerLevel level, long time, Runnable action) {
    }

    private static final List<Task> ALL = new ArrayList<>();

    private Tasks() {
    }

    public static void later(ServerLevel level, int ticks, Runnable action) {
        ALL.add(new Task(level, level.getGameTime() + ticks, action));
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (ALL.isEmpty() || !(event.getLevel() instanceof ServerLevel level)) return;
        List<Task> now = ALL.stream().filter(t -> t.level == level && t.time <= level.getGameTime()).toList();
        ALL.removeAll(now);
        now.forEach(t -> t.action.run());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        ALL.clear();
    }
}
