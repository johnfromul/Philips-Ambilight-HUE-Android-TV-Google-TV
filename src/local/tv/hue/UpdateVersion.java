package local.tv.hue;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class UpdateVersion {
    private static final Pattern NAME = Pattern.compile("^v?([0-9]{1,6}(?:\\.[0-9]{1,6})*)([a-z]?)(?:-(test|legacy)([0-9]{1,6})([a-z]?))?$");

    // A local wizard build follows the same update channel as its base preview.
    private static String base(String name) {
        if (name.endsWith("-test57a-tint")) return name.substring(0, name.length() - "-tint".length());
        if (name.endsWith("-test57a-40")) return name.substring(0, name.length() - 3);
        return name.endsWith("-wizard") ? name.substring(0, name.length() - 7) : name;
    }

    static boolean preview(String name) {
        Matcher version = NAME.matcher(base(name));
        return version.matches() && version.group(3) != null;
    }

    static boolean eligible(String tag, boolean prerelease, boolean previews) {
        return NAME.matcher(tag).matches() && tag.startsWith("v") &&
                (prerelease ? previews && tag.contains("-test") : !preview(tag));
    }

    static int compare(String first, String second) {
        Matcher left = NAME.matcher(base(first)), right = NAME.matcher(base(second));
        if (!left.matches() || !right.matches()) throw new IllegalArgumentException("Invalid update version");
        String[] a = left.group(1).split("\\."), b = right.group(1).split("\\.");
        for (int i=0; i<Math.max(a.length,b.length); i++) {
            int diff = Integer.compare(i<a.length ? Integer.parseInt(a[i]) : 0, i<b.length ? Integer.parseInt(b[i]) : 0);
            if (diff!=0) return diff;
        }
        int suffix = left.group(2).compareTo(right.group(2));
        if (suffix!=0) return suffix;
        String l=left.group(3), r=right.group(3);
        if (l==null || r==null) return Boolean.compare(l==null,r==null);
        if (!l.equals(r)) return "test".equals(l) ? 1 : -1;
        int n=Integer.compare(Integer.parseInt(left.group(4)), Integer.parseInt(right.group(4)));
        return n!=0 ? n : left.group(5).compareTo(right.group(5));
    }
}
