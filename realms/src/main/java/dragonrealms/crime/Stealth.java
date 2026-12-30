package dragonrealms.crime;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import dragonheroes.Chimes;
import dragonheroes.Traits;
import dragonheroes.Vocation;
import dragonrealms.DragonRealms;
import dragonrealms.faith.mob.Knight;
import dragonrealms.people.Citizen;
import dragonrealms.people.Person;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Kind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The blow that nobody expects: from behind, crouched and unseen. What it does depends on who gets it, not on the blade. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Stealth {
    /** part of the health that goes: of plain people everything, of soldiers in plate and elites a good part, of those who command some */
    public static final float KILL = 1, HEAVY = 0.6F, LIGHT = 0.25F;
    /** the greatest ones have so much that no stab may take more than this */
    private static final float MOST = 140;
    /** health from which a monster is not a common one any more, and from which it is one of the great */
    private static final int ELITE = 40, GREAT = 150;
    /** who comes out of hiding with a bow does not get that close */
    private static final float ARROW = 0.55F;

    private record Blow(float share, long time) {
    }

    /** those who have been struck from behind in this very tick, and how hard */
    private static final Map<UUID, Blow> STRUCK = new HashMap<>();
    /** what each player has been told about the one before them */
    private static final Map<UUID, Payloads.Chance> TOLD = new HashMap<>();

    private Stealth() {
    }

    static void clear() {
        STRUCK.clear();
        TOLD.clear();
    }

    /**
     * What a silent blow of that player would take from that one now, from 0, when it would be a blow like any other, to 1, which kills.
     */
    public static float share(ServerPlayer player, LivingEntity victim) {
        if (!unaware(player, victim)) return 0;
        boolean rogue = Traits.vocation(player) == Vocation.ROGUE, sleeps = victim.isSleeping();
        if (victim instanceof Knight knight) return knight.order.commands ? rogue ? 0.35F : LIGHT : rogue ? 0.75F : HEAVY;
        if (victim instanceof Citizen who) {
            // those who wear the plate of their church
            boolean plate = who.job().fights && who.faith() != Faith.OLD && who.guise().kind().walled() && !who.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty();
            return plate && !sleeps ? rogue ? 0.8F : HEAVY : KILL;
        }
        if (victim instanceof AbstractVillager) return KILL;
        if (victim instanceof DragonBaseEntity) return rogue ? 0.15F : 0.1F;
        float health = victim.getMaxHealth();
        return health < ELITE ? KILL : health < GREAT ? rogue ? 0.65F : 0.5F : rogue ? 0.35F : LIGHT;
    }

    /** Crouched, at the back of somebody who does not know, or beside somebody who sleeps. */
    static boolean unaware(ServerPlayer player, LivingEntity victim) {
        if (!player.isCrouching() || victim == player || !victim.isAlive() || victim.isBaby()) return false;
        if (victim instanceof Citizen who && !who.fair()) return false;
        if (victim instanceof Person person) {
            if (Law.wanted(player) && person.job().fights) return false;
            if (victim instanceof Mob mob && mob.getTarget() == player || person.sees(player)) return false;
            return !person.awake() || victim.isSleeping() || behind(player, victim);
        }
        if (!(victim instanceof Mob mob) || mob.getTarget() == player || !(victim instanceof Enemy || victim instanceof AbstractVillager || victim instanceof DragonBaseEntity dragon && !dragon.isTame())) return false;
        // great ones feel who has already been at them
        if (victim.getMaxHealth() >= GREAT && victim.getLastHurtByMob() == player) return false;
        return victim.isSleeping() || behind(player, victim);
    }

    private static boolean behind(ServerPlayer player, LivingEntity victim) {
        Vec3 way = player.position().subtract(victim.position()).horizontal();
        return way.lengthSqr() < 1.0E-4 || Vec3.directionFromRotation(0, victim.getYHeadRot()).dot(way.normalize()) < 0.2;
    }

    // ---- the blow

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onStrike(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || event.getAmount() <= 0) return;
        Entity direct = source.getDirectEntity();
        boolean arrow = direct instanceof AbstractArrow;
        if (direct != player && !arrow) return;
        LivingEntity victim = event.getEntity();
        float share = share(player, victim);
        if (share <= 0) return;
        if (arrow) share *= victim.getMaxHealth() <= 24 ? 1 : ARROW;
        STRUCK.put(victim.getUUID(), new Blow(share, player.level().getGameTime()));
    }

    /** After armour and everything else: the share is what really goes. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onWound(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        Blow blow = STRUCK.get(victim.getUUID());
        if (blow == null || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (blow.time != player.level().getGameTime()) {
            STRUCK.remove(victim.getUUID());
            return;
        }
        float wanted = blow.share >= 1 ? victim.getHealth() + victim.getAbsorptionAmount() + 1 : Math.min(MOST, victim.getMaxHealth() * blow.share);
        if (event.getNewDamage() < wanted) event.setNewDamage(wanted);
        player.level().playSound(null, victim, Chimes.STEALTH, SoundSource.PLAYERS, 0.55F, 0.95F + player.getRandom().nextFloat() * 0.1F);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new Payloads.Stabbed(player.getId(), victim.getId()));
        dragonrealms.people.Skill.teach(player, "stealth", blow.share >= 1 ? 6 : 14);
    }

    /** @return whether that one has just been struck from behind; it is forgotten then */
    static boolean struck(LivingEntity victim) {
        Blow blow = STRUCK.remove(victim.getUUID());
        return blow != null && blow.time == victim.level().getGameTime();
    }

    // ---- the sign at the crosshair

    /** Tells who crouches what a blow would do now. */
    static void look(ServerPlayer player) {
        if ((player.tickCount + player.getId()) % 3 != 0) return;
        Payloads.Chance now = Payloads.Chance.NONE;
        if (player.isCrouching() && player.isAlive() && !player.isSpectator()) {
            double reach = player.entityInteractionRange() + 0.5;
            Vec3 from = player.getEyePosition(), to = from.add(player.getLookAngle().scale(reach));
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, from, to, player.getBoundingBox().inflate(reach), e -> e instanceof LivingEntity && e.isPickable() && !e.isSpectator(), reach * reach);
            if (hit != null && hit.getEntity() instanceof LivingEntity victim && player.hasLineOfSight(victim)) {
                float share = share(player, victim);
                if (share > 0) now = new Payloads.Chance(victim.getId(), Math.round(Math.min(share, share < 1 ? MOST / victim.getMaxHealth() : 1) * 100));
            }
        }
        Payloads.Chance before = TOLD.getOrDefault(player.getUUID(), Payloads.Chance.NONE);
        if (now.equals(before)) return;
        TOLD.put(player.getUUID(), now);
        PacketDistributor.sendToPlayer(player, now);
    }

    static void forget(UUID player) {
        TOLD.remove(player);
    }
}
