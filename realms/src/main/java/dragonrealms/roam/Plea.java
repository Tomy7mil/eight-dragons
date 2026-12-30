package dragonrealms.roam;

import dragonrealms.bond.Friendship;
import dragonrealms.bond.Ground;
import dragonrealms.bond.Stride;
import dragonrealms.people.Act;
import dragonrealms.people.Deed;
import dragonrealms.people.Folks;
import dragonrealms.people.Minds;
import dragonrealms.people.Said;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.Random;
import java.util.UUID;

/** Now and then it is they who need somebody: one of them is badly hurt, has got lost, or something is too strong for them. If nobody helps, they manage in the end. */
final class Plea {
    enum Kind {
        HURT, LOST, BEAST;

        String id() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    /** of every hundred parties that appear */
    static int CHANCE = 9;

    private final Guide g;
    private final Kind kind;
    /** the one who lies somewhere */
    @Nullable
    final Wanderer whom;
    @Nullable
    final Mob beast;
    /** the player who has said yes */
    @Nullable
    UUID helper;
    private int time;
    private boolean over;

    private Plea(Guide g, Kind kind, @Nullable Wanderer whom, @Nullable Mob beast) {
        this.g = g;
        this.kind = kind;
        this.whom = whom;
        this.beast = beast;
    }

    Kind kind() {
        return this.kind;
    }

    /** only to try things out: what the next party that appears has got into */
    @Nullable
    static Kind forced;

    /** Not often, and never those who rob others or are sent somewhere. */
    @Nullable
    static Plea maybe(Guide g) {
        Kind kind = forced;
        forced = null;
        RandomSource dice = g.level.getRandom();
        if (kind == null) {
            if (g.party.outlaw || g.party.goal != null || g.party.stage == Party.Stage.CAMP || g.folk.size() < 2 || !g.party.fellows.isEmpty() || g.party.tally(Party.Tally.NIGHTS) < 0 || dice.nextInt(100) >= CHANCE) return null;
            kind = Kind.values()[dice.nextInt(3)];
        }
        return begin(g, kind);
    }

    @Nullable
    static Plea begin(Guide g, Kind kind) {
        if (g.head == null || g.folk.size() < 2) return null;
        Wanderer whom = g.folk.getLast() == g.head ? g.folk.getFirst() : g.folk.getLast();
        switch (kind) {
            case HURT -> {
                whom.setHealth(whom.getMaxHealth() * 0.15F);
                whom.begin(new Lies());
                return new Plea(g, kind, whom, null);
            }
            case LOST -> {
                BlockPos at = away(g, 55, 90);
                if (at == null) return null;
                whom.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, whom.getYRot(), 0);
                whom.setHealth(whom.getMaxHealth() * 0.4F);
                whom.begin(new Lies());
                return new Plea(g, kind, whom, null);
            }
            default -> {
                BlockPos at = away(g, 24, 36);
                Mob beast = at == null ? null : beast(g, at);
                return beast == null ? null : new Plea(g, kind, null, beast);
            }
        }
    }

    @Nullable
    static BlockPos away(Guide g, int least, int most) {
        RandomSource dice = g.level.getRandom();
        for (int i = 0; i < 24; i++) {
            double turn = dice.nextDouble() * Math.PI * 2, far = least + dice.nextInt(most - least);
            BlockPos at = Ways.ground(g.level, g.head.getX() + Math.cos(turn) * far, g.head.getZ() + Math.sin(turn) * far);
            if (at == null || !g.level.getFluidState(at).isEmpty() || Math.abs(at.getY() - g.head.getY()) > 18 || !Ground.stands(g.level, at) || !g.level.isPositionEntityTicking(at)) continue;
            if (Folks.unseen(g.level, Vec3.atCenterOf(at)) && Parties.near(g.level, Vec3.atCenterOf(at)) > 20) return at;
        }
        return null;
    }

