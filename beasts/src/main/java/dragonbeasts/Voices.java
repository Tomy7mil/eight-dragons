package dragonbeasts;

import dragonbeasts.mixin.MobAccess;
import dragonheroes.Allies;
import dragonheroes.Levels;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** What is heard of the creatures: a sound for each trick, a voice that follows their level and size, growls when they see somebody, and animals that answer each other. */
@EventBusSubscriber(modid = DragonBeasts.ID)
public final class Voices {
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, DragonBeasts.ID);
    private static final Map<String, Supplier<SoundEvent>> ALL = new HashMap<>();
    static final Supplier<SoundEvent> BROKEN = add("broken");

    private Voices() {
    }

    static Supplier<SoundEvent> add(String name) {
        return ALL.computeIfAbsent(name, n -> SOUNDS.register(n, () -> SoundEvent.createVariableRangeEvent(DragonBeasts.id(n))));
    }

    /** For trials: every sound of the mod. */
    public static java.util.Set<String> names() {
        return ALL.keySet();
    }

    // ---- tricks

    static void tell(Doing d) {
        play(d, d.trick.name);
    }

    static void act(Doing d) {
        play(d, d.trick.name + ".act");
    }

    static void broken(Doing d) {
        play(d, "broken");
    }

    private static void play(Doing d, String name) {
        Supplier<SoundEvent> sound = ALL.get(name);
        if (sound != null) d.sound(sound.get(), 1, 0.95 + d.roll() * 0.1);
    }

    // ---- how deep a voice is

    /** Of this creature, compared with what it was in the game: what is old and big sounds deeper, what is young and small a little higher. */
    public static float depth(Mob mob) {
        if (!ours(mob) || !Config.VOICES.get()) return 1;
        int level = Levels.of(mob);
        float deep = level <= 0 ? 1 : level < 20 ? Mth.map(level, 1, 20, 1.05F, 0.97F) : Mth.clampedMap(level, 20, 80, 0.97F, 0.8F);
        double size = mob.getAttributes().hasAttribute(Attributes.SCALE) ? mob.getAttributeValue(Attributes.SCALE) : 1;
        if (size != 1) deep /= (float) Math.sqrt(Math.clamp(size, 0.5, 2.0));
        return Math.clamp(deep, 0.65F, 1.25F);
    }

    private static final Map<EntityType<?>, Boolean> OURS = new ConcurrentHashMap<>();

    /** Creatures of the game itself and those that are one of them in another body, but not its three great bosses. */
    private static boolean ours(Mob mob) {
        return OURS.computeIfAbsent(mob.getType(), t -> t != EntityTypes.ENDER_DRAGON && t != EntityTypes.WITHER && t != EntityTypes.WARDEN && (BuiltInRegistries.ENTITY_TYPE.getKey(t).getNamespace().equals("minecraft") || Kits.of(t) != null));
    }

    // ---- growls

    private static final Map<LivingEntity, Long> HEARD = new java.util.WeakHashMap<>();

    /** It has just seen somebody who plays, or who goes with them. */
    static void notice(ServerLevel level, Mob mob, LivingEntity prey, Mood mood) {
        if (!Config.VOICES.get() || !(mob instanceof Enemy) || !(prey instanceof Player) && Allies.owner(prey) == null) return;
        long now = level.getGameTime();
        if (now - mood.growled < 1200 || now - HEARD.getOrDefault(prey, -1000L) < 70 && now >= HEARD.getOrDefault(prey, -1000L)) return;
        SoundEvent voice = ((MobAccess) mob).dragonBeasts$ambient();
        if (voice == null) return;
        mood.growled = now;
        HEARD.put(prey, now);
        mob.ambientSoundTime = -mob.getAmbientSoundInterval();
        mob.playSound(voice, 0.9F, 0.76F + mob.getRandom().nextFloat() * 0.08F);
    }

    // ---- answers

    private record Answer(Mob who, long when) {
    }

    private static final List<Answer> SOON = new ArrayList<>();
    private static boolean answering;

    /** From the mixin: one that is at peace has just made its sound. Now and then another one answers instead of speaking by itself later. */
    public static void spoken(Mob mob) {
        if (answering || SOON.size() > 12 || mob instanceof Enemy || mob.getRandom().nextInt(4) != 0 || !ours(mob) || !Config.VOICES.get() || !(mob.level() instanceof ServerLevel level) || level.getNearestPlayer(mob, 24) == null) return;
        List<? extends Mob> others = level.getEntitiesOfClass(mob.getClass(), mob.getBoundingBox().inflate(14, 5, 14), m -> m != mob && m.isAlive() && !m.isSleeping());
        if (!others.isEmpty()) SOON.add(new Answer(others.get(mob.getRandom().nextInt(others.size())), level.getGameTime() + 18 + mob.getRandom().nextInt(26)));
    }

    @SubscribeEvent
    static void onLevel(LevelTickEvent.Post event) {
        if (SOON.isEmpty() || event.getLevel().isClientSide()) return;
        long now = event.getLevel().getGameTime();
        for (int i = SOON.size() - 1; i >= 0; i--) {
            Answer a = SOON.get(i);
            if (a.who.level() != event.getLevel()) {
                if (a.who.isRemoved()) SOON.remove(i);
                continue;
            }
            if (now < a.when && a.when - now < 200) continue;
            SOON.remove(i);
            if (!a.who.isAlive() || a.who.isRemoved()) continue;
            a.who.ambientSoundTime = -a.who.getAmbientSoundInterval();
            answering = true;
            try {
                a.who.playAmbientSound();
            } finally {
                answering = false;
            }
        }
    }

    static void clear() {
        SOON.clear();
        HEARD.clear();
    }
}
