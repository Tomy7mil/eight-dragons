package dragonrealms.tale;

import dragonheroes.tale.Aim;
import dragonheroes.tale.Story;
import dragonheroes.tale.Tales;
import dragonrealms.DragonRealms;
import dragonrealms.bond.Ground;
import dragonrealms.build.Leads;
import dragonrealms.build.Neighbours;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.realm.Pardon;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/** What the people of this mod do for the story of the Chronicle: they show where there are villages, and play the parts of those who are told of. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Cast implements dragonheroes.tale.Cast {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, DragonRealms.ID);
    /** noSave: they come when they are needed */
    public static final DeferredHolder<EntityType<?>, EntityType<Teller>> TELLER = TYPES.register("teller",
            id -> EntityType.Builder.<Teller>of(Teller::new, MobCategory.MISC).sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(8).updateInterval(3).fireImmune().noSave().noSummon().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    /** after so long, in ticks, whoever has not gone to meet them is met anywhere */
    private static final int PATIENCE = 18000;
    private static final int REACH = 3000;

    /** Since when a player has to speak with somebody. */
    private record Wait(String scene, long since) {
    }

    private static final Map<UUID, Wait> WAITS = new HashMap<>();
    /** the villages around, of which nobody knows yet, for squares of 1024 blocks; an empty list while they are looked for */
    private static final Map<Long, List<Realm>> HEARD = new ConcurrentHashMap<>();
    private static final Map<Long, Boolean> ASKED = new ConcurrentHashMap<>();

    /** For scenes in other worlds: where whoever is in that world finds those of the story. Put here by the mods with those worlds, by the name of the world. */
    public static final Map<String, java.util.function.Function<ServerPlayer, BlockPos>> ELSEWHERE = new ConcurrentHashMap<>();

    private Cast() {
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener(EntityAttributeCreationEvent.class, event -> event.put(TELLER.get(), Citizen.attributes().build()));
        Tales.cast = new Cast();
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        WAITS.clear();
        HEARD.clear();
        ASKED.clear();
    }

    // ---- places

    @Override
    public Spot realm(ServerPlayer player, String what) {
        ServerLevel level = player.level();
        if (level.dimension() != Level.OVERWORLD) return new Spot(Aim.ELSEWHERE, null, "overworld");
        Realms realms = Realms.of(level);
        Realm here = realms.at(player.position());
        if (here != null && Pardon.welcome(realms.standing(here, player))) return this.in(level, here, what);
        long key = net.minecraft.world.level.ChunkPos.pack(player.blockPosition().getX() >> 10, player.blockPosition().getZ() >> 10);
        BlockPos from = player.blockPosition();
        Realm best = Stream.concat(realms.all().stream(), HEARD.getOrDefault(key, List.of()).stream()).filter(r -> Pardon.welcome(realms.standing(r, player))).min(Comparator.comparingDouble(r -> r.centre().distSqr(from))).orElse(null);
        // somebody has been in one that is close enough: no need to ask any further
        if (best != null && best.centre().closerThan(from, 800)) return this.in(level, best, what);
        if (ASKED.putIfAbsent(key, true) == null) Neighbours.around(level, from, REACH, 3, found -> {
            HEARD.put(key, found);
            ASKED.put(key, false);
        });
        if (Boolean.TRUE.equals(ASKED.get(key))) return best == null ? Spot.LOOKING : this.in(level, best, what);
        return best == null ? Spot.NOWHERE : this.in(level, best, what);
    }

    private Spot in(ServerLevel level, Realm realm, String what) {
        BlockPos at = what.isEmpty() ? null : Leads.spot(level, realm, what);
        return new Spot(Aim.FOUND, at == null ? realm.centre() : at, realm.name());
    }

    // ---- people

    @Override
    public Spot call(ServerPlayer player, Story.Scene scene) {
        ServerLevel level = player.level();
        if (!scene.where().isEmpty()) return this.abroad(level, player, scene);
        if (level.dimension() != Level.OVERWORLD) return new Spot(Aim.ELSEWHERE, null, "overworld");
        List<Teller> all = level.getEntitiesOfClass(Teller.class, player.getBoundingBox().inflate(56, 24, 56), t -> t.isAlive() && t.scene().equals(scene.id()));
        all.forEach(Teller::need);
        Teller there = all.stream().filter(t -> !t.guest()).min(Comparator.comparingDouble(t -> t.distanceToSqr(player))).orElse(null);
        if (there != null) {
            return new Spot(Aim.COMING, there.blockPosition(), "tale.dragon_heroes.name." + scene.who());
        }
        long now = level.getGameTime();
        Wait wait = WAITS.get(player.getUUID());
        if (wait == null || !wait.scene.equals(scene.id()) || wait.since > now) WAITS.put(player.getUUID(), wait = new Wait(scene.id(), now));
        boolean late = now - wait.since > PATIENCE, calm = calm(level, player);
        Realm here = Realms.of(level).at(player.position());
        switch (scene.who()) {
            case "casilda" -> {
                if (here == null && !late) {
                    Spot spot = this.realm(player, "");
                    // nowhere to wait: she comes on her own
                    if (spot.state() != Aim.NOWHERE) return spot;
                }
                if (calm && (here == null || !here.centre().equals(player.blockPosition()))) this.enter(level, player, scene, here != null ? 6 : 9, here != null ? 14 : 16);
                return new Spot(Aim.COMING, null, "");
            }
            case "lope" -> {
                boolean out = late || here == null && level.isBrightOutside();
                if (out && calm && level.canSeeSky(player.blockPosition().above())) this.enter(level, player, scene, 13, 22);
                return new Spot(out ? Aim.COMING : Aim.BY_DAY, null, "");
            }
            default -> {
                if (calm && level.canSeeSky(player.blockPosition().above()) && (late || now - wait.since > 200)) {
                    Teller clock = this.enter(level, player, scene, 5, 9);
                    if (clock != null) clock.puff(level);
                }
                return new Spot(Aim.COMING, null, "");
            }
        }
    }

    /** Somebody who waits in another world, always at the same place. */
    private Spot abroad(ServerLevel level, ServerPlayer player, Story.Scene scene) {
        var spots = ELSEWHERE.get(scene.where());
        if (spots == null) return Spot.NOWHERE;
        if (!level.dimension().identifier().toString().equals(scene.where())) return new Spot(Aim.ELSEWHERE, null, scene.where().substring(scene.where().indexOf(':') + 1));
        BlockPos at = spots.apply(player);
        if (at == null) return Spot.NOWHERE;
        String name = "tale.dragon_heroes.name." + scene.who();
        if (!level.isLoaded(at) || !player.blockPosition().closerThan(at, 48)) return new Spot(Aim.FOUND, at, name);
        List<Teller> there = level.getEntitiesOfClass(Teller.class, new net.minecraft.world.phys.AABB(at).inflate(24), t -> t.isAlive() && t.scene().equals(scene.id()));
        there.forEach(Teller::need);
        if (!there.isEmpty()) return new Spot(Aim.FOUND, there.getFirst().blockPosition(), name);
        Vec3 floor = Ground.floor(level, Vec3.atBottomCenterOf(at), 4);
        Teller teller = floor == null ? null : TELLER.get().create(level, EntitySpawnReason.EVENT);
        if (teller == null) return new Spot(Aim.FOUND, at, name);
        teller.setPos(floor);
        teller.play(scene, scene.who());
        teller.face(teller.yawTo(player.position()));
        level.addFreshEntity(teller);
        return new Spot(Aim.FOUND, at, name);
    }

    /** Nothing bites, and one stands on firm ground. */
    private static boolean calm(ServerLevel level, ServerPlayer player) {
        return player.onGround() && !player.isSleeping() && !player.isInWater() && player.hurtTime == 0 && level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(14, 6, 14), e -> e.isAlive() && e instanceof Enemy).isEmpty();
    }

    /** Comes in from somewhere near, unseen if there is such a place. */
    @Nullable
    private Teller enter(ServerLevel level, ServerPlayer player, Story.Scene scene, int least, int most) {
        RandomSource dice = level.getRandom();
        Vec3 best = null;
        boolean clock = scene.who().equals("clock");
        double ahead = Math.toRadians(player.getYRot() + 90);
        for (int i = 0; i < 36; i++) {
            // the clockmaker is suddenly there, in front of one; the others come from anywhere
            double turn = clock ? ahead + (dice.nextDouble() - 0.5) * 1.4 : dice.nextDouble() * Math.PI * 2, far = least + dice.nextInt(most - least + 1);
            Vec3 at = Ground.floor(level, player.position().add(Math.cos(turn) * far, 0, Math.sin(turn) * far), 5);
            if (at == null || !Ground.stands(level, BlockPos.containing(at)) || !level.getFluidState(BlockPos.containing(at)).isEmpty() || !level.canSeeSky(BlockPos.containing(at).above())) continue;
            boolean better = clock || Folks.unseen(level, at);
            if (best == null || better) best = at;
            if (better) break;
        }
        Teller teller = best == null ? null : TELLER.get().create(level, EntitySpawnReason.EVENT);
        if (teller == null) return null;
        teller.setPos(best);
        teller.play(scene, scene.who());
        teller.face(teller.yawTo(player.position()));
        if (!level.addFreshEntity(teller)) return null;
        // at the end everybody is there
        if (scene.id().equals("home")) for (String who : new String[]{"lope", "clock"}) for (int i = 0; i < 14; i++) {
            double turn = dice.nextDouble() * Math.PI * 2;
            Vec3 at = Ground.floor(level, best.add(Math.cos(turn) * 2.2, 0, Math.sin(turn) * 2.2), 2);
            if (at == null || !level.getEntitiesOfClass(Teller.class, new net.minecraft.world.phys.AABB(at, at).inflate(1.2)).isEmpty()) continue;
            Teller guest = TELLER.get().create(level, EntitySpawnReason.EVENT);
            if (guest == null) break;
            guest.setPos(at);
            guest.play(scene, who);
            guest.face(guest.yawTo(player.position()));
            level.addFreshEntity(guest);
            break;
        }
        return teller;
    }
}
