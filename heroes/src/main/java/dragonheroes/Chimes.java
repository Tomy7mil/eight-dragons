package dragonheroes;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** The little sounds of the pack, all of one family (tools/sound_art/sounds.py). They need no register: mods that do not know this one may play them by name. */
public final class Chimes {
    public static final SoundEvent LEVEL = of("level"), LEARN = of("learn"), MASTER = of("master"), PAGE = of("page"), CHAPTER = of("chapter"), STEP = of("step"), ERRAND = of("errand"), COINS = of("coins"),
            CUT_PURSE = of("cut_purse"), TRUST_UP = of("trust_up"), TRUST_DOWN = of("trust_down"), BOND = of("bond"), READY = of("ready"), PERK = of("perk"), RUNE = of("rune"), ATTRIBUTE = of("attribute"),
            ROOM = of("room"), CONQUEST = of("conquest"), NEMESIS = of("nemesis"), STEALTH = of("stealth"), WHISTLE = of("whistle"), LETTER = of("letter"),
            PRAYER = of("prayer"), DARK_PRAYER = of("dark_prayer"), OLD_SONG = of("old_song"), HYMN = of("hymn"), DARK_HYMN = of("dark_hymn"), OLD_HYMN = of("old_hymn");

    private Chimes() {
    }

    public static SoundEvent of(String name) {
        return SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("dragon_heroes", "ui." + name));
    }

    /** Only this player hears it. */
    public static void tell(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        // in the Echo everything is quiet, and a clear bell would be the loudest thing there
        if (player.level().dimension().identifier().getNamespace().equals("dragon_deep")) volume *= 0.25F;
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.Holder.direct(sound), SoundSource.PLAYERS, player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
    }

    public static void tell(ServerPlayer player, SoundEvent sound) {
        tell(player, sound, 1, 1);
    }
}
