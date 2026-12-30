package dragondungeons.seal;

import dragondungeons.Content;
import dragondungeons.DragonDungeons;
import dragondungeons.world.Dungeon;
import dragondungeons.world.Dungeon.Task;
import dragondungeons.world.Style;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** The heart of a floor: it closes the doors, calls those who live there, and opens the way when it has been won. */
public class SealBlockEntity extends BlockEntity {
    public enum State {
        SLEEPING, WAKING, FIGHTING, WON
    }

    private record Coming(Vec3 at, String id, @Nullable Elite elite, boolean champion, long time) {
    }

    /** every rank counts as so many floors more */
    private static final int RANK = 8, WARNING = 26, MOST = 14;

    @Nullable
    private Dungeon dungeon;
    private int floor, rank, wave, time, empty;
    private Rotation turn = Rotation.NONE;
    private State state = State.SLEEPING;
    private final Set<UUID> mobs = new HashSet<>();
    private final List<Coming> coming = new ArrayList<>();
    private final Set<UUID> fighters = new HashSet<>();
    @Nullable
    private UUID champion;
    private boolean reinforced, left;
    /** what has been in the wave, to know how much of it is left */
    private int whole;
    @Nullable
    private ServerBossEvent bar;
    /** only counted on clients, for the renderer */
    public int age;

    public SealBlockEntity(BlockPos pos, BlockState state) {
        super(Content.SEAL_ENTITY.get(), pos, state);
    }

    /** where the seal of a floor is */
    public static BlockPos place(Dungeon dungeon, BlockPos centre, int floor) {
        return centre.above(dungeon.height(floor) + 2);
    }

    /** Called while the world is made. */
    public void found(Dungeon dungeon, int floor, Rotation turn) {
        this.dungeon = dungeon;
        this.floor = floor;
        this.turn = turn;
        this.setChanged();
    }

    // ---- what others ask

    @Nullable
    public Dungeon dungeon() {
        return this.dungeon;
    }

    public int floor() {
        return this.floor;
    }

    public int rank() {
        return this.rank;
    }

    public State state() {
        return this.state;
    }

    public boolean won() {
        return this.state == State.WON;
    }

    public Style style() {
        return this.dungeon == null ? Style.TOWER : this.dungeon.style(this.floor);
    }

    private Task task() {
        return this.dungeon.task(this.floor);
    }

    /** how hard it is, in floors */
    public int strength() {
        return this.dungeon.base + this.floor + this.rank * RANK;
    }

    public BlockPos centre() {
        return this.worldPosition.below(this.dungeon.height(this.floor) + 2);
    }

    /** a place of the room; the floor is at height 0 */
    public BlockPos local(int x, int y, int z) {
        return this.worldPosition.below(2).offset(new BlockPos(x, y, z).rotate(this.turn));
    }

    @Nullable
    public SealBlockEntity sibling(int floor) {
        return this.level != null && floor >= 0 && floor < this.dungeon.floors && this.level.getBlockEntity(place(this.dungeon, this.centre(), floor)) instanceof SealBlockEntity seal ? seal : null;
    }

    /** the last floor that has been won, counted from the entrance without a gap; -1 if none */
    public int reached() {
        int i = 0;
        while (i < this.dungeon.floors && this.sibling(i) instanceof SealBlockEntity seal && seal.won()) i++;
        return i - 1;
    }

    public boolean inside(Vec3 at, double margin) {
        Vec3 c = Vec3.atBottomCenterOf(this.worldPosition.below(1));
        return at.y > c.y - 0.6 && at.y < c.y + 8 && this.dungeon.far(at.x - c.x, at.z - c.z) <= this.dungeon.room + 0.5 - margin;
    }

