package dragonrealms.date;

import com.mojang.math.Transformation;
import com.mojang.serialization.Codec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** What is laid on a table for an evening: only pictures of things, that nobody can take, that no block makes room for and that are never kept with the world. */
final class Props {
    /** on every one of them; whatever carries it and is not known here is left over from a crash and goes */
    static final String TAG = "dragon_realms.evening";
    private static final Set<UUID> LIVE = new HashSet<>();

    private final ServerLevel level;
    private final List<Entity> all = new ArrayList<>();

    Props(ServerLevel level) {
        this.level = level;
    }

    static boolean orphan(Entity e) {
        return e instanceof Display && e.entityTags().contains(TAG) && !LIVE.contains(e.getUUID());
    }

    static void forget() {
        LIVE.clear();
    }

    private static final class Block extends Display.BlockDisplay {
        Block(ServerLevel level) {
            super(EntityTypes.BLOCK_DISPLAY, level);
        }

        void read(ValueInput in) {
            this.readAdditionalSaveData(in);
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }

    private static final class Thing extends Display.ItemDisplay {
        Thing(ServerLevel level) {
            super(EntityTypes.ITEM_DISPLAY, level);
        }

        void read(ValueInput in) {
            this.readAdditionalSaveData(in);
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }

    /** What a player sits on or is led by in a dance. */
    private static final class Mount extends Display.ItemDisplay {
        Mount(ServerLevel level) {
            super(EntityTypes.ITEM_DISPLAY, level);
        }

        void read(ValueInput in) {
            this.readAdditionalSaveData(in);
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }

        @Override
        protected boolean canAddPassenger(Entity passenger) {
            return this.getPassengers().isEmpty();
        }
    }

    private ValueInput data(Vector3f size, Quaternionf turn, Vector3f move, int light, java.util.function.Consumer<TagValueOutput> more) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, this.level.registryAccess());
        out.store("transformation", Transformation.EXTENDED_CODEC, new Transformation(move, turn, size, new Quaternionf()));
        out.store("view_range", Codec.FLOAT, 0.6F);
        if (light > 0) out.store("brightness", Brightness.CODEC, new Brightness(light, light));
        more.accept(out);
        return TagValueInput.create(ProblemReporter.DISCARDING, this.level.registryAccess(), out.buildResult());
    }

    private <E extends Entity> E add(E e, Vec3 at) {
        e.setPos(at);
        e.addTag(TAG);
        LIVE.add(e.getUUID());
        this.all.add(e);
        this.level.addFreshEntity(e);
        return e;
    }

    /** A block, as big as it is wanted, standing with the middle of its foot there. @param light 0 for that of the place */
    Entity block(Vec3 at, BlockState state, float wide, float high, float deep, float yaw, int light) {
        Block b = new Block(this.level);
        Quaternionf turn = new Quaternionf().rotateY((float) Math.toRadians(-yaw));
        b.read(this.data(new Vector3f(wide, high, deep), turn, turn.transform(new Vector3f(-wide / 2, 0, -deep / 2)), light, out -> out.store("block_state", BlockState.CODEC, state)));
        return this.add(b, at);
    }

    /** Something that lies flat, such as what is on a plate, or that stands upright. */
    Entity item(Vec3 at, ItemStack stack, float size, float yaw, boolean lies) {
        Thing t = new Thing(this.level);
        Quaternionf turn = new Quaternionf().rotateY((float) Math.toRadians(-yaw));
        if (lies) turn.rotateX((float) Math.toRadians(-90));
        t.read(this.data(new Vector3f(size, size, size), turn, new Vector3f(0, lies ? 0 : size / 2, 0), 0, out -> {
            out.store("item", ItemStack.CODEC, stack);
            out.putString("item_display", "fixed");
        }));
        return this.add(t, at);
    }

    /** A place for a player whose feet are to be there. */
    Entity mount(Vec3 feet) {
        Mount m = new Mount(this.level);
        m.read(this.data(new Vector3f(1, 1, 1), new Quaternionf(), new Vector3f(), 0, out -> out.putInt("teleport_duration", 2)));
        return this.add(m, feet.add(0, 0.6, 0));
    }

    void remove(Entity e) {
        LIVE.remove(e.getUUID());
        this.all.remove(e);
        e.ejectPassengers();
        e.discard();
    }

    void clean() {
        for (Entity e : List.copyOf(this.all)) this.remove(e);
    }

    int count() {
        return this.all.size();
    }
}
