package dragonrealms.bond;

import dragonheroes.Chimes;
import dragonheroes.Growth;
import dragonheroes.Hero;
import dragonheroes.Stat;
import dragonrealms.people.Citizen;
import dragonrealms.people.Deed;
import dragonrealms.people.Folks;
import dragonrealms.people.Minds;
import dragonrealms.people.Said;
import dragonrealms.realm.Job;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Those who go with a player: how they join and leave, and that they are always where they should be, whatever happens to the world between them. */
public final class Band {
    /** ticks that somebody lies on the floor before they are carried home */
    static final int HELP = 1200;
    /** blocks: from the first one on they come at once, if nobody looks from the second one on, and beyond the third one a body that waits is put away */
    private static final int LOST = 30, FAR = 18, AWAY = 120, NEAR = 72, HARSH = 26;
    private static final int DAY = 24000;

    private static final Map<UUID, BondNet.Frames> SENT = new HashMap<>();

    private Band() {
    }

    static void clear() {
        FEET.clear();
        Berth.clear();
        SENT.clear();
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("bond.dragon_realms." + key, with);
    }

    /** The bodies of those who go with a player and are close to them. */
    static List<Companion> near(ServerPlayer player, double range) {
        List<Companion> all = new ArrayList<>();
        for (Soul soul : Bonds.of(player).band(player.getUUID())) if (soul.body instanceof Companion c && !c.isRemoved() && c.level() == player.level() && c.distanceToSqr(player) < range * range) all.add(c);
        return all;
    }

    static void tell(ServerPlayer player, Component line) {
        player.sendSystemMessage(Component.empty().append(line).withStyle(s -> s.withColor(0xE9D8B0)));
    }

    /** Whether that player may tell this one what to do. */
    static boolean commands(ServerPlayer player, Soul soul) {
        if (soul.owner == null) return false;
        return soul.owner.equals(player.getUUID()) || soul.life == Soul.Life.HOME && player.getUUID().equals(Bonds.of(player).partner(soul.owner)) || soul.birth != null && soul.birth.parents.contains(player.getUUID());
    }

    public static boolean room(ServerPlayer player) {
        return Bonds.of(player).all(player.getUUID()).stream().filter(s -> s.outing.isEmpty()).count() < Leader.room(player);
    }

    // ---- joining and leaving

