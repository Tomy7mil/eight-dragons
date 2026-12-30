package dragonrealms.faith;

import dragonheroes.Race;
import dragonrealms.DragonRealms;
import dragonrealms.faith.mob.Knight;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Now and then a band of one faith marches against a place of the other. Who helps to drive it back is remembered there. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Crusades {
    private static final class War {
        final ServerLevel level;
        final Realm realm;
        final Faith by;
        final List<UUID> band = new ArrayList<>();
        int left = 9600;

        War(ServerLevel level, Realm realm, Faith by) {
            this.level = level;
            this.realm = realm;
            this.by = by;
        }
    }

    private static final List<War> WARS = new ArrayList<>();

    private Crusades() {
    }

    /** Whether this one belongs to a band that attacks that place now. */
    public static boolean marches(LivingEntity e, Realm against) {
        return e instanceof Knight k && k.crusade() != null && k.crusade().centre().equals(against.centre());
    }

    public static boolean isAttacked(Realm realm) {
        return WARS.stream().anyMatch(w -> w.realm.centre().equals(realm.centre()));
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (level.getGameTime() % 20 == 0) for (War war : List.copyOf(WARS)) if (war.level == level) watch(war);
        if (level.getGameTime() % 1200 != 77 || !FaithConfig.CRUSADES.get() || WARS.stream().anyMatch(w -> w.level == level)) return;
        // every minute, and a day has twenty of them
        if (level.getRandom().nextInt(20 * FaithConfig.CRUSADE_DAYS.get()) != 0) return;
        List<Realm> near = Realms.of(level).all().stream().filter(r -> r.faith() != Faith.OLD && level.players().stream().anyMatch(p -> !p.isSpectator() && p.position().subtract(Vec3.atCenterOf(r.centre())).horizontalDistance() < r.kind().radius + 40)
                // nobody loses a world that has only just begun to a war of others
                && level.players().stream().noneMatch(p -> !p.isSpectator() && p.position().subtract(Vec3.atCenterOf(r.centre())).horizontalDistance() < r.kind().radius + 80 && dragonrealms.people.Folks.green(p))).toList();
        if (!near.isEmpty()) start(level, near.get(level.getRandom().nextInt(near.size())));
    }

    /** @return whether there was a place for the band to come from */
    public static boolean start(ServerLevel level, Realm realm) {
        Faith by = realm.faith() == Faith.CATHOLIC ? Faith.SATANIC : Faith.CATHOLIC;
        War war = new War(level, realm, by);
        int soldiers = realm.kind().small() ? 3 : realm.kind() == Kind.KINGDOM ? 9 : 6;
        double from = level.getRandom().nextDouble() * Math.PI * 2;
        Vec3 start = null;
        for (int i = 0; i < 12 && start == null; i++, from += Math.PI / 6) {
            Vec3 at = Vec3.atCenterOf(realm.centre()).add(new Vec3(realm.kind().radius * 0.75 + 16, 0, 0).yRot((float) from));
            BlockPos p = BlockPos.containing(at);
            if (!level.isLoaded(p)) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ());
            if (Math.abs(y - realm.centre().getY()) < 24 && level.getFluidState(new BlockPos(p.getX(), y - 1, p.getZ())).isEmpty()) start = new Vec3(at.x, y, at.z);
        }
        if (start == null) return false;
        for (int i = 0; i < soldiers + (realm.kind().small() ? 0 : 1); i++) {
            Knight knight = Knights.create(level, Knight.Order.of(by, i == soldiers), null, Race.HUMAN);
            Vec3 at = start.add((i % 3 - 1) * 2.2, 0, (i / 3) * 2.2);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z));
            knight.snapTo(at.x, y, at.z, level.getRandom().nextFloat() * 360, 0);
            knight.march(realm);
            level.addFreshEntity(knight);
            war.band.add(knight.getUUID());
        }
        WARS.add(war);
        for (ServerPlayer player : near(war)) {
            player.sendSystemMessage(Component.translatable(Rites.key("crusade." + by.id()), realm.name()).withColor(by.color));
            level.playSound(null, player, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.2F, by == Faith.CATHOLIC ? 1.1F : 0.7F);
        }
        return true;
    }

    private static List<ServerPlayer> near(War war) {
        return war.level.players().stream().filter(p -> p.position().subtract(Vec3.atCenterOf(war.realm.centre())).horizontalDistance() < war.realm.kind().radius + 60).toList();
    }

    private static void watch(War war) {
        war.left -= 20;
        long alive = war.band.stream().filter(id -> war.level.getEntity(id) instanceof Knight k && k.isAlive()).count();
        if (alive > 0 && war.left > 0) return;
        WARS.remove(war);
        dragonrealms.accord.Courts.marched(war.level, war.realm, alive == 0);
        for (UUID id : war.band) if (war.level.getEntity(id) instanceof Knight k && k.isAlive()) k.discard();
        for (ServerPlayer player : near(war)) {
            Faith own = Devotion.of(player).faith();
            if (own == war.by) {
                Devotions.tell(player, "crusade.failed");
                continue;
            }
            player.sendSystemMessage(Component.translatable(Rites.key("crusade.over"), war.realm.name()).withColor(war.realm.faith().color));
            if (war.left <= 0) continue;
            Devotions.regard(player, war.realm, 20);
            Devotions.add(player, own == war.realm.faith() ? 40 : 0);
            Block.popResource(war.level, player.blockPosition(), new ItemStack(Items.EMERALD, 8));
            FaithContent.award(player, "crusade");
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        WARS.clear();
    }
}
