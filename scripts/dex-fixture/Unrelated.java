package fixture;

/** Constants that must not be reported: this class never loads BELL_MODE. */
public final class Unrelated {
    public static String name() {
        return "UNRELATED_CONSTANT";
    }
}
