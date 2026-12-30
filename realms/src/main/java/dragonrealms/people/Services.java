package dragonrealms.people;

import dragonrealms.DragonRealms;
import dragonrealms.crime.Worth;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realms;
import dragonrealms.realm.Realms.Standing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** What everybody offers when one speaks with them, besides what other parts add to {@link Talk}. */
final class Services {
    private static final int BED = 2;

    private Services() {
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("talk." + DragonRealms.ID + "." + key, with);
    }

    private static Component cost(int emeralds) {
        return emeralds == 1 ? text("emerald") : text("emeralds", emeralds);
    }

    static void register() {
        Chat.register();
        Asks.register();
        Thieves.register();
        Guild.register();
        Tourney.register();
        Happenings.register();
        dragonrealms.saga.Mentor.register();
        dragonrealms.accord.Affairs.register();
        dragonrealms.accord.Links.defend = (who, enemy) -> {
            if (!who.fight.dares(enemy)) return false;
            who.fight.defend(enemy, 200);
            return true;
        };
        Tales.register();
        Dreams.register();
        Callers.register();
        // what has just happened first, and after that what is always told
        Talk.option(Topic.TALK, DragonRealms.id("rumour"), 12, 30, text("rumour"), (_, _) -> true, (player, who) -> {
            Voices.murmur(who);
            Tidings.News news = who.town() == null ? null : who.mind.latest();
            if (news == null || Minds.told(player, who, "news" + news.id())) return Answer.say(Lines.rumour(player, who));
            Minds.tell(player, who, "news" + news.id());
            return Answer.say(news.line(who.getRandom()));
        });
        Talk.options(Tales.PLACE, -2, (player, who) -> who.job().fights ? List.of() : List.of(way(who, 0)));
        // whoever stands at a gate is asked for the way more than for anything else
        Talk.options(Topic.TALK, 20, (player, who) -> who.town() == null || !who.job().fights ? List.of() : List.of(way(who, 52)));
        Talk.options(Topic.WORK, 0, (player, who) -> !Wares.trades(player, who) ? List.of() : List.of(new Choice(DragonRealms.id("trade"), text(Wares.sells(who) ? "trade" : "trade.works"), who.job() == Job.BEGGAR && Wares.night(who) ? text("trade.night") : null, true, () -> {
            Wares.show(player, who);
            return Answer.nothing();
        }).now(80)));
        Talk.options(Topic.WORK, 30, (player, who) -> who.job() != Job.SMITH || !player.getMainHandItem().isDamaged() ? List.of() : List.of(new Choice(DragonRealms.id("repair"), text("repair", player.getMainHandItem().getHoverName()), cost(repair(player.getMainHandItem())), true, () -> {
            ItemStack stack = player.getMainHandItem();
            if (!stack.isDamaged() || !Wares.pay(player, repair(stack))) return Answer.say(text("repair.poor"));
            stack.setDamageValue(0);
            player.level().playSound(null, who, SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 0.5F, 1.2F);
            return Answer.say(text("repair.done"));
        }).now(78)));
        Talk.options(Topic.WORK, 30, (player, who) -> who.job() != Job.COOK ? List.of() : List.of(new Choice(DragonRealms.id("bed"), text("bed"), Wares.night(who) ? cost(BED) : text("bed.later"), Wares.night(who), () -> bed(player, who)).now(78)));
        Talk.options(Topic.GIVE, 0, (player, who) -> who.job() != Job.BEGGAR || !who.role().isEmpty() ? List.of() : List.of(new Choice(DragonRealms.id("alms"), text("alms"), null, player.isCreative() || player.getInventory().countItem(net.minecraft.world.item.Items.EMERALD) > 0, () -> {
            if (!Wares.pay(player, 1)) return Answer.nothing();
            if (who.realm() != null) {
                Realms realms = Realms.of(player.level());
                Standing s = realms.standing(who.realm(), player);
                if (s.regard() < 30) realms.set(who.realm(), player, s.withRegard(s.regard() + 1));
            }
            return Answer.say(text("alms." + who.getRandom().nextInt(3)));
        }).now(64)));
    }

    private static int repair(ItemStack stack) {
        float worn = stack.getDamageValue() / (float) Math.max(1, stack.getMaxDamage());
        return Math.clamp(Math.round(worn * Math.max(3, Worth.of(stack.copyWithCount(1)) * 0.9F)), 1, 16);
    }

    private static Choice way(Citizen who, int now) {
        return new Choice(DragonRealms.id("way"), text("way"), null, true, () -> Answer.say(way(who))).now(now);
    }

    private static Component way(Citizen who) {
        MutableComponent all = Component.empty();
        int n = 0;
        for (Job job : new Job[]{Job.COOK, Job.SMITH, Job.PRIEST, Job.MERCHANT, Job.MAGE}) {
            List<BlockPos> spots = who.town().spots(j -> j == job, who.position());
            if (spots.isEmpty()) continue;
            if (n++ > 0) all.append("; ");
            all.append(text("way." + job.id(), Hints.steps(who.position(), spots.getFirst())));
        }
        return n == 0 ? text("way.none") : text("way.answer", all);
    }

    /** One of the beds near the tavern that belong to nobody, only by night. */
    private static Answer bed(ServerPlayer player, Citizen who) {
        ServerLevel level = player.level();
        if (!Wares.night(who)) return Answer.say(text("bed.day"));
        BlockPos bed = free(level, who);
        if (bed == null) return Answer.say(text("bed.full"));
        if (!Wares.pay(player, BED)) return Answer.say(text("repair.poor"));
        dragonheroes.Dealings.inn(player);
        BlockPos beside = Room.start(level, bed);
        if (beside != null) player.teleportTo(beside.getX() + 0.5, beside.getY(), beside.getZ() + 0.5);
        Talk.shut(who);
        // as a click on it would, with all that comes after
        BlockState state = level.getBlockState(bed);
        state.useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(bed), Direction.UP, bed, false));
        return Answer.bye(text("bed.done"));
    }

    @Nullable
    private static BlockPos free(ServerLevel level, Citizen who) {
        BlockPos from = who.spot == null ? who.blockPosition() : who.spot;
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-14, -4, -14), from.offset(14, 7, 14))) {
            BlockState state = level.isLoaded(p) ? level.getBlockState(p) : null;
            if (state == null || !(state.getBlock() instanceof BedBlock) || state.getValue(BedBlock.PART) != BedPart.HEAD || state.getValue(BedBlock.OCCUPIED)) continue;
            BlockPos head = p.immutable();
            if (who.town() == null || who.town().owner(head) == null) return head;
        }
        return null;
    }
}
