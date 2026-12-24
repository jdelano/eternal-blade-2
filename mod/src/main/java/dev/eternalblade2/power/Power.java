package dev.eternalblade2.power;

import java.util.Locale;

/** Big FE amounts as people read them: 2B FE, 15.3M FE, 820k FE; and how long a wait is, in ticks: 45 s, 12 min, 3 h. */
public final class Power {
    private static final String[] UNITS = {"k", "M", "B", "T", "P", "E"};

    private Power() {}

    public static String format(long fe) {
        if (Math.abs(fe) < 1000) return fe + " FE";
        double value = fe;
        int unit = -1;
        while (Math.abs(value) >= 1000 && unit < UNITS.length - 1) {
            value /= 1000;
            unit++;
        }
        String number = Math.abs(value) >= 100 ? String.format(Locale.ROOT, "%.0f", value)
                : Math.abs(value) >= 10 ? String.format(Locale.ROOT, "%.1f", value) : String.format(Locale.ROOT, "%.2f", value);
        if (number.contains(".")) number = number.replaceAll("0+$", "").replaceAll("\\.$", "");
        return number + UNITS[unit] + " FE";
    }

    public static String time(long ticks) {
        long seconds = Math.max(1, ticks / 20);
        return seconds < 120 ? seconds + " s" : seconds < 7200 ? seconds / 60 + " min" : seconds / 3600 + " h";
    }
}