    /** Something with a name, of the strength of the player who is closest. */
    @Nullable
    static Mob beast(Guide g, BlockPos at) {
        ServerPlayer near = null;
        for (ServerPlayer p : g.level.players()) if (!p.isSpectator() && (near == null || p.distanceToSqr(g.head) < near.distanceToSqr(g.head))) near = p;
        int strength = near == null ? 6 : Threat.of(near);
        RandomSource dice = g.level.getRandom();
        EntityType<? extends Mob> kind = strength > 22 && dice.nextInt(3) == 0 ? EntityTypes.RAVAGER : strength > 12 && dice.nextInt(3) == 0 ? EntityTypes.VINDICATOR : dice.nextBoolean() ? EntityTypes.HUSK : EntityTypes.SPIDER;
        Mob mob = kind.create(g.level, EntitySpawnReason.EVENT);
        if (mob == null) return null;
        mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, dice.nextFloat() * 360, 0);
        mob.finalizeSpawn(g.level, g.level.getCurrentDifficultyAt(at), EntitySpawnReason.EVENT, null);
        if (mob.isBaby()) mob.setBaby(false);
        mob.setCustomName(Component.translatable("roam.dragon_realms.beast." + dice.nextInt(6)));
        mob.addTag(Guide.TAG);
        mob.setPersistenceRequired();
        if (mob.getAttribute(Attributes.SCALE) != null) mob.getAttribute(Attributes.SCALE).setBaseValue(kind == EntityTypes.RAVAGER ? 1 : 1.45);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(mob.getMaxHealth(), 34 + strength * 4));
        mob.setHealth(mob.getMaxHealth());
        return g.level.addFreshEntity(mob) ? mob : null;
    }

    /** Twice in a second. @return false once it is over */
    boolean think() {
        this.time += 10;
        if (this.over) return false;
        ServerPlayer helper = this.helper == null ? null : this.g.level.getServer().getPlayerList().getPlayer(this.helper);
        switch (this.kind) {
            case HURT -> {
                if (this.whom.isRemoved() || this.whom.party != this.g.party) return false;
                if (this.whom.doing() == null) this.whom.begin(new Lies());
                // the others look after the wound
                for (Wanderer w : this.g.folk) if (w != this.whom && w.idle() && Folks.visitor(w) == null && !this.g.meetings.busy(w)) w.begin(this.time % 400 < 200 ? new Beside(this.whom) : new Work.Stands(Act.LOOK, 100));
                if (this.time > 5000) return this.managed();
            }
            case LOST -> {
                if (this.whom.isRemoved() || this.whom.party != this.g.party) return false;
                if (this.g.head != null && this.whom != this.g.head && this.whom.distanceToSqr(this.g.head) < 90) {
                    if (helper != null) this.thanks(helper);
                    else this.g.speak("found");
                    this.whom.begin(null);
                    return false;
                }
                if (this.whom.doing() == null) this.whom.begin(helper != null && helper.distanceToSqr(this.whom) < 100 ? new Led(this.helper) : new Lies());
                if (this.time > 7000) return this.managed();
            }
            case BEAST -> {
                if (!this.beast.isAlive()) {
                    if (helper != null || this.beast.getKillCredit() instanceof ServerPlayer p && (helper = p) != null) this.thanks(helper);
                    else this.g.speak("won");
                    return false;
                }
                if (this.beast.isRemoved()) return false;
                boolean ready = helper != null && helper.distanceToSqr(this.beast) < 24 * 24;
                if (ready || this.time > 5000) {
                    if (this.beast.getTarget() == null && this.g.head != null) this.beast.setTarget(ready ? helper : this.g.head);
                    for (Wanderer w : this.g.folk) if (!w.down() && !w.battle.on() && w.distanceToSqr(this.beast) < 40 * 40) w.battle.order(this.beast);
                } else if (helper != null && this.g.head != null && helper.distanceToSqr(this.g.head) < 30 * 30) {
                    // together towards it
                    for (Wanderer w : this.g.folk) if (w.idle()) w.begin(new Ways.Goes(this.beast.position(), 17, Stride.WALK));
                }
                if (this.time > 9000) return this.managed();
            }
        }
        return true;
    }

    private boolean managed() {
        if (this.whom != null) {
            this.whom.begin(null);
            this.whom.setHealth(this.whom.getMaxHealth() * 0.6F);
            if (this.kind == Kind.LOST && this.g.head != null && this.whom.unseen(this.g.level)) {
                Vec3 at = Ways.spread(this.g.level, this.g.head.blockPosition(), 3).getLast();
                if (Folks.unseen(this.g.level, at)) this.whom.snapTo(at.x, at.y, at.z, 0, 0);
            }
        }
        this.close();
        this.g.speak("managed");
        return false;
    }

    void close() {
        if (this.beast != null && this.beast.isAlive()) this.beast.discard();
    }

    /** Drinks that close wounds. */
    static boolean cures(ItemStack stack) {
        var potion = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        if (potion != null) for (var e : potion.getAllEffects()) if (e.is(net.minecraft.world.effect.MobEffects.INSTANT_HEALTH) || e.is(net.minecraft.world.effect.MobEffects.REGENERATION)) return true;
        return false;
    }

    /** What is in the hand, or in the bag, that would do somebody good who bleeds. */
    static ItemStack remedy(ServerPlayer player) {
        ItemStack best = ItemStack.EMPTY;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (cures(s)) return s;
            if (best.isEmpty() && s.has(net.minecraft.core.component.DataComponents.FOOD) && s.get(net.minecraft.core.component.DataComponents.FOOD).nutrition() >= 5 && !s.is(net.minecraft.world.item.Items.GOLDEN_APPLE) && !s.is(net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE)) best = s;
        }
        return best;
    }

    /** The player gives something for the wound. */
    void cure(ServerPlayer player) {
        ItemStack stack = remedy(player);
        if (stack.isEmpty() || this.whom == null) return;
        if (!player.isCreative()) stack.shrink(1);
        this.whom.setHealth(this.whom.getMaxHealth() * 0.8F);
        this.whom.begin(null);
        this.g.level.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, this.whom.getX(), this.whom.getY(1), this.whom.getZ(), 6, 0.3, 0.3, 0.3, 0);
        this.g.level.playSound(null, this.whom, net.minecraft.sounds.SoundEvents.GENERIC_DRINK.value(), net.minecraft.sounds.SoundSource.NEUTRAL, 0.7F, 1);
        this.thanks(player);
    }

    /** Nobody forgets this. */
    private void thanks(ServerPlayer player) {
        this.over = true;
        this.helper = player.getUUID();
        Wanderer who = this.whom != null && this.kind != Kind.LOST ? this.whom : this.g.head;
        if (who == null) return;
        Said.tell(who, Speech.any(who, "thanks", player.getGameProfile().name()));
        for (Wanderer w : this.g.folk) Minds.remember(player, w.soul(), w == this.whom ? Deed.SAVED : Deed.HELPED);
        this.g.meetings.met(player, "friend", null);
        Meetings.One o = this.g.meetings.one(player);
        o.stage = Meetings.Stage.KNOWN;
        o.mood = Meetings.Mood.WARM;
        if (this.g.party.home != null) this.g.party.news.merge(player.getUUID(), 12, Integer::sum);
        ItemStack gift = Friendship.present(who, new Random(this.g.level.getGameTime()));
        Speech.reward(player, who, gift);
        dragonheroes.Chronicle.learn(player, "travellers");
        for (Wanderer w : this.g.folk) if (w != who && w.idle()) w.begin(new Work.Stands(Act.CHEER, 60));
    }

    /** Lies there and does not get up without help. */
    static final class Lies implements Doing {
        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (!w.stride.idle()) w.stride.stop();
            w.act(Act.DOWN);
            if (w.tickCount % 60 == 0) level.sendParticles(net.minecraft.core.particles.ParticleTypes.DAMAGE_INDICATOR, w.getX(), w.getY(0.4), w.getZ(), 1, 0.1, 0.1, 0.1, 0);
            if (w.tickCount % 260 == 40 && Parties.near(level, w.position()) < 34) w.say("roam.dragon_realms.groan");
            return true;
        }

        @Override
        public dragonrealms.people.Busy busy(Wanderer w) {
            return dragonrealms.people.Busy.WOUNDED;
        }

        @Override
        public void end(Wanderer w) {
            w.act(Act.IDLE);
        }
    }

    /** On a knee, with both hands on the wound. */
    private record Beside(Wanderer whom) implements Doing {
        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (this.whom.isRemoved() || !(this.whom.doing() instanceof Lies) || w.getRandom().nextInt(500) == 0) return false;
            if (w.distanceToSqr(this.whom) > 3) {
                w.stride.go(this.whom.position(), Stride.WALK, 1);
                return true;
            }
            w.stride.stop();
            w.turn(this.whom.position(), 20);
            w.act(Act.KNEEL_AID);
            return true;
        }

        @Override
        public void end(Wanderer w) {
            w.act(Act.IDLE);
        }
    }

    /** Behind the player who has found them, back to the others. */
    private record Led(UUID player) implements Doing {
        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(this.player);
            if (p == null || p.level() != level || p.distanceToSqr(w) > 40 * 40) return false;
            w.stride.watch(p);
            w.stride.follow(level, p, 0);
            return true;
        }
    }
}
