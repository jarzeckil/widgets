package fixture;

/** Mirrors an intent router that compares the extra with string constants. */
public final class Router {
    public static final String EXTRA_MODE = "com.anthropic.claude.intent.extra.START_CHAT_MODE";

    public static int route(String mode, long seed) {
        // const-wide (5 code units) before const-string exercises instruction widths.
        long mixed = seed ^ 0x123456789ABCDEFL;
        int[] table = {1, 2, 3, 4};
        switch ((int) (mixed & 3)) {
            case 0: return table[0];
            case 1: return table[1];
            case 2: return table[2];
            default: break;
        }
        if ("BELL_MODE".equals(mode)) return 10;
        if ("PROJECTS_LIST".equals(mode)) return 11;
        return 0;
    }
}
