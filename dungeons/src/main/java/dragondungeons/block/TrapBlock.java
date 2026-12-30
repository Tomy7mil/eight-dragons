package dragondungeons.block;

import dragondungeons.seal.SealBlockEntity;
import dragondungeons.seal.Seals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A stone that gives way: a click, half a second to jump aside, and then blades or a tongue of fire. Sleeps when its floor has been won. */
public class TrapBlock extends Block {
    /** 0 waits, 1 has been stepped on, 2 is out */
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2);
    private final boolean fire;

    public TrapBlock(Properties properties, boolean fire) {
        super(properties);
        this.fire = fire;
        this.registerDefaultState(this.stateDefinition.any().setValue(STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        super.stepOn(level, pos, state, entity);
        if (!(level instanceof ServerLevel) || state.getValue(STAGE) != 0 || !(entity instanceof Player player) || player.isCreative() || player.isSpectator()) return;
        SealBlockEntity seal = Seals.at(level, pos);
        if (seal != null && seal.won()) return;
        level.setBlock(pos, state.setValue(STAGE, 1), Block.UPDATE_ALL);
        level.scheduleTick(pos, this, 11);
        level.playSound(null, pos, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 0.8F, 0.7F);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) != 1) {
            level.setBlock(pos, state.setValue(STAGE, 0), Block.UPDATE_ALL);
            return;
        }
        level.setBlock(pos, state.setValue(STAGE, 2), Block.UPDATE_ALL);
        level.scheduleTick(pos, this, 26);
        SealBlockEntity seal = Seals.at(level, pos);
        float damage = 3 + (seal == null ? 0 : seal.strength() * 0.3F);
        Vec3 at = Vec3.atBottomCenterOf(pos.above());
        level.playSound(null, pos, this.fire ? SoundEvents.BLAZE_SHOOT.value() : SoundEvents.TRIDENT_HIT, SoundSource.BLOCKS, 0.9F, this.fire ? 1.2F : 0.7F);
        if (this.fire) for (int i = 0; i < 24; i++) level.sendParticles(ParticleTypes.FLAME, at.x + (random.nextDouble() - 0.5) * 0.7, at.y + i * 0.12, at.z + (random.nextDouble() - 0.5) * 0.7, 1, 0, 0.05, 0, 0.02);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos.above()).inflate(-0.05, 0, -0.05).expandTowards(0, this.fire ? 2 : 0.4, 0))) {
            if (!(e instanceof Player)) continue;
            e.hurtServer(level, this.fire ? level.damageSources().inFire() : level.damageSources().cactus(), damage);
            if (this.fire) e.igniteForSeconds(3);
        }
    }
}
