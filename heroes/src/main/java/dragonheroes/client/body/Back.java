package dragonheroes.client.body;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

/** What is on the back: wings give way to it and tails come out below. */
record Back(boolean cape, boolean pack, boolean elytra) {
    static Back of(Avatar avatar, AvatarRenderState state) {
        boolean elytra = state.chestEquipment.has(DataComponents.GLIDER), pack = false, cape = state.showCape && state.skin.cape() != null;
        var inventory = CuriosApi.getCuriosInventoryOrNull(avatar);
        if (inventory != null) for (var slot : inventory.getCurios().entrySet()) {
            var stacks = slot.getValue().getStacks();
            for (int i = 0; i < stacks.getSlots(); i++) {
                ItemStack stack = stacks.getStackInSlot(i);
                if (stack.isEmpty() || i < slot.getValue().getRenders().size() && !slot.getValue().getRenders().get(i)) continue;
                if (BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("dragon_packs")) pack = true;
                else if (slot.getKey().equals("back")) cape = true;
            }
        }
        return new Back(cape && !elytra, pack, elytra);
    }

    /** Wings do not grow through others, and what a joint has on the back makes room where it says so. */
    boolean hides(Anatomy.Joint j) {
        if (j.kind() == Anatomy.Kind.WING) return this.elytra;
        return j.by().equals("back") && (this.cape || this.pack || this.elytra) || j.by().equals("pack") && (this.pack || this.elytra);
    }

    /** Pixels that wings go outwards and backwards. */
    float wide() {
        return this.pack ? 2.2F : 0;
    }

    float deep() {
        return this.pack ? 0.6F : this.cape ? 0.5F : 0;
    }

    /** Most degrees that a tail may rise at its root. */
    float tail(AvatarRenderState state) {
        if (this.elytra) return state.isFallFlying ? 99 : 4;
        return this.cape ? 2 + Math.min(60, state.capeLean / 2) : 99;
    }
}
