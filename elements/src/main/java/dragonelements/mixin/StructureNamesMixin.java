package dragonelements.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The caves of the dragons were called "lair" in the first versions; the worlds made with them keep that name in their chunks. */
@Mixin(SerializableChunkData.class)
public abstract class StructureNamesMixin {
    @ModifyVariable(method = "unpackStructureStart", at = @At("HEAD"), argsOnly = true)
    private static CompoundTag dragonElements$starts(CompoundTag tag) {
        return dragonElements$rename(tag, "starts");
    }

    @ModifyVariable(method = "unpackStructureReferences", at = @At("HEAD"), argsOnly = true)
    private static CompoundTag dragonElements$references(CompoundTag tag) {
        return dragonElements$rename(tag, "References");
    }

    private static CompoundTag dragonElements$rename(CompoundTag tag, String list) {
        for (String element : new String[]{"water", "plant"}) {
            String old = "dragon_elements:" + element + "_dragon_lair";
            if (!tag.getCompoundOrEmpty(list).contains(old)) continue;
            tag = tag.copy();
            CompoundTag names = tag.getCompoundOrEmpty(list);
            names.put("iceandfire:" + element + "_dragon_cave", names.get(old));
            names.remove(old);
        }
        return tag;
    }
}
