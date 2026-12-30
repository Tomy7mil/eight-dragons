package dragonrealms.date;

import dragonrealms.bond.Dear;
import dragonrealms.people.Act;
import dragonrealms.people.People;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Two players who sit down together: side by side wherever they are, at a table with something to eat, or on a blanket in some beautiful place that both walk to. They look and speak
 * as they like meanwhile, and whoever crouches gets up.
 */
public final class Company extends Scene {
    public enum Kind {SIT, MEAL, OUTING}

    /** ticks: how long one has to get there, and how long one has to stay for it to do some good */
    private static final int COMES = 9600, STAYS = 600;

    private final Kind kind;
    private final Venue venue;
    private final ItemStack food;
    /** by player: which seat, and when the glass was lifted */
    private final Map<UUID, Integer> places = new HashMap<>(), glasses = new HashMap<>();
    private boolean coming, fed, glad;
    private int since;

    private Company(ServerPlayer one, ServerPlayer two, Kind kind, Venue venue, ItemStack food) {
        super(one.level(), one);
        this.players.add(two);
        this.kind = kind;
        this.venue = venue;
        this.food = food;
        this.coming = kind == Kind.OUTING;
        this.places.put(one.getUUID(), 0);
        this.places.put(two.getUUID(), 1);
        venue.lay(this.level, this.props, false);
        if (kind == Kind.MEAL) this.serve();
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("friend.dragon_realms." + key, with);
    }

    // ---- for package friends

    /** The body of a player does something for a moment, for everybody who sees it. */
    public static void gesture(ServerPlayer player, Act act, int ticks) {
        DateNet.pose(player, act, ticks);
    }

    public static void still(ServerPlayer player) {
        DateNet.still(player);
    }

    /** @return why it is not possible, or null if it has begun */
    @Nullable
    public static Component begin(ServerPlayer one, ServerPlayer two, Kind kind, ItemStack food) {
        if (Dates.in(one) != null || Dates.in(two) != null || one.level() != two.level()) return text("bar.busy");
        ServerLevel level = one.level();
        Venue venue = switch (kind) {
            case SIT -> Venue.bare(level, one.position(), one.getYRot());
            case MEAL -> Venue.table(level, one.blockPosition(), 8, 2);
            case OUTING -> {
                int hour = dragonrealms.people.Folks.hour(level);
                boolean sky = hour > 11500 && hour < 22700;
                Venue v = Venue.view(level, one.blockPosition(), sky, hour);
                yield v != null ? v : Venue.near(level, one.blockPosition(), sky ? 90 : Float.NaN);
            }
        };
        if (kind == Kind.MEAL && venue == null) venue = Venue.near(level, one.blockPosition(), Float.NaN);
        if (venue == null) return text(kind == Kind.OUTING ? "outing.nowhere" : "noroom");
        Dates.begin(new Company(one, two, kind, venue, food));
        return null;
    }

    /** Lifts the glass, if that player sits somewhere with somebody. */
    public static boolean toast(ServerPlayer player) {
        if (!(Dates.in(player) instanceof Company c) || !c.seated(player)) return false;
        c.pose(player, c.venue.ground() ? Act.PICNIC_TOAST : Act.TOAST, 56, new ItemStack(People.MUG.get()));
        boolean both = c.glasses.entrySet().stream().anyMatch(e -> !e.getKey().equals(player.getUUID()) && c.t - e.getValue() < 70);
        c.glasses.put(player.getUUID(), c.t);
        c.level.playSound(null, player, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, both ? 1 : 0.6F, both ? 1.5F : 1.2F);
        if (both) {
            Vec3 m = c.venue.middle.add(0, c.venue.ground() ? 0.7 : 0.5, 0);
            c.level.sendParticles(ParticleTypes.WAX_ON, m.x, m.y, m.z, 8, 0.15, 0.1, 0.15, 0.6);
        }
        return true;
    }

    /** Whether that player sits with somebody now. */
    public static boolean sits(ServerPlayer player) {
        return Dates.in(player) instanceof Company c && c.seated(player);
    }

    /** What the small panel says while one is on the way. */
    DateNet.@Nullable Panel panel(ServerPlayer player) {
        if (!this.coming || this.seated(player)) return null;
        ServerPlayer other = this.players.stream().filter(p -> p != player).findFirst().orElse(player);
        return new DateNet.Panel(text("outing.panel", other.getDisplayName()), text(this.seated(other) ? "outing.waits" : "outing.go"), text("outing.place"), this.venue.pos(), true, this.seated(other) ? 2 : 1, false);
    }

    // ---- what goes on

    @Override
    boolean binds() {
        return !this.coming;
    }

    private Act rest() {
        return switch (this.venue.sort) {
            case SKY -> Act.LOUNGE;
            case BLANKET, BARE -> Act.PICNIC;
            default -> Act.SIT;
        };
    }

