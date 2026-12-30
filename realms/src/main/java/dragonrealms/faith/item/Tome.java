package dragonrealms.faith.item;

import dragonheroes.Chimes;
import dragonrealms.DragonRealms;
import dragonrealms.faith.Altars;
import dragonrealms.faith.Devotion;
import dragonrealms.faith.Devotions;
import dragonrealms.faith.Grace;
import dragonrealms.faith.mob.Imp;
import dragonrealms.faith.mob.Sign;
import dragonrealms.realm.Faith;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/**
 * The book of prayers, that heals; the black one, that calls; the song of the old ones, that holds. One reads for a moment, and then it happens.
 * Everybody can read them but the enemies of their faith, whom they burn. The higher the rank in that faith, the more they do; next to one of its altars, half as much again.
 */
public class Tome extends Lored {
    private static final int READ = 36, NEAR = 6;
    public final Faith faith;

    public Tome(Properties properties, Faith faith) {
        super(properties);
        this.faith = faith;
    }

    private static String key(String what) {
        return "book." + what;
    }

    /** Something to read under the hand while it is read, another one each time. */
    private Component verse(Player player) {
        String key = "message." + DragonRealms.ID + ".verse." + this.faith.id() + ".";
        int n = 0;
        while (Language.getInstance().has(key + n)) n++;
        return Component.translatable(key + (n == 0 ? 0 : player.getRandom().nextInt(n))).withStyle(net.minecraft.ChatFormatting.ITALIC);
    }

    private boolean altar(Level level, BlockPos at) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-NEAR, -2, -NEAR), at.offset(NEAR, 3, NEAR))) if (Altars.isAltar(level.getBlockState(p), this.faith)) return true;
        return false;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        Faith own = Devotion.of(player).faith();
        if (own != null && this.faith.hates(own)) {
            if (player instanceof ServerPlayer reader) {
                reader.hurtServer(reader.level(), Grace.source(this.faith, reader, null), 1);
                Devotions.whisper(reader, key("burns"), own.title());
                level.playSound(null, player, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.6F, 1.3F);
                reader.getCooldowns().addCooldown(player.getItemInHand(hand), 40);
            }
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer reader) {
            reader.sendOverlayMessage(this.verse(player));
            level.playSound(null, player, Chimes.PAGE, SoundSource.PLAYERS, 0.8F, this.faith == Faith.SATANIC ? 0.7F : 1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return READ;
    }

    /** Dragon Motion opens it in both hands. */
    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (!(level instanceof ServerLevel server) || left % 4 != 0) return;
        double a = Math.toRadians(user.yBodyRot), x = user.getX() - Math.sin(a) * 0.5, z = user.getZ() + Math.cos(a) * 0.5;
        server.sendParticles(this.faith == Faith.CATHOLIC ? ParticleTypes.END_ROD : this.faith == Faith.SATANIC ? ParticleTypes.FLAME : ParticleTypes.HAPPY_VILLAGER, x, user.getY() + 1.1, z, 2, 0.25, 0.15, 0.25, 0.015);
        if (left == READ / 2) level.playSound(null, user, Chimes.PAGE, SoundSource.PLAYERS, 0.6F, this.faith == Faith.SATANIC ? 0.75F : 1.1F);
    }

    /** Closed before the end: nothing happens, and it says why. */
    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
        if (user instanceof ServerPlayer reader && left > 0) Devotions.whisper(reader, key("closed"));
        return false;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity user) {
        if (!(world instanceof ServerLevel level) || !(user instanceof ServerPlayer player)) return stack;
        Devotion d = Devotion.of(player);
        int rank = d.in(this.faith) ? d.rank() : 0;
        boolean altar = this.altar(level, player.blockPosition());
        float more = altar ? 1.5F : 1, power = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        int wait = player.isCreative() ? 20 : (400 - rank * 40) / (altar ? 2 : 1);
        boolean worn = true;
        Component told;
        switch (this.faith) {
            case CATHOLIC -> {
                Sign.put(level, Sign.Kind.PRAYER, this.faith, player, player.position(), 5, 0, 0, 50);
                float heal = (5 + rank * 1.5F) * more, own = 0;
                int others = 0;
                for (LivingEntity e : Grace.around(level, player.position(), 6, 3)) {
                    if (e != player && (Grace.canHit(player, e) || e instanceof Enemy)) continue;
                    boolean ill = e.getHealth() < e.getMaxHealth() || e.isOnFire() || e.hasEffect(MobEffects.POISON) || e.hasEffect(MobEffects.WITHER);
                    if (!ill) continue;
                    float had = e.getHealth();
                    e.clearFire();
                    e.removeEffect(MobEffects.POISON);
                    e.removeEffect(MobEffects.WITHER);
                    e.heal(heal);
                    if (e == player) own = Math.max(0.5F, e.getHealth() - had);
                    else others++;
                    level.sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + e.getBbHeight() + 0.2, e.getZ(), 3, 0.25, 0.1, 0.25, 0);
                }
                // in peace: the book rests only for a moment
                if (own == 0 && others == 0) {
                    wait = Math.min(wait, 100);
                    worn = false;
                    told = say("peace");
                } else told = own == 0 ? say("heals.others", others) : others == 0 ? say("heals.self", hearts(own)) : say("heals.all", hearts(own), others);
            }
            case SATANIC -> {
                if (player.isCrouching()) {
                    int count = rank >= 4 ? 3 : 2, time = (int) ((400 + rank * 100) * more);
                    Imp.call(level, player, count, time);
                    told = say("imps", count, time / 20);
                } else {
                    Sign.put(level, Sign.Kind.PENTAGRAM, this.faith, player, Grace.ahead(player, 18), 3 + rank * 0.25, (8 + power * 0.5F + rank * 1.5F) * more, 16, 96);
                    told = say("pentagram");
                }
            }
            default -> {
                Sign.put(level, Sign.Kind.RUNE, this.faith, player, Grace.ahead(player, 18), 3 + rank * 0.25, (7 + power * 0.5F + rank * 1.5F) * more, 10, 34).of(dragonheroes.Hero.of(player).look().race());
                told = say("rune");
            }
        }
        level.playSound(null, player, Devotions.voice(this.faith), SoundSource.PLAYERS, 0.9F, 1);
        int got = Devotions.read(player, this.faith);
        var line = Component.empty().append(told);
        if (altar) line.append(" ").append(say("altar"));
        if (got > 0) line.append(" ").append(say("hour", got));
        player.sendOverlayMessage(line);
        if (worn && !player.isCreative()) stack.hurtAndBreak(1, player, player.getUsedItemHand().asEquipmentSlot());
        player.getCooldowns().addCooldown(stack, wait);
        return stack;
    }

    private static Component say(String what, Object... with) {
        return Component.translatable("message." + DragonRealms.ID + "." + key(what), with);
    }

    /** Out of points of life; a little is one, too. */
    private static int hearts(float points) {
        return Math.max(1, Math.round(points / 2));
    }
}
