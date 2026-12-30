package dragonskills.effect;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import dragonskills.DragonSkills;
import dragonskills.Progress;
import dragonskills.Skill;
import com.iafenvoy.iceandfire.registry.IafItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/** Blocks that are broken: ores, treasure and the harvest. Also the experience for kills. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class MinerSkills {
    private static final TagKey<Block> TREASURE = TagKey.create(Registries.BLOCK, DragonSkills.id("treasure"));
    private static boolean digging;

    private MinerSkills() {
    }

    /** Below ground, and deep enough for it to be dark. */
    public static boolean underground(Player player) {
        return player.getY() < player.level().getSeaLevel() && !player.level().canSeeSky(player.blockPosition().above());
    }

    static boolean ripe(BlockState state) {
        return state.getBlock() instanceof CropBlock crop ? crop.isMaxAge(state) : state.getBlock() instanceof NetherWartBlock ? state.getValue(NetherWartBlock.AGE) == 3
                : state.getBlock() instanceof CocoaBlock && state.getValue(CocoaBlock.AGE) == 2;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player) || event.isCanceled()) return;
        BlockState state = event.getState();
        if (state.is(Tags.BlockItems.ORES.block())) {
            // the ore itself, with silk touch, could be placed and mined for ever
            if (event.getDrops().isEmpty() || event.getDrops().stream().anyMatch(d -> d.getItem().is(state.getBlock().asItem()))) return;
            Progress.gain(player, "mine", state.is(BlockTags.NEEDS_DIAMOND_TOOL) ? 12 : state.is(BlockTags.NEEDS_IRON_TOOL) ? 6 : 2.5F);
            multiply(event, player, Skill.RICH_VEIN);
            if (Skill.LUCKY_STRIKE.roll(player)) {
                for (ItemEntity drop : event.getDrops()) drop.getItem().grow(3);
                event.getLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.WAX_ON, event.getPos().getX() + 0.5, event.getPos().getY() + 0.5, event.getPos().getZ() + 0.5, 24, 0.4, 0.4, 0.4, 0.2);
                event.getLevel().playSound(null, event.getPos(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.BLOCKS, 1.2F, 1.4F);
            }
            if (Skill.PICK_RHYTHM.has(player)) player.addEffect(new MobEffectInstance(MobEffects.HASTE, 20 * Math.round(Skill.PICK_RHYTHM.value(player)), 1, false, false, true));
        } else if (state.is(TREASURE)) {
            Progress.gain(player, "treasure", 1);
            multiply(event, player, Skill.LAIR_LOOTER);
        }
        else if (ripe(state)) {
            Progress.gain(player, "harvest", 1);
            multiply(event, player, Skill.GENEROUS_GARDEN);
        } else if (state.is(BlockTags.BASE_STONE_OVERWORLD) && event.getPos().getY() < 50 && Skill.GEM_HUNTER.roll(player)) {
            float roll = player.getRandom().nextFloat();
            Block.popResource(event.getLevel(), event.getPos(), new ItemStack(roll < 0.45F ? IafItems.RAW_SILVER.get() : roll < 0.7F ? IafItems.SAPPHIRE_GEM.get() : roll < 0.9F ? Items.EMERALD : Items.DIAMOND));
        }
    }

    private static void multiply(BlockDropsEvent event, ServerPlayer player, Skill skill) {
        for (ItemEntity drop : event.getDrops()) if (skill.roll(player)) drop.getItem().grow(drop.getItem().getCount());
    }

    /** Crouching, the pick takes what is left of the vein too. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BreakBlockEvent event) {
        if (digging || event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player) || !player.isCrouching() || !Skill.WHOLE_VEIN.has(player)
                || !event.getState().is(Tags.BlockItems.ORES.block()) || !player.hasCorrectToolForDrops(event.getState())) return;
        Block ore = event.getState().getBlock();
        int most = Math.round(Skill.WHOLE_VEIN.value(player));
        Set<BlockPos> seen = new HashSet<>(Set.of(event.getPos()));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(seen);
        digging = true;
        try {
            while (!next.isEmpty() && most > 0)
                for (BlockPos pos : BlockPos.betweenClosed(next.peek().offset(-1, -1, -1), next.poll().offset(1, 1, 1))) {
                    if (most <= 0 || !player.level().getBlockState(pos).is(ore) || !seen.add(pos.immutable())) continue;
                    next.add(pos.immutable());
                    if (player.gameMode.destroyBlock(pos.immutable())) most--;
                }
        } finally {
            digging = false;
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0 && Skill.CAVE_EYES.has(player) && underground(player))
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
    }

    // ---- experience for kills

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel) || dead instanceof Player || Combat.owner(dead) != null) return;
        boolean own = event.getSource().getEntity() instanceof ServerPlayer;
        ServerPlayer player = own ? (ServerPlayer) event.getSource().getEntity() : Combat.owner(event.getSource().getEntity());
        if (player == null) return;
        if (!own) Progress.gain(player, "pet_kill", 1);
        float worth = dead.getMaxHealth() * (dead instanceof Enemy || dead instanceof DragonBaseEntity || dead.getMaxHealth() >= 60 ? 0.4F : 0.1F);
        if (dead instanceof Mob mob && EntitySpawnReason.isSpawner(mob.getSpawnType())) worth *= 0.25F;
        // whatever is big enough is never boring
        Progress.gain(player, dead.getMaxHealth() >= 100 ? null : "kill " + dead.getType().getDescriptionId(), own ? worth : worth / 2);
    }
}