    private List<ServerPlayer> players(ServerLevel level, double margin) {
        return level.getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && this.inside(p.position(), margin));
    }

    public MutableComponent title() {
        return Component.translatable("dungeon.dragon_dungeons.floor", this.floor + 1, Component.translatable("style.dragon_dungeons." + this.style().id()));
    }

    // ---- time

    @Override
    public void onLoad() {
        super.onLoad();
        Seals.add(this);
    }

    @Override
    public void setRemoved() {
        Seals.remove(this);
        if (this.bar != null) this.bar.removeAllPlayers();
        super.setRemoved();
    }

    public void tick() {
        this.age++;
        if (!(this.level instanceof ServerLevel level) || this.dungeon == null) return;
        if (this.left) {   // the world closed in the middle of a fight
            this.left = false;
            this.giveUp(level);
        }
        switch (this.state) {
            case SLEEPING -> {
                if (level.getGameTime() % 10 != 0) return;
                List<ServerPlayer> players = this.players(level, 1.6);
                if (players.isEmpty()) return;
                if (this.task() == Task.REST) this.win(level);
                else if (level.getDifficulty() != Difficulty.PEACEFUL) this.wake(level, players);
            }
            case WAKING -> {
                if (++this.time < 50) return;
                this.time = 0;
                this.wave = 1;
                this.become(State.FIGHTING);
                this.begin(level);
            }
            case FIGHTING -> this.fight(level);
            case WON -> {
                if (this.task() == Task.REST && level.getGameTime() % 40 == 0) for (ServerPlayer p : this.players(level, 0)) {
                    p.heal(1);
                    p.getFoodData().eat(1, 0.2F);
                    if (level.getGameTime() % 120 == 0) p.removeEffect(MobEffects.POISON);
                }
            }
        }
    }

    private void become(State state) {
        this.state = state;
        this.sync();
    }

    private void wake(ServerLevel level, List<ServerPlayer> players) {
        this.time = 0;
        this.empty = 0;
        this.reinforced = false;
        this.champion = null;
        this.fighters.clear();
        this.gate(false, true);
        this.become(State.WAKING);
        Component task = Component.translatable("task.dragon_dungeons." + this.task().id());
        for (ServerPlayer p : players) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 46, 14));
            p.connection.send(new ClientboundSetSubtitleTextPacket(this.rank == 0 ? task : Component.translatable("dungeon.dragon_dungeons.ranked", task, this.rank + 1)));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("dungeon.dragon_dungeons.number", this.floor + 1).withColor(this.style().color)));
        }
        this.sound(level, SoundEvents.TRIAL_SPAWNER_OMINOUS_ACTIVATE, 2, 0.7F);
        Payloads.fx(level, FxKind.CHARGE, this.style().theme, Vec3.atCenterOf(this.worldPosition), 3, 48);
    }

    private void begin(ServerLevel level) {
        Task task = this.task();
        if (task == Task.CRYSTALS) for (BlockPos at : this.crystals()) {
            level.setBlock(at, Content.CRYSTAL.get().defaultBlockState(), Block.UPDATE_ALL);
            Payloads.fx(level, FxKind.PILLAR, this.style().theme, Vec3.atBottomCenterOf(at), 1, 20);
        }
        this.bar = new ServerBossEvent(Mth.createInsecureUUID(level.getRandom()), this.title(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        this.send(level, task == Task.CHAMPION);
    }

    public List<BlockPos> crystals() {
        return List.of(this.local(6, 2, 6), this.local(-6, 2, 6), this.local(6, 2, -6), this.local(-6, 2, -6));
    }

    private int waves() {
        return Math.min(5, 2 + this.floor / 5);
    }

    private int siege() {
        return 20 * (40 + Math.min(40, this.floor * 2));
    }

    private void fight(ServerLevel level) {
        List<ServerPlayer> players = this.players(level, 0);
        if (players.isEmpty()) {
            if (++this.empty > 80) this.giveUp(level);
        } else this.empty = 0;
        this.time++;
        players.forEach(p -> this.fighters.add(p.getUUID()));
        long now = level.getGameTime();
        for (Iterator<Coming> i = this.coming.iterator(); i.hasNext(); ) {
            Coming c = i.next();
            if (c.time > now) continue;
            i.remove();
            this.arrive(level, c, players);
        }
        if (now % 5 != 0 || this.state != State.FIGHTING) return;
        this.count(level, players);
        this.showBar(level, players);
        int alive = this.mobs.size() + this.coming.size();
        switch (this.task()) {
            case WAVES -> {
                if (alive > 0) return;
                if (this.wave >= this.waves()) this.win(level);
                else {
                    this.wave++;
                    this.sound(level, SoundEvents.TRIAL_SPAWNER_ABOUT_TO_SPAWN_ITEM, 2, 0.8F);
                    this.send(level, false);
                }
            }
            case SIEGE -> {
                if (this.time >= this.siege()) {
                    this.vanish(level);
                    this.win(level);
                } else if (this.time % 100 == 0 && alive < 5 + Math.min(6, this.strength() / 4) || alive == 0) this.send(level, false);
            }
            case CRYSTALS -> {
                if (this.crystals().stream().noneMatch(p -> level.getBlockState(p).is(Content.CRYSTAL.get()))) {
                    this.vanish(level);
                    this.win(level);
                } else if (this.time % 140 == 0 && alive < 8 || alive == 0 && this.time % 40 == 0) this.send(level, false);
            }
            case CHAMPION -> {
                Entity boss = this.champion == null ? null : level.getEntity(this.champion);
                if (boss instanceof LivingEntity b && b.isAlive() && b.getHealth() < b.getMaxHealth() / 2 && !this.reinforced) {
                    this.reinforced = true;
                    this.sound(level, SoundEvents.RAID_HORN.value(), 8, 0.7F);
                    this.send(level, false);
                }
                if (alive == 0) this.win(level);
            }
            default -> {
            }
        }
    }

    /** Forgets the dead, takes in what the others have called, and brings back who left the room. */
    private void count(ServerLevel level, List<ServerPlayer> players) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(this.worldPosition).inflate(this.dungeon.room + 1, 7, this.dungeon.room + 1), m -> m instanceof Enemy && m.isAlive() && this.inside(m.position(), 0)))
            if (this.mobs.add(mob.getUUID())) {
                mob.addTag(Seals.MOB);
                this.whole++;
            }
        this.mobs.removeIf(id -> {
            Entity e = level.getEntity(id);
            if (e == null || !e.isAlive()) return true;
            if (!this.inside(e.position(), -0.6)) {
                Vec3 back = this.spot(level, 3, 7);
                e.teleportTo(back.x, back.y, back.z);
            }
            if (e instanceof Mob mob && mob.getTarget() == null && !players.isEmpty()) mob.setTarget(players.stream().min(Comparator.comparingDouble(mob::distanceToSqr)).get());
            return false;
        });
    }

    private void showBar(ServerLevel level, List<ServerPlayer> players) {
        if (this.bar == null) return;
        Task task = this.task();
        MutableComponent name = this.title().append(" · ");
        float progress;
        if (task == Task.WAVES) {
            name.append(Component.translatable("bar.dragon_dungeons.wave", this.wave, this.waves()));
            progress = (this.mobs.size() + this.coming.size()) / (float) Math.max(1, this.whole);
        } else if (task == Task.SIEGE) {
            int left = Math.max(0, this.siege() - this.time) / 20;
            name.append(Component.translatable("bar.dragon_dungeons.siege", left));
            progress = 1 - this.time / (float) this.siege();
        } else if (task == Task.CRYSTALS) {
            int left = (int) this.crystals().stream().filter(p -> level.getBlockState(p).is(Content.CRYSTAL.get())).count();
            name.append(Component.translatable("bar.dragon_dungeons.crystals", left));
            progress = left / 4F;
        } else {
            Entity boss = this.champion == null ? null : level.getEntity(this.champion);
            name.append(boss == null ? Component.translatable("bar.dragon_dungeons.rest", this.mobs.size()) : boss.getDisplayName());
            progress = boss instanceof LivingEntity b ? b.getHealth() / b.getMaxHealth() : this.mobs.isEmpty() ? 0 : 0.01F;
        }
        this.bar.setName(name);
        this.bar.setProgress(Math.clamp(progress, 0F, 1F));
        for (ServerPlayer p : List.copyOf(this.bar.getPlayers())) if (!players.contains(p)) this.bar.removePlayer(p);
        players.forEach(this.bar::addPlayer);
    }

    // ---- those who live here

    /** A new wave: as many as its strength pays for. */
    private void send(ServerLevel level, boolean champion) {
        int players = Math.max(1, this.players(level, 0).size()), strength = this.strength();
        float purse = 7 + strength * 1.6F + (players - 1) * 7;
        if (this.task() == Task.SIEGE || this.task() == Task.CRYSTALS) purse *= 0.55F;
        if (champion) purse *= 0.5F;
        List<Style.Dweller> able = this.style().dwellers.stream().filter(d -> d.from() <= strength && BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse(d.id()))).toList();
        if (able.isEmpty()) able = List.of(new Style.Dweller("minecraft:zombie", 1, 0, 2));
        var dice = level.getRandom();
        long when = level.getGameTime() + WARNING;
        if (champion) {
            Style.Dweller best = able.stream().max(Comparator.comparingInt(Style.Dweller::cost)).get();
            this.announce(level, new Coming(this.spot(level, 4, 6), best.id(), Elite.any(dice), true, when + 12));
        }
        int sent = 0;
        while (purse > 0 && this.mobs.size() + this.coming.size() < MOST + players * 2 && sent < 12) {
            int total = able.stream().mapToInt(Style.Dweller::weight).sum(), n = dice.nextInt(total);
            Style.Dweller next = able.getFirst();
            for (Style.Dweller d : able) if ((n -= d.weight()) < 0) {
                next = d;
                break;
            }
            if (next.cost() > purse + 3 && sent > 0) break;
            boolean elite = dice.nextFloat() < 0.03F + strength * 0.012F;
            purse -= next.cost() * (elite ? 1.8F : 1);
            this.announce(level, new Coming(this.spot(level, 4, this.dungeon.room - 1.5), next.id(), elite ? Elite.any(dice) : null, false, when + sent * 4L));
            sent++;
        }
        this.whole = this.mobs.size() + this.coming.size();
    }

    private void announce(ServerLevel level, Coming c) {
        this.coming.add(c);
        Payloads.fx(level, FxKind.TELL_CIRCLE, this.style().theme, c.at, c.champion ? 2.2F : 1.1F, (int) (c.time - level.getGameTime()));
    }

    /** a free place of the floor, not in front of somebody's nose */
    private Vec3 spot(ServerLevel level, double from, double to) {
        BlockPos floor = this.worldPosition.below(2);
        Vec3 best = Vec3.atBottomCenterOf(floor.offset(3, 1, 3));
        for (int i = 0; i < 40; i++) {
            double a = level.getRandom().nextDouble() * Math.PI * 2, r = Math.sqrt(Mth.lerp(level.getRandom().nextDouble(), from * from, to * to));
            BlockPos at = floor.offset(Mth.floor(Math.cos(a) * r + 0.5), 1, Mth.floor(Math.sin(a) * r + 0.5));
            Vec3 v = Vec3.atBottomCenterOf(at);
            if (!level.noCollision(new AABB(v, v).inflate(0.7, 0, 0.7).expandTowards(0, 2.2, 0).move(0, 0.02, 0)) || !level.getBlockState(at.below()).isSolid()) continue;
            best = v;
            if (level.getNearestPlayer(v.x, v.y, v.z, 3.5, false) == null) return v;
        }
        return best;
    }

    private void arrive(ServerLevel level, Coming c, List<ServerPlayer> players) {
        Entity made = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(c.id)).create(level, EntitySpawnReason.TRIAL_SPAWNER);
        if (!(made instanceof Mob mob)) return;
        mob.snapTo(c.at.x, c.at.y, c.at.z, level.getRandom().nextInt(4) * 90, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.TRIAL_SPAWNER, null);
        mob.addTag(Seals.MOB);
        mob.setPersistenceRequired();
        int s = this.strength();
        Elite.modify(mob, Attributes.MAX_HEALTH, "floor", 0.10 * s);
        Elite.modify(mob, Attributes.ATTACK_DAMAGE, "floor", 0.055 * s);
        if (c.champion) {
            Elite.modify(mob, Attributes.MAX_HEALTH, "champion", 3 + 0.8 * (Math.max(1, players.size()) - 1));
            Elite.modify(mob, Attributes.ATTACK_DAMAGE, "champion", 0.25);
            Elite.modify(mob, Attributes.SCALE, "champion", 0.45);
        }
        if (c.elite != null) c.elite.make(mob, c.champion);
        mob.setHealth(mob.getMaxHealth());
        level.addFreshEntityWithPassengers(mob);
        this.mobs.add(mob.getUUID());
        if (c.champion) this.champion = mob.getUUID();
        if (!players.isEmpty()) mob.setTarget(players.get(level.getRandom().nextInt(players.size())));
        Payloads.fx(level, c.champion ? FxKind.STRIKE : FxKind.IMPACT, this.style().theme, c.at, c.champion ? 3 : 1.3F, 16);
        level.playSound(null, mob.blockPosition(), SoundEvents.TRIAL_SPAWNER_SPAWN_MOB, SoundSource.HOSTILE, 1, 0.9F);
    }

    private void vanish(ServerLevel level) {
        this.coming.clear();
        for (UUID id : this.mobs) if (level.getEntity(id) instanceof Mob mob) {
            Payloads.fx(level, FxKind.IMPACT, this.style().theme, mob.position().add(0, mob.getBbHeight() / 2, 0), 1.4F, 16);
            mob.discard();
        }
        this.mobs.clear();
    }

    // ---- the end

    private void close() {
        if (this.bar != null) this.bar.removeAllPlayers();
        this.bar = null;
        this.time = 0;
        for (BlockPos at : this.crystals()) if (this.level.getBlockState(at).is(Content.CRYSTAL.get())) this.level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    /** Nobody is left to fight: all as it was. */
    private void giveUp(ServerLevel level) {
        this.vanish(level);
        this.close();
        this.gate(false, false);
        this.become(State.SLEEPING);
    }

    public void win(ServerLevel level) {
        this.vanish(level);
        this.close();
        this.gate(false, false);
        this.gate(true, false);
        this.become(State.WON);
        if (this.task() == Task.REST) {
            this.sound(level, SoundEvents.AMETHYST_BLOCK_CHIME, 2, 0.8F);
            for (ServerPlayer p : this.players(level, 0)) p.sendOverlayMessage(Component.translatable("message.dragon_dungeons.rest"));
            return;
        }
        BlockPos chest = this.local(5, 1, 0);
        level.setBlock(chest, Content.CHEST.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, this.turn.rotate(net.minecraft.core.Direction.WEST)), Block.UPDATE_ALL);
        if (level.getBlockEntity(chest) instanceof RewardBlockEntity reward) reward.fill(this);
        Vec3 at = Vec3.atBottomCenterOf(chest);
        Payloads.fx(level, FxKind.PILLAR, olympus.Theme.GOLD, at, 1.6F, 30);
        Payloads.fx(level, FxKind.SHOCKWAVE, this.style().theme, Vec3.atBottomCenterOf(this.worldPosition.below()), this.dungeon.room, 22);
        ExperienceOrb.award(level, at.add(0, 1, 0), 20 + this.strength() * 8);
        boolean last = this.floor == this.dungeon.floors - 1;
        this.sound(level, net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.parse("dragon_heroes:ui." + (last ? "conquest" : "room"))), 2, 1);
        for (ServerPlayer p : this.players(level, 0)) {
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
            p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 40, 15));
            p.connection.send(new ClientboundSetSubtitleTextPacket(last ? Component.translatable("structure.dragon_dungeons." + this.dungeon.getSerializedName()) : Component.translatable("message.dragon_dungeons.won.sub")));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(last ? "message.dragon_dungeons.conquered" : "message.dragon_dungeons.won").withColor(0xFFD060)));
            if (last) {
                this.praise(level, p, this.dungeon.getSerializedName());
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new DungeonClearedEvent(p, this.dungeon.getSerializedName(), this.rank));
            }
            if (last && this.rank >= 2) this.praise(level, p, "rank_three");
            if (this.floor >= 9) this.praise(level, p, "tenth_floor");
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new SealBrokenEvent(p, this.dungeon.getSerializedName(), this.floor, this.strength()));
            this.praise(level, p, "root");
        }
    }

    private void praise(ServerLevel level, ServerPlayer player, String name) {
        var advancement = level.getServer().getAdvancements().get(DragonDungeons.id(name));
        if (advancement != null) for (String c : player.getAdvancements().getOrStartProgress(advancement).getRemainingCriteria()) player.getAdvancements().award(advancement, c);
    }

    /** The whole dungeon again, one rank harder. @return whether it could be done */
    public boolean ascend(ServerLevel level) {
        if (this.dungeon == null || this.reached() != this.dungeon.floors - 1) return false;
        int next = Math.min(9, this.rank + 1);
        for (int i = 0; i < this.dungeon.floors; i++) if (this.sibling(i) instanceof SealBlockEntity seal) seal.again(next);
        this.sound(level, SoundEvents.END_PORTAL_SPAWN, 2, 0.8F);
        return true;
    }

    public void again(int rank) {
        this.rank = rank;
        BlockPos chest = this.local(5, 1, 0);
        if (this.level.getBlockState(chest).is(Content.CHEST.get())) this.level.setBlock(chest, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        if (this.floor < this.dungeon.floors - 1) this.gate(true, true);
        this.become(State.SLEEPING);
    }

    /** @param out the door that leads on, or else the one of the entrance */
    private void gate(boolean out, boolean shut) {
        if (out && this.floor == this.dungeon.floors - 1) return;
        BlockState barrier = Content.BARRIER.get().defaultBlockState();
        for (BlockPos at : this.dungeon.gate(this.floor, out)) {
            BlockPos pos = this.local(at.getX(), at.getY(), at.getZ());
            if (shut ? this.level.getBlockState(pos).canBeReplaced() : this.level.getBlockState(pos).is(barrier.getBlock())) this.level.setBlock(pos, shut ? barrier : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockPos middle = this.local(Dungeon.side(this.floor) * (out ? 3 : -3), 2, (out ? -1 : 1) * (this.dungeon.room + 1));
        this.level.playSound(null, middle, shut ? SoundEvents.VAULT_CLOSE_SHUTTER : SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 2, 0.6F);
    }

    /** inside the room, before one of its doors */
    public Vec3 door(boolean out) {
        return Vec3.atBottomCenterOf(this.local(Dungeon.side(this.floor) * (out ? 3 : -3), 1, (out ? -1 : 1) * (this.dungeon.room - 1)));
    }

    /** in front of the building */
    public Vec3 outside() {
        BlockPos c = this.centre(), local = new BlockPos(-Dungeon.side(0) * 3, 1, this.dungeon.outer() - 2);
        return Vec3.atBottomCenterOf(c.offset(local.rotate(this.turn)));
    }

    private void sound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
    }

    // ---- kept and sent

    private void sync() {
        this.setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.dungeon = input.read("dungeon", Dungeon.CODEC).orElse(null);
        this.floor = input.getIntOr("floor", 0);
        this.rank = input.getIntOr("rank", 0);
        this.turn = Rotation.values()[Math.floorMod(input.getIntOr("turn", 0), 4)];
        this.state = State.values()[Math.floorMod(input.getIntOr("state", 0), 4)];
        this.left = this.state == State.WAKING || this.state == State.FIGHTING;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("dungeon", Dungeon.CODEC, this.dungeon);
        output.putInt("floor", this.floor);
        output.putInt("rank", this.rank);
        output.putInt("turn", this.turn.ordinal());
        output.putInt("state", this.state.ordinal());
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
