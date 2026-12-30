package olympus.item;

import net.minecraft.resources.Identifier;
import olympus.Olympus;
import olympus.boss.BossKind;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/** The things of gods and heroes that exist only once in every story. */
public enum Gift {
    ASTERION_LABRYS(BossKind.MINOTAUR, 12, 0.9F, 160), CHIMERA_BREATH(BossKind.CHIMERA, 6, 1.6F, 0), MEDUSA_HEAD(BossKind.MEDUSA, 1, 1.6F, 400), ARACHNE_SPINDLE(BossKind.ARACHNE, 7, 2.2F, 30),
    HEPHAESTUS_HAMMER(BossKind.TALOS, 15, 0.7F, 200), CERBERUS_COLLAR(BossKind.CERBERUS, 1, 1.6F, 420), HERACLES_BOW(BossKind.HYDRA, 0, 0, 0), ACHILLES_SPEAR(BossKind.ACHILLES, 10, 1.5F, 50),
    ARES_SWORD(BossKind.ARES, 11, 1.7F, 20), POSEIDON_TRIDENT(BossKind.POSEIDON, 12, 1.2F, 140), HADES_BIDENT(BossKind.HADES, 12, 1.2F, 180), ZEUS_BOLT(BossKind.ZEUS, 12, 1.5F, 60),
    KRONOS_HARPE(BossKind.KRONOS, 13, 1.6F, 600), ARTEMIS_BOW(null, 0, 0, 0), AEGIS(null, 0, 0, 0), MIRROR_SHIELD(null, 0, 0, 0),
    // worn
    NEMEAN_PELT(BossKind.NEMEAN_LION, "back"), GOLDEN_FLEECE(BossKind.SCYLLA, "charm"), HADES_HELM(BossKind.HADES, "head"), HERMES_SANDALS(BossKind.ZEUS, "feet"), TYPHON_HEART(BossKind.TYPHON, "necklace"),
    // of the North
    MJOLNIR(BossKind.THOR, 13, 1.1F, 50), GUNGNIR(BossKind.ODIN, 12, 1.4F, 110), GLEIPNIR(BossKind.GARM, 6, 1.6F, 300), DRAUPNIR(BossKind.ODIN, "ring"), LOKI_SHOES(BossKind.LOKI, "feet");

    /** who drops it, or nobody if it has to be made */
    @Nullable
    public final BossKind boss;
    public final float damage, speed;
    /** ticks */
    public final int rest;
    /** of Curios, or null for what is held */
    @Nullable
    public final String slot;

    Gift(@Nullable BossKind boss, float damage, float speed, int rest) {
        this.boss = boss;
        this.damage = damage;
        this.speed = speed;
        this.rest = rest;
        this.slot = null;
    }

    Gift(BossKind boss, String slot) {
        this.boss = boss;
        this.damage = this.speed = 0;
        this.rest = 0;
        this.slot = slot;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public Identifier key() {
        return Olympus.id(this.id());
    }

    public boolean bow() {
        return this == HERACLES_BOW || this == ARTEMIS_BOW;
    }

    public boolean shield() {
        return this == AEGIS || this == MIRROR_SHIELD;
    }
}
