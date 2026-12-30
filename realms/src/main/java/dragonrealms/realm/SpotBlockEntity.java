package dragonrealms.realm;

import dragonheroes.Race;
import dragonrealms.Content;
import dragonrealms.people.Settling;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Where one person belongs. The builders fill it in while the world is made ({@link #settle}); when somebody comes near,
 * {@link Settling} brings that person to life, and a new one some days after the old one has died.
 */
public class SpotBlockEntity extends BlockEntity {
    @Nullable
    private Realm realm;
    private Job job = Job.FARMER;
    private Race race = Race.HUMAN;
    /** where they sleep: the foot of a bed, or their own spot if they have none */
    private BlockPos home = BlockPos.ZERO;
    /** who lives here now, and since when nobody does */
    @Nullable
    public UUID person;
    public long emptySince;

    public SpotBlockEntity(BlockPos pos, BlockState state) {
        super(Content.SPOT_ENTITY.get(), pos, state);
    }

    /** Called while the world is made: touches nothing but this. */
    public void settle(Realm realm, Job job, Race race, BlockPos home) {
        this.realm = realm;
        this.job = job;
        this.race = race;
        this.home = home.immutable();
        this.setChanged();
    }

    @Nullable
    public Realm realm() {
        return this.realm;
    }

    public Job job() {
        return this.job;
    }

    public Race race() {
        return this.race;
    }

    public BlockPos home() {
        return this.home;
    }

    void tick() {
        if (this.realm == null || !(this.level instanceof ServerLevel level) || (level.getGameTime() + this.worldPosition.hashCode()) % 20 != 0) return;
        Realms.of(level).meet(this.realm);
        Settling.tick(level, this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.realm = input.read("realm", Realm.CODEC).orElse(null);
        this.job = Job.byId(input.getStringOr("job", "farmer"));
        Race race = Race.byId(input.getStringOr("race", "human"));
        this.race = race == null ? Race.HUMAN : race;
        this.home = input.read("home", BlockPos.CODEC).orElse(this.worldPosition);
        this.person = input.read("person", UUIDUtil.CODEC).orElse(null);
        this.emptySince = input.getLongOr("empty_since", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.realm != null) output.store("realm", Realm.CODEC, this.realm);
        output.putString("job", this.job.id());
        output.putString("race", this.race.id());
        output.store("home", BlockPos.CODEC, this.home);
        if (this.person != null) output.store("person", UUIDUtil.CODEC, this.person);
        output.putLong("empty_since", this.emptySince);
    }
}
