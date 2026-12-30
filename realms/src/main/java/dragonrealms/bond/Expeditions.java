package dragonrealms.bond;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.people.Act;
import dragonrealms.people.Folks;
import dragonrealms.people.Said;
import dragonrealms.saga.Boon;
import dragonrealms.saga.Outfit;
import dragonrealms.saga.Saga;
import dragonrealms.saga.Sagas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Those who go with a player are sent out for something: they say goodbye, walk off, and while the clock of the world goes on they are nowhere but in this list. Afterwards they come back
 * with it. Nothing in the world is changed by it, no land and no chest of anybody: what they bring is what lies far away.
 */
public final class Expeditions extends SavedData {
    private static final int SECOND = 20, MINUTE = 1200;
    /** until the ways nearby have half recovered, in ticks */
    private static final double HALF = 40 * MINUTE;
    /** ticks that they walk before they are gone in any case, and that somebody needs who is called back */
    private static final int GOES = 500, COMES = 30 * SECOND;

    /** @param much how far the places nearby are picked clean, and when that was written down */
    private record Tired(String what, float much, long at) {
        static final Codec<Tired> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("what").forGetter(Tired::what), Codec.FLOAT.fieldOf("much").forGetter(Tired::much), Codec.LONG.fieldOf("at").forGetter(Tired::at)).apply(i, Tired::new));
    }

    private static final Codec<Expeditions> CODEC = RecordCodecBuilder.create(i -> i.group(Tired.CODEC.listOf().optionalFieldOf("tired", List.of()).forGetter(e -> List.copyOf(e.tired.values())), Codec.STRING.listOf().optionalFieldOf("seen", List.of()).forGetter(e -> List.copyOf(e.seen))).apply(i, Expeditions::new));
    private static final SavedDataType<Expeditions> TYPE = new SavedDataType<>(DragonRealms.id("expeditions"), Expeditions::new, CODEC, null);

    private final Map<String, Tired> tired = new HashMap<>();
    /** other worlds where somebody who plays here has been */
    private final Set<String> seen = new HashSet<>();

    private Expeditions() {
    }

    private Expeditions(List<Tired> tired, List<String> seen) {
        for (Tired t : tired) this.tired.put(t.what, t);
        this.seen.addAll(seen);
    }

    public static Expeditions of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    // ---- what is known of the world

    static final ResourceKey<Level> AETHER = ResourceKey.create(Registries.DIMENSION, Identifier.parse("dragon_aether:aether"));

    /** A player is there now: from then on it can be asked for. */
    static void visits(ServerPlayer player) {
        ResourceKey<Level> here = player.level().dimension();
        if (here != Level.NETHER && !here.equals(AETHER)) return;
        Expeditions all = of(player.level().getServer());
        if (all.seen.add(here.identifier().toString())) all.setDirty();
    }

    /** Whether anybody who plays here has been there; in the worlds of before their own list of deeds knows it. */
    private static boolean open(ServerPlayer player, ResourceKey<Level> where, String deed) {
        MinecraftServer server = player.level().getServer();
        Expeditions all = of(server);
        if (all.seen.contains(where.identifier().toString())) return true;
        var holder = server.getAdvancements().get(Identifier.parse(deed));
        if (holder == null || !player.getAdvancements().getOrStartProgress(holder).isDone()) return false;
        all.seen.add(where.identifier().toString());
        all.setDirty();
        return true;
    }

    static boolean open(ServerPlayer player, Harvest.Group group) {
        return switch (group) {
            case NETHER -> open(player, Level.NETHER, "minecraft:story/enter_the_nether");
            case AETHER -> open(player, AETHER, "dragon_aether:root");
            default -> true;
        };
    }

    float tired(String what, long now) {
        Tired t = this.tired.get(what);
        if (t == null) return 0;
        float left = (float) (t.much * Math.pow(0.5, Math.max(0, now - t.at) / HALF));
        return left < 0.02F ? 0 : left;
    }

    private void tire(Harvest.Good good, int much, long now) {
        this.tired.put(good.id(), new Tired(good.id(), this.tired(good.id(), now) + much / (float) good.vein(), now));
        this.tired.values().removeIf(t -> this.tired(t.what, now) <= 0);
        this.setDirty();
    }

    // ---- who

    /** Why somebody cannot go now, or null if they can. The words are in {@code trip.dragon_realms.not.*} */
    @Nullable
    static String why(ServerPlayer player, Soul soul) {
        if (soul.life != Soul.Life.BAND || !player.getUUID().equals(soul.owner)) return "yours";
        if (soul.away()) return "away";
        if (soul.hurt > 0 || soul.down > 0) return "hurt";
        if (!soul.outing.isEmpty()) return "walk";
        if (!soul.grown() || !soul.guise.age().equals(dragonrealms.people.Age.ADULT)) return "young";
        if (Family.expects(soul, player.level().getServer())) return "baby";
        if (!(soul.body instanceof Companion body) || body.isRemoved() || body.level() != player.level() || body.distanceToSqr(player) > 64 * 64) return "far";
        if (body.drive != null) return "busy";
        return body.battle.on() ? "fight" : null;
    }

    static Harvest.Worker worker(MinecraftServer server, Soul soul, Harvest.Good good) {
        Saga saga = Sagas.of(server, soul);
        int armour = 0;
        for (int i = Soul.HEAD; i <= Soul.FEET; i++) if (!soul.gear.getItem(i).isEmpty()) armour += 2 + Math.round(Outfit.worth(soul.gear.getItem(i)) * 0.6F);
        float knack = switch (good.craft()) {
            case MINING -> saga.boon(Boon.MINE) * 0.5F + saga.boon(Boon.YIELD) * 0.5F;
            case WOOD -> saga.boon(Boon.CHOP) * 0.5F;
            default -> saga.boon(Boon.YIELD) * 0.5F;
        };
        return new Harvest.Worker(soul.id, saga.level(), saga.skill(good.craft()), knack, tool(soul, good.tool()), armour);
    }

    /** The best that they have for it. */
    static ItemStack best(Soul soul, Harvest.Tool tool) {
        ItemStack best = ItemStack.EMPTY;
        float most = -1;
        for (int i = -2; i < soul.pack.getContainerSize(); i++) {
            ItemStack stack = i == -2 ? soul.gear.getItem(Soul.WEAPON) : i == -1 ? soul.gear.getItem(Soul.BOW) : soul.pack.getItem(i);
            boolean good = switch (tool) {
                case NONE -> false;
                case AXE -> stack.is(ItemTags.AXES);
                case PICKAXE -> stack.is(ItemTags.PICKAXES);
                case SHOVEL -> stack.is(ItemTags.SHOVELS);
                case HOE -> stack.is(ItemTags.HOES);
                case BLADE -> !stack.isEmpty() && (Arms.shoots(stack) || Arms.damage(stack) >= 3);
                case ROD -> stack.is(Items.FISHING_ROD);
            };
            if (stack.isEmpty() || !good || stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() <= 4) continue;
            float worth = Outfit.worth(stack);
            if (worth <= most) continue;
            most = worth;
            best = stack;
        }
        return best;
    }

    /** From 0 for bare hands to 6. Whoever lives from it has something of their own, and a rod is a rod. */
    private static int tool(Soul soul, Harvest.Tool tool) {
        ItemStack best = best(soul, tool);
        int own = switch (soul.guise.job()) {
            case MINER, SMITH -> tool == Harvest.Tool.PICKAXE ? 3 : 0;
            case FARMER -> tool == Harvest.Tool.HOE || tool == Harvest.Tool.SHOVEL ? 3 : 0;
            case HUNTER -> tool == Harvest.Tool.BLADE ? 3 : 0;
            default -> 0;
        };
        // for the land one needs hands more than anything else
        if (tool == Harvest.Tool.HOE || tool == Harvest.Tool.ROD) own = Math.max(own, 2);
        if (best.isEmpty()) return own;
        if (tool == Harvest.Tool.ROD) return 4;
        float worth = Outfit.worth(best);
        return Math.max(own, worth >= 5 ? 6 : worth >= 4 ? 4 : worth >= 2 ? 3 : worth >= 1 ? 2 : 1);
    }

    private static boolean food(ItemStack stack) {
        return stack.has(DataComponents.FOOD) && !Chores.awful(stack);
    }

    private static int food(Soul soul) {
        int n = 0;
        for (int i = 0; i < soul.pack.getContainerSize(); i++) if (food(soul.pack.getItem(i))) n += soul.pack.getItem(i).getCount();
        return n;
    }

    // ---- off they go

    /** What came of asking. @param why null if they are on their way */
    record Answer(@Nullable String why, int minutes) {
    }

    /** Sends some of them out for something. All that the screen has said is worked out again here. */
    static Answer send(ServerPlayer player, String what, int much, List<Long> who, boolean home) {
        Harvest.Good good = Harvest.of(what);
        if (good == null || !Harvest.allows(good, much) || !open(player, good.group())) return new Answer("what", 0);
        MinecraftServer server = player.level().getServer();
        Bonds bonds = Bonds.of(player);
        List<Soul> all = new ArrayList<>();
        for (long id : new java.util.LinkedHashSet<>(who)) {
            Soul soul = bonds.soul(id);
            if (soul == null) continue;
            String not = why(player, soul);
            if (not != null) return new Answer(not, 0);
            all.add(soul);
        }
        if (all.isEmpty()) return new Answer("nobody", 0);
        long now = now(server);
        List<Harvest.Worker> workers = all.stream().map(s -> worker(server, s, good)).toList();
        Expeditions book = of(server);
        float tired = book.tired(good.id(), now);
        double most = Harvest.minutes(good, much, workers, tired, false);
        boolean fed = all.stream().allMatch(s -> food(s) >= Harvest.food(most));
        double minutes = Harvest.minutes(good, much, workers, tired, fed);
        if (minutes > Harvest.MOST) return new Answer("long", 0);
        float risk = Harvest.risk(good, workers);
        long back = now + Math.round(minutes * MINUTE);
        List<Long> with = all.stream().map(s -> s.id).toList();
        int left = much;
        double speed = Harvest.speed(good, workers), sum = workers.stream().mapToDouble(w -> Harvest.speed(good, w)).sum();
        for (int i = 0; i < all.size(); i++) {
            Soul soul = all.get(i);
            int share = i == all.size() - 1 ? left : Math.min(left, (int) Math.round(much * Harvest.speed(good, workers.get(i)) / sum));
            left -= share;
            soul.trip = new Trip(good.id(), share, now, back, with, player.getRandom().nextFloat(), risk, home && soul.house != null, false);
            eats(soul, Harvest.food(minutes));
            wears(soul, good, share);
            if (soul.body instanceof Companion body) leaves(body);
        }
        book.tire(good, much, now);
        bonds.setDirty();
        if (all.getFirst().body instanceof Companion body) Said.tell(body, Said.pick("trip.dragon_realms.bye" + (all.size() > 1 ? ".many" : ""), body.getRandom()));
        return new Answer(null, (int) Math.ceil(minutes));
    }

    static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    private static void eats(Soul soul, int much) {
        for (int i = 0; i < soul.pack.getContainerSize() && much > 0; i++) {
            ItemStack stack = soul.pack.getItem(i);
            if (!food(stack)) continue;
            int n = Math.min(much, stack.getCount());
            stack.shrink(n);
            if (stack.isEmpty()) soul.pack.setItem(i, ItemStack.EMPTY);
            much -= n;
        }
    }

    /** The tool gets older, but it comes back whole. */
    private static void wears(Soul soul, Harvest.Good good, int share) {
        ItemStack tool = best(soul, good.tool());
        if (tool.isEmpty() || !tool.isDamageableItem()) return;
        int much = good.precious() ? share * 12 : good.group() == Harvest.Group.GAME ? share : Math.max(1, share * 3 / 4);
        tool.setDamageValue(Math.min(tool.getMaxDamage() - 5, tool.getDamageValue() + Math.min(much, tool.getMaxDamage() / 3)));
    }

    private static void leaves(Companion body) {
        body.wits.leisure.stop();
        body.battle.order(null);
        body.battle.stop();
        body.chores.stop();
        if (body.isSleeping()) body.stopSleeping();
        body.stopRiding();
        body.stride.stop();
        body.act(Act.WAVE);
    }

    // ---- on foot, until nobody looks

    /** Every tick for a body whose soul is away already. @return whether it is still here */
    static void walks(ServerLevel level, Companion body) {
        Soul soul = body.bond();
        Trip trip = soul.trip;
        long since = now(level.getServer()) - trip.left();
        ServerPlayer lead = body.lead();
        if (since < 30) {
            if (lead != null) body.turn(lead.position(), 20);
            return;
        }
        if (body.act() == Act.WAVE) body.act(Act.IDLE);
        double far = lead == null ? 100 : Math.sqrt(body.distanceToSqr(lead));
        if (since > 60 && since % 5 == 0 && far > 9 && Folks.unseen(level, body.position()) || far > 44 || since > GOES) {
            gone(level, body, since > GOES && far < 24);
            return;
        }
        if (lead == null) return;
        if (body.stride.idle() || since % 60 == 0) {
            // to where the back of the player is, or any way that leads off
            Vec3 best = null;
            double most = -1;
            for (int i = 0; i < 12; i++) {
                Vec3 dir = Vec3.directionFromRotation(0, lead.getYRot() + 180 + (i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * 30);
                Vec3 to = Ground.floor(level, body.position().add(dir.scale(14)), 5);
                if (to == null) continue;
                double worth = Math.sqrt(to.distanceToSqr(lead.position())) + (Folks.unseen(level, to) ? 8 : 0) - i * 0.4;
                if (worth <= most) continue;
                most = worth;
                best = to;
            }
            if (best != null) body.stride.go(best, Stride.WALK * 1.35, 1);
        }
        body.stride.tick(level);
    }

    private static void gone(ServerLevel level, Companion body, boolean seen) {
        Soul soul = body.bond();
        soul.look();
        soul.trip = soul.trip.outOfSight();
        // there was no other way: at least it does not look as if they had fallen into a hole
        if (seen) level.sendParticles(ParticleTypes.POOF, body.getX(), body.getY(0.5), body.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
        body.discard();
        Bonds.of(level.getServer()).setDirty();
    }

    // ---- while they are away

    /** Twice a second for every player who is here. */
    static void tick(ServerPlayer player) {
        if (player.tickCount % 40 < 10) visits(player);
        MinecraftServer server = player.level().getServer();
        long now = now(server);
        List<Soul> back = new ArrayList<>();
        for (Soul soul : Bonds.of(player).all(player.getUUID())) {
            if (soul.trip != null && now < soul.trip.left()) soul.trip = soul.trip.since(now);
            if (soul.trip == null || now < soul.trip.back()) continue;
            if (soul.body != null && !soul.body.entity().isRemoved()) continue;
            back.add(soul);
        }
        if (back.isEmpty()) return;
        // those who can be put down only where the player stands with both feet wait for that
        boolean ready = player.isAlive() && !player.isSpectator() && !player.isChangingDimension() && dragonrealms.date.Dates.in(player) == null && (player.onGround() || player.isInWater()) && !player.isFallFlying();
        Map<String, List<Soul>> groups = new LinkedHashMap<>();
        for (Soul soul : back) {
            if (ready) groups.computeIfAbsent(soul.trip.what() + soul.trip.left(), _ -> new ArrayList<>()).add(soul);
        }
        for (List<Soul> group : groups.values()) returns(player, group);
    }

    /** Every ten seconds, whoever plays: those of a player who is not here take it home if they have one, and wait otherwise. */
    static void tick(MinecraftServer server) {
        long now = now(server);
        for (Soul soul : List.copyOf(Bonds.of(server).souls())) {
            if (soul.trip == null || soul.house == null || now < soul.trip.back() + 10 * SECOND || soul.owner == null || server.getPlayerList().getPlayer(soul.owner) != null) continue;
            Harvest.Good good = Harvest.of(soul.trip.what());
            ItemStack got = outcome(server, soul);
            soul.order = Soul.Order.FOLLOW;
            soul.post = null;
            if (!got.isEmpty() && good != null) {
                int much = got.getCount();
                stow(soul, got);
                soul.note = good.id() + " " + much + " " + store(server, soul);
            }
            Bonds.of(server).setDirty();
        }
    }

    /** What they have put into their house while the player was not here: told as soon as they see each other. */
    static void tells(Companion body) {
        Soul soul = body.bond();
        if (soul == null || soul.note.isEmpty()) return;
        String[] note = soul.note.split(" ");
        soul.note = "";
        Harvest.Good good = note.length < 3 ? null : Harvest.of(note[0]);
        if (good == null) return;
        int much = Integer.parseInt(note[1]), put = Integer.parseInt(note[2]);
        Said.tell(body, text(put >= much ? "home" : put > 0 ? "home.some" : "home.none", much, new ItemStack(good.item()).getHoverName()));
    }

    /** What the way has made of it: draws nothing any more, that was done when they left. @return what they bring */
    private static ItemStack outcome(MinecraftServer server, Soul soul) {
        Trip trip = soul.trip;
        Harvest.Good good = Harvest.of(trip.what());
        soul.trip = null;
        soul.at = null;
        if (good == null) return ItemStack.EMPTY;
        int much = trip.much();
        if (trip.unlucky()) {
            // the closer it was the worse
            float bad = 1 - trip.luck() / Math.max(0.01F, trip.risk());
            much = Math.max(much > 0 ? 1 : 0, Math.round(much * (0.9F - 0.35F * bad)));
            soul.health = Math.max(4, most(server, soul) * (0.55F - 0.3F * bad));
        } else soul.health = -1;
        float minutes = (trip.back() - trip.left()) / (float) MINUTE;
        Sagas.earn(server, soul, good.craft(), Math.min(260, minutes * 5));
        return much <= 0 ? ItemStack.EMPTY : new ItemStack(good.item(), much);
    }

    private static float most(MinecraftServer server, Soul soul) {
        return 26 + Sagas.of(server, soul).level() * 1.9F;
    }

    private static void returns(ServerPlayer player, List<Soul> group) {
        MinecraftServer server = player.level().getServer();
        ServerLevel level = player.level();
        int much = 0, put = 0;
        boolean wounded = false, home = false;
        Item what = null;
        Companion speaks = null;
        for (Soul soul : group) {
            wounded |= soul.trip.unlucky();
            boolean theirs = soul.trip.home() && soul.house != null;
            Harvest.Good good = Harvest.of(soul.trip.what());
            // somebody without a body yet: nothing is given to them before they are here
            Companion body = comes(player, level, soul);
            if (body == null) continue;
            ItemStack got = outcome(server, soul);
            soul.order = Soul.Order.FOLLOW;
            soul.post = null;
            body.setHealth(soul.health > 0 ? Math.min(body.getMaxHealth(), soul.health) : body.getMaxHealth());
            if (!got.isEmpty()) {
                much += got.getCount();
                what = got.getItem();
                stow(soul, got);
                if (theirs) {
                    home = true;
                    put += store(server, soul);
                }
            } else if (good != null && what == null) what = good.item();
            if (speaks == null) speaks = body;
        }
        if (speaks == null) return;
        Bonds.of(player).setDirty();
        Component line = what == null || much == 0 ? text("back.nothing") : text(home ? put >= much ? "home" : put > 0 ? "home.some" : "home.none" : wounded ? "back.hurt" : "back", much, new ItemStack(what).getHoverName());
        Companion voice = speaks;
        // when they are close enough to be heard
        Shows.after(60, () -> {
            if (!voice.isRemoved()) Said.tell(voice, line);
        });
        dragonheroes.Chimes.tell(player, dragonheroes.Chimes.WHISTLE);
    }

    /** A body for somebody who has just come back: from some way off and on their own feet if there is a place, else as the others come. */
    @Nullable
    private static Companion comes(ServerPlayer player, ServerLevel level, Soul soul) {
        Trip trip = soul.trip;
        Soul.Order order = soul.order;
        for (int i = 0; i < 16; i++) {
            float turn = player.getYRot() + 180 + (i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * 20;
            Vec3 at = Ground.floor(level, player.position().add(Vec3.directionFromRotation(0, turn).scale(16 - i % 3 * 3)), 4);
            if (at == null || !Folks.unseen(level, at)) continue;
            Companion body = Band.body(level, soul, at, player.getYRot());
            if (body == null) break;
            // whoever has never touched the ground finds no way on it
            body.setOnGround(true);
            var path = body.getNavigation().createPath(player.blockPosition(), 1);
            if (path != null && path.canReach() && path.getNodeCount() < 40) return body;
            body.discard();
        }
        // to the band again, for the time of being brought
        soul.trip = null;
        boolean here = Band.bring(player, soul, Math.max(0, Bonds.of(player).band(player.getUUID()).indexOf(soul)));
        soul.trip = trip;
        soul.order = order;
        return here && soul.body instanceof Companion body ? body : null;
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("trip.dragon_realms." + key, with);
    }

    // ---- where it goes

    /** Into the pack; what does not fit they carry as well as they can until somebody takes it. */
    static void stow(Soul soul, ItemStack much) {
        soul.brought.merge(much.getItem(), much.getCount(), Integer::sum);
        while (!much.isEmpty()) {
            ItemStack one = much.split(Math.min(much.getCount(), much.getMaxStackSize())), rest = soul.pack.addItem(one);
            if (!rest.isEmpty()) hold(soul, rest);
        }
    }

    private static void hold(Soul soul, ItemStack rest) {
        for (ItemStack had : soul.haul) if (ItemStack.isSameItemSameComponents(had, rest) && had.getCount() < had.getMaxStackSize()) {
            int n = Math.min(rest.getCount(), had.getMaxStackSize() - had.getCount());
            had.grow(n);
            rest.shrink(n);
            if (rest.isEmpty()) return;
        }
        soul.haul.add(rest);
    }

    /** What did not fit goes into the pack as soon as there is room. */
    static void shift(Soul soul) {
        if (soul.haul.isEmpty()) return;
        List<ItemStack> all = List.copyOf(soul.haul);
        soul.haul.clear();
        for (ItemStack stack : all) {
            ItemStack rest = soul.pack.addItem(stack);
            if (!rest.isEmpty()) soul.haul.add(rest);
        }
    }

    /** All that they have for the player, or all that is in the pack if they have brought nothing. What the player cannot carry stays with them. @return how many things have changed hands */
    static int take(ServerPlayer player, Soul soul) {
        int moved = 0;
        boolean all = soul.brought.isEmpty();
        for (int i = 0; i < soul.haul.size(); i++) {
            ItemStack stack = soul.haul.get(i);
            int before = stack.getCount();
            player.getInventory().add(stack);
            moved += before - stack.getCount();
            count(soul, stack.getItem(), before - stack.getCount());
        }
        soul.haul.removeIf(ItemStack::isEmpty);
        for (int i = 0; i < soul.pack.getContainerSize(); i++) {
            ItemStack stack = soul.pack.getItem(i);
            if (stack.isEmpty()) continue;
            int may = all ? stack.getCount() : Math.min(stack.getCount(), soul.brought.getOrDefault(stack.getItem(), 0));
            if (may <= 0) continue;
            ItemStack give = stack.copyWithCount(may);
            player.getInventory().add(give);
            int n = may - give.getCount();
            if (n <= 0) continue;
            Item item = stack.getItem();
            stack.shrink(n);
            if (stack.isEmpty()) soul.pack.setItem(i, ItemStack.EMPTY);
            moved += n;
            if (!all) count(soul, item, n);
        }
        shift(soul);
        soul.pack.setChanged();
        if (moved > 0) player.level().playSound(null, player, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5F, 1);
        Bonds.of(player).setDirty();
        return moved;
    }

    /** So many of it are no longer theirs to give. */
    private static void count(Soul soul, Item item, int n) {
        if (n <= 0) return;
        soul.brought.computeIfPresent(item, (_, had) -> had - n <= 0 ? null : had - n);
    }

    /** What of it is still there: the player may have taken some of it by hand, or it has been eaten. */
    static void check(Soul soul) {
        if (soul.brought.isEmpty()) return;
        Map<Item, Integer> there = new HashMap<>();
        for (int i = 0; i < soul.pack.getContainerSize(); i++) if (!soul.pack.getItem(i).isEmpty()) there.merge(soul.pack.getItem(i).getItem(), soul.pack.getItem(i).getCount(), Integer::sum);
        for (ItemStack stack : soul.haul) there.merge(stack.getItem(), stack.getCount(), Integer::sum);
        soul.brought.replaceAll((item, n) -> Math.min(n, there.getOrDefault(item, 0)));
        soul.brought.values().removeIf(n -> n <= 0);
    }

    /** Puts what they have brought into the chests around their house. @return how many things */
    static int store(MinecraftServer server, Soul soul) {
        if (soul.house == null || soul.brought.isEmpty() || !(server.getLevel(soul.house.dimension()) instanceof ServerLevel level)) return 0;
        List<Container> chests = chests(level, soul.house.pos());
        if (chests.isEmpty()) return 0;
        int put = 0;
        for (Map.Entry<Item, Integer> e : List.copyOf(soul.brought.entrySet())) {
            int left = e.getValue();
            for (int i = 0; i < soul.haul.size() && left > 0; i++) {
                ItemStack stack = soul.haul.get(i);
                if (stack.is(e.getKey())) left -= put(chests, stack, left);
            }
            for (int i = 0; i < soul.pack.getContainerSize() && left > 0; i++) {
                ItemStack stack = soul.pack.getItem(i);
                if (!stack.is(e.getKey())) continue;
                left -= put(chests, stack, left);
                if (stack.isEmpty()) soul.pack.setItem(i, ItemStack.EMPTY);
            }
            put += e.getValue() - left;
            count(soul, e.getKey(), e.getValue() - left);
        }
        soul.haul.removeIf(ItemStack::isEmpty);
        return put;
    }

    private static int put(List<Container> chests, ItemStack from, int most) {
        int want = Math.min(most, from.getCount()), left = want;
        // to its like first, then to where there is room
        for (int turn = 0; turn < 2 && left > 0; turn++) for (Container chest : chests) for (int i = 0; i < chest.getContainerSize() && left > 0; i++) {
            ItemStack had = chest.getItem(i);
            if (turn == 0 ? had.isEmpty() || !ItemStack.isSameItemSameComponents(had, from) : !had.isEmpty() || !chest.canPlaceItem(i, from)) continue;
            int n = Math.min(left, turn == 0 ? had.getMaxStackSize() - had.getCount() : from.getMaxStackSize());
            if (n <= 0) continue;
            if (turn == 0) had.grow(n);
            else chest.setItem(i, from.copyWithCount(n));
            chest.setChanged();
            left -= n;
        }
        from.shrink(want - left);
        return want - left;
    }

    /** Chests and barrels in the house: those that anybody could open. What is locked or has never been looked into is not for them. */
    private static List<Container> chests(ServerLevel level, BlockPos house) {
        List<Container> all = new ArrayList<>();
        Set<BlockPos> twins = new HashSet<>();
        for (int x = house.getX() - 10 >> 4; x <= house.getX() + 10 >> 4; x++) for (int z = house.getZ() - 10 >> 4; z <= house.getZ() + 10 >> 4; z++) for (var e : List.copyOf(level.getChunk(x, z).getBlockEntities().entrySet())) {
            BlockPos at = e.getKey();
            if (Math.abs(at.getX() - house.getX()) > 10 || Math.abs(at.getZ() - house.getZ()) > 10 || Math.abs(at.getY() - house.getY()) > 6 || !twins.add(at)) continue;
            BlockState state = level.getBlockState(at);
            if (e.getValue() instanceof BarrelBlockEntity barrel && barrel.getLootTable() == null) all.add(barrel);
            else if (e.getValue() instanceof ChestBlockEntity chest && chest.getLootTable() == null && state.getBlock() instanceof ChestBlock block) {
                Container whole = ChestBlock.getContainer(block, state, level, at, true);
                if (whole == null) continue;
                if (state.getValue(ChestBlock.TYPE) != net.minecraft.world.level.block.state.properties.ChestType.SINGLE) twins.add(ChestBlock.getConnectedBlockPos(at, state));
                all.add(whole);
            }
        }
        all.sort(java.util.Comparator.comparingInt(Container::getContainerSize).reversed());
        return all;
    }

    // ---- come back!

    /** Whoever is called turns round at once and brings what there is so far. @return whether there was somebody to call */
    static boolean recall(ServerPlayer player, long soul) {
        MinecraftServer server = player.level().getServer();
        long now = now(server);
        boolean any = false;
        for (Soul s : Bonds.of(player).all(player.getUUID())) {
            if (s.trip == null || soul != 0 && s.id != soul || s.trip.back() - now <= COMES) continue;
            Trip t = s.trip;
            Harvest.Good good = Harvest.of(t.what());
            // the way there and back counts for nothing
            double way = good == null ? 0 : good.way() * MINUTE / 2, whole = Math.max(1, t.back() - t.left() - way * 2), done = Math.clamp((now - t.left() - way) / whole, 0, 1);
            int much = (int) Math.floor(t.much() * done);
            s.trip = t.cut(much, now + (t.gone() ? COMES : 0));
            if (!t.gone() && s.body instanceof Companion body && !body.isRemoved()) {
                // has not even left
                s.trip = null;
                body.stride.stop();
                body.act(Act.IDLE);
            }
            if (good != null && t.much() > much) of(server).rested(good, t.much() - much, now);
            any = true;
        }
        if (any) {
            Bonds.of(player).setDirty();
            }
        return any;
    }

    private void rested(Harvest.Good good, int much, long now) {
        float left = Math.max(0, this.tired(good.id(), now) - much / (float) good.vein());
        this.tired.put(good.id(), new Tired(good.id(), left, now));
        this.setDirty();
    }

    /** Whoever is dismissed or gone for good is not on the way any more. */
    static void forget(Soul soul) {
        soul.trip = null;
    }

    // ---- for the screen

    /** All that the screen has to know to say how long it takes. */
    static TripNet.Offer offer(ServerPlayer player, long chosen) {
        MinecraftServer server = player.level().getServer();
        long now = now(server);
        Expeditions book = of(server);
        List<TripNet.Hand> hands = new ArrayList<>();
        for (Soul soul : Bonds.of(player).all(player.getUUID())) {
            if (!soul.outing.isEmpty()) continue;
            String why = why(player, soul);
            Saga saga = Sagas.of(server, soul);
            Map<dragonrealms.saga.Craft, Harvest.Worker> by = new java.util.EnumMap<>(dragonrealms.saga.Craft.class);
            Map<Harvest.Tool, Integer> tools = new java.util.EnumMap<>(Harvest.Tool.class);
            for (Harvest.Good good : Harvest.all()) {
                by.computeIfAbsent(good.craft(), _ -> worker(server, soul, good));
                tools.computeIfAbsent(good.tool(), t -> tool(soul, t));
            }
            List<Integer> skills = new ArrayList<>(), of = new ArrayList<>();
            List<Float> knacks = new ArrayList<>();
            for (dragonrealms.saga.Craft c : TripNet.CRAFTS) {
                Harvest.Worker w = by.get(c);
                skills.add(w == null ? 0 : w.skill());
                knacks.add(w == null ? 0 : w.knack());
            }
            for (Harvest.Tool t : Harvest.Tool.values()) of.add(tools.getOrDefault(t, 0));
            Trip trip = soul.trip;
            hands.add(new TripNet.Hand(soul.id, saga.level(), skills, knacks, of, by.values().iterator().next().armour(), food(soul), soul.house != null, why == null ? "" : why,
                    trip == null ? "" : trip.what(), trip == null ? 0 : trip.much(), trip == null ? 0 : (int) Math.max(0, (trip.back() - now) / SECOND)));
        }
        List<String> shut = new ArrayList<>();
        for (Harvest.Group g : Harvest.Group.values()) if (!open(player, g)) shut.add(g.name());
        Map<String, Float> tired = new HashMap<>();
        for (String what : book.tired.keySet()) if (book.tired(what, now) > 0) tired.put(what, book.tired(what, now));
        return new TripNet.Offer(chosen, hands, shut, tired);
    }

    /** Opens the screen, for those who ask in the talk window. */
    public static void open(ServerPlayer player, long soul) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, offer(player, soul));
    }
}
