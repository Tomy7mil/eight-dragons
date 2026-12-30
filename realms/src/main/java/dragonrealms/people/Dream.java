package dragonrealms.people;

import dragonrealms.realm.Job;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/** What somebody would like more than anything else. New ones only at the end: saves know them by name. */
public enum Dream {
    /** a blade of their own that does not bend */
    SWORD(1, s -> s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES)), SHOP(10, s -> s.is(Items.EMERALD)), SEA(1, s -> s.is(ItemTags.BOATS)),
    /** to learn another trade */
    LEARN(1, s -> s.is(Items.BOOK) || s.is(Items.WRITABLE_BOOK)),
    /** to find somebody of their family who lives in another place */
    KIN(0, null), MARRY(3, s -> s.is(BlockItemTags.FLOWERS.item())), JOURNEY(12, s -> s.has(net.minecraft.core.component.DataComponents.FOOD)), CAPTAIN(0, null), BOOK(1, s -> s.is(Items.WRITABLE_BOOK)), DRAGON(0, null),
    /** to play before everybody */
    SONG(0, null), CURE(1, s -> s.is(Items.GOLDEN_APPLE) || s.is(Items.POTION)), PEACE(0, null);

    /** what helps if it is given, and how many; null if it is not a matter of things */
    final int many;
    @Nullable
    final Predicate<ItemStack> thing;

    Dream(int many, @Nullable Predicate<ItemStack> thing) {
        this.many = many;
        this.thing = thing;
    }

    /** Whether somebody like this could dream of it. */
    boolean fits(Guise who, Set<Trait> traits, boolean married, boolean neighbours, boolean quarrels) {
        Job job = who.job();
        if (job == Job.KNIGHT) return this == SWORD || this == CURE;
        return switch (this) {
            case SWORD -> job.fights || job == Job.HUNTER;
            case SHOP -> job == Job.FARMER || job == Job.MINER || job == Job.HUNTER || job == Job.BEGGAR || job == Job.TAMER;
            case SEA -> !who.job().fights;
            case LEARN -> job == Job.FARMER || job == Job.BEGGAR || job == Job.MINER || job == Job.COOK;
            case KIN -> neighbours;
            case MARRY -> !married && job != Job.PRIEST && job != Job.LORD;
            case JOURNEY -> traits.contains(Trait.BRAVE) || traits.contains(Trait.CURIOUS) || job == Job.HUNTER;
            case CAPTAIN -> job == Job.GUARD;
            case BOOK -> job == Job.MAGE || job == Job.PRIEST || job == Job.LORD || traits.contains(Trait.CURIOUS);
            case DRAGON -> job == Job.TAMER || traits.contains(Trait.CURIOUS) || traits.contains(Trait.BRAVE);
            case SONG -> traits.contains(Trait.CHEERFUL) || job == Job.COOK;
            case CURE -> traits.contains(Trait.KIND) || who.dice(91) % 3 == 0;
            case PEACE -> quarrels;
        };
    }

    String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** "open a shop of their own" */
    public MutableComponent title() {
        return Component.translatable("dream.dragon_realms." + this.id());
    }

    static @Nullable Dream byId(String id) {
        for (Dream d : values()) if (d.id().equals(id)) return d;
        return null;
    }
}
