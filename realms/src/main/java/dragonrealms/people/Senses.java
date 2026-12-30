package dragonrealms.people;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import dragonheroes.Hero;
import dragonheroes.Title;
import dragonrealms.faith.Devotion;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** What people see around them and what they do or say about it at once. Asked by each one now and then, never every tick. */
final class Senses {
    private static final String KEY = "people.dragon_realms.see.";

    private Senses() {
    }

    // ---- what cannot wait

    /** Fire, wounds and rain come before anything else that they were doing. */
    static Routine.@Nullable Errand urgent(ServerLevel level, Citizen w, Routine.@Nullable Errand now) {
        if (w.town == null || w.isSleeping() || w.routine.follows()) return null;
        BlockPos fire = w.town.fire();
        if (fire != null && fire.distToCenterSqr(w.position()) < 34 * 34 && w.town.runs(w)) {
            BlockPos at = Pastimes.around(level, w, Vec3.atCenterOf(fire), 2, 4);
            if (at != null) {
                Routine.Errand e = new Routine.Errand(at).act(Act.SPLASH, 26 * 6).facing(Vec3.atCenterOf(fire)).hold(new ItemStack(Items.WATER_BUCKET));
                e.speed = 1.3;
                e.fire = fire;
                e.aim("fire");
                e.urgent = true;
                if (w.getRandom().nextInt(2) == 0) Said.tell(w, Said.pick(KEY + "fire", w.getRandom()));
                return e;
            }
        }
        // a neighbour in need, for who dares
        if (!w.job().fights && w.routine.near < 48 && !w.fear.on()) for (Citizen c : w.town.people()) if (c != w && c.fear.of() instanceof net.minecraft.world.entity.Mob beast && beast.isAlive() && c.distanceToSqr(w) < 144 && beast.distanceToSqr(w) < 144 && !Kin.rivals(w, c) && dragonrealms.accord.Links.defend.test(w, beast)) {
            Said.tell(w, Said.pick("people.dragon_realms.defend", w.getRandom()));
            return null;
        }
        if (w.getHealth() < w.getMaxHealth() * 0.45F && !w.job().fights) {
            Routine.Errand e = new Routine.Errand(w.blockPosition()).act(Act.DOWN, 400).aim("wounded");
            e.urgent = true;
            return e;
        }
        boolean helps = w.job() == Job.PRIEST || w.mind.is(Trait.KIND) || w.job() == Job.MAGE;
        if (!w.job().fights) {
            // for one's own people everybody is kind
            Citizen hurt = w.town.nearest(w, 24, c -> c.isAlive() && c.act() == Act.DOWN && c.getHealth() < c.getMaxHealth() * 0.8F && c.routine.aid == null && (helps || Kin.friends(w, c) || Minds.spouse(w) == c.soul()));
            BlockPos at = hurt == null ? null : Pastimes.around(level, w, hurt.position(), 1, 2);
            if (at != null) {
                hurt.routine.aid = w;
                Routine.Errand e = new Routine.Errand(at).act(Act.KNEEL_AID, 300).facing(hurt.position());
                e.speed = 1.2;
                e.urgent = true;
                e.heals = hurt;
                e.aim("aid", Report.name(hurt));
                return e;
            }
        }
        return null;
    }

    // ---- what is worth a word

    /** Somebody has looked at a player who comes by. @return whether they had something to say */
    static boolean remark(ServerLevel level, Citizen w, ServerPlayer player) {
        if (w.town == null || !w.fair() || w.visitor != null || player.isInvisible() || player.isCreative() && !Town.TRIES || player.isSpectator() || !w.town.mayRemark(player)) return false;
        Component said = words(level, w, player);
        if (said == null) return false;
        w.town.remarked(player);
        Said.tell(w, said);
        Voices.murmur(w);
        Minds.Bond bond = Minds.known(player, w.soul());
        if (bond != null) {
            bond.told.removeIf(t -> t.startsWith("met:"));
            bond.tells("met:" + Minds.day(level));
        }
        return true;
    }

