package dragonrealms.tale;

import dragonheroes.Race;
import dragonheroes.tale.Story;
import dragonheroes.tale.Tale;
import dragonheroes.tale.Tales;
import dragonrealms.DragonRealms;
import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Guise;
import dragonrealms.people.Said;
import dragonrealms.people.Talk;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Somebody of the story: the chronicler, the seller of maps or the clockmaker. They are there for whoever has to speak with them and nothing can happen to them; when they
 * have said what they had to say they go away, and come back when they are needed.
 */
public final class Teller extends Citizen {
    public static final long CASILDA = 0x7CA51DAL, LOPE = 0x7107EL, CLOCK = 0x7A25E1L;
    /** how long they stay when they are not needed any more, in ticks */
    private static final int STAY = 2400;

    /** the scene that they are here for */
    private String scene = "";
    /** has come along with whoever has something to say */
    private boolean guest;
    /** until which tick somebody still has to speak with them */
    private int needed;
    /** the last words have been said: nothing more to do here */
    private int leaves = Integer.MAX_VALUE;

    public Teller(EntityType<? extends Teller> type, Level level) {
        super(type, level);
    }

    static long soul(String who) {
        return switch (who) {
            case "casilda" -> CASILDA;
            case "lope" -> LOPE;
            default -> CLOCK;
        };
    }

    void play(Story.Scene scene, String who) {
        this.scene = scene.id();
        this.guest = !who.equals(scene.who());
        long soul = soul(who);
        this.become(new Guise(soul == LOPE ? Job.HUNTER : soul == CLOCK ? Job.MERCHANT : Job.MAGE, Race.HUMAN, Faith.OLD, Kind.TOWN, soul == CASILDA, 0, 0, 0, 0, soul));
        this.setCustomName(Component.translatable("tale.dragon_heroes.name." + who));
        this.needed = this.tickCount + 200;
    }

    String scene() {
        return this.scene;
    }

    boolean guest() {
        return this.guest;
    }

    /** Somebody still has to speak with this one. */
    void need() {
        this.needed = this.tickCount + 200;
    }

    /** The name that the texts have for them. */
    private String who() {
        return this.soul() == CASILDA ? "casilda" : this.soul() == LOPE ? "lope" : "clock";
    }

    // ---- nobody whom anything can happen to

    @Override
    protected void strengthen() {
    }

    @Override
    public boolean fair() {
        return false;
    }

    @Override
    public boolean fights() {
        return false;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean sees(LivingEntity somebody) {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public boolean shouldShowName() {
        return true;
    }

    @Override
    public MutableComponent calling() {
        return Component.translatable("tale.dragon_heroes.calling." + this.who());
    }

    // ---- what they do

    @Override
    protected void customServerAiStep(ServerLevel level) {
        ServerPlayer talks = this.visitor();
        if (talks != null && (!talks.isAlive() || talks.hasDisconnected() || talks.distanceToSqr(this) > 64)) Talk.shut(this);
        Player near = level.getNearestPlayer(this, 14);
        if (near != null) {
            this.getLookControl().setLookAt(near, 20, 40);
            float turn = this.yawTo(near.position()), off = net.minecraft.util.Mth.wrapDegrees(turn - this.getYRot());
            if (Math.abs(off) > 35) this.setYRot(this.getYRot() + Math.clamp(off, -9, 9));
        }
        if (this.tickCount % 10 != 0) return;
        this.act(talks != null ? Act.TALK : near != null && near.distanceToSqr(this) < 36 ? Act.IDLE : this.soul() == CASILDA ? Act.WRITE : this.soul() == LOPE ? Act.LOOK : Act.COUNT);
        boolean clock = this.soul() == CLOCK && !this.guest;
        if (talks != null) return;
        // the clockmaker goes when he has finished; the others do not leave while one is looking
        if (this.tickCount - (clock ? 30 : STAY) > this.leaves || this.tickCount > this.needed + (clock ? 100 : STAY)) if (clock || near == null || near.distanceToSqr(this) > 24 * 24) this.leave(level);
    }

    private void leave(ServerLevel level) {
        if (this.soul() == CLOCK) this.puff(level);
        this.discard();
    }

    /** One tick of a clock, and the air closes. */
    void puff(ServerLevel level) {
        level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY(0.55), this.getZ(), 26, 0.25, 0.7, 0.25, 0.02);
        level.playSound(null, this, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.NEUTRAL, 1, 1.6F);
        level.playSound(null, this, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1, 0.6F);
    }

    /** The end of the story: bells, and light in the sky. */
    private void feast(ServerLevel level) {
        level.playSound(null, this, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 2, 0.9F);
        ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
        stack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(new FireworkExplosion(FireworkExplosion.Shape.STAR, IntList.of(0xE8C878, 0x9AC8E8), IntList.of(0xFFFFFF), true, true), new FireworkExplosion(FireworkExplosion.Shape.LARGE_BALL, IntList.of(0xF4ECD8), IntList.of(0xE8C878), true, false))));
        for (int i = 0; i < 5; i++) {
            double turn = i * Math.PI * 0.4, x = this.getX() + Math.cos(turn) * 5, z = this.getZ() + Math.sin(turn) * 5;
            if (level.canSeeSky(net.minecraft.core.BlockPos.containing(x, this.getY() + 1, z))) level.addFreshEntity(new FireworkRocketEntity(level, x, this.getY() + 1, z, stack));
        }
    }

    // ---- what they say

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer who)) return InteractionResult.SUCCESS;
        Story.Scene scene = Story.scene(this.scene);
        if (this.guest) {
            Said.tell(this, Component.translatable("tale.dragon_heroes.guest." + this.who()));
            return InteractionResult.SUCCESS;
        }
        if (scene == null || Tale.of(who).state() != Tale.ON) {
            Said.tell(this, Component.translatable("tale.dragon_heroes.stranger." + this.who()));
            return InteractionResult.SUCCESS;
        }
        if (this.visitor() == null) Talk.address(who, this, this.node(who, scene, "start"));
        else if (this.visitor() != who) who.sendOverlayMessage(Component.translatable("talk.dragon_realms.busy.other", this.getDisplayName(), this.visitor().getDisplayName()).withColor(0xE9E0CE));
        return InteractionResult.SUCCESS;
    }

    /** What is said at one point of the scene; without anything to answer it is the end of it. */
    private Talk.Answer node(ServerPlayer player, Story.Scene scene, String id) {
        Story.Node node = scene.nodes().get(id);
        String key = "tale.dragon_heroes.scene." + scene.id() + "." + id;
        boolean none = node.by().endsWith("+1");
        Component line = Component.translatable(node.by().isEmpty() ? key : key + "." + (none ? 1 + Math.min(1, Tale.of(player).count(node.by().substring(0, node.by().length() - 2))) : Math.max(1, Tale.of(player).count(node.by()))));
        if (node.choices().isEmpty()) {
            Tales.seen(player, scene.id());
            this.leaves = this.tickCount;
            if (scene.id().equals("home") && this.level() instanceof ServerLevel level) this.feast(level);
            // the last words can be read in peace
            return Talk.Answer.ask(line, List.of());
        }
        List<Talk.Choice> choices = new ArrayList<>();
        for (int i = 0; i < node.choices().size(); i++) {
            Story.Choice c = node.choices().get(i);
            choices.add(new Talk.Choice(DragonRealms.id("tale/" + id + "/" + i), Component.translatable(key + ".to." + i), null, true, () -> {
                if (!c.act().isEmpty()) Tales.answer(player, c.act());
                return this.node(player, scene, c.to());
            }));
        }
        return Talk.Answer.ask(line, choices);
    }
}
