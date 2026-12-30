package dragonheroes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobDespawnEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A monster that kills a player gets a name, a title and more strength. It stays where it won, until somebody comes to settle it. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Nemesis {
    private static final String TAG = "dragon_heroes.nemesis";
    private static final int TITLES = 16, MOST = 6;
    private static final String[] A = {"Gor", "Mal", "Vex", "Kra", "Zul", "Dro", "Skar", "Hag", "Ur", "Bel", "Nyx", "Thar", "Orm", "Rag", "Sil", "Vor"}, B = {"gash", "thar", "mok", "resh", "vyn", "dak", "zor", "ghul", "nak", "rith", "bane", "mar", "zhul", "ek", "oth", "ar"};

    /** What the world remembers, also while the monster is not loaded. */
    public record Grudge(UUID id, String name, int title, String kind, String victim, String dimension, BlockPos pos, int kills) {
        static final Codec<Grudge> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.fieldOf("id").forGetter(Grudge::id), Codec.STRING.fieldOf("name").forGetter(Grudge::name), Codec.INT.fieldOf("title").forGetter(Grudge::title),
                Codec.STRING.fieldOf("kind").forGetter(Grudge::kind), Codec.STRING.fieldOf("victim").forGetter(Grudge::victim), Codec.STRING.fieldOf("dimension").forGetter(Grudge::dimension), BlockPos.CODEC.fieldOf("pos").forGetter(Grudge::pos),
                Codec.INT.fieldOf("kills").forGetter(Grudge::kills)).apply(i, Grudge::new));

        public MutableComponent full() {
            return Component.translatable("nemesis." + DragonHeroes.ID + ".name", this.name, Component.translatable("nemesis." + DragonHeroes.ID + ".title." + this.title));
        }
    }

    public static final class Grudges extends SavedData {
        private static final Codec<Grudges> CODEC = Grudge.CODEC.listOf().fieldOf("grudges").codec().xmap(Grudges::new, g -> List.copyOf(g.all.values()));
        static final SavedDataType<Grudges> TYPE = new SavedDataType<>(DragonHeroes.id("grudges"), Grudges::new, CODEC, null);
        private final Map<UUID, Grudge> all = new HashMap<>();

        public Grudges() {
        }

        private Grudges(List<Grudge> all) {
            for (Grudge g : all) this.all.put(g.id, g);
        }

        static Grudges of(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(TYPE);
        }

        public List<Grudge> all() {
            return new ArrayList<>(this.all.values());
        }

        void put(Grudge g) {
            this.all.put(g.id, g);
            this.setDirty();
        }

        void remove(UUID id) {
            if (this.all.remove(id) != null) this.setDirty();
        }
    }

    /** those that are loaded, with the bar of each */
    private static final Map<Mob, ServerBossEvent> LOADED = new HashMap<>();

    private Nemesis() {
    }

    public static List<Grudge> all(MinecraftServer server) {
        return Grudges.of(server).all();
    }

    private static boolean fit(LivingEntity killer) {
        return killer instanceof Mob mob && mob instanceof Enemy && mob.isAlive() && mob.getMaxHealth() < 200 && !mob.is(Tags.EntityTypes.BOSSES) && Allies.owner(mob) == null
                && mob.entityTags().stream().noneMatch(t -> t.startsWith("dragon_dungeons")) && mob.getPersistentData().getLongOr("dragon_heroes.fleeting", 0) == 0;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity().level() instanceof ServerLevel level)) return;
        if (event.getEntity() instanceof ServerPlayer victim) {
            if (event.getSource().getEntity() instanceof LivingEntity killer && fit(killer)) crown(level, (Mob) killer, victim);
        } else if (event.getEntity() instanceof Mob mob && mob.getPersistentData().contains(TAG)) fall(level, mob, event);
    }

    /** One more death on its account. */
    private static void crown(ServerLevel level, Mob mob, ServerPlayer victim) {
        CompoundTag own = mob.getPersistentData().getCompoundOrEmpty(TAG);
        RandomSource dice = mob.getRandom();
        boolean first = own.isEmpty();
        int kills = Math.min(MOST, own.getIntOr("kills", 0) + 1);
        String name = first ? A[dice.nextInt(A.length)] + B[dice.nextInt(B.length)] : own.getStringOr("name", "Vexgash");
        int title = first ? dice.nextInt(TITLES) : own.getIntOr("title", 0);
        own = new CompoundTag();
        own.putString("name", name);
        own.putInt("title", title);
        own.putInt("kills", kills);
        own.putString("victim", victim.getGameProfile().name());
        mob.getPersistentData().put(TAG, own);
        BlockPos place = mob.blockPosition();
        Grudge grudge = new Grudge(mob.getUUID(), name, title, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString(), victim.getGameProfile().name(), level.dimension().identifier().toString(), place, kills);
        Grudges.of(level.getServer()).put(grudge);
        strengthen(mob, grudge);
        mob.setHealth(mob.getMaxHealth());
        // the sun does not settle this for anybody
        mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false));
        follow(mob);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mob.getX(), mob.getY(1), mob.getZ(), 40, 0.4, 0.6, 0.4, 0.06);
        if (Fx.OLYMPUS) OlympusLink.fx(level, "PILLAR", "BLOOD", mob.position(), 1.6F, 30);
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            Chimes.tell(p, Chimes.NEMESIS);
            p.sendSystemMessage(Component.translatable("nemesis." + DragonHeroes.ID + (first ? ".born" : ".again"), victim.getDisplayName(), grudge.full(), place.getX(), place.getY(), place.getZ(), mob.getType().getDescription()).withColor(0xE8504A));
        }
        Chronicle.learn(victim, "nemesis");
    }

    private static void strengthen(Mob mob, Grudge grudge) {
        int kills = grudge.kills;
        BlockPos place = grudge.pos;
        mob.setCustomName(grudge.full().withColor(0xE8504A));
        mob.setCustomNameVisible(true);
        mob.setPersistenceRequired();
        mob.setHomeTo(place, 24);
        grow(mob, Attributes.MAX_HEALTH, 0.6 + 0.5 * kills, Operation.ADD_MULTIPLIED_TOTAL);
        grow(mob, Attributes.ATTACK_DAMAGE, 0.1 + 0.12 * kills, Operation.ADD_MULTIPLIED_TOTAL);
        grow(mob, Attributes.ARMOR, 2 * kills, Operation.ADD_VALUE);
        grow(mob, Attributes.KNOCKBACK_RESISTANCE, Math.min(0.7, 0.2 + 0.1 * kills), Operation.ADD_VALUE);
        grow(mob, Attributes.MOVEMENT_SPEED, 0.05, Operation.ADD_MULTIPLIED_BASE);
        grow(mob, Attributes.SCALE, Math.min(0.4, 0.1 + 0.05 * kills), Operation.ADD_MULTIPLIED_BASE);
    }

    /** Drowned zombies and the like are still who they were. */
    @SubscribeEvent
    public static void onChange(net.neoforged.neoforge.event.entity.living.LivingConversionEvent.Post event) {
        if (!(event.getEntity() instanceof Mob before) || !(event.getOutcome() instanceof Mob now) || !(now.level() instanceof ServerLevel level) || !before.getPersistentData().contains(TAG)) return;
        CompoundTag own = before.getPersistentData().getCompoundOrEmpty(TAG);
        now.getPersistentData().put(TAG, own.copy());
        unfollow(before);
        Grudges grudges = Grudges.of(level.getServer());
        grudges.remove(before.getUUID());
        Grudge grudge = new Grudge(now.getUUID(), own.getStringOr("name", "?"), own.getIntOr("title", 0), net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(now.getType()).toString(), own.getStringOr("victim", "?"),
                level.dimension().identifier().toString(), now.blockPosition(), own.getIntOr("kills", 1));
        grudges.put(grudge);
        strengthen(now, grudge);
        now.setHealth(now.getMaxHealth());
        follow(now);
    }

    private static void grow(Mob mob, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> what, double more, Operation operation) {
        var attribute = mob.getAttribute(what);
        if (attribute != null) attribute.addOrReplacePermanentModifier(new AttributeModifier(DragonHeroes.id("nemesis"), more, operation));
    }

    /** Settled. Everybody who was close gets a part, and there is something to hang on the wall. */
    private static void fall(ServerLevel level, Mob mob, LivingDeathEvent event) {
        CompoundTag own = mob.getPersistentData().getCompoundOrEmpty(TAG);
        int kills = own.getIntOr("kills", 1);
        Grudges.of(level.getServer()).remove(mob.getUUID());
        unfollow(mob);
        ServerPlayer killer = event.getSource().getEntity() instanceof ServerPlayer p ? p : Allies.owner(event.getSource().getEntity());
        if (killer == null && mob.getKillCredit() instanceof ServerPlayer p) killer = p;
        Component name = mob.getCustomName() == null ? mob.getType().getDescription() : mob.getCustomName();
        String victim = own.getStringOr("victim", "?");
        if (killer == null) {
            level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("nemesis." + DragonHeroes.ID + ".gone", name).withColor(0x9A9082), false);
            return;
        }
        int runes = Math.round((150 + mob.getMaxHealth() * 2) * (1 + 0.4F * kills));
        for (ServerPlayer p : level.players()) if (p == killer || p.isAlive() && !p.isSpectator() && p.distanceToSqr(mob) < 48 * 48) {
            Runes.prize(p, runes);
            Dealings.teach(p, "gesta", 40 + 10 * kills);
            Gestas.did(p, "nemesis", 1);
            p.setData(Content.FEUDS, p.getData(Content.FEUDS) + 1);
            Title.look(p, false);
            Chronicle.learn(p, "nemesis");
        }
        ItemStack trophy = new ItemStack(Content.TROPHY.get());
        trophy.set(DataComponents.CUSTOM_NAME, Component.translatable("item." + DragonHeroes.ID + ".nemesis_trophy.of", own.getStringOr("name", "?")).withStyle(s -> s.withItalic(false).withColor(0xF0A060)));
        trophy.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item." + DragonHeroes.ID + ".nemesis_trophy.lore", name.copy().withStyle(s -> s.withColor(0xE8504A)), mob.getType().getDescription(), victim, killer.getDisplayName()).withStyle(s -> s.withItalic(false).withColor(0x9A9082)))));
        mob.spawnAtLocation(level, trophy);
        level.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY(0.7), mob.getZ(), 50, 0.5, 0.7, 0.5, 0.08);
        level.playSound(null, mob.blockPosition(), Chimes.CONQUEST, SoundSource.PLAYERS, 1, 1);
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("nemesis." + DragonHeroes.ID + (victim.equals(killer.getGameProfile().name()) ? ".settled" : ".fallen"), killer.getDisplayName(), name, victim, runes).withColor(0xF0C060), false);
    }

    // ---- as long as it lives

    private static void follow(Mob mob) {
        Component name = mob.getCustomName() == null ? mob.getType().getDescription() : mob.getCustomName();
        ServerBossEvent bar = LOADED.get(mob);
        if (bar == null) LOADED.put(mob, new ServerBossEvent(UUID.randomUUID(), name, BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6));
        else bar.setName(name);
    }

    private static void unfollow(Mob mob) {
        ServerBossEvent bar = LOADED.remove(mob);
        if (bar != null) bar.removeAllPlayers();
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel && event.getEntity() instanceof Mob mob && mob.getPersistentData().contains(TAG)) follow(mob);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob mob) || !LOADED.containsKey(mob)) return;
        unfollow(mob);
        // gone for good without dying: peace, or a command
        if (mob.getRemovalReason() == net.minecraft.world.entity.Entity.RemovalReason.DISCARDED) Grudges.of(level.getServer()).remove(mob.getUUID());
    }

    @SubscribeEvent
    public static void onDespawn(MobDespawnEvent event) {
        if (event.getEntity().getPersistentData().contains(TAG)) event.setResult(MobDespawnEvent.Result.DENY);
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        int time = event.getServer().getTickCount();
        if (LOADED.isEmpty() || time % 10 != 0) return;
        for (Map.Entry<Mob, ServerBossEvent> e : LOADED.entrySet()) {
            Mob mob = e.getKey();
            ServerBossEvent bar = e.getValue();
            ServerLevel level = (ServerLevel) mob.level();
            bar.setProgress(Math.clamp(mob.getHealth() / mob.getMaxHealth(), 0, 1));
            for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
                boolean near = p.level() == level && p.distanceToSqr(mob) < 28 * 28 && (p.distanceToSqr(mob) < 100 || p.hasLineOfSight(mob));
                boolean far = p.level() != level || p.distanceToSqr(mob) > 40 * 40;
                if (near) bar.addPlayer(p);
                else if (far) bar.removePlayer(p);
            }
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mob.getX(), mob.getY(1.1), mob.getZ(), 2, 0.2, 0.05, 0.2, 0.005);
            if (time % 200 != 0) continue;
            // it heals when nobody fights it, and the world knows where it goes
            if (mob.getTarget() == null && mob.getHealth() < mob.getMaxHealth()) mob.heal(mob.getMaxHealth() * 0.1F);
            Grudges grudges = Grudges.of(level.getServer());
            Grudge g = grudges.all.get(mob.getUUID());
            if (g != null && g.pos.distSqr(mob.blockPosition()) > 64) grudges.put(new Grudge(g.id, g.name, g.title, g.kind, g.victim, level.dimension().identifier().toString(), mob.blockPosition(), g.kills));
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        LOADED.clear();
    }
}
