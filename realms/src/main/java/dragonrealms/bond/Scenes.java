package dragonrealms.bond;

import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Said;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What two people talk about: whatever there is around them right now, line by line, and never the same talk twice in a row. */
public final class Scenes {
    private static final Map<String, ArrayDeque<Integer>> HAD = new HashMap<>();

    private Scenes() {
    }

    static void clear() {
        HAD.clear();
        TALKS.clear();
    }

    /** What the moment is like, the most striking thing first. */
    static List<String> now(ServerLevel level, Citizen who, ServerPlayer lead) {
        List<String> all = new ArrayList<>();
        if (lead.getHealth() < lead.getMaxHealth() * 0.4F) all.add("hurt");
        if (who instanceof Companion c && c.tickCount - c.wits.fought < 900) all.add("won");
        if (level.dimension() == Level.NETHER) all.add("nether");
        if (level.dimension() == Level.END) all.add("end");
        Realm realm = Realms.of(level).at(who.position());
        if (realm != null) all.add(realm.kind().small() ? "village" : "city");
        boolean sky = level.canSeeSky(who.blockPosition());
        if (level.isRaining() && sky) all.add("rain");
        if (level.getBrightness(LightLayer.SKY, who.blockPosition()) < 3 && level.dimension() == Level.OVERWORLD) all.add("cave");
        int hour = Folks.hour(level);
        if (level.dimension() == Level.OVERWORLD && sky && hour > 13200 && hour < 22500) all.add("night");
        String biome = level.getBiome(who.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
        if (level.dimension() == Level.OVERWORLD && sky) {
            if (biome.contains("ocean") || biome.contains("beach") || biome.contains("river")) all.add("sea");
            else if (biome.contains("snow") || biome.contains("frozen") || biome.contains("ice")) all.add("snow");
            else if (biome.contains("desert") || biome.contains("badlands")) all.add("desert");
            else if (biome.contains("forest") || biome.contains("jungle") || biome.contains("taiga")) all.add("forest");
        }
        all.add("day");
        return all;
    }

    /** Two of them say it to each other. @return whether there was something to say */
    static boolean play(ServerLevel level, Citizen one, Citizen two, ServerPlayer lead) {
        List<String> scenes = now(level, one, lead);
        // mostly of the first thing that comes to mind
        return play(one, two, lead, scenes.get(Math.min(scenes.size() - 1, one.getRandom().nextInt(3) * one.getRandom().nextInt(2))));
    }

    /** Two neighbours, while a player is there to hear it. */
    public static boolean folk(ServerLevel level, Citizen one, Citizen two, ServerPlayer near) {
        int hour = Folks.hour(level);
        String scene = one.getRandom().nextInt(4) == 0 ? "folk.stranger" : level.isRaining() && one.getRandom().nextBoolean() ? "folk.rain" : hour > 13000 && hour < 23000 && one.getRandom().nextBoolean() ? "folk.night" : "folk";
        return !talking(near) && play(one, two, near, scene);
    }

    /** Two of the road: about where they are, if there is something to say about it. */
    public static boolean road(ServerLevel level, Citizen one, Citizen two, ServerPlayer near) {
        List<String> scenes = now(level, one, near);
        scenes.removeIf(s -> s.equals("hurt") || s.equals("village") || s.equals("day") || s.equals("won"));
        return !scenes.isEmpty() && !talking(near) && play(one, two, near, scenes.getFirst());
    }

    /** by player: until when two are talking whom they can hear */
    private static final Map<java.util.UUID, Long> TALKS = new HashMap<>();

    private static boolean talking(ServerPlayer near) {
        long now = near.level().getGameTime(), until = TALKS.getOrDefault(near.getUUID(), 0L);
        return until > now && until < now + 100000;
    }

    private static boolean play(Citizen one, Citizen two, ServerPlayer lead, String scene) {
        String key = Quips.KEY + "talk." + scene;
        int n = 0;
        while (Said.count(key + "." + n) > 0) n++;
        if (n == 0) return false;
        ArrayDeque<Integer> had = HAD.computeIfAbsent(scene, _ -> new ArrayDeque<>());
        int pick;
        do pick = one.getRandom().nextInt(n); while (had.contains(pick));
        had.add(pick);
        while (had.size() > n - 1 - n / 4) had.poll();
        String talk = key + "." + pick;
        int lines = Said.count(talk);
        for (int i = 0; i < lines; i++) {
            Citizen says = i % 2 == 0 ? one : two, hears = says == one ? two : one;
            String line = talk + "." + i;
            Shows.after(1 + i * 64, () -> {
                if (!Shows.free(says) || says.isRemoved() || hears.isRemoved() || says.distanceToSqr(hears) > 200) return;
                Said.tell(says, Component.translatable(line, name(hears), lead.getGameProfile().name()));
                says.getLookControl().setLookAt(hears, 30, 30);
                hears.getLookControl().setLookAt(says, 30, 30);
                if (says instanceof Companion c) c.wits.regard(hears.getEyePosition(), 50);
                if (hears instanceof Companion c) c.wits.regard(says.getEyePosition(), 60);
                if (hears.getRandom().nextInt(3) == 0) Shows.play(hears, Shows.What.NOD, 20, says, null);
            });
        }
        if (one instanceof Companion c && c.lead() == lead) Quips.hush(lead, lines * 64 + 60);
        TALKS.put(lead.getUUID(), lead.level().getGameTime() + lines * 64L + 160);
        return true;
    }

    private static String name(Citizen c) {
        String all = c instanceof Companion m && m.bond() != null ? m.bond().shortName() : c.getName().getString();
        int space = all.indexOf(' ');
        return space < 0 ? all : all.substring(0, space);
    }
}
