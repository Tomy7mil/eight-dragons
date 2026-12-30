package dragonrealms.bond;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.people.Age;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * The basket of a child. While somebody is on the way it says how long it still takes, and when the time has come nothing happens until one uses it: whoever is in the middle of a fight has
 * other things to do. Later a small one sleeps in it on journeys. What counts is in the book of the family; this is only the handle, so nobody can lose a child with it: it comes back.
 */
public final class Nest extends Item {
    /** @param tie the soul with whom one expects it, or 0; soul: who sleeps in it, or 0; left: minutes that are missing; name: of who sleeps in it */
    public record Of(long tie, long soul, int left, String name) {
        static final Codec<Of> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("tie", 0L).forGetter(Of::tie), Codec.LONG.optionalFieldOf("soul", 0L).forGetter(Of::soul),
                Codec.INT.optionalFieldOf("left", 0).forGetter(Of::left), Codec.STRING.optionalFieldOf("name", "").forGetter(Of::name)).apply(i, Of::new));
        static final StreamCodec<ByteBuf, Of> STREAM = StreamCodec.composite(ByteBufCodecs.VAR_LONG, Of::tie, ByteBufCodecs.VAR_LONG, Of::soul, ByteBufCodecs.VAR_INT, Of::left, ByteBufCodecs.STRING_UTF8, Of::name, Of::new);

        String look() {
            return this.soul != 0 ? "baby" : this.left > 0 ? "wait" : "ready";
        }
    }

    private static final int CALM = 100;

    Nest(Properties properties) {
        super(properties);
    }

    // ---- the handle

    private static ItemStack stack(Of of) {
        ItemStack stack = new ItemStack(BondContent.NEST.get());
        write(stack, of);
        return stack;
    }

    private static void write(ItemStack stack, Of of) {
        stack.set(BondContent.NEST_OF.get(), of);
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(of.look()), List.of()));
        if (of.soul == 0 && of.left == 0) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        else stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
    }

    @Nullable
    static Of of(ItemStack stack) {
        return stack.getItem() instanceof Nest ? stack.get(BondContent.NEST_OF.get()) : null;
    }

    private static boolean has(ServerPlayer player, long tie, long soul) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (of(player.getInventory().getItem(i)) instanceof Of o && o.tie == tie && o.soul == soul) return true;
        return of(player.containerMenu.getCarried()) instanceof Of o && o.tie == tie && o.soul == soul;
    }

    /** Every five seconds: whatever should be in the inventory is there, however it got lost. */
    static void tick(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        Bonds bonds = Bonds.of(player);
        for (var e : List.copyOf(bonds.ties(player.getUUID()).entrySet())) if (e.getKey() != Nursery.US && Nursery.expecting(e.getValue()) >= 0 && !has(player, e.getKey(), 0)) player.getInventory().add(stack(new Of(e.getKey(), 0, Family.left(player, e.getKey(), e.getValue()), "")));
        if (Kinship.left(player) >= 0 && !has(player, Nursery.US, 0)) player.getInventory().add(stack(new Of(Nursery.US, 0, Kinship.left(player), "")));
        for (Soul soul : List.copyOf(bonds.souls())) {
            if (soul.birth == null || soul.birth.nest == null || !soul.birth.nest.equals(player.getUUID())) continue;
            // it has grown out of it
            if (soul.birth.age != Age.BABY) out(player, soul, true);
            else if (!has(player, 0, soul.id)) player.getInventory().add(stack(new Of(0, soul.id, 0, soul.name)));
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, @Nullable EquipmentSlot slot) {
        if (!(holder instanceof ServerPlayer player) || (player.tickCount + player.getId()) % 40 != 0) return;
        Of of = of(stack);
        Of now = of == null ? null : now(player, of);
        if (now == null || twice(player, stack, now)) stack.shrink(1);
        else if (!now.equals(of)) write(stack, now);
    }

    /** What it should say now, or null if it is about nothing any more. */
    @Nullable
    private static Of now(ServerPlayer player, Of of) {
        Bonds bonds = Bonds.of(player);
        if (of.soul != 0) {
            Soul soul = bonds.soul(of.soul);
            return soul == null || soul.birth == null || !player.getUUID().equals(soul.birth.nest) ? null : new Of(0, of.soul, 0, soul.name);
        }
        if (of.tie == Nursery.US) return Kinship.left(player) < 0 ? null : new Of(Nursery.US, 0, Kinship.left(player), "");
        Tie tie = bonds.ties(player.getUUID()).get(of.tie);
        return tie == null || Nursery.expecting(tie) < 0 ? null : new Of(of.tie, 0, Family.left(player, of.tie, tie), "");
    }

    /** One that lay in a chest while a new one was made. */
    private static boolean twice(ServerPlayer player, ItemStack stack, Of of) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack other = player.getInventory().getItem(i);
            if (other == stack) return false;
            if (of(other) instanceof Of o && o.tie == of.tie && o.soul == of.soul) return true;
        }
        return false;
    }

    // ---- in and out

    /** Somebody wants something from the player now, or did a moment ago. */
    static boolean danger(ServerPlayer player) {
        if (player.getLastHurtByMob() != null && player.tickCount - player.getLastHurtByMobTimestamp() < CALM) return true;
        return !player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(16, 8, 16), m -> m instanceof Enemy && m.isAlive() && m.getTarget() == player).isEmpty();
    }

    /** The small one goes to sleep in the basket of that parent. */
    static void in(ServerPlayer player, Child baby) {
        Soul soul = baby.bond();
        if (soul == null || soul.birth == null) return;
        soul.birth.nest = player.getUUID();
        baby.stopRiding();
        baby.discard();
        player.getInventory().add(stack(new Of(0, soul.id, 0, soul.name)));
        Bonds.of(player).setDirty();
    }

    /** Whoever goes where no child should be: the baby in their arms goes into the basket, and one on their shoulders goes home. */
    public static void tuck(ServerPlayer player) {
        for (var e : List.copyOf(player.getPassengers())) if (e instanceof Child child) Nursery.away(player, child);
    }

    /** ...and out of it again: into the arms, or beside the player if it has grown too big for that. */
    static void out(ServerPlayer player, Soul soul, boolean down) {
        Child child = Nursery.beside(player, soul);
        if (child == null) return;
        soul.birth.nest = null;
        Bonds.of(player).setDirty();
        if (!down) child.startRiding(player, true, true);
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        Of of = of(stack) instanceof Of o ? now(player, o) : null;
        if (of == null) {
            stack.shrink(1);
            return InteractionResult.CONSUME;
        }
        if (of.left > 0) say(player, Words.text("nest.wait", of.left));
        else if (danger(player)) say(player, Words.text("nest.danger"));
        else if (of.soul != 0) {
            Soul soul = Bonds.of(player).soul(of.soul);
            stack.shrink(1);
            out(player, soul, player.isSecondaryUseActive());
        } else if (Bonds.of(player).hearth(player.getUUID()) == null) say(player, Words.text("baby.home"));
        else {
            stack.shrink(1);
            if (of.tie == Nursery.US) Kinship.born(player);
            else Nursery.born(player, of.tie);
        }
        return InteractionResult.CONSUME;
    }

    private static void say(ServerPlayer player, Component text) {
        player.sendOverlayMessage(text.copy().withColor(0xE9D8B0));
    }

    // ---- it stays with its parent

    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        return false;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean moved) {
        return moved || before.getItem() != now.getItem();
    }

    @Override
    public Component getName(ItemStack stack) {
        Of of = of(stack);
        return of == null || of.name.isEmpty() ? super.getName(stack) : Words.text("nest.of", of.name);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        Of of = of(stack);
        String key = of == null ? "wait" : of.look();
        if (key.equals("wait")) out.accept(Words.text("nest.tip.wait", of == null ? 0 : of.left).withStyle(ChatFormatting.GRAY));
        else out.accept(Words.text("nest.tip." + key).withStyle(key.equals("ready") ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        out.accept(Words.text("nest.tip.use." + key).withStyle(ChatFormatting.DARK_GRAY));
    }
}
