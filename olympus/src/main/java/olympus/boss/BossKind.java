package olympus.boss;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import olympus.Olympus;
import olympus.Theme;

import java.util.Locale;

/** The table of all bosses, from the first trials to the father of all monsters. */
public enum BossKind {
    MINOTAUR(1, Theme.EARTH, 320, 10, 8, 2.4F, 4.6F, 0.30, 22, BossEvent.BossBarColor.YELLOW, Minotaur::new),
    NEMEAN_LION(1, Theme.EARTH, 300, 10, 8, 2.4F, 2.8F, 0.35, 22, BossEvent.BossBarColor.YELLOW, NemeanLion::new),
    CHIMERA(1, Theme.FIRE, 380, 10, 6, 2.6F, 3.4F, 0.31, 24, BossEvent.BossBarColor.RED, Chimera::new),
    MEDUSA(1, Theme.VENOM, 340, 9, 6, 1.8F, 3.4F, 0.30, 20, BossEvent.BossBarColor.GREEN, Medusa::new),
    ARACHNE(1, Theme.WEB, 340, 9, 6, 2.6F, 3.8F, 0.33, 20, BossEvent.BossBarColor.PURPLE, Arachne::new),
    TALOS(1, Theme.FIRE, 420, 14, 14, 2.8F, 7.4F, 0.24, 26, BossEvent.BossBarColor.RED, Talos::new),
    CERBERUS(1, Theme.SOUL, 440, 11, 10, 3, 3.6F, 0.34, 24, BossEvent.BossBarColor.BLUE, Cerberus::new),
    HYDRA(2, Theme.VENOM, 620, 12, 8, 3.6F, 3.6F, 0.24, 26, BossEvent.BossBarColor.GREEN, Hydra::new),
    SCYLLA(2, Theme.WATER, 600, 12, 6, 3.2F, 5.4F, 0.18, 26, BossEvent.BossBarColor.BLUE, Scylla::new),
    ACHILLES(2, Theme.GOLD, 520, 12, 12, 1.2F, 4, 0.37, 24, BossEvent.BossBarColor.YELLOW, Achilles::new),
    ARES(3, Theme.BLOOD, 1050, 14, 12, 1.6F, 4.9F, 0.35, 28, BossEvent.BossBarColor.RED, Ares::new),
    POSEIDON(3, Theme.WATER, 1350, 14, 10, 1.6F, 5.2F, 0.30, 30, BossEvent.BossBarColor.BLUE, Poseidon::new),
    HADES(3, Theme.SOUL, 1350, 14, 10, 1.6F, 5.5F, 0.31, 28, BossEvent.BossBarColor.WHITE, Hades::new),
    ZEUS(3, Theme.THUNDER, 1600, 15, 10, 1.7F, 5.6F, 0.31, 32, BossEvent.BossBarColor.WHITE, Zeus::new),
    KRONOS(3, Theme.TIME, 1800, 17, 14, 2.1F, 6.6F, 0.27, 30, BossEvent.BossBarColor.YELLOW, Kronos::new),
    TYPHON(3, Theme.FIRE, 2100, 18, 12, 4, 8.4F, 0.22, 36, BossEvent.BossBarColor.RED, Typhon::new),
    // the gods of the North, each beside his Greek twin: Cerberus, Hades, Poseidon and Zeus. New ones only go to the end: worlds know the lairs by their number
    GARM(1, Theme.FROST, 440, 11, 10, 2.8F, 3.6F, 0.34, 24, BossEvent.BossBarColor.BLUE, Garm::new),
    LOKI(3, Theme.GUILE, 1350, 14, 10, 1.4F, 4.6F, 0.36, 26, BossEvent.BossBarColor.RED, Loki::new),
    THOR(3, Theme.STORM, 1350, 15, 12, 1.9F, 5.2F, 0.31, 30, BossEvent.BossBarColor.YELLOW, Thor::new),
    ODIN(3, Theme.WISDOM, 1600, 15, 10, 1.6F, 5.8F, 0.31, 32, BossEvent.BossBarColor.WHITE, Odin::new);

    /** the numbers above are from when heroes were weaker than they are now: all of them stand longer and strike harder than that */
    private static final class Now {
        static final float TOUGH = 1.25F, FIERCE = 1.25F;
    }

    public final int tier;
    public final Theme theme;
    public final float health, damage, armor, width, height;
    public final double speed;
    /** how far from its home it fights */
    public final int arena;
    public final BossEvent.BossBarColor bar;
    public final EntityType.EntityFactory<Boss> factory;
    /** set when the entities are registered */
    public DeferredHolder<EntityType<?>, EntityType<Boss>> type;

    BossKind(int tier, Theme theme, float health, float damage, float armor, float width, float height, double speed, int arena, BossEvent.BossBarColor bar, Factory factory) {
        this.tier = tier;
        this.theme = theme;
        this.health = health * Now.TOUGH;
        this.damage = damage * Now.FIERCE;
        this.armor = armor;
        this.width = width;
        this.height = height;
        this.speed = speed;
        this.arena = arena;
        this.bar = bar;
        this.factory = factory::make;
    }

    @FunctionalInterface
    interface Factory {
        Boss make(EntityType<? extends Boss> type, Level level);
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** Whether the Edda tells of it, and not the Theogony. */
    public boolean north() {
        return this.ordinal() >= GARM.ordinal();
    }

    public static BossKind byId(String id) {
        for (BossKind kind : values()) if (kind.id().equals(id)) return kind;
        return null;
    }

    public MutableComponent title() {
        return Component.translatable("entity." + Olympus.ID + "." + this.id());
    }

    public int experience() {
        return this.tier == 1 ? 350 : this.tier == 2 ? 700 : this == TYPHON ? 3000 : 1400;
    }
}