    private static Component line(Citizen w, String key, Object... with) {
        int n = Said.count(KEY + key);
        return Component.translatable(n == 0 ? KEY + key : KEY + key + "." + w.getRandom().nextInt(n), with);
    }

    /**
     * Everything that this one could say to that player now is looked at, and the most particular thing is said: what lies between the two comes before what anybody would say,
     * and that before the weather. What belongs to one deed or to one day is said once, and not again.
     */
    @Nullable
    private static Component words(ServerLevel level, Citizen w, ServerPlayer player) {
        var dice = w.getRandom();
        String name = player.getGameProfile().name();
        // blood on the blade
        if (w.town.bloody(player) && !player.getMainHandItem().isEmpty()) {
            if (w.job().fights) return line(w, "blood.guard");
            if (w.mind.is(Trait.SHY) || dice.nextInt(3) == 0) w.fear.of(player, 70);
            return line(w, "blood");
        }
        int day = Minds.day(level);
        Minds.Bond bond = Minds.known(player, w.soul());
        // somebody in need
        if (player.getHealth() < player.getMaxHealth() * 0.4F && (w.mind.is(Trait.KIND) || w.job() == Job.PRIEST) && Minds.liking(player, w) > -20 && w.town.gives(player)) {
            w.routine.waits(player, 50);
            if (w.job() == Job.PRIEST) {
                w.act(Act.CAST);
                player.heal(6);
                level.playSound(null, player, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.8F, 1);
                return line(w, "hurt.priest");
            }
            w.act(Act.PICK_UP);
            Wares.give(player, new ItemStack(Items.BREAD, 2));
            level.playSound(null, player, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.4F, 1);
            return line(w, "hurt");
        }
        List<Remark> all = new ArrayList<>();
        int liking = Minds.liking(player, w);
        if (bond != null) {
            if (has(bond, Deed.KILLED_FRIEND)) all.add(new Remark(95, "grudge.killed:" + day, null, () -> line(w, "grudge.killed")));
            if (has(bond, Deed.ROBBED) && bond.liking < 0) all.add(new Remark(92, "grudge.robbed:" + day, null, () -> line(w, "grudge.robbed")));
            if (has(bond, Deed.HURT) && bond.liking < 0) all.add(new Remark(92, "grudge.hurt:" + day, null, () -> line(w, "grudge.hurt")));
            if (has(bond, Deed.SAVED)) all.add(new Remark(88, "saved:" + bond.deeds.get(Deed.SAVED), Act.WAVE, () -> line(w, "saved", name)));
            if (has(bond, Deed.DREAM)) all.add(new Remark(86, "dream:" + bond.deeds.get(Deed.DREAM), Act.WAVE, () -> line(w, "dream", name)));
            if (has(bond, Deed.HELPED) && day - bond.deeds.get(Deed.HELPED) < 4) all.add(new Remark(80, "helped:" + bond.deeds.get(Deed.HELPED), Act.WAVE, () -> line(w, "helped", name)));
            if (has(bond, Deed.GIFT) && day - bond.deeds.get(Deed.GIFT) < 3) all.add(new Remark(66, "gift:" + bond.deeds.get(Deed.GIFT), Act.WAVE, () -> line(w, "gift", name)));
            if (bond.debt > 0 && day > bond.by) all.add(new Remark(78, "debt:" + day, null, () -> line(w, "debt", bond.debt)));
            int away = bond.told.stream().filter(t -> t.startsWith("met:")).mapToInt(t -> day - number(t)).min().orElse(0);
            if (away >= 4 && liking >= 10) all.add(new Remark(76, "away:" + day, Act.WAVE, () -> line(w, "away", name)));
            if (bond.gear > 0 && player.getArmorValue() > bond.gear + 4) all.add(new Remark(62, null, null, () -> {
                Minds.bond(player, w.soul()).gear = player.getArmorValue();
                return line(w, "gear");
            }));
        }
        // somebody from here who goes with this player
        for (dragonrealms.bond.Companion mate : level.getEntitiesOfClass(dragonrealms.bond.Companion.class, player.getBoundingBox().inflate(12), c -> c.lead() == player && c.awake()))
            if (Kin.pair(mate.soul(), w.soul()) % 100 < 14 || Minds.spouse(w) == mate.soul()) all.add(new Remark(84, "mate:" + mate.soul() + ":" + day, Act.WAVE, () -> line(w, "mate", Report.name(mate))));
        var hearth = dragonrealms.bond.Bonds.of(player).hearth(player.getUUID());
        if (hearth != null && hearth.dimension().equals(level.dimension()) && w.town.realm.contains(net.minecraft.world.phys.Vec3.atCenterOf(hearth.pos()))) all.add(new Remark(70, "neighbour:1", Act.WAVE, () -> line(w, "neighbour", name)));
        Tidings.News feat = Tidings.of(level).feat(level, player.getUUID());
        if (feat != null) all.add(new Remark(74, "feat:" + feat.id(), Act.LOOK, () -> line(w, "feat", name, feat.what())));
        LivingEntity pet = pet(level, player);
        if (pet != null) all.add(new Remark(pet instanceof DragonBaseEntity ? 72 : 50, "pet:" + day, null, () -> line(w, pet instanceof DragonBaseEntity ? "pet.dragon" : "pet", pet.getDisplayName())));
        if (player.getArmorValue() >= 18 && bond == null) all.add(new Remark(46, "armour", null, () -> line(w, "gear.great")));
        Hero hero = Hero.of(player);
        Title title = hero.born() && !hero.title().isEmpty() ? Title.byId(hero.title()) : null;
        if (title != null) all.add(new Remark(52, "title:" + hero.title(), null, () -> line(w, "title", name, title.title())));
        Devotion d = Devotion.of(player);
        if (d.faith() == w.faith() && d.rank() >= 3) all.add(new Remark(54, "faith:" + day, Act.BOW, () -> line(w, "faith." + w.faith().id(), d.title())));
        if (d.faith() != null && w.faith().hates(d.faith())) all.add(new Remark(58, "faith:" + day, null, () -> line(w, "faith.enemy")));
        if (liking >= 35) all.add(new Remark(48, "friend:" + day, Act.WAVE, () -> line(w, "friend", name)));
        if (liking <= -35) all.add(new Remark(56, "enemy:" + day, null, () -> line(w, "enemy")));
        if (w.town.wet() && level.canSeeSky(w.blockPosition())) all.add(new Remark(34, "rain:" + day, null, () -> line(w, "rain")));
        if (w.town.feasts()) all.add(new Remark(40, "feast:" + day, null, () -> line(w, "feast")));
        if (w.job() == Job.MERCHANT && w.routine.works()) all.add(new Remark(w.town.market() ? 44 : 30, "hail:" + day, Act.WAVE, () -> Said.pick("people.dragon_realms.hail", dice)));
        Tidings.News news = w.mind.latest();
        if (news != null && level.getGameTime() - news.time() < 24000 && (w.mind.is(Trait.GOSSIP) || dice.nextInt(3) == 0)) all.add(new Remark(38, "news:" + news.id(), null, () -> news.line(dice)));
        Remark best = null;
        double most = 0;
        for (Remark r : all) {
            if (r.once != null && (SAID.contains(player.getUUID() + " " + w.soul() + " " + r.once) || bond != null && bond.told.contains("see." + r.once))) continue;
            double value = r.weight + dice.nextFloat() * 12;
            if (value > most) {
                most = value;
                best = r;
            }
        }
        // nobody has a word for everybody who passes by
        if (best == null || best.weight < 60 && dice.nextInt(5) < 3) return null;
        if (best.once != null) {
            if (SAID.size() > 3000) SAID.clear();
            SAID.add(player.getUUID() + " " + w.soul() + " " + best.once);
            // what belongs to the two of them is kept for ever, the last one of each kind
            if (bond != null && best.weight >= 60 && best.once.contains(":")) {
                String kind = "see." + best.once.substring(0, best.once.lastIndexOf(':') + 1);
                Minds.Bond keeps = Minds.bond(player, w.soul());
                keeps.told.removeIf(t -> t.startsWith(kind));
                keeps.tells("see." + best.once);
            }
        }
        if (best.act != null && !w.act().seated() && (w.act() == Act.IDLE || w.act() == Act.GUARD)) w.routine.gesture(best.act, 44);
        return best.says.get();
    }

