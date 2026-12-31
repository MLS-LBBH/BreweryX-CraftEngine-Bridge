package local.folia.bridge;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Immutable edition marker written into the JAR by build.ps1.
 *
 * <p>The standard build keeps all bridge features configurable. The Potato
 * edition is compiled from the same source but carries edition=potato in its
 * JAR resources. That edition hard-disables this add-on's one-hit-kill so it
 * cannot compete with the custom BreweryX core's native implementation.</p>
 */
final class BridgeBuildProfile {
    static final String EDITION;
    static final boolean ONE_HIT_KILL_LOCKED_OFF;

    static {
        String foundEdition = "standard";
        Properties properties = new Properties();
        try (InputStream input = BridgeBuildProfile.class.getResourceAsStream("/bridge-build.properties")) {
            if (input != null) {
                properties.load(input);
                foundEdition = properties.getProperty("edition", "standard").trim();
            }
        } catch (IOException | IllegalArgumentException ignored) {
            // A missing or unreadable profile marker is a standard, fully configurable build.
        }
        EDITION = foundEdition.isEmpty() ? "standard" : foundEdition;
        ONE_HIT_KILL_LOCKED_OFF = "potato".equalsIgnoreCase(EDITION);
    }

    private BridgeBuildProfile() {
    }
}
