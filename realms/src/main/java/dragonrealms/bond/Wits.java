package dragonrealms.bond;

import dragonrealms.people.Act;
import dragonrealms.people.Folks;
import dragonrealms.people.Said;
import dragonrealms.people.Trait;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Eyes and a tongue: warns of what the player does not see, says something about places, weather and deeds, talks with the others, and rests when there is time for it. */
public final class Wits {
    /** by player: until when nobody of the band says anything that is not important */
    private static final Map<UUID, Long> QUIET = new HashMap<>();
    /** monsters that somebody has cried out about, by their number: until when */
    private static final Map<Integer, Long> CRIED = new HashMap<>();

    private final Companion who;
    private final Map<Integer, Integer> warned = new HashMap<>();
    @Nullable
    private String biome;
    @Nullable
    private Boolean night;
    private boolean rains;
    private int still, lookAt, idle = 600;
    @Nullable
    private BlockPos seat, bed;
    @Nullable
    private String place;
    /** the second half of a chat: what to say, and when */
    @Nullable
    private Component reply;
    private int replies;
    /** what the eyes are on for a while, instead of anything */
    @Nullable
    private Vec3 regard;
    @Nullable
    private LivingEntity stared;
    private int regards;
    /** when the last fight was over */
    int fought = -5000;
    final Leisure leisure;
    private final Eyes eyes;

    Wits(Companion who) {
        this.who = who;
        this.leisure = new Leisure(who);
        this.eyes = new Eyes(who);
    }

    /** Looks there for so long. */
    void regard(Vec3 at, int ticks) {
        this.regard = at;
        this.stared = null;
        this.regards = this.who.tickCount + ticks;
    }

    void stare(LivingEntity at, int ticks) {
        this.stared = at;
        this.regard = null;
        this.regards = this.who.tickCount + ticks;
    }

    /** Time of one's own: what each one does with it is their business. */
    public Leisure leisure() {
        return this.leisure;
    }

    static void clear() {
        QUIET.clear();
        CRIED.clear();
    }

    private RandomSource dice() {
        return this.who.getRandom();
    }

    private void say(String key) {
        Said.tell(this.who, Said.pick("bond.dragon_realms." + key, this.dice()));
    }

    /** Something that can wait: only if nobody has spoken for a while. */
    private boolean remark(ServerLevel level, @Nullable ServerPlayer lead, String key, int quiet) {
        if (!BondConfig.CHATTER.get() || lead == null || lead.distanceToSqr(this.who) > 200) return false;
        String all = "bond.dragon_realms." + key;
        if (Said.count(all) == 0 || QUIET.getOrDefault(lead.getUUID(), 0L) > level.getGameTime()) return false;
        QUIET.put(lead.getUUID(), level.getGameTime() + quiet);
        Quips.hush(lead, 70);
        this.say(key);
        return true;
    }

    // ---- every tick

    void tick(ServerLevel level, @Nullable ServerPlayer lead) {
        int t = this.who.tickCount;
        if (this.reply != null && t >= this.replies) {
            Said.tell(this.who, this.reply);
            this.reply = null;
        }
        if (lead == null) return;
        if (t % 8 == 0) this.warn(level, lead);
        if (this.who.battle.on()) {
            this.fought = t;
            return;
        }
        this.eyes.tick(level, lead);
        if (t % 100 == 50) Past.recall(this.who, lead);
        if (t < this.regards) {
            Vec3 to = this.stared != null && this.stared.isAlive() ? this.stared.getEyePosition() : this.regard;
            if (to != null) {
                this.who.getLookControl().setLookAt(to.x, to.y, to.z, 14, 30);
                if (this.who.stride.idle() && !this.who.wits.leisure.on() && Math.abs(net.minecraft.util.Mth.wrapDegrees(this.who.yawTo(to) - this.who.yBodyRot)) > 60) this.who.turn(to, 8);
            }
            this.lookAt = t + 20;
        }
        if ((t + this.who.slot * 20) % 40 == 0) this.notice(level, lead);
        if (--this.idle <= 0) {
            this.idle = 1500 + this.dice().nextInt(2400);
            this.chat(level, lead);
        }
        if (this.who.stride.idle() && !this.who.chores.busy() && !this.leisure.on() && t >= this.lookAt) {
            // looks around as people do: at the player, at the others, at nothing
            this.lookAt = t + 40 + this.dice().nextInt(80);
            LivingEntity to = this.dice().nextInt(3) == 0 ? lead : null;
            if (to != null && to.distanceToSqr(this.who) < 100) this.who.getLookControl().setLookAt(to, 20, 20);
            else {
                double a = this.dice().nextDouble() * Math.PI * 2;
                this.who.getLookControl().setLookAt(this.who.getX() + Math.cos(a) * 5, this.who.getEyeY() + this.dice().nextDouble() - 0.5, this.who.getZ() + Math.sin(a) * 5, 12, 12);
            }
        }
    }

