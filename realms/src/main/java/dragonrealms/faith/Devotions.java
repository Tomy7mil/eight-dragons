package dragonrealms.faith;

import dragonheroes.Chimes;
import dragonrealms.DragonRealms;
import dragonrealms.faith.mob.Imp;
import dragonrealms.faith.mob.Knight;
import dragonrealms.faith.mob.Sign;
import dragonrealms.people.Person;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** How somebody joins a faith, rises in it and leaves it, and what every rank gives. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Devotions {
    private static final int DAY = 24000, A_DAY_OF_KILLS = 30;
    public static final int BLESSING = 72000;

    private Devotions() {
    }

    static void set(ServerPlayer player, Devotion devotion) {
        player.setData(FaithContent.DEVOTION, devotion);
    }

    static void tell(ServerPlayer player, String key, Object... with) {
        player.sendSystemMessage(Component.translatable("message." + DragonRealms.ID + "." + key, with));
    }

    public static void whisper(ServerPlayer player, String key, Object... with) {
        player.sendOverlayMessage(Component.translatable("message." + DragonRealms.ID + "." + key, with));
    }

    /** The voice of a faith: when it hears a prayer, and when somebody rises in it. */
    public static SoundEvent voice(Faith faith) {
        return faith == Faith.CATHOLIC ? Chimes.PRAYER : faith == Faith.SATANIC ? Chimes.DARK_PRAYER : Chimes.OLD_SONG;
    }

    private static SoundEvent hymn(Faith faith) {
        return faith == Faith.CATHOLIC ? Chimes.HYMN : faith == Faith.SATANIC ? Chimes.DARK_HYMN : Chimes.OLD_HYMN;
    }

    public static long clock(Level level) {
        return level.getDefaultClockTime();
    }

    public static int timeOfDay(Level level) {
        return Math.floorMod((int) (clock(level) % DAY), DAY);
    }

    // ---- in and out

    public static boolean mayJoin(ServerPlayer player) {
        Devotion d = Devotion.of(player);
        return d.faith() == null && player.level().getGameTime() >= d.banned();
    }

    public static boolean join(ServerPlayer player, Faith faith) {
        Devotion d = Devotion.of(player);
        if (d.faith() != null) {
            tell(player, "already", d.faith().title());
            return false;
        }
        if (!mayJoin(player)) {
            tell(player, "banned");
            return false;
        }
        set(player, new Devotion(faith.id(), 0, Devotion.Task.NONE, d.hour(), false, d.today(), 0, 0));
        ServerLevel level = player.level();
        Sign.put(level, faith == Faith.SATANIC ? Sign.Kind.PENTAGRAM : faith == Faith.CATHOLIC ? Sign.Kind.PRAYER : Sign.Kind.RUNE, faith, null, player.position(), 2, 0, faith == Faith.SATANIC ? 200 : 12, 70);
        tell(player, "joined." + faith.id());
        level.playSound(null, player, hymn(faith), SoundSource.PLAYERS, 1, 1);
        FaithContent.award(player, "join_" + faith.id());
        return true;
    }

    /** The door is open, but it is not free: all that was earned is lost, and for a while nobody takes them in and wounds close badly. */
    public static void leave(ServerPlayer player) {
        Devotion d = Devotion.of(player);
        Faith faith = d.faith();
        if (faith == null) return;
        set(player, new Devotion("", 0, Devotion.Task.NONE, d.hour(), d.pact(), d.today(), player.level().getGameTime() + 3L * DAY, 0));
        player.addEffect(new MobEffectInstance(FaithContent.OUTCAST, 18000));
        Realms realms = Realms.of(player.level());
        for (Realm realm : realms.all()) if (realm.faith() == faith) regard(player, realm, -20);
        tell(player, "left." + faith.id());
        Chimes.tell(player, Chimes.TRUST_DOWN);
    }

    static void regard(ServerPlayer player, Realm realm, int more) {
        Realms realms = Realms.of(player.level());
        Realms.Standing s = realms.standing(realm, player);
        realms.set(realm, player, s.withRegard(s.regard() + more));
    }

    /** Points for the faith of that player; nothing for who has none. */
    public static void add(ServerPlayer player, int points) {
        Devotion d = Devotion.of(player);
        Faith faith = d.faith();
        if (faith == null || points == 0) return;
        Devotion now = d.withPoints(d.points() + points);
        set(player, now);
        if (now.rank() > d.rank()) {
            tell(player, "risen", now.title(), Devotion.perk(faith, now.rank()));
            Chimes.tell(player, hymn(faith));
            Sign.put(player.level(), Sign.Kind.PRAYER, faith, null, player.position(), 1.6, 0, 0, 60);
            if (now.rank() >= 3) FaithContent.award(player, "rank_three");
            if (now.rank() == Devotion.RANKS) FaithContent.award(player, "rank_five");
        } else if (now.rank() < d.rank()) tell(player, "fallen", now.title());
    }

    /** Whether those who fight for this faith go for that player on sight: who has risen in the other one is known. */
    public static boolean hunted(ServerPlayer player, Faith by) {
        Devotion d = Devotion.of(player);
        return d.faith() != null && by.hates(d.faith()) && d.rank() >= 3 && !player.isCreative() && !player.isSpectator();
    }

    // ---- prayer

    /** The hours of every faith, and the part of the day that each one lasts. */
    private static int hourOf(Faith faith, int time) {
        int[][] hours = switch (faith) {
            case CATHOLIC -> new int[][]{{0, 2000}, {5000, 7500}, {11300, 13800}};
            case SATANIC -> new int[][]{{13000, 14500}, {17000, 19200}, {21500, 23000}};
            case OLD -> new int[][]{{0, 1800}, {11300, 13800}, {17000, 19200}};
        };
        for (int i = 0; i < hours.length; i++) if (time >= hours[i][0] && time < hours[i][1]) return i;
        return -1;
    }

    /** In front of an altar. @return whether something was done */
    public static boolean pray(ServerPlayer player, Faith faith, BlockPos altar) {
        Devotion d = Devotion.of(player);
        ServerLevel level = player.level();
        dragonheroes.tale.Tales.did(player, "pray", 1);
        if (d.faith() == null) {
            whisper(player, "altar.stranger", FaithContent.symbol(faith).getDefaultInstance().getHoverName());
            return true;
        }
        if (d.faith() != faith) {
            whisper(player, "altar.other." + faith.id());
            if (faith.hates(d.faith())) player.hurtServer(level, Grace.source(faith, player, null), 2);
            return true;
        }
        long day = Math.floorDiv(clock(level), (long) DAY);
        int hour = hourOf(faith, timeOfDay(level));
        long id = day * 4 + (hour < 0 ? 3 : hour);
        if (id == d.hour()) {
            whisper(player, "altar.again");
            return true;
        }
        set(player, d.withHour(id));
        int got = hour < 0 ? 2 : 8;
        add(player, got);
        Sign.put(level, Sign.Kind.PRAYER, faith, null, player.position(), 1.5, 0, 0, 50);
        level.playSound(null, player, voice(faith), SoundSource.PLAYERS, 0.8F, 1);
        if (d.rank() >= 1) player.heal(hour < 0 ? 2 : 6);
        whisper(player, hour < 0 ? "altar.prayed" : "altar.hour." + faith.id() + "." + hour, got);
        return true;
    }

    /** A book of prayers read at one of the hours of its faith counts as half a visit to the altar, if that hour has not been kept yet. @return the points it gave */
    public static int read(ServerPlayer player, Faith faith) {
        Devotion d = Devotion.of(player);
        ServerLevel level = player.level();
        int hour = hourOf(faith, timeOfDay(level));
        long id = Math.floorDiv(clock(level), (long) DAY) * 4 + hour;
        if (!d.in(faith) || hour < 0 || id == d.hour()) return 0;
        set(player, d.withHour(id));
        add(player, 4);
        return 4;
    }

    /** An hour with the favour of a faith. */
    public static void bless(LivingEntity who, Faith faith, int ticks) {
        Holder<net.minecraft.world.effect.MobEffect> effect = faith == Faith.CATHOLIC ? FaithContent.BLESSED : faith == Faith.SATANIC ? FaithContent.FERVOUR : FaithContent.FAVOUR;
        who.addEffect(new MobEffectInstance(effect, ticks, 0, false, false, true));
        if (who.level() instanceof ServerLevel level) {
            Sign.put(level, Sign.Kind.PRAYER, faith, null, who.position(), 1.3, 0, 0, 40);
            level.playSound(null, who, voice(faith), SoundSource.PLAYERS, 0.8F, 1.12F);
        }
    }

    // ---- what is asked

    /** Counts for whatever was asked of them. */
    private static void count(ServerPlayer player, LivingEntity dead) {
        Devotion d = Devotion.of(player);
        Devotion.Task task = d.task();
        if (!task.kind().equals("slay") || task.over()) return;
        if (!(task.what().equals("unholy") ? Grace.unholy(dead) : dead instanceof Enemy)) return;
        Devotion.Task now = new Devotion.Task(task.kind(), task.what(), task.need(), task.done() + 1, task.absolves());
        set(player, d.withTask(now));
        whisper(player, "task", now.text(), now.done(), now.need());
        if (now.over() && now.absolves().isPresent()) finish(player);
        else if (now.over()) tell(player, "task.done");
    }

    /** Pays for what was asked, if it is done. @return whether it was */
    static boolean finish(ServerPlayer player) {
        Devotion d = Devotion.of(player);
        Devotion.Task task = d.task();
        if (task.none()) return false;
        if (task.kind().equals("bring")) {
            int have = player.getInventory().countItem(task.item());
            if (have < task.need()) return false;
            player.getInventory().clearOrCountMatchingItems(s -> s.is(task.item()), false, task.need(), player.inventoryMenu.getCraftSlots());
        } else if (!task.over()) return false;
        set(player, d.withTask(Devotion.Task.NONE));
        if (task.absolves().isPresent()) {
            Realms realms = Realms.of(player.level());
            realms.all().stream().filter(r -> r.centre().equals(task.absolves().get())).findFirst().ifPresent(realm -> {
                Realms.Standing s = realms.standing(realm, player);
                realms.set(realm, player, s.withRegard(Math.max(s.regard(), 0)).withBounty(0));
                tell(player, "absolved", realm.name());
            });
            FaithContent.award(player, "absolved");
        } else {
            add(player, 25);
            tell(player, "task.thanks");
            Realm here = Realms.of(player.level()).at(player.position());
            if (here != null) regard(player, here, 6);
            net.minecraft.world.level.block.Block.popResource(player.level(), player.blockPosition(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 5));
        }
        Chimes.tell(player, Chimes.ERRAND);
        return true;
    }

    // ---- enemies

    /** One of the elite has fallen to that player. */
    public static void slain(ServerPlayer player, Knight dead) {
        Devotion d = Devotion.of(player);
        Faith faith = d.faith();
        if (faith == null) return;
        if (faith == dead.faith) {
            add(player, -40);
            tell(player, "betrayed");
        } else if (faith.hates(dead.faith)) add(player, dead.order.commands ? 30 : 12);
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() == player) return;
        LivingEntity dead = event.getEntity();
        count(player, dead);
        Devotion d = Devotion.of(player);
        Faith faith = d.faith();
        if (faith == null) return;
        int rank = d.rank();
        if (faith == Faith.SATANIC && rank >= 3 && dead.getMaxHealth() >= 8) player.heal(1.5F);
        boolean counts = faith == Faith.CATHOLIC ? Grace.unholy(dead) : faith == Faith.SATANIC ? dead instanceof Enemy && !Grace.unholy(dead) : dead instanceof Enemy;
        if (faith == Faith.OLD && dead instanceof Animal && player.getRandom().nextInt(4) == 0) player.level().sendParticles(ParticleTypes.ANGRY_VILLAGER, dead.getX(), dead.getY() + 1, dead.getZ(), 2, 0.3, 0.2, 0.3, 0);
        if (!counts || dead instanceof Imp imp && imp.serves()) return;
        long day = Math.floorDiv(clock(player.level()), (long) DAY);
        int got = d.today().day() == day ? d.today().got() : 0;
        if (got >= A_DAY_OF_KILLS) return;
        set(player, Devotion.of(player).withToday(new Devotion.Today(day, got + 1)));
        add(player, 1);
    }

    // ---- what the ranks give

    private static void give(ServerPlayer player, Holder<Attribute> attribute, String name, double amount, Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        Identifier id = DragonRealms.id("faith/" + name);
        AttributeModifier old = instance.getModifier(id);
        if (old == null ? amount == 0 : old.amount() == amount) return;
        if (amount == 0) instance.removeModifier(id);
        else if (attribute.is(Attributes.MAX_HEALTH)) instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, operation));
        else instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        if (attribute.is(Attributes.MAX_HEALTH) && player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    /** by day or by night, under the sky */
    private static boolean dark(ServerLevel level) {
        return level.isDarkOutside() || !level.dimensionType().hasSkyLight();
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        Devotion d = Devotion.of(player);
        Faith faith = d.faith();
        int rank = d.rank();
        boolean catholic = faith == Faith.CATHOLIC, satanic = faith == Faith.SATANIC, old = faith == Faith.OLD;
        give(player, Attributes.MAX_HEALTH, "rank_health", catholic && rank >= 4 || old && rank >= 4 ? 4 : 0, Operation.ADD_VALUE);
        give(player, Attributes.ATTACK_DAMAGE, "rank_damage", satanic ? (rank >= 4 ? 0.1 : 0) + (rank >= 2 && dark(player.level()) ? 0.05 : 0) : 0, Operation.ADD_MULTIPLIED_BASE);
        give(player, Attributes.MOVEMENT_SPEED, "rank_speed", old && rank >= 2 ? 0.06 : 0, Operation.ADD_MULTIPLIED_BASE);
        give(player, Attributes.LUCK, "rank_luck", old && rank >= 5 ? 2 : 0, Operation.ADD_VALUE);
        give(player, Attributes.ATTACK_DAMAGE, "pact_damage", d.pact() ? 0.25 : 0, Operation.ADD_MULTIPLIED_BASE);
        give(player, Attributes.MAX_HEALTH, "pact_health", d.pact() ? -8 : 0, Operation.ADD_VALUE);
        // the wild closes the wounds of its own
        if (old && player.tickCount % 80 == 0 && player.getHealth() < player.getMaxHealth() && player.level().canSeeSky(player.blockPosition()) && dragonrealms.bond.Ground.earth(player.level().getBlockState(player.getOnPos()))) player.heal(1);
        if (old && rank >= 5 && timeOfDay(player.level()) < 40) player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 12000, 1, false, false));
        if (d.pact() && player.getRandom().nextInt(4) == 0) player.level().sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1, player.getZ(), 3, 0.3, 0.5, 0.3, 0);
        if (d.hour() < 0 && faith == null) return;
        // a banned one that waited is told once
        if (faith == null && d.banned() > 0 && player.level().getGameTime() > d.banned()) set(player, new Devotion("", 0, d.task(), d.hour(), d.pact(), d.today(), 0, 0));
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity().hasEffect(FaithContent.OUTCAST)) event.setAmount(event.getAmount() * 0.5F);
        if (event.getEntity().hasEffect(FaithContent.CURSED)) event.setAmount(event.getAmount() * 0.6F);
        if (event.getEntity() instanceof ServerPlayer player && Devotion.of(player).in(Faith.CATHOLIC) && Devotion.of(player).rank() >= 2) event.setAmount(event.getAmount() * 1.15F);
    }

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel)) return;
        float factor = 1;
        if (event.getSource().getEntity() instanceof ServerPlayer player && player != target) {
            Devotion d = Devotion.of(player);
            if (d.in(Faith.CATHOLIC) && d.rank() >= 3 && Grace.unholy(target)) factor *= 1.15F;
            if (d.in(Faith.SATANIC) && d.rank() >= 5 && player.getHealth() < player.getMaxHealth() * 0.35F) {
                factor *= 1.25F;
                player.heal(Math.min(3, event.getAmount() * 0.1F));
            }
        }
        if (target.hasEffect(FaithContent.CURSED)) factor *= 1.2F;
        if (target instanceof ServerPlayer player) {
            Devotion d = Devotion.of(player);
            if (d.in(Faith.SATANIC) && event.getSource().is(DamageTypeTags.IS_FIRE)) factor *= 0.65F;
            if (d.in(Faith.OLD) && d.rank() >= 3 && event.getSource().getEntity() == null) factor *= 0.75F;
        }
        if (factor != 1) event.setAmount(event.getAmount() * factor);
    }

    /** The last rank of the crusaders: death is refused once in a while. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Devotion d = Devotion.of(player);
        long now = player.level().getGameTime();
        if (!d.in(Faith.CATHOLIC) || d.rank() < 5 || now < d.mercy()) return;
        event.setCanceled(true);
        set(player, d.withMercy(now + 12000));
        player.setHealth(player.getMaxHealth() * 0.4F);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 2));
        Sign.put(player.level(), Sign.Kind.VOW, Faith.CATHOLIC, player, player.position(), 4, 0, 0, 120).on(player);
        Sign.put(player.level(), Sign.Kind.JUDGEMENT, Faith.CATHOLIC, player, player.position(), 4, 10, 2, 40);
        tell(player, "miracle");
    }

    static boolean isPriest(LivingEntity e, Faith faith) {
        return e instanceof Person p && p.job() == dragonrealms.realm.Job.PRIEST && p.realm() != null && p.realm().faith() == faith;
    }
}
