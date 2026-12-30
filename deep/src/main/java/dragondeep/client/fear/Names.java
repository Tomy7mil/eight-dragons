package dragondeep.client.fear;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Somebody almost says a name: only its syllables, breathed without a voice. The name never leaves the game, it only chooses which of twenty sounds are heard. */
final class Names {
    private static final String VOWELS = "aeiou";

    private Names() {
    }

    /** The syllables of a name as the sounds have them: h, s, t or m, and a vowel. */
    static List<String> syllables(String name) {
        String s = Normalizer.normalize(name, Normalizer.Form.NFD).toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "").replace("qu", "k").replace("gu", "g").replace('y', 'i').replace('w', 'u');
        List<String> all = new ArrayList<>();
        char before = ' ';
        for (int i = 0; i < s.length() && all.size() < 4; i++) {
            char c = s.charAt(i);
            if (VOWELS.indexOf(c) < 0) {
                before = c;
                continue;
            }
            // two vowels that belong together are one syllable, and the stronger one is heard
            char vowel = c;
            while (i + 1 < s.length() && VOWELS.indexOf(s.charAt(i + 1)) >= 0) {
                char other = s.charAt(++i);
                if ("aeo".indexOf(vowel) < 0) vowel = other;
            }
            String onset = "szxfv".indexOf(before) >= 0 || before == 'c' && (vowel == 'e' || vowel == 'i') ? "s" : "tkpdbgcq".indexOf(before) >= 0 ? "t" : "mnlr".indexOf(before) >= 0 ? "m" : "h";
            all.add(onset + vowel);
            before = ' ';
        }
        return all.isEmpty() ? List.of("ho", "ma") : all;
    }

    /** Right at the ear, in a moment of silence: only once, and not all of it. */
    static void near(LocalPlayer you, Vec3 at) {
        List<String> name = syllables(you.getGameProfile().name());
        for (int i = 0; i < Math.min(3, name.size()); i++) {
            int n = i;
            Director.laterStep(i * 5, () -> Director.play(Heard.of("name." + name.get(n), at, 0.4F, 0.88F - 0.03F * n).says(n == 0 ? "name" : null).alone()));
        }
    }

    /** Says it at a place behind somebody; it breaks off when they turn round. */
    static int whisper(LocalPlayer you, Vec3 at) {
        List<String> name = syllables(you.getGameProfile().name());
        float voice = 0.88F + Director.DICE.nextFloat() * 0.14F;
        Vec3 from = at.subtract(you.getEyePosition());
        int gap = 4 + Director.DICE.nextInt(2);
        for (int i = 0; i < name.size(); i++) {
            int n = i;
            Director.later(i * gap + (i == name.size() - 1 ? 1 : 0), () -> {
                Vec3 now = you.getEyePosition().add(from);
                if (Senses.sees(now) > 0.6) return;
                Director.play(Heard.of("name." + name.get(n), now, 0.52F * (n == 0 ? 0.8F : 1), voice * (1.03F - 0.035F * n)).says(n == 0 ? "name" : null));
            });
        }
        return name.size() * gap + 40;
    }
}