    /** What somebody of a trade takes along. */
    private static void kit(Soul soul, @Nullable Citizen who) {
        if (!soul.gear.getItem(Soul.WEAPON).isEmpty() || !soul.gear.getItem(Soul.BOW).isEmpty()) {
            if (soul.pack.isEmpty()) soul.pack.addItem(new ItemStack(Items.BREAD, 6));
            return;
        }
        Job job = soul.guise.job();
        if (who != null && job.fights) for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = who.getItemBySlot(slot).copy();
            int to = switch (slot) {
                case HEAD -> Soul.HEAD;
                case CHEST -> Soul.CHEST;
                case LEGS -> Soul.LEGS;
                case FEET -> Soul.FEET;
                case MAINHAND -> Arms.shoots(stack) ? Soul.BOW : Soul.WEAPON;
                case OFFHAND -> Soul.SIDE;
                default -> -1;
            };
            if (to >= 0 && !stack.isEmpty() && Arms.fits(to, stack)) soul.gear.setItem(to, stack);
        }
        String[] things = switch (job) {
            case GUARD, KNIGHT -> new String[]{soul.gear.getItem(Soul.BOW).isEmpty() ? "iron_sword" : "spartan_weaponry_unofficial:iron_dagger|iron_sword", "", "", "iron_chestplate"};
            case SMITH -> new String[]{"spartan_weaponry_unofficial:iron_warhammer|iron_axe", "", "", "chainmail_chestplate"};
            case MINER -> new String[]{"iron_axe", "shield", "", "leather_chestplate"};
            case HUNTER -> new String[]{"spartan_weaponry_unofficial:iron_dagger|iron_sword", "", "bow", "leather_chestplate"};
            case MAGE -> new String[]{"dragon_grimoires:apprentice_wand|stick", "dragon_grimoires:novice_grimoire|book", "", "dragon_grimoires:apprentice_robe|leather_chestplate"};
            case PRIEST -> new String[]{"spartan_weaponry_unofficial:iron_mace|iron_sword", "", "", ""};
            case BEGGAR -> new String[]{"spartan_weaponry_unofficial:iron_dagger|iron_sword", "spartan_weaponry_unofficial:iron_dagger|", "", ""};
            case TAMER -> new String[]{"iron_spear|iron_sword", "", "", "leather_chestplate"};
            case LORD, MERCHANT -> new String[]{"spartan_weaponry_unofficial:iron_rapier|iron_sword", "", "", "chainmail_chestplate"};
            case FARMER, COOK -> new String[]{"iron_axe", "", "", "leather_chestplate"};
        };
        int[] to = {Soul.WEAPON, Soul.SIDE, Soul.BOW, Soul.CHEST};
        for (int i = 0; i < to.length; i++) if (!things[i].isEmpty() && soul.gear.getItem(to[i]).isEmpty()) {
            ItemStack stack = Growth.thing(things[i].startsWith("spartan") || things[i].startsWith("dragon") ? things[i].endsWith("|") ? things[i].substring(0, things[i].length() - 1) : things[i] : things[i]);
            if (Arms.fits(to[i], stack)) soul.gear.setItem(to[i], stack);
        }
        soul.pack.addItem(new ItemStack(Items.BREAD, 6));
    }

    /**
     * A citizen leaves everything and goes with a player.
     *
     * @param days how long, or 0 for as long as both like
     * @param wage emeralds for each day, 0 for friends
     */
    static boolean join(ServerPlayer player, Citizen who, int days, int wage, boolean forced) {
        return room(player) && join(player, who, days <= 0 ? 0 : days * DAY, wage, forced, "");
    }

    /** Somebody who was out in the world with others goes with a player from now on, with all that they carry. Whoever calls takes them out of the party. */
    public static boolean adopt(ServerPlayer player, Companion who, int days, int wage) {
        Soul had = who.bond();
        if (had == null || !room(player)) return false;
        Bonds bonds = Bonds.of(player);
        Soul soul = bonds.soul(had.id);
        if (soul == null) {
            bonds.add(soul = new Soul(had.id, had.guise));
            soul.name = had.name;
            soul.spot = had.spot;
            soul.realm = had.realm;
        }
        if (soul.life != Soul.Life.SPOT) return false;
        soul.gear.clearContent();
        soul.pack.clearContent();
        for (int i = 0; i < had.gear.getContainerSize(); i++) soul.gear.setItem(i, had.gear.removeItemNoUpdate(i));
        for (int i = 0; i < had.pack.getContainerSize(); i++) soul.pack.setItem(i, had.pack.removeItemNoUpdate(i));
        for (int i = 0; i < Charms.SIZE; i++) if (soul.charms.getItem(i).isEmpty()) soul.charms.setItem(i, had.charms.removeItemNoUpdate(i));
        soul.loose.addAll(had.loose);
        had.loose.clear();
        return join(player, who, days <= 0 ? 0 : days * DAY, wage, false, "");
    }

    /** Only for a while: a walk for two. @param ticks how long, or 0 for ever */
    static boolean outing(ServerPlayer player, Citizen who, int ticks) {
        return join(player, who, ticks, 0, false, "walk");
    }

    /** what an evening for two is called among the outings */
    public static final String DATE = "date";

    /** Only for an evening: in the clothes of every day and with nothing in the hands. @return the body, or null if they cannot */
    @Nullable
    public static Companion date(ServerPlayer player, Citizen who, int ticks) {
        if (who.bonded() || !(who.level() instanceof ServerLevel level) || !who.guise().age().equals(dragonrealms.people.Age.ADULT)) return null;
        Soul soul = Bonds.of(player).meet(who);
        if (soul.life != Soul.Life.SPOT) return null;
        Vec3 at = who.position();
        float yaw = who.getYRot();
        who.discard();
        return date(player, soul, level, at, yaw, ticks);
    }

    /** The same with somebody who is not here: they come from somewhere. */
    @Nullable
    public static Companion date(ServerPlayer player, Soul soul, ServerLevel level, Vec3 at, float yaw, int ticks) {
        soul.life = Soul.Life.BAND;
        soul.owner = player.getUUID();
        soul.order = Soul.Order.FOLLOW;
        soul.stance = Soul.Stance.WARY;
        soul.until = level.getGameTime() + ticks;
        soul.outing = DATE;
        soul.walked = 0;
        soul.wage = 0;
        soul.forced = false;
        soul.at = Soul.here(level, BlockPos.containing(at));
        soul.health = -1;
        soul.down = soul.hurt = 0;
        Bonds.of(player).sort();
        return body(level, soul, at, yaw);
    }

    /** And home again: whoever can takes up the old life where they stand, the others are gone. */
    public static void release(ServerLevel level, Soul soul) {
        if (soul.life != Soul.Life.BAND || !soul.outing.equals(DATE)) return;
        var body = soul.body == null ? null : soul.body.entity();
        ServerPlayer player = soul.owner == null ? null : level.getServer().getPlayerList().getPlayer(soul.owner);
        for (var box : new net.minecraft.world.SimpleContainer[]{soul.pack, soul.gear, soul.charms}) for (int i = 0; i < box.getContainerSize(); i++) {
            ItemStack stack = box.removeItemNoUpdate(i);
            if (!stack.isEmpty() && player != null) Folks.give(player, stack);
        }
        soul.life = Soul.Life.SPOT;
        soul.until = 0;
        soul.outing = "";
        soul.owner = null;
        Bonds.of(level.getServer()).sort();
        if (body == null || body.isRemoved()) return;
        ServerLevel there = (ServerLevel) body.level();
        Vec3 at = body.position();
        float yaw = body.getYRot();
        body.discard();
        if (soul.spot == null) {
            if (!dragonrealms.roam.Parties.back(there, soul, at)) Folks.put(there, soul.guise, at, yaw);
        } else if (!Folks.back(there, soul, at, yaw)) there.sendParticles(ParticleTypes.POOF, at.x, at.y + 1, at.z, 14, 0.3, 0.6, 0.3, 0.02);
    }

    private static boolean join(ServerPlayer player, Citizen who, int ticks, int wage, boolean forced, String outing) {
        if (who.bonded() || !(who.level() instanceof ServerLevel level) || !who.guise().age().equals(dragonrealms.people.Age.ADULT)) return false;
        Bonds bonds = Bonds.of(player);
        Soul soul = bonds.meet(who);
        if (soul.life != Soul.Life.SPOT) return false;
        boolean first = !soul.told && soul.level <= 1 && soul.xp == 0;
        // beside a hero one gives more than one thought that one had: never far behind the one who leads
        if (first) dragonrealms.saga.Sagas.of(level.getServer()).raise(soul.id, soul.guise, Math.clamp(Math.round((Stat.level(Hero.of(player)) / 2F + (soul.guise.job().fights ? 3 : 1)) * 0.6F), 1, 18), 0);
        dragonrealms.saga.Outfit.outfit(level, soul, who.realm());
        kit(soul, who);
        soul.life = Soul.Life.BAND;
        soul.owner = player.getUUID();
        soul.order = Soul.Order.FOLLOW;
        soul.stance = outing.isEmpty() ? Soul.Stance.BOLD : Soul.Stance.WARY;
        soul.until = ticks <= 0 ? 0 : level.getGameTime() + ticks;
        soul.outing = outing;
        soul.walked = 0;
        soul.wage = wage;
        soul.forced = forced;
        soul.at = Soul.here(level, who.blockPosition());
        soul.health = -1;
        soul.down = soul.hurt = 0;
        soul.remember("joined");
        bonds.sort();
        Vec3 at = who.position();
        float yaw = who.getYRot();
        who.discard();
        Companion body = body(level, soul, at, yaw);
        if (body == null) return true;
        body.slot = bonds.band(player.getUUID()).size() - 1;
        Said.tell(body, Said.pick("bond.dragon_realms." + (!outing.isEmpty() ? "love.walk.go" : forced ? "forced" : wage > 0 ? "hired" : "joined"), body.getRandom()));
        if (outing.isEmpty()) {
            tell(player, text("news.joined", soul.title()));
            Chimes.tell(player, Chimes.BOND);
            dragonheroes.Chronicle.learn(player, "companions");
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y + 1, at.z, 12, 0.4, 0.6, 0.4, 0);
        return true;
    }

    /** Puts a body into the world. */
    @Nullable
    static Companion body(ServerLevel level, Soul soul, Vec3 at, float yaw) {
        if (soul.body != null) soul.body.entity().discard();
        Companion body = BondContent.COMPANION.get().create(level, EntitySpawnReason.EVENT);
        if (body == null) return null;
        body.snapTo(at.x, at.y, at.z, yaw, 0);
        body.setYBodyRot(yaw);
        body.setYHeadRot(yaw);
        body.embody(soul);
        if (level.addFreshEntity(body)) return body;
        soul.body = null;
        return null;
    }

    /** Takes from them what is neither gear nor in the pack: amulets, and what has no place yet. */
    static List<ItemStack> belongings(Soul soul) {
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < Charms.SIZE; i++) all.add(soul.charms.removeItemNoUpdate(i));
        all.addAll(soul.loose);
        all.addAll(soul.haul);
        soul.loose.clear();
        soul.haul.clear();
        soul.brought.clear();
        all.removeIf(ItemStack::isEmpty);
        return all;
    }

    /** Goes back to the old life. What was given to them stays with the player. */
    static void leave(ServerLevel level, Soul soul, String why) {
        ServerPlayer player = soul.owner == null ? null : level.getServer().getPlayerList().getPlayer(soul.owner);
        // whoever has been given a home goes there, with all that they have, and not back to the old one
        if (why.equals("bye") && soul.house != null && soul.life == Soul.Life.BAND && soul.outing.isEmpty() && !soul.forced && player != null) {
            tell(player, text("news.left.house", soul.title()));
            House.settle(player, soul);
            return;
        }
        Vec3 at = soul.body == null ? null : soul.body.entity().position();
        List<ItemStack> all = new ArrayList<>();
        Expeditions.forget(soul);
        for (int i = 0; i < soul.pack.getContainerSize(); i++) all.add(soul.pack.removeItemNoUpdate(i));
        for (int i = 0; i < soul.gear.getContainerSize(); i++) all.add(soul.gear.removeItemNoUpdate(i));
        all.addAll(belongings(soul));
        // their own things go with them
        dragonrealms.saga.Saga saga = dragonrealms.saga.Sagas.of(level.getServer(), soul);
        for (int i = 0; i < Soul.GEAR; i++) {
            ItemStack own = saga.gear(i);
            if (!own.isEmpty()) for (ItemStack stack : all) if (ItemStack.isSameItem(own, stack) && stack.getEnchantments().equals(own.getEnchantments())) {
                stack.setCount(0);
                break;
            }
        }
        for (ItemStack stack : all) if (!stack.isEmpty()) {
            if (player != null) Folks.give(player, stack);
            else if (soul.body != null) soul.body.entity().spawnAtLocation(level, stack);
        }
        // in the chat: there is no head any more to write it over
        if (player != null) tell(player, Component.empty().append(soul.title()).append(": ").append(Said.pick("bond.dragon_realms." + why + (why.equals("bye") && soul.spot == null ? ".road" : ""), player.getRandom())));
        ServerLevel there = soul.body == null ? level : (ServerLevel) soul.body.entity().level();
        if (soul.body != null) {
            soul.body.entity().discard();
            // somebody without a spot stays where they are
            if (soul.spot == null && at != null) {
                if (!dragonrealms.roam.Parties.back(there, soul, at)) Folks.put(there, soul.guise, at, soul.yaw);
            }
            else if (at != null) there.sendParticles(ParticleTypes.POOF, at.x, at.y + 1, at.z, 14, 0.3, 0.6, 0.3, 0.02);
        }
        if (player != null && soul.outing.isEmpty()) tell(player, text(soul.spot == null ? "news.left.road" : "news.left", soul.title()));
        soul.life = Soul.Life.SPOT;
        soul.until = 0;
        soul.wage = 0;
        soul.forced = false;
        soul.outing = "";
        soul.owner = null;
        soul.house = null;
        Bonds.of(level.getServer()).sort();
    }

    // ---- being there

    /** Near the player, if there is a place for this one: see {@link Berth}. On a pillar, a ladder, a ledge or in a hole there is none, and nobody comes. @return whether they are there */
    static boolean bring(ServerPlayer player, Soul soul, int slot) {
        ServerLevel level = player.level();
        Companion had = soul.body instanceof Companion c && !c.isRemoved() && c.level() == level ? c : null;
        Vec3 at = Berth.of(level, player).arrive(had, slot);
        return at != null && bring(player, soul, slot, at);
    }

    private static boolean bring(ServerPlayer player, Soul soul, int slot, Vec3 at) {
        ServerLevel level = player.level();
        float yaw = player.getYRot();
        if (soul.body instanceof Companion body && !body.isRemoved() && body.level() == level) {
            body.stopRiding();
            body.stride.stop();
            body.stride.hands.halt();
            // from behind and on their own feet, not out of nothing: unless that has just been tried
            Vec3 back = level.getGameTime() - soul.came < 300 || harsh(level) || body.stride.pace() > 0.36 ? null : afar(level, player, body);
            soul.came = level.getGameTime();
            if (back != null) at = back;
            body.snapTo(at.x, at.y, at.z, yaw, 0);
            body.setDeltaMovement(Vec3.ZERO);
            body.resetFallDistance();
            body.clearFire();
            body.left = 0;
            body.needsSync = true;
            body.slot = slot;
            return true;
        }
        Companion body = body(level, soul, at, yaw);
        if (body == null) return false;
        body.slot = slot;
        return true;
    }

    /** Where there is lava under every step: nobody is left to find the way alone there. */
    static boolean harsh(ServerLevel level) {
        return level.dimension() != net.minecraft.world.level.Level.OVERWORLD;
    }

    private record Foot(ServerLevel level, Vec3 at, long when) {
    }

    /** by player: where they have stood last */
    private static final java.util.Map<java.util.UUID, Foot> FEET = new java.util.HashMap<>();

    /** Every tick, because whoever hops is on the ground for hardly more than that. */
    static void step(ServerPlayer player) {
        Berth.of(player.level(), player);
        if (player.onGround() && !player.isInLava() && !player.isSpectator()) FEET.put(player.getUUID(), new Foot(player.level(), player.position(), player.level().getGameTime()));
    }

    /** Where the player has stood in the last two seconds, if that is still near, or null. */
    @Nullable
    private static Vec3 foot(ServerPlayer player) {
        Foot foot = FEET.get(player.getUUID());
        return foot == null || foot.level != player.level() || player.level().getGameTime() - foot.when > 40 || foot.at.distanceToSqr(player.position()) > 14 * 14 ? null : foot.at;
    }

    /**
     * Out of the lava or the void, before it is too late: to where they have stood last themselves, or else to the player.
     *
     * @return whether they are out of it
     */
    static boolean save(ServerLevel level, Companion who) {
        if (who.firm != null && level.getGameTime() - who.saved > 60 && Ground.stands(level, BlockPos.containing(who.firm.x, who.firm.y + 0.2, who.firm.z)) && who.firm.distanceToSqr(who.position()) < 90 * 90) {
            who.saved = level.getGameTime();
            put(who, who.firm);
            return true;
        }
        ServerPlayer lead = who.lead();
        if (lead == null || !lead.isAlive() || lead.level() != level || who.bond().order != Soul.Order.FOLLOW || lead.distanceToSqr(who) > 120 * 120) return false;
        if (bring(lead, who.bond(), who.slot) && !who.isInLava()) return true;
        // no room there, but nobody is left to burn for that
        Vec3 foot = foot(lead);
        if (foot == null || !Ground.stands(level, BlockPos.containing(foot.x, foot.y + 0.2, foot.z))) return false;
        put(who, foot);
        return true;
    }

    private static void put(Companion who, Vec3 at) {
        who.stride.stop();
        who.stride.hands.halt();
        who.snapTo(at.x, at.y, at.z);
        who.setDeltaMovement(Vec3.ZERO);
        who.resetFallDistance();
        who.clearFire();
        who.needsSync = true;
    }

    /** Some way behind the player, where nobody looks, and from where there is a way on foot; or null. */
    @Nullable
    private static Vec3 afar(ServerLevel level, ServerPlayer player, Companion body) {
        if (!player.onGround() || player.isInWater()) return null;
        Vec3 was = body.position();
        for (int i = 0; i < 9; i++) {
            float turn = player.getYRot() + 180 + (i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * 17;
            Vec3 to = Ground.floor(level, player.position().add(Vec3.directionFromRotation(0, turn).scale(9 + (i * 5) % 4)), 4);
            if (to == null || !Folks.unseen(level, to)) continue;
            body.setPos(to);
            body.setOnGround(true);
            var path = body.getNavigation().createPath(player.blockPosition(), 1);
            if (path != null && path.canReach() && path.getNodeCount() < 26) return to;
        }
        body.setPos(was);
        return null;
    }

    /** Out of a wall. */
    static void bring(ServerLevel level, Companion who) {
        ServerPlayer lead = who.lead();
        for (BlockPos p : BlockPos.withinManhattan(who.blockPosition(), 3)) if (Ground.stands(level, p)) {
            who.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            return;
        }
        if (who.firm != null && Ground.stands(level, BlockPos.containing(who.firm.x, who.firm.y + 0.2, who.firm.z))) put(who, who.firm);
        else if (lead != null && who.bond().order == Soul.Order.FOLLOW) bring(lead, who.bond(), who.slot);
    }

    /** Twice a second for every player. */
    static void tick(ServerPlayer player) {
        ServerLevel level = player.level();
        Bonds bonds = Bonds.of(player);
        List<Soul> band = bonds.band(player.getUUID());
        long now = level.getGameTime();
        int slot = 0;
        for (Soul soul : band) {
            if (soul.until > 0 && now > soul.until && soul.down == 0) {
                if (soul.outing.equals(DATE)) {
                    release(level, soul);
                    continue;
                }
                if (!soul.outing.isEmpty()) {
                    Courtship.walked(player, soul);
                    leave(level, soul, "love.walk.back");
                    continue;
                }
                if (!renew(player, soul)) {
                    leave(level, soul, soul.forced ? "free" : "paid");
                    continue;
                }
            }
            if (soul.hurt > 0) {
                if (now < soul.hurt) continue;
                soul.hurt = 0;
                soul.health = -1;
                soul.order = Soul.Order.FOLLOW;
                // they wake up in their own bed, if the player is there to see it
                if (soul.house != null && soul.house.dimension().equals(level.dimension()) && soul.house.pos().closerToCenterThan(player.position(), 40) && level.isLoaded(soul.house.pos())) {
                    Vec3 up = Ground.around(level, soul.house.pos().above(), 3, 20).stream().findFirst().map(Vec3::atBottomCenterOf).orElse(null);
                    if (up != null) body(level, soul, up, 0);
                }
                tell(player, text("news.well", soul.title()));
                Chimes.tell(player, Chimes.WHISTLE);
            }
            keep(player, level, soul, slot++);
        }
        bonds.setDirty();
        send(player, bonds.all(player.getUUID()));
    }

    private static void keep(ServerPlayer player, ServerLevel level, Soul soul, int slot) {
        Companion body = soul.body instanceof Companion c && !c.isRemoved() ? c : null;
        if (body != null) body.slot = slot;
        if (soul.down > 0) {
            // left behind on the floor, or in a world where nobody is any more
            boolean alone = body != null && body.level() != level && body.level().players().isEmpty();
            // also where companions can die: what they carry would lie where nobody can fetch it
            if (alone) {
                body.discard();
                wounded(level, soul, false);
            } else if (body == null) carried(level, soul, false);
            return;
        }
        if (!player.isAlive()) return;
        if (soul.order != Soul.Order.FOLLOW && soul.post != null) {
            if (!soul.post.dimension().equals(level.dimension())) {
                return;
            }
            double far = Math.sqrt(soul.post.pos().distToCenterSqr(player.position()));
            if (body == null && far < NEAR && level.isLoaded(soul.post.pos())) {
                Vec3 at = soul.order == Soul.Order.GUARD ? Watch.arrive(level, soul, slot, player) : Vec3.atBottomCenterOf(soul.post.pos());
                body(level, soul, at, soul.yaw);
            } else if (body != null && far > AWAY) body.discard();
            return;
        }
        // those who fly or swim fast are caught up when they are down again
        boolean settled = player.onGround() || player.isInWater() || player.onClimbable() || player.isPassenger() && player.getVehicle().onGround() || player.getAbilities().flying && Ground.floor(level, player.position(), 6) != null || !player.isPassenger() && foot(player) != null;
        if (player.isFallFlying() || player.isSpectator()) settled = false;
        if (body == null || body.level() != level) {
            if (body != null) body.discard();
            if (settled && !player.isChangingDimension()) soul.waits = bring(player, soul, slot) ? 0 : soul.waits + 1;
            return;
        }
        double far = body.distanceTo(player);
        if (!soul.outing.isEmpty() && far < 8) soul.walked += (float) Math.min(4, body.stride.pace() * 10);
        if (body.getVehicle() != null && Skiff.ours(body.getVehicle()) && far > 48) Skiff.leave(body, body.getVehicle());
        if (body.isPassenger() || body.isSleeping()) return;
        boolean stuck = body.stride.stuck() > (body.stride.hands.hopeless() ? 64 : 110) && far > 5.5 || body.stride.stuck() > 50 && Math.abs(body.getY() - player.getY()) > 5 || far > 9 && body.getY() - player.getY() > 7 && body.stride.hands.hopeless(), chores = body.chores.busy() || body.battle.on() || !harsh(level) && body.stride.hands.busy();
        if (harsh(level)) stuck = body.stride.stuck() > 60 && far > 7 || far > 12 && Math.abs(body.getY() - player.getY()) > 6 && body.stride.stuck() > 30;
        // whoever works with others is on their way as long as the player is somewhere around: see Crew
        if (body.chores.crewed()) {
            if (far > 200) body.chores.stop();
            else return;
        }
        if (!settled) {
            if (far > 72) body.discard();
            return;
        }
        // in a pool with steep walls, and the player is out of it already
        if (body.isInWater() && player.onGround() && !player.isInWater() && !chores && far > 3 && far > body.shore - 0.4) {
            if (++body.soaked > 8) {
                body.soaked = 0;
                bring(player, soul, slot);
            }
            return;
        }
        body.soaked = 0;
        body.shore = far;
        // a fight that the player has walked away from is over: nobody stays behind alone with it
        if (body.battle.on() && !body.chores.crewed() && far > (harsh(level) ? 14 : 20) && !shared(player, body.battle.target())) {
            if (++body.left > 5) {
                body.battle.stop();
                bring(player, soul, slot);
                return;
            }
        } else body.left = 0;
        if (far > (harsh(level) ? HARSH : LOST) + (chores ? body.chores.leash() : 0) || stuck && !chores || far > FAR && !chores && body.stride.stuck() > 40 && Folks.unseen(level, body.position())) bring(player, soul, slot);
    }

    /** Whether the player has a part in it: strikes it, from however far, or is what it is after. */
    private static boolean shared(ServerPlayer player, net.minecraft.world.entity.@Nullable LivingEntity foe) {
        if (foe == null) return false;
        if (foe instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == player) return true;
        return player.getLastHurtMob() != null && player.tickCount - player.getLastHurtMobTimestamp() < 160 || player.getLastHurtByMob() != null && player.tickCount - player.getLastHurtByMobTimestamp() < 160;
    }

    /** Another day for the same money, if there is any. */
    private static boolean renew(ServerPlayer player, Soul soul) {
        if (soul.wage <= 0 || soul.forced || !dragonrealms.people.Wares.pay(player, soul.wage)) return false;
        soul.until += DAY;
        tell(player, text("news.wage", soul.title(), soul.wage));
        Chimes.tell(player, Chimes.COINS);
        return true;
    }

    /** Who leaves the game takes the band along. */
    static void gone(ServerPlayer player) {
        for (Soul soul : Bonds.of(player).all(player.getUUID())) if (soul.body != null) {
            if (soul.trip != null) soul.trip = soul.trip.outOfSight();
            if (soul.down > 0) soul.down = 0;
            soul.body.entity().discard();
        }
        SENT.remove(player.getUUID());
    }

    // ---- falling

    static void fell(ServerLevel level, Soul soul, DamageSource source) {
        ServerPlayer player = soul.owner == null ? null : level.getServer().getPlayerList().getPlayer(soul.owner);
        if (player == null) return;
        player.sendSystemMessage(text("news.fell", soul.title()).withStyle(ChatFormatting.RED));
        player.level().playSound(null, player, SoundEvents.BELL_RESONATE, net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 0.7F);
    }

    /** Nobody helped: friends of the road take them home, where they lie in bed for a while. */
    static void carried(ServerLevel level, Soul soul, boolean lost) {
        ServerPlayer player = soul.owner == null ? null : level.getServer().getPlayerList().getPlayer(soul.owner);
        soul.down = 0;
        if (BondConfig.MORTAL.get()) {
            if (player != null) player.sendSystemMessage(text("news.dead", soul.title()).withStyle(ChatFormatting.RED));
            if (soul.body != null) {
                var e = soul.body.entity();
                for (int i = 0; i < soul.pack.getContainerSize(); i++) e.spawnAtLocation(level, soul.pack.removeItemNoUpdate(i));
                for (int i = 0; i < soul.gear.getContainerSize(); i++) e.spawnAtLocation(level, soul.gear.removeItemNoUpdate(i));
                for (ItemStack stack : belongings(soul)) e.spawnAtLocation(level, stack);
                e.discard();
            }
            soul.life = Soul.Life.DEAD;
            if (soul.spot != null && level.getServer().getLevel(soul.spot.dimension()) instanceof ServerLevel home) Folks.buried(home, soul.spot.pos());
            Bonds.of(level.getServer()).sort();
            return;
        }
        wounded(level, soul, lost);
    }

    /** They wake up at home, and stay in bed for a while. */
    private static void wounded(ServerLevel level, Soul soul, boolean lost) {
        ServerPlayer player = soul.owner == null ? null : level.getServer().getPlayerList().getPlayer(soul.owner);
        soul.down = 0;
        soul.hurt = level.getGameTime() + Math.max(1, BondConfig.WOUNDS.get() * 1200L);
        soul.health = -1;
        if (soul.body != null) {
            var e = soul.body.entity();
            level.sendParticles(ParticleTypes.POOF, e.getX(), e.getY(0.5), e.getZ(), 14, 0.3, 0.4, 0.3, 0.02);
            e.discard();
        }
        soul.remember("wounded");
        if (player != null) player.sendSystemMessage(text(lost ? "news.lost" : "news.carried", soul.title(), BondConfig.WOUNDS.get()).withStyle(ChatFormatting.GOLD));
        Bonds.of(level.getServer()).setDirty();
    }

    static void helped(ServerPlayer player, Soul soul) {
        Minds.remember(player, soul.id, Deed.SAVED);
        soul.remember("saved");
        Chimes.tell(player, Chimes.TRUST_UP);
    }

    // ---- growing

    /** They learn with the player. */
    static void learn(ServerPlayer player, int xp) {
        if (xp <= 0) return;
        for (Soul soul : Bonds.of(player).band(player.getUUID())) {
            if (!(soul.body instanceof Companion body) || body.distanceToSqr(player) > 64 * 64) continue;
            // who has less behind them than the one who leads learns from every step
            boolean behind = soul.level < Stat.level(Hero.of(player)) / 2;
            dragonrealms.saga.Craft craft = switch (body.battle.style()) {
                case BLADE -> dragonrealms.saga.Craft.BLADE;
                case TANK -> dragonrealms.saga.Craft.SHIELD;
                case ARCHER -> dragonrealms.saga.Craft.BOW;
                case MAGE -> dragonrealms.saga.Craft.MAGIC;
                case HEALER -> dragonrealms.saga.Craft.FAITH;
                case THIEF -> dragonrealms.saga.Craft.SHADOW;
            };
            if (player.getRandom().nextInt(5) == 0) craft = dragonrealms.saga.Craft.ROAD;
            int before = soul.level;
            if (!dragonrealms.saga.Sagas.earn(player.level().getServer(), soul, craft, xp * (behind ? 4 : 1.5F) * Charms.learns(body))) continue;
            body.grown();
            if (soul.level <= before) continue;
            player.sendOverlayMessage(text("news.level", soul.shortName(), soul.level).withColor(0xE8C878));
            // the player chooses for this one: there is something to choose
            if (body.saga().points() > 0) player.sendSystemMessage(text("news.point", soul.title(), body.saga().points()).withColor(0xE8D8A8));
        }
    }

    // ---- orders

    /** Somebody without a body is told to wait: where they were the last time, or some steps away from the player. */
    private static BlockPos waits(ServerPlayer player, Soul soul) {
        if (soul.in(player.level()) && soul.at.pos().distToCenterSqr(player.position()) < 60 * 60 && Ground.stands(player.level(), soul.at.pos())) return soul.at.pos();
        Vec3 at = Berth.of(player.level(), player).arrive(null, 0);
        return at == null ? player.blockPosition() : BlockPos.containing(at.x, at.y + 0.2, at.z);
    }

    static void order(ServerPlayer player, Soul soul, Soul.Order order, @Nullable BlockPos at) {
        soul.order = order;
        soul.post = order == Soul.Order.FOLLOW ? null : GlobalPos.of(player.level().dimension(), at != null ? at.immutable() : soul.body != null ? soul.body.entity().blockPosition() : waits(player, soul));
        if (soul.body instanceof Companion body) {
            body.chores.stop();
            // at once, whatever they were at: also out of a fight, an idea or a pastime
            body.battle.order(null);
            body.battle.stop();
            body.battle.calm(order == Soul.Order.FOLLOW ? 70 : 30);
            Ideas.drop(body);
            body.wits.drop();
            if (body.isSleeping()) body.stopSleeping();
            body.stride.hands.halt();
            body.stride.stop();
            Berth.of(player.level(), player).forget(body);
        }
        Bonds.of(player).setDirty();
    }

    /** To their own house or that of the player: they wait there, and still belong to the band. */
    static void home(ServerPlayer player, Soul soul) {
        GlobalPos home = soul.house != null ? soul.house : Bonds.of(player).hearth(player.getUUID());
        if (home == null) {
            if (soul.body instanceof Companion body) Said.tell(body, Said.pick("bond.dragon_realms.no.home", body.getRandom()));
            return;
        }
        if (soul.body instanceof Companion body) {
            Said.tell(body, Said.pick("bond.dragon_realms.yes.home", body.getRandom()));
            ServerLevel level = (ServerLevel) body.level();
            level.sendParticles(ParticleTypes.POOF, body.getX(), body.getY(0.5), body.getZ(), 14, 0.3, 0.6, 0.3, 0.02);
        }
        order(player, soul, Soul.Order.WAIT, home.pos());
        soul.post = home;
        soul.at = home;
        if (soul.body != null) soul.body.entity().discard();
    }

    /** "Over here!": wherever they are, those who can come at once. */
    static void call(ServerPlayer player) {
        player.level().playSound(null, player, Chimes.WHISTLE, net.minecraft.sounds.SoundSource.PLAYERS, 1, 1);
        int slot = 0;
        boolean room = true;
        for (Soul soul : Bonds.of(player).band(player.getUUID())) {
            if (soul.hurt > 0 || soul.down > 0) continue;
            order(player, soul, Soul.Order.FOLLOW, null);
            if (!(soul.body instanceof Companion body) || body.level() != player.level() || body.distanceToSqr(player) > 24 * 24) room &= bring(player, soul, slot);
            slot++;
        }
        if (!room) player.sendOverlayMessage(text("no.room").withColor(0xE8D8A8));
        Orders.heard(player, Bonds.of(player).band(player.getUUID()), Orders.CALL, null, player.blockPosition());
    }

    // ---- what the player sees of them

    /** how much life each of them has at most, from the last time that they had a body */
    private static final java.util.Map<Long, Float> MOST = new java.util.HashMap<>();

    private static void send(ServerPlayer player, List<Soul> band) {
        List<BondNet.Mate> all = new ArrayList<>();
        long now = player.level().getGameTime();
        for (Soul soul : band) {
            Companion body = soul.body instanceof Companion c && !c.isRemoved() ? c : null;
            if (body != null) MOST.put(soul.id, body.getMaxHealth());
            Trip trip = soul.trip;
            if (trip != null) {
                all.add(new BondNet.Mate(soul.id, body == null ? -1 : body.getId(), soul.shortName(), soul.guise.pack(), 0, 0, soul.level, BondNet.AWAY, (int) Math.max(0, (trip.back() - Expeditions.now(player.level().getServer())) / 20), true, 0, 0, 0, soul.stance.ordinal(), 0, trip.much(), trip.what()));
                continue;
            }
            int state = soul.hurt > 0 ? BondNet.HURT : soul.down > 0 ? BondNet.FALLEN : body == null && soul.order == Soul.Order.FOLLOW ? BondNet.APART : body != null && body.battle.on() ? BondNet.FIGHTS : body != null && body.chores.busy() ? BondNet.WORKS : soul.order == Soul.Order.WAIT ? BondNet.WAITS : soul.order == Soul.Order.GUARD ? BondNet.GUARDS : BondNet.FOLLOWS;
            int left = soul.hurt > 0 ? (int) ((soul.hurt - now) / 20) : soul.down > 0 ? (int) ((soul.down - now) / 20) : 0;
            BlockPos at = body != null ? body.blockPosition() : soul.at != null ? soul.at.pos() : BlockPos.ZERO;
            boolean here = body != null && body.level() == player.level() || body == null && soul.in(player.level());
            all.add(new BondNet.Mate(soul.id, body == null ? -1 : body.getId(), soul.shortName(), soul.guise.pack(), body == null ? Math.max(0, soul.health) : body.getHealth(), body == null ? MOST.getOrDefault(soul.id, 0F) : body.getMaxHealth(), soul.level, state, left, here, at.getX(), at.getZ(),
                    body == null ? 0 : body.battle.style().ordinal(), soul.stance.ordinal() | (soul.lights ? 4 : 0) | (soul.picks ? 8 : 0) | (body != null && body.battle.dual() ? 16 : 0),
                    body == null ? 0 : body.busy().ordinal(), body == null || !body.chores.busy() ? 0 : body.chores.got(), ""));
        }
        BondNet.Frames frames = new BondNet.Frames(all);
        if (frames.equals(SENT.put(player.getUUID(), frames))) return;
        PacketDistributor.sendToPlayer(player, frames);
    }
}
