package net.vortexdevelopment.ultimatestacker;

public final class PlatformSupport {

    private static final String PAPER_EVENT_CLASS = "com.destroystokyo.paper.event.entity.ExperienceOrbMergeEvent";
    private static final boolean PAPER_SERVER = detectPaperServer();

    private PlatformSupport() {
    }

    public static boolean supportsAutoTranslation() {
        return PAPER_SERVER;
    }

    private static boolean detectPaperServer() {
        try {
            Class.forName(PAPER_EVENT_CLASS);
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }
}
