package dragonrealms.faith.block;

/** What a piece of a temple is for. */
public enum Role {
    ALTAR(14, 0), FONT(12, 0), CONFESSIONAL(24, 0), BELL(16, 0), PENTAGRAM(0, 9), PULPIT(16, 0), BRAZIER(13, 14), STATUE(24, 0), CANDELABRA(16, 13), CRUCIFIX(16, 0), GLASS(16, 4);

    /** height in sixteenths of a block; what is higher than one and a half cannot be jumped over anyway */
    final int high;
    final int light;

    Role(int high, int light) {
        this.high = high;
        this.light = light;
    }
}
