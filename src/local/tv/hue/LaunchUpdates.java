package local.tv.hue;

import java.time.LocalDate;

/** Persistent policy for checks made by opening the launcher icon. */
final class LaunchUpdates {
    private LaunchUpdates() {}

    static boolean due(boolean enabled, boolean module, String lastDay, LocalDate today) {
        return enabled && !module && !today.toString().equals(lastDay);
    }

    static boolean newer(String tag, String version, boolean beta) {
        return UpdateVersion.eligible(tag, UpdateVersion.preview(tag), beta)
                && UpdateVersion.compare(tag, version) > 0;
    }

    static boolean shouldPrompt(String tag, String prompted) {
        return !tag.isEmpty() && !tag.equals(prompted);
    }
}
