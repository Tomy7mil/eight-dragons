package dragonaether.mob;

import dragonaether.DragonAether;
import dragonaether.block.Groves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The wild cattle of the groves of dawn: hoglins with the horns of a bull. They keep away from the sprouts of dusk, and can be bred with those of dawn. */
public class Aurochs extends Hoglin {
    private static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, DragonAether.id("aurochs_food"));
    public static final TagKey<Block> FEARED = TagKey.create(Registries.BLOCK, DragonAether.id("aurochs_repellents"));

    public Aurochs(EntityType<? extends Aurochs> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean isConverting() {
        return !this.isImmuneToZombification() && !this.isNoAi() && !DragonAether.here(this.level());
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        if (this.getBrain().getMemory(MemoryModuleType.NEAREST_REPELLENT).filter(at -> at.closerThan(pos, 8)).isPresent()) return -1;
        return level.getBlockState(pos.below()).is(Groves.DAWN.floor.get()) ? 10 : 0;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(FOOD);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        Aurochs calf = Creatures.AUROCHS.get().create(level, EntitySpawnReason.BREEDING);
        if (calf != null) calf.setPersistenceRequired();
        return calf;
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        super.playSound(Kin.voice(sound), volume, pitch);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("twin", true);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        Kin.renew(this, input);
        if (this.isBaby()) this.ageBoundaryReached();
    }
}
