package dragonrealms.people.client;

import dragonheroes.Look;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * How to paint somebody: layers of textures/people from the skin to the hat, and the colours of their slots (1 skin, 2 hair, 3 and 4 cloths, 5 leather, 6 eyes, 7 metal, 8 lips).
 *
 * @param wide   next to how wide a player is
 * @param figure the shape of the body under the clothes, a place in {@link Builds}, 0 for none
 * @param beardless for the beards that come with a lineage
 */
record Recipe(@Nullable Look look, boolean slim, List<String> layers, List<Integer> colors, float wide, int figure, boolean beardless) {
}
