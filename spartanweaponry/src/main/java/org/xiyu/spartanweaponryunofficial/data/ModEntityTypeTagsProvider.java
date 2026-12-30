package org.xiyu.spartanweaponryunofficial.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityTypeIds;
import org.jetbrains.annotations.NotNull;
import org.xiyu.spartanweaponryunofficial.ModSpartanWeaponry;
import org.xiyu.spartanweaponryunofficial.api.tags.ModEntityTypeTags;

import java.util.concurrent.CompletableFuture;

public class ModEntityTypeTagsProvider extends EntityTypeTagsProvider {

    public ModEntityTypeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registry) {
        super(output, registry);
    }

    @Override
    protected void addTags(HolderLookup.@NotNull Provider registry) {
        this.tag(ModEntityTypeTags.CREEPERS).add(EntityTypeIds.CREEPER);
        this.tag(ModEntityTypeTags.HUMANOIDS).addTag(EntityTypeTags.RAIDERS).add(EntityTypeIds.VILLAGER).add(EntityTypeIds.PLAYER);
        this.tag(ModEntityTypeTags.ENDER).add(EntityTypeIds.ENDERMAN, EntityTypeIds.ENDER_DRAGON, EntityTypeIds.ENDERMITE, EntityTypeIds.SHULKER);
    }

    @Override
    public @NotNull String getName() {
        return ModSpartanWeaponry.NAME + ": Entity Type Tags";
    }

}