    /**
     * One thing that could be said.
     *
     * @param weight how particular it is
     * @param once   what it belongs to: it is said once for each of them; null if it can be said again
     * @param act    what the body does with it
     */
    private record Remark(int weight, @Nullable String once, @Nullable Act act, java.util.function.Supplier<Component> says) {
    }

    private static int number(String told) {
        try {
            return Integer.parseInt(told.substring(told.lastIndexOf(':') + 1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** what has been said since the world was opened, by whom and to whom */
    private static final java.util.Set<String> SAID = new java.util.HashSet<>();

    /** by player: until which game time they are not told again to put it down */
    private static final java.util.Map<java.util.UUID, Long> WARNED = new java.util.HashMap<>();

    static void clear() {
        SAID.clear();
        WARNED.clear();
    }

    /** A player aims at them, or comes at them with the steel in the air. Nobody goes on hoeing then. @return whether it has been noticed */
    static boolean menaced(ServerLevel level, Citizen w, ServerPlayer player) {
        ItemStack held = player.getUseItem().isEmpty() ? player.getMainHandItem() : player.getUseItem();
        boolean aims = player.isUsingItem() && (held.getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem || held.getItem() instanceof net.minecraft.world.item.TridentItem);
        boolean swings = !aims && player.isSwinging() && held.has(net.minecraft.core.component.DataComponents.WEAPON) && player.distanceToSqr(w) < 14;
        if (!aims && !swings || player.isCreative() && !Town.TRIES || !w.fair() || w.visitor != null || w.isCaptive() || w.isSleeping() || w.fight.on()) return false;
        net.minecraft.world.phys.Vec3 to = w.getEyePosition().subtract(player.getEyePosition());
        if (player.getLookAngle().dot(to.normalize()) < (aims ? 0.97 : 0.8) || !w.hasLineOfSight(player)) return false;
        long now = level.getGameTime(), until = WARNED.getOrDefault(player.getUUID(), 0L);
        w.getLookControl().setLookAt(player, 40, 40);
        if (now < until && until - now < 1000) return true;
        WARNED.put(player.getUUID(), now + 260);
        if (w.town != null) w.town.remarked(player);
        if (w.job().fights) {
            Said.tell(w, line(w, "aim.guard"));
            w.routine.waits(player, 60);
            return true;
        }
        Said.tell(w, line(w, "aim"));
        Voices.shout(w);
        if (w.mind.is(Trait.SHY)) w.fear.of(player, 80);
        else w.routine.gesture(w.mind.is(Trait.BRAVE) ? Act.POINT : Act.HANDS_UP, 50);
        return true;
    }

    private static boolean has(Minds.Bond bond, Deed deed) {
        return bond.deeds.containsKey(deed);
    }

    /** The dragon that a player has brought, or null. */
    @Nullable
    static LivingEntity dragon(ServerLevel level, ServerPlayer player) {
        for (DragonBaseEntity e : level.getEntitiesOfClass(DragonBaseEntity.class, player.getBoundingBox().inflate(24), e -> e instanceof OwnableEntity pet && pet.getOwner() == player)) return e;
        return null;
    }

    @Nullable
    private static LivingEntity pet(ServerLevel level, ServerPlayer player) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(9), e -> e instanceof OwnableEntity pet && pet.getOwner() == player && !(e instanceof TamableAnimal t && (t.is(net.minecraft.world.entity.EntityTypes.WOLF) || t.is(net.minecraft.world.entity.EntityTypes.CAT))))) return e;
        return null;
    }
}
