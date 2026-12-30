package dragonbeasts;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dragonheroes.Levels;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;

/** For operators: /bestias and the name of a trick brings a creature of level 40 that does it to whoever asks. Not in creative mode: nothing attacks there. */
@EventBusSubscriber(modid = DragonBeasts.ID)
public final class BeastCommand {
    private record Soon(Mob mob, String trick, ServerPlayer player, int when) {
    }

    private static final List<Soon> SOON = new ArrayList<>();

    private BeastCommand() {
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        var root = Commands.literal("bestias").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS));
        for (var kind : Kits.all()) for (Trick trick : kind.getValue().tricks) root.then(Commands.literal(trick.name).executes(c -> show(c.getSource(), kind.getKey(), trick)));
        event.getDispatcher().register(root);
    }

    private static int show(CommandSourceStack source, EntityType<?> type, Trick trick) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getLevel();
        if (!(type.create(level, EntitySpawnReason.COMMAND) instanceof Mob mob)) return 0;
        Vec3 at = player.position().add(player.getLookAngle().horizontal().normalize().scale(Math.min(7, trick.far()) + (mob.getBbWidth() + player.getBbWidth()) / 2));
        mob.snapTo(at.x, at.y, at.z, player.getYRot() + 180, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.COMMAND, null);
        mob.setYBodyRot(player.getYRot() + 180);
        mob.setYHeadRot(player.getYRot() + 180);
        level.addFreshEntity(mob);
        if (Levels.fits(mob)) Levels.set(mob, 40);
        Mood.quiet(mob);
        SOON.add(new Soon(mob, trick.name, player, level.getServer().getTickCount() + 8));
        source.sendSuccess(() -> Component.translatable("subtitles." + DragonBeasts.ID + "." + trick.name), false);
        return 1;
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        if (SOON.isEmpty()) return;
        SOON.removeIf(s -> {
            if (event.getServer().getTickCount() < s.when) return false;
            if (s.mob.isAlive() && s.player.isAlive()) {
                s.mob.setTarget(s.player);
                Brawl.force(s.mob, s.trick, s.player);
            }
            return true;
        });
    }

    static void clear() {
        SOON.clear();
    }
}