    private void pose(ServerPlayer p, Act act, int ticks, ItemStack hold) {
        DateNet.pose(p, act, ticks, this.venue.ground() ? 0.62F : 0.08F, this.venue.seats.get(this.places.get(p.getUUID())).yaw(), hold);
    }

    private boolean take(ServerPlayer p) {
        Venue.Seat s = this.venue.seats.get(this.places.get(p.getUUID()));
        if (this.seat(p, s.at().subtract(0, this.venue.ground() ? 0.62 : 0.08, 0), s.out()) == null) return false;
        if (!this.venue.ground()) this.bare(p, this.venue.tables);
        this.pose(p, this.rest(), 400, ItemStack.EMPTY);
        // the eyes go where the body looks: to who sits opposite, or to what there is to be seen
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition().add(s.look().scale(4)).add(0, this.kind == Kind.MEAL ? -0.5 : 0.1, 0));
        p.sendOverlayMessage(text("sit.how", Component.keybind("key.sneak")).withColor(0xE9D8B0));
        return true;
    }

    private void serve() {
        for (int i = 0; i < 2; i++) {
            Vec3 at = this.venue.plate(i);
            Venue.Seat s = this.venue.seats.get(i);
            if (!this.venue.ground()) this.props.block(at, Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState(), 0.36F, 0.045F, 0.36F, s.yaw(), 0);
            this.props.item(at.add(0, 0.035, 0), this.food.copyWithCount(1), 0.34F, s.yaw(), true);
            if (!this.venue.ground()) this.props.item(at.add(Vec3.directionFromRotation(0, s.yaw() + 90).scale(0.27)), new ItemStack(People.MUG.get()), 0.26F, s.yaw() + 25, false);
        }
    }

    @Override
    void play() {
        if (this.coming) {
            this.come();
            return;
        }
        if (this.t == 1) for (ServerPlayer p : List.copyOf(this.players)) if (!this.take(p)) {
            this.broken(null);
            return;
        }
        for (ServerPlayer p : List.copyOf(this.players)) if (!this.seated(p)) this.leave(p);
        if (this.players.isEmpty()) {
            this.clean();
            return;
        }
        this.since++;
        if (this.since % 200 == 0) for (ServerPlayer p : this.players) if (this.t - this.glasses.getOrDefault(p.getUUID(), -100) > 60) this.pose(p, this.rest(), 400, ItemStack.EMPTY);
        if (this.kind == Kind.MEAL) this.eat();
        if (this.players.size() == 2 && !this.glad && this.since > STAYS) {
            this.glad = true;
            for (ServerPlayer p : this.players) dragonrealms.bond.Kinship.together(p);
        }
    }

    private void come() {
        for (ServerPlayer p : List.copyOf(this.players)) {
            if (this.seated(p)) {
                if (this.t % 200 == 0) this.pose(p, this.rest(), 400, ItemStack.EMPTY);
                continue;
            }
            double far = p.position().distanceTo(this.venue.seats.get(this.places.get(p.getUUID())).at());
            if (far < 1.9 && p.onGround() && !p.isCrouching()) this.take(p);
            else if (far > 220) {
                this.off("outing.off");
                return;
            }
        }
        if (this.players.stream().allMatch(this::seated)) {
            this.coming = false;
            this.t = Math.max(this.t, 2);
        } else if (this.t > COMES) this.off("outing.off");
    }

    private void off(String why) {
        for (ServerPlayer p : this.players) Dear.tell(p, text(why));
        this.clean();
    }

    private void eat() {
        int g = this.since % 420;
        if (this.since > 900) return;
        if (g == 30) for (ServerPlayer p : this.players) this.pose(p, this.venue.ground() ? Act.PICNIC : Act.EAT, 84, this.food.copyWithCount(1));
        if (g > 30 && g < 114 && g % 16 == 9) this.level.playSound(null, this.venue.middle.x, this.venue.middle.y, this.venue.middle.z, SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.5F, 0.9F + this.level.getRandom().nextFloat() * 0.2F);
        if (g != 114) return;
        for (ServerPlayer p : this.players) this.pose(p, this.rest(), 400, ItemStack.EMPTY);
        if (this.fed) return;
        this.fed = true;
        var worth = this.food.get(DataComponents.FOOD);
        for (ServerPlayer p : this.players) {
            // in company it does one more good than alone
            p.getFoodData().eat((worth == null ? 4 : worth.nutrition()) + 2, 0.8F);
            p.heal(4);
        }
    }

    @Override
    void leave(ServerPlayer player) {
        super.leave(player);
        Dates.panel(player, null);
    }

    @Override
    void clean() {
        List<ServerPlayer> all = List.copyOf(this.players);
        super.clean();
        for (ServerPlayer p : all) if (!p.hasDisconnected()) Dates.panel(p, null);
    }

    @Override
    void broken(@Nullable ServerPlayer who) {
        if (this.coming && who != null) for (ServerPlayer p : this.players) if (p != who && !p.hasDisconnected()) Dear.tell(p, text("outing.off"));
        this.clean();
    }
}
