package com.calu;

import org.junit.Test;

// Offline battery for the pure converter math + formatting (no Android runtime).
public class ConvertersTest {
    static int fails = 0;

    @Test
    public void testBattery() {
        run();
    }

    public static void main(String[] args) {
        run();
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILURES");
        if (fails > 0) System.exit(1);
    }

    static void run() {
        near("1 km -> m", Converters.convert("LENGTH", "km", "m", 1), 1000);
        near("1 mi -> m", Converters.convert("LENGTH", "mi", "m", 1), 1609.344);
        near("1 kg -> g", Converters.convert("MASS", "kg", "g", 1), 1000);
        near("1 t -> kg", Converters.convert("MASS", "t", "kg", 1), 1000);
        near("1 L -> mL", Converters.convert("VOLUME", "L", "mL", 1), 1000);
        near("1 m3 -> L", Converters.convert("VOLUME", "m3", "L", 1), 1000);
        near("1 gallon -> L", Converters.convert("VOLUME", "gallon", "L", 1), 3.785411784);
        near("0 C -> F", Converters.convert("TEMPERATURE", "\u00B0C", "\u00B0F", 0), 32);
        near("212 F -> C", Converters.convert("TEMPERATURE", "\u00B0F", "\u00B0C", 212), 100);
        near("100 C -> K", Converters.convert("TEMPERATURE", "\u00B0C", "K", 100), 373.15);
        near("1 ha -> m2", Converters.convert("AREA", "ha", "m2", 1), 10000);
        near("36 km/h -> m/s", Converters.convert("SPEED", "km/h", "m/s", 36), 10);
        near("1 h -> min", Converters.convert("TIME", "h", "min", 1), 60);
        near("1 MiB -> KiB", Converters.convert("DATA", "MiB", "KiB", 1), 1024);
        near("10 EUR -> JPY", Converters.convertCurrency(10, 0.92, 150), 10 / 0.92 * 150);

        same("format(1234.5)", Converters.formatNumber(1234.5), "1,234.5");
        same("format(1000)", Converters.formatNumber(1000), "1,000");
        same("plain(1000)", Converters.plainNumber(1000), "1000");
        same("plain(0.92)", Converters.plainNumber(0.92), "0.92");
    }

    static void near(String label, double got, double want) {
        boolean ok = Math.abs(got - want) <= 1e-9 * Math.max(1, Math.abs(want));
        System.out.println((ok ? "ok   " : "FAIL ") + label + " = " + got
                + (ok ? "" : "  want " + want));
        if (!ok) fails++;
    }

    static void same(String label, String got, String want) {
        boolean ok = got.equals(want);
        System.out.println((ok ? "ok   " : "FAIL ") + label + " = " + got
                + (ok ? "" : "  want " + want));
        if (!ok) fails++;
    }
}
