package dragonrealms;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.util.concurrent.ConcurrentHashMap;

/** What people think and places decide must never close a world. A step that fails is written down in the log and left out, and the rest goes on. */
public final class Safely {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** how often each kind of step has failed: the log tells the first times in full, and then only now and then */
    private static final ConcurrentHashMap<String, Integer> FAULTS = new ConcurrentHashMap<>();

    private Safely() {
    }

    /** @param what what it is, for the log @return whether it went well */
    public static boolean run(String what, Runnable step) {
        try {
            step.run();
            return true;
        } catch (RuntimeException e) {
            int times = FAULTS.merge(what, 1, Integer::sum);
            if (times <= 3) LOGGER.error("{} has failed and is left out this time", what, e);
            else if (times % 1000 == 0) LOGGER.error("{} has failed {} times: {}", what, times, e.toString());
            return false;
        }
    }
}
