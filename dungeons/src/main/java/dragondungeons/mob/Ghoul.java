package dragondungeons.mob;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;

/** Thin and on all fours: leaps at the neck, and when it is badly hurt it goes aside to eat. A blow takes the food from it. */
public class Ghoul extends Creature implements Summoned {
    private boolean bitten;

    public Ghoul(EntityType<? extends Ghoul> type, Level level) {
        super(type, level, "ghoul", Theme.VENOM, new Voice(SoundEvents.HUSK_AMBIENT, SoundEvents.HUSK_HURT, SoundEvents.HUSK_DEATH, 1.35F), false);
        this.act("attack").reach(1.7).aim(10).calm(8).at(6, () -> this.cut(1.9, 0.2, 0.6, 0.15, 0)).at(11, () -> this.cut(1.9, 0.2, 0.6, 0.3, 1));
        this.act("pounce").range(3, 8).rest(80).aim(10).when(this::onGround).at(1, () -> this.playSound(SoundEvents.HUSK_AMBIENT, 1, 1.7F)).at(10, () -> {
            this.bitten = false;
            this.pounce(1.15, 0.36);
        }).during(11, 24, _ -> this.bitten |= !this.bitten && this.bump(1.3, 0.35) != null);
        this.act("eat").range(3.5, 24).rest(240).weight(40).when(() -> this.getHealth() < this.getMaxHealth() * 0.55F).during(12, 50, t -> {
            if (t % 8 != 0) return;
            this.heal(this.getMaxHealth() * 0.07F);
            this.playSound(SoundEvents.GENERIC_EAT.value(), 0.9F, 0.7F);
            Vec3 at = this.spot(0.7, 0, 0.25);
            this.world().sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.ROTTEN_FLESH), at.x, at.y, at.z, 6, 0.1, 0.05, 0.1, 0.06);
        });
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && this.act != null && this.act.name.equals("eat")) this.interrupt();
        return hurt;
    }
}