    /** "Creeper behind you!" */
    private void warn(ServerLevel level, ServerPlayer lead) {
        if (this.who.distanceToSqr(lead) > 400) return;
        Vec3 look = lead.getLookAngle();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, lead.getBoundingBox().inflate(11, 5, 11), m -> m instanceof Enemy && m.isAlive() && m.getTarget() == lead)) {
            Vec3 way = mob.position().subtract(lead.position());
            double far = way.length();
            boolean creeper = mob instanceof Creeper, behind = way.normalize().dot(look) < 0.15;
            if (!behind || far > (creeper ? 9 : 7) || !this.who.hasLineOfSight(mob)) continue;
            // only one of them cries out
            if (CRIED.size() > 100) CRIED.clear();
            if (CRIED.getOrDefault(mob.getId(), 0L) > level.getGameTime()) continue;
            CRIED.put(mob.getId(), level.getGameTime() + 400);
            Component line = creeper ? Component.translatable("bond.dragon_realms.behind.creeper") : Component.translatable("bond.dragon_realms.behind", mob.getType().getDescription());
            Said.tell(this.who, line);
            lead.sendOverlayMessage(Component.empty().append(this.who.bond().title()).append(": ").append(line).withColor(0xFFB070));
            Folks.shout(this.who);
            this.who.getLookControl().setLookAt(mob, 60, 60);
            return;
        }
    }

    // ---- what there is to say

    private void notice(ServerLevel level, ServerPlayer lead) {
        if (this.warned.size() > 60) this.warned.clear();
        if (lead.getHealth() < lead.getMaxHealth() * 0.3F && lead.isAlive() && this.dice().nextInt(3) == 0 && this.remark(level, lead, "hurt", 400)) return;
        // where
        Realm realm = Realms.of(level).at(this.who.position());
        String here = realm == null ? "" : realm.name();
        if (this.place != null && !here.equals(this.place) && realm != null) {
            Soul soul = this.who.bond();
            if (soul.realm != null && soul.realm.centre().equals(realm.centre())) this.remark(level, lead, "town.own", 900);
            else this.remark(level, lead, "town." + realm.kind().id(), 900);
        }
        this.place = here;
        String biome = level.getBiome(this.who.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
        if (this.biome != null && !biome.equals(this.biome) && realm == null && this.dice().nextInt(3) == 0) this.remark(level, lead, "biome." + kind(level, biome), 1600);
        this.biome = biome;
        Quest.seen(lead, this.who, kind(level, biome));
        // when
        if (level.dimension() == Level.OVERWORLD) {
            boolean night = level.isDarkOutside(), rains = level.isRaining() && level.canSeeSky(this.who.blockPosition());
            if (this.night != null && night != this.night) this.remark(level, lead, night ? "night" : "dawn", 1200);
            this.night = night;
            if (rains && !this.rains) this.remark(level, lead, level.isThundering() ? "storm" : "rain", 1200);
            this.rains = rains;
        }
        // whom
        for (Mob mob : level.getEntitiesOfClass(Mob.class, this.who.getBoundingBox().inflate(26, 12, 26), m -> m.isAlive() && m.getMaxHealth() >= 150 && !(m instanceof net.minecraft.world.entity.OwnableEntity pet && pet.getOwnerReference() != null))) {
            if (this.warned.containsKey(mob.getId()) || !this.who.hasLineOfSight(mob)) continue;
            this.warned.put(mob.getId(), this.who.tickCount);
            this.remark(level, lead, mob instanceof com.iafenvoy.iceandfire.entity.DragonBaseEntity ? "dragon" : "boss", 600);
            return;
        }
    }

    /** A handful of kinds are enough to have something to say everywhere. */
    private static String kind(ServerLevel level, String biome) {
        if (level.dimension() == Level.NETHER) return "nether";
        if (level.dimension() == Level.END) return "end";
        if (biome.contains("ocean") || biome.contains("beach") || biome.contains("shore")) return "sea";
        if (biome.contains("snow") || biome.contains("frozen") || biome.contains("ice") || biome.contains("glacier")) return "snow";
        if (biome.contains("desert") || biome.contains("badlands")) return "desert";
        if (biome.contains("jungle")) return "jungle";
        if (biome.contains("swamp") || biome.contains("mangrove")) return "swamp";
        if (biome.contains("peak") || biome.contains("slope") || biome.contains("hills") || biome.contains("mountain")) return "peaks";
        if (biome.contains("cave") || biome.contains("deep_dark")) return "cave";
        if (biome.contains("dark_forest")) return "dark";
        if (biome.contains("forest") || biome.contains("taiga") || biome.contains("grove")) return "forest";
        return "plains";
    }

    /** Something out of the blue; with another one near, half of the times they talk with each other. */
    private void chat(ServerLevel level, ServerPlayer lead) {
        List<Companion> others = level.getEntitiesOfClass(Companion.class, this.who.getBoundingBox().inflate(9), c -> c != this.who && c.getOwner() == lead && c.awake() && !c.battle.on());
        if (!others.isEmpty() && this.dice().nextInt(4) > 0) {
            if (!BondConfig.CHATTER.get() || QUIET.getOrDefault(lead.getUUID(), 0L) > level.getGameTime()) return;
            QUIET.put(lead.getUUID(), level.getGameTime() + 1500);
            Companion other = others.get(this.dice().nextInt(others.size()));
            if (this.dice().nextInt(4) > 0 && Scenes.play(level, this.who, other, lead)) return;
            int chats = 0;
            while (Said.count("bond.dragon_realms.chat." + chats) > 0) chats++;
            if (chats == 0) return;
            String key = "bond.dragon_realms.chat." + this.dice().nextInt(chats);
            int lines = Said.count(key);
            for (int i = 0; i < lines; i++) {
                Companion says = i % 2 == 0 ? this.who : other, hears = says == other ? this.who : other;
                String line = key + "." + i;
                Shows.after(1 + 64 * i, () -> {
                    if (says.isRemoved() || hears.bond() == null || !Shows.free(says)) return;
                    Said.tell(says, Component.translatable(line, hears.bond().shortName()));
                    says.wits.stare(hears, 50);
                    hears.wits.stare(says, 60);
                });
            }
            return;
        }
        // alone with the player: about what there is around
        if (this.dice().nextInt(5) < 3) for (String scene : Scenes.now(level, this.who, lead)) if (Quips.has("alone." + scene) && this.dice().nextInt(3) > 0) {
            if (Quips.say(this.who, lead, "alone." + scene, 4000)) {
                QUIET.put(lead.getUUID(), level.getGameTime() + 900);
                return;
            }
        }
        List<Trait> traits = new ArrayList<>(this.who.bond().traits());
        Soul soul = this.who.bond();
        if (soul.birth != null && this.dice().nextInt(3) == 0 && this.remark(level, lead, "idle.child", 1800)) return;
        if (!soul.memories.isEmpty() && this.dice().nextInt(3) == 0) {
            String memory = soul.memories.get(this.dice().nextInt(soul.memories.size()));
            if (this.remark(level, lead, "memory." + memory.split(":")[0], 1800)) return;
        }
        if (!traits.isEmpty() && this.dice().nextBoolean() && this.remark(level, lead, "idle." + traits.get(this.dice().nextInt(traits.size())).name().toLowerCase(java.util.Locale.ROOT), 1800)) return;
        this.remark(level, lead, "idle." + this.who.battle.style().name().toLowerCase(java.util.Locale.ROOT), 1800);
    }

    /** The one they were after is no more. */
    void won(LivingEntity gone) {
        Soul soul = this.who.bond();
        if (gone.getMaxHealth() >= 150) soul.mark("slain", gone, gone.getType().getDescriptionId());
        if (gone.getMaxHealth() >= 150) soul.remember("slain:" + net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(gone.getType()));
        ServerPlayer lead = this.who.lead();
        if (lead == null || !(this.who.level() instanceof ServerLevel level)) return;
        if (gone.getMaxHealth() >= 150) this.remark(level, lead, "won.big", 300);
        else if (this.dice().nextInt(9) == 0) this.remark(level, lead, "won", 900);
    }

    // ---- rest

    /** While the player sits, sleeps or watches a fire. @return whether they rest too */
    boolean rest(ServerLevel level, ServerPlayer lead) {
        int t = this.who.tickCount;
        this.still = this.who.stride.pace() < 0.01 ? this.still + 1 : 0;
        if (lead.distanceToSqr(this.who) > 196) {
            this.leisure.stop();
            this.rise();
            return false;
        }
        if (lead.isPassenger() || lead.isSleeping()) this.leisure.stop();
        if (lead.isPassenger()) {
            Entity seat = lead.getVehicle();
            if (seat instanceof AbstractBoat boat && boat.getPassengers().size() < 2 && t % 5 == 0 && boat.distanceToSqr(this.who) < 20) this.who.startRiding(boat);
            // no seat left, or it has put to sea already
            else if (seat instanceof AbstractBoat boat && (t + this.who.slot * 4) % 20 == 0 && (boat.getPassengers().size() >= 2 || boat.distanceToSqr(this.who) > 36)) Skiff.board(level, this.who, boat);
            return false;
        }
        if (lead.isSleeping()) {
            if (this.bed == null && t % 20 == 0) this.bed = this.bed(level, lead);
            if (this.bed != null) {
                if (this.bed.distToCenterSqr(this.who.position()) > 6) {
                    this.who.stride.go(Vec3.atBottomCenterOf(this.bed), Stride.WALK, 1);
                    return true;
                }
                this.who.stride.stop();
                if (!this.who.startSleeping(this.bed)) this.bed = null;
                return true;
            }
            // no bed: somebody has to keep watch
            if (!this.who.stride.idle()) return false;
            this.who.act(Act.GUARD);
            if (t % 80 == 0) this.who.setYRot(this.who.yawTo(this.who.position().add(this.who.position().subtract(lead.position()))));
            return this.who.distanceToSqr(lead) < 25;
        }
        this.bed = null;
        if (this.still > 160) {
            if (this.seat == null && t % 60 == 0) this.seat = this.fire(level, lead);
            if (this.seat != null) {
                this.leisure.stop();
                if (!level.getBlockState(this.seat).is(net.minecraft.tags.BlockTags.CAMPFIRES)) {
                    this.rise();
                    return false;
                }
                double a = this.who.slot * 1.4 + Math.atan2(lead.getZ() - this.seat.getZ() - 0.5, lead.getX() - this.seat.getX() - 0.5) + 1.2;
                Vec3 to = Ground.floor(level, Vec3.atBottomCenterOf(this.seat).add(Math.cos(a) * 2.7, 0, Math.sin(a) * 2.7), 1);
                if (to == null) return false;
                if (to.distanceToSqr(this.who.position()) > 1.2) {
                    this.who.act(Act.IDLE);
                    this.who.stride.go(to, Stride.WALK * 0.7, 0);
                } else {
                    this.who.stride.stop();
                    this.who.turn(Vec3.atCenterOf(this.seat), 12);
                    this.who.act(Act.CROUCH);
                }
                return true;
            }
        }
        this.rise();
        return this.leisure.tick(level, lead, this.still);
    }

    private void rise() {
        if (this.seat == null && this.who.act() != Act.GUARD && this.who.act() != Act.CROUCH) return;
        this.seat = null;
        this.who.act(Act.IDLE);
    }

    @Nullable
    BlockPos fire(ServerLevel level, ServerPlayer lead) {
        for (BlockPos p : BlockPos.betweenClosed(lead.blockPosition().offset(-5, -2, -5), lead.blockPosition().offset(5, 2, 5))) {
            BlockState state = level.getBlockState(p);
            if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)) return p.immutable();
        }
        return null;
    }

    @Nullable
    private BlockPos bed(ServerLevel level, LivingEntity lead) {
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(lead.blockPosition().offset(-8, -3, -8), lead.blockPosition().offset(8, 3, 8))) {
            BlockState state = level.getBlockState(p);
            if (!(state.getBlock() instanceof BedBlock) || state.getValue(BedBlock.PART) != BedPart.HEAD || state.getValue(BedBlock.OCCUPIED)) continue;
            if (best == null || p.distToCenterSqr(this.who.position()) < best.distToCenterSqr(this.who.position())) best = p.immutable();
        }
        return best;
    }

    /** Lies in a bed: until morning, until the player gets up, or until something comes. */
    void sleep(ServerLevel level, @Nullable ServerPlayer lead) {
        boolean up = House.lives(level.getServer(), this.who.bond()) ? !level.isDarkOutside() : lead == null || !lead.isSleeping();
        if (this.who.battle.on() || up && this.who.tickCount % 10 == 0) this.who.stopSleeping();
    }

    /** On the seat behind the player. */
    void ride(ServerLevel level, @Nullable ServerPlayer lead) {
        Entity seat = this.who.getVehicle();
        if (seat == null) return;
        if (Skiff.ours(seat)) {
            Skiff.row(level, this.who, (AbstractBoat) seat, lead);
            return;
        }
        if (lead == null || lead.getVehicle() != seat) this.who.stopRiding();
    }

    // ---- what they are asked for a moment: a hug, a dance, to stand somewhere
    @Nullable
    private Act gesture;
    private int gestures;
    /** how long it is to last, counted from when they stand where they have to; 0 once it does */
    private int lasts;
    @Nullable
    private LivingEntity toward;
    @Nullable
    private Vec3 stand;

    void gesture(Act act, int ticks, LivingEntity to) {
        this.gesture = act;
        this.gestures = this.who.tickCount + ticks + 60;
        this.lasts = ticks;
        this.toward = to;
        this.stand = null;
    }

    /** Stands there and looks at somebody. */
    void attend(Vec3 at, LivingEntity to, int ticks) {
        this.gesture = Act.IDLE;
        this.lasts = 0;
        this.gestures = this.who.tickCount + ticks;
        this.toward = to;
        this.stand = at;
    }

    /** Whatever they were at: they have been called. */
    void drop() {
        this.leisure.stop();
        this.gesture = null;
        this.stand = null;
        this.seat = this.bed = null;
        if (!this.who.isPassenger()) this.who.act(Act.IDLE);
    }

    /** @return whether they are busy with it */
    boolean poses(ServerLevel level) {
        if (Ideas.runs(this.who)) return true;
        if (this.gesture == null) return false;
        if (this.who.tickCount > this.gestures || this.toward == null || this.toward.isRemoved() || this.toward.distanceToSqr(this.who) > 400) {
            this.gesture = null;
            this.stand = null;
            this.who.act(Act.IDLE);
            return false;
        }
        boolean close = this.gesture == Act.HUG || this.gesture == Act.KISS_CHEEK;
        Vec3 to = this.stand;
        if (close) {
            Vec3 way = this.who.position().subtract(this.toward.position()).horizontal();
            // where the other one can see it, if there is room
            Vec3 look = Vec3.directionFromRotation(0, this.toward.getYRot()), front = Ground.floor(level, this.toward.position().add(look), 1);
            if (way.lengthSqr() < 0.01 || way.normalize().dot(look) < 0.6 && front != null && Ground.clear(level, this.toward, front)) way = look;
            to = this.toward.position().add(way.normalize().scale(0.62));
        }
        double far = to == null ? 0 : to.distanceToSqr(this.who.position());
        if (far > (close ? 0.05 : 0.4)) {
            this.who.act(Act.IDLE);
            if (far > 4) this.who.stride.go(to, Stride.WALK, 0);
            else {
                if (!this.who.stride.idle()) this.who.stride.stop();
                this.who.feet.step(to.subtract(this.who.position()), Math.min(Stride.WALK * 0.7, Math.sqrt(far) * 0.5));
            }
        } else {
            if (!this.who.stride.idle()) this.who.stride.stop();
            this.who.act(this.gesture);
            if (this.lasts > 0) this.gestures = this.who.tickCount + this.lasts;
            this.lasts = 0;
        }
        this.who.getLookControl().setLookAt(this.toward, 40, 40);
        this.who.turn(this.toward.position(), 25);
        return true;
    }

    // ---- at home

    /** The day of somebody who lives in the house of a player. */
    void home(ServerLevel level) {
        if (this.day == null) this.day = new House.Day(this.who);
        this.day.tick(level);
    }

    private House.@Nullable Day day;
}
