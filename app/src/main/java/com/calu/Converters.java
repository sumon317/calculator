package com.calu;

import java.util.Locale;

// Pure unit + currency conversion math and number formatting.
// No Android imports, so it runs in the desktop-JVM test battery.
final class Converters {

    static final String[] CATEGORIES = {
            "LENGTH", "MASS", "VOLUME", "TEMPERATURE", "AREA", "SPEED", "TIME", "DATA"
    };

    // Base units: m, kg, L, C, m2, m/s, s, B.
    private static final String[] LENGTH_U = { "mm", "cm", "m", "km", "in", "ft", "yd", "mi" };
    private static final double[] LENGTH_F = { 0.001, 0.01, 1, 1000, 0.0254, 0.3048, 0.9144, 1609.344 };

    private static final String[] MASS_U = { "mg", "g", "kg", "t", "oz", "lb", "st", "ton" };
    private static final double[] MASS_F = {
            1e-6, 0.001, 1, 1000, 0.028349523125, 0.45359237, 6.35029318, 907.18474
    };

    private static final String[] VOLUME_U = {
            "mL", "L", "m3", "tsp", "tbsp", "fl oz", "cup", "pint", "quart", "gallon"
    };
    private static final double[] VOLUME_F = {
            0.001, 1, 1000, 0.00492892159, 0.0147867648, 0.0295735296,
            0.2365882365, 0.473176473, 0.946352946, 3.785411784
    };

    private static final String[] TEMP_U = { "\u00B0C", "\u00B0F", "K" };

    private static final String[] AREA_U = {
            "mm2", "cm2", "m2", "ha", "km2", "in2", "ft2", "yd2", "acre"
    };
    private static final double[] AREA_F = {
            1e-6, 1e-4, 1, 10000, 1e6, 0.00064516, 0.09290304, 0.83612736, 4046.8564224
    };

    private static final String[] SPEED_U = { "m/s", "km/h", "mph", "knot", "ft/s" };
    private static final double[] SPEED_F = { 1, 1 / 3.6, 0.44704, 0.514444444, 0.3048 };

    private static final String[] TIME_U = { "ms", "s", "min", "h", "day", "week" };
    private static final double[] TIME_F = { 0.001, 1, 60, 3600, 86400, 604800 };

    private static final String[] DATA_U = { "B", "KB", "MB", "GB", "TB", "KiB", "MiB", "GiB" };
    private static final double[] DATA_F = { 1, 1e3, 1e6, 1e9, 1e12, 1024, 1048576, 1073741824 };

    private Converters() {}

    static String[] unitsFor(String category) {
        if (category.equals("LENGTH")) return LENGTH_U.clone();
        if (category.equals("MASS")) return MASS_U.clone();
        if (category.equals("VOLUME")) return VOLUME_U.clone();
        if (category.equals("TEMPERATURE")) return TEMP_U.clone();
        if (category.equals("AREA")) return AREA_U.clone();
        if (category.equals("SPEED")) return SPEED_U.clone();
        if (category.equals("TIME")) return TIME_U.clone();
        if (category.equals("DATA")) return DATA_U.clone();
        return new String[0];
    }

    static double convert(String category, String from, String to, double value) {
        if (category.equals("TEMPERATURE")) {
            return fromCelsius(to, toCelsius(from, value));
        }
        String[] units;
        double[] factors;
        if (category.equals("LENGTH")) { units = LENGTH_U; factors = LENGTH_F; }
        else if (category.equals("MASS")) { units = MASS_U; factors = MASS_F; }
        else if (category.equals("VOLUME")) { units = VOLUME_U; factors = VOLUME_F; }
        else if (category.equals("AREA")) { units = AREA_U; factors = AREA_F; }
        else if (category.equals("SPEED")) { units = SPEED_U; factors = SPEED_F; }
        else if (category.equals("TIME")) { units = TIME_U; factors = TIME_F; }
        else if (category.equals("DATA")) { units = DATA_U; factors = DATA_F; }
        else return value;

        int a = indexOf(units, from);
        int b = indexOf(units, to);
        if (a < 0 || b < 0) return value;
        return value * factors[a] / factors[b];
    }

    // usdRate[X] = how many X you get for 1 USD.
    static double convertCurrency(double amount, double usdRateFrom, double usdRateTo) {
        if (usdRateFrom <= 0 || usdRateTo <= 0) return 0;
        return amount / usdRateFrom * usdRateTo;
    }

    private static double toCelsius(String unit, double v) {
        if (unit.equals("\u00B0F")) return (v - 32) * 5 / 9;
        if (unit.equals("K")) return v - 273.15;
        return v;
    }

    private static double fromCelsius(String unit, double c) {
        if (unit.equals("\u00B0F")) return c * 9 / 5 + 32;
        if (unit.equals("K")) return c + 273.15;
        return c;
    }

    private static int indexOf(String[] arr, String s) {
        for (int i = 0; i < arr.length; i++) if (arr[i].equals(s)) return i;
        return -1;
    }

    // Human-friendly result: integers grouped, else up to 10 significant digits.
    static String formatNumber(double d) {
        if (Double.isNaN(d) || Double.isInfinite(d)) return "Error";
        if (d == Math.rint(d) && Math.abs(d) < 1e15) {
            return group(Long.toString((long) d));
        }
        String s = sig(d);
        if (s.contains("E") || s.contains("e")) return s;
        return group(s);
    }

    // Ungrouped, for editable fields (commas would break parsing).
    static String plainNumber(double d) {
        if (Double.isNaN(d) || Double.isInfinite(d)) return "0";
        if (d == Math.rint(d) && Math.abs(d) < 1e15) return Long.toString((long) d);
        return sig(d);
    }

    // %.10g without the trailing zeros Java's %g keeps.
    private static String sig(double d) {
        String s = String.format(Locale.US, "%.10g", d);
        int eIdx = Math.max(s.indexOf('E'), s.indexOf('e'));
        String mant = eIdx >= 0 ? s.substring(0, eIdx) : s;
        String exp = eIdx >= 0 ? s.substring(eIdx) : "";
        if (mant.contains(".")) {
            int end = mant.length();
            while (end > 0 && mant.charAt(end - 1) == '0') end--;
            if (end > 0 && mant.charAt(end - 1) == '.') end--;
            mant = mant.substring(0, end);
        }
        return mant + exp;
    }

    private static String group(String s) {
        boolean neg = s.startsWith("-");
        String body = neg ? s.substring(1) : s;
        int dot = body.indexOf('.');
        String intPart = dot >= 0 ? body.substring(0, dot) : body;
        String rest = dot >= 0 ? body.substring(dot) : "";
        StringBuilder sb = new StringBuilder();
        if (neg) sb.append('-');
        int rem = intPart.length() % 3;
        if (rem > 0) {
            sb.append(intPart, 0, rem);
            if (intPart.length() > rem) sb.append(',');
        }
        for (int i = rem; i < intPart.length(); i += 3) {
            sb.append(intPart, i, i + 3);
            if (i + 3 < intPart.length()) sb.append(',');
        }
        return sb.append(rest).toString();
    }
}
