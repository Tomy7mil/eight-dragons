package dragonrealms.realm;

import dragonheroes.Race;

import java.util.Random;

/** Names of places and of people. The same seed gives the same name. */
public final class Names {
    private Names() {
    }

    private static String pick(Random dice, String... all) {
        return all[dice.nextInt(all.length)];
    }

    public static String realm(Realm realm) {
        Random dice = new Random(realm.seed() * 31 + 7);
        String[] first = switch (realm.race()) {
            case HUMAN -> new String[]{"Villa", "Monte", "Puente", "Torre", "Campo", "Fuente", "Peña"};
            case ELF -> new String[]{"Ael", "Sil", "Lor", "Ithil", "Nim", "Cael"};
            case DWARF -> new String[]{"Khaz", "Dur", "Bar", "Thor", "Grim", "Kaz"};
            case ORC -> new String[]{"Gor", "Urz", "Kra", "Mog", "Shar", "Dur"};
            case DRAGONBORN -> new String[]{"Drak", "Vor", "Pyr", "Ash", "Kael", "Zar"};
            case FELINE -> new String[]{"Miu", "Ras", "Neka", "Siam", "Baste", "Kiri"};
            case LYCAN -> new String[]{"Lup", "Wulf", "Fen", "Luna", "Gar", "Ulv"};
            case TIEFLING -> new String[]{"Bel", "Mal", "Zeph", "Ner", "Az", "Lil"};
            case TRITON -> new String[]{"Mar", "Ner", "Thal", "Cor", "Ond", "Pel"};
            case FAE -> new String[]{"Flor", "Tita", "Brill", "Rocí", "Pica", "Luci"};
            case REVENANT -> new String[]{"Mort", "Ceni", "Sep", "Umb", "Ossa", "Nihil"};
            case STONEKIN -> new String[]{"Gran", "Basal", "Rocc", "Petra", "Onix", "Mol"};
        };
        String[] last = realm.race() == Race.HUMAN ? new String[]{"clara", "rubio", "alto", "nueva", "real", "seca", "blanca", "mayor"} : new String[]{"ador", "heim", "oria", "dun", "aris", "goth", "mir", "eth", "una", "wyn"};
        String name = pick(dice, first) + pick(dice, last);
        if (realm.kind() == Kind.CITY && realm.faith() == Faith.CATHOLIC) name = pick(dice, "San ", "Santa ").equals("San ") ? "San " + pick(dice, "Miguel", "Jorge", "Pedro", "Marcos", "Gabriel") + " de " + name : "Santa " + pick(dice, "María", "Lucía", "Clara", "Juana") + " de " + name;
        if (realm.kind() == Kind.CITY && realm.faith() == Faith.SATANIC) name = pick(dice, "Noche", "Sima", "Trono", "Puerta") + " de " + name;
        if (realm.kind() == Kind.INN) return "Venta " + pick(dice, "del Dragón Dormido", "de la Rueda Rota", "del Ciervo Blanco", "de las Siete Velas", "del Último Trago", "de la Herradura", "del Cuervo Cojo", "de la Marmita", "de los Dos Caminos", "del Gato Tuerto", "de la Buena Sombra", "del Farol Verde");
        if (realm.kind() == Kind.KINGDOM) name = switch (realm.race()) {
            case HUMAN -> (realm.faith() == Faith.SATANIC ? pick(dice, "Corte", "Corona", "Alcázar") : pick(dice, "Villarreal", "Corte", "Alcázar")) + " de " + name;
            case DWARF -> "Gran " + pick(dice, "Yunque", "Martillo", "Bastión") + " de " + name;
            case ELF -> pick(dice, "Torres", "Corte", "Jardines") + " de " + name;
            case FELINE -> pick(dice, "Alcázar", "Cúpulas", "Oasis Real") + " de " + name;
            default -> pick(dice, "Trono", "Gran Fuerte", "Corona") + " de " + name;
        };
        return name;
    }

    public static String person(Race race, boolean woman, long seed) {
        Random dice = new Random(seed);
        if (race == Race.HUMAN) return (woman ? pick(dice, "Inés", "Leonor", "Beatriz", "Jimena", "Elvira", "Constanza", "Isabel", "Mencía", "Aldonza", "Urraca", "Blanca", "Catalina")
                : pick(dice, "Rodrigo", "Álvaro", "Gonzalo", "Diego", "Martín", "Hernán", "Lope", "Nuño", "Sancho", "Fadrique", "Beltrán", "Tomé")) + " " + pick(dice, "Herrero", "de la Vega", "Molina", "del Río", "Castaño", "Quiroga", "Pardo", "Luján", "Robles", "Aguilar");
        String[] a = switch (race) {
            case ELF -> new String[]{"Ae", "Li", "Fae", "Ny", "Tha", "Eru"};
            case DWARF -> new String[]{"Bro", "Thra", "Gim", "Dwa", "Bal", "Ka"};
            case ORC -> new String[]{"Gra", "Uk", "Zog", "Mur", "Sha", "Gho"};
            case FAE -> new String[]{"Pi", "Lu", "Titi", "Bri", "Mimi", "Zu"};
            default -> new String[]{"Ka", "Ve", "Zar", "Mo", "Ri", "Sa"};
        };
        return pick(dice, a) + pick(dice, "ra", "len", "gor", "mir", "nix", "dar", "ven", "lis", "rok", "thas") + (woman ? pick(dice, "a", "ia", "elle", "is") : pick(dice, "", "on", "ar", "us"));
    }
}
