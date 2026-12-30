package dragongrimoires.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragongrimoires.School;
import dragongrimoires.item.GrimoireItem;
import dragongrimoires.item.ScrollItem;
import dragongrimoires.spell.Inscription;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** How the look of scrolls and grimoires follows what is written in them. */
final class ItemLooks {
    private ItemLooks() {
    }

    /** "tier" (0 to 3) or "school" of a scroll */
    record Scroll(boolean tier) implements SelectItemModelProperty<String> {
        static final Type<Scroll, String> TYPE = Type.create(RecordCodecBuilder.mapCodec(i -> i.group(Codec.BOOL.fieldOf("tier").forGetter(Scroll::tier)).apply(i, Scroll::new)), Codec.STRING);

        @Override
        public String get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
            Inscription inscription = ScrollItem.read(stack);
            return inscription == null ? "none" : this.tier ? String.valueOf(inscription.tier()) : inscription.spell().school.id;
        }

        @Override
        public Codec<String> valueCodec() {
            return Codec.STRING;
        }

        @Override
        public Type<Scroll, String> type() {
            return TYPE;
        }
    }

    /** colour of the gem of a grimoire, mixed if it has several */
    record Gem() implements ItemTintSource {
        static final MapCodec<Gem> CODEC = MapCodec.unit(new Gem());

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            List<School> gems = GrimoireItem.gems(stack);
            if (gems.isEmpty()) return 0xFFC8D0DC;
            // one after another
            return 0xFF000000 | gems.get((int) (System.currentTimeMillis() / 900 % gems.size())).color;
        }

        @Override
        public MapCodec<Gem> type() {
            return CODEC;
        }
    }
}
