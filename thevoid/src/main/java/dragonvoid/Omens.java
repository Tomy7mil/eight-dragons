package dragonvoid;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;

/** Three minutes between the last lock and what comes then: enough to eat, to mend and to call those whom one wants beside oneself. */
public final class Omens {
    public static final int LONG = 3600;

    private Omens() {
    }

    /** Once a second for everybody. */
    static void tick(ServerPlayer p) {
        Fate fate = Fate.of(p);
        if (DragonVoid.here(p.level()) || !p.isAlive() || p.isSpectator()) return;
        long now = p.level().getServer().overworld().getGameTime();
        if (!fate.open()) {
            if (Fate.locks(p) != 7) return;
            // whoever had done it all before this was here is not surprised at once: they get the splinter and choose the hour
            boolean old = p.tickCount < 400 || !Config.COMES.get();
            Fate.set(p, fate.opened(old ? 0 : now + LONG));
            if (old) {
                Passage.shard(p);
                p.sendSystemMessage(Component.translatable("message.dragon_void.old").withColor(0xE9D8B0));
            } else {
                PacketDistributor.sendToPlayer(p, Net.Words.of(80, "omen0"));
                play(p, Content.OMEN.get(), 1.4F, 1);
                olympus.Tasks.later(p.level(), 90, () -> {
                    if (!p.hasDisconnected()) p.sendSystemMessage(Component.translatable("message.dragon_void.omen", (int) Passage.NEAR).withColor(0xE9D8B0));
                });
                var there = p.level().getServer().getLevel(DragonVoid.VOID);
                if (there != null) Hall.prepare(there);
            }
            return;
        }
        if (fate.due() == 0) return;
        int left = (int) ((fate.due() - now) / 20);
        if (left == 120 || left == 60) {
            PacketDistributor.sendToPlayer(p, Net.Words.of(60, left == 120 ? "omen1" : "omen2"));
            play(p, Content.OMEN.get(), 1, left == 120 ? 0.9F : 0.8F);
            for (ServerPlayer q : Passage.with(p)) q.sendOverlayMessage(q == p ? Component.translatable("message.dragon_void.left." + left).withColor(0xE05048) : Component.translatable("message.dragon_void.beside", p.getDisplayName()).withColor(0xE05048));
        }
        if (left <= 30 && left > 0 && (left <= 12 || left % 3 == 0)) play(p, Content.HEART.get(), 1.2F, 1 + (30 - left) * 0.012F);
        if (left > 0) return;
        if (Passage.calm(p)) Passage.take(p);
        // it can wait
        else if (left % 15 == 0) p.sendOverlayMessage(Component.translatable("message.dragon_void.waits").withColor(0xE05048));
    }

    static void play(ServerPlayer p, SoundEvent sound, float volume, float pitch) {
        p.connection.send(new ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.HOSTILE, p.getX(), p.getY(), p.getZ(), volume, pitch, p.getRandom().nextLong()));
    }
}
