package com.calu;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

// Single source of truth for everything that survives a restart:
// theme, history (+limit), scientific key packs, manual currency rates.
// Stored in private SharedPreferences; the cache shredder never touches this.
final class CaluSettings {

    static final int PACK_TRIG = 1;
    static final int PACK_INVERSE = 1 << 1;
    static final int PACK_HYPER = 1 << 2;
    static final int PACK_LOGS = 1 << 3;
    static final int PACK_POWERS = 1 << 4;
    static final int PACK_CONST = 1 << 5;
    static final int PACK_MISC = 1 << 6;
    static final int DEFAULT_PACKS = PACK_TRIG | PACK_LOGS | PACK_POWERS | PACK_CONST | PACK_MISC;

    static final String[] PACK_NAMES = {
            "TRIG (sin cos tan)",
            "INVERSE TRIG (asin acos atan)",
            "HYPERBOLIC (sinh cosh tanh)",
            "LOGARITHMS (ln log exp)",
            "POWERS & ROOTS (x^2 x^3 nth root)",
            "CONSTANTS (pi e)",
            "MISC (percent factorial abs)"
    };
    static final int[] PACK_BITS = {
            PACK_TRIG, PACK_INVERSE, PACK_HYPER, PACK_LOGS,
            PACK_POWERS, PACK_CONST, PACK_MISC
    };

    static final String[] CURRENCIES = {
            "USD", "EUR", "GBP", "INR", "BDT", "JPY", "CNY", "AUD", "CAD", "CHF"
    };
    // Placeholder rates (units per 1 USD) - the user is expected to edit them.
    private static final double[] DEFAULT_USD_RATES = {
            1.0, 0.92, 0.79, 84.0, 118.0, 150.0, 7.2, 1.5, 1.35, 0.88
    };

    private static final String PREFS = "calu_settings";
    private static final String K_THEME = "theme";
    private static final String K_HISTORY_LIMIT = "history_limit";
    private static final String K_SCI_PACKS = "sci_packs";
    private static final String K_BASE_CCY = "base_currency";
    private static final String K_RATES = "currency_rates";
    private static final String K_HISTORY = "history";
    private static final String K_LAST_CONV = "last_conversion";

    static final int DEFAULT_HISTORY_LIMIT = 50;
    static final int MIN_HISTORY_LIMIT = 10;
    static final int MAX_HISTORY_LIMIT = 500;

    int themeIdx = 0;
    int historyLimit = DEFAULT_HISTORY_LIMIT;
    int sciPacks = DEFAULT_PACKS;
    String baseCurrency = "USD";
    final LinkedHashMap<String, Double> usdRates = new LinkedHashMap<String, Double>();
    final ArrayList<String> history = new ArrayList<String>();
    String lastConversion = "";

    private CaluSettings() {
        for (int i = 0; i < CURRENCIES.length; i++) {
            usdRates.put(CURRENCIES[i], DEFAULT_USD_RATES[i]);
        }
    }

    static CaluSettings load(Context context) {
        CaluSettings s = new CaluSettings();
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        s.themeIdx = p.getInt(K_THEME, migrateTheme(context));
        s.historyLimit = clamp(p.getInt(K_HISTORY_LIMIT, DEFAULT_HISTORY_LIMIT),
                MIN_HISTORY_LIMIT, MAX_HISTORY_LIMIT);
        s.sciPacks = p.getInt(K_SCI_PACKS, DEFAULT_PACKS);
        String base = p.getString(K_BASE_CCY, "USD");
        if (s.usdRates.containsKey(base)) s.baseCurrency = base;

        String rates = p.getString(K_RATES, "");
        if (!rates.isEmpty()) {
            for (String part : rates.split(";")) {
                int c = part.indexOf(':');
                if (c <= 0) continue;
                String code = part.substring(0, c);
                try {
                    double v = Double.parseDouble(part.substring(c + 1));
                    if (v > 0 && !Double.isInfinite(v) && s.usdRates.containsKey(code)) {
                        s.usdRates.put(code, v);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }

        String hist = p.getString(K_HISTORY, "");
        if (!hist.isEmpty()) {
            for (String line : hist.split("\n")) {
                if (!line.isEmpty()) s.history.add(line);
            }
            while (s.history.size() > s.historyLimit) s.history.remove(0);
        }
        s.lastConversion = p.getString(K_LAST_CONV, "");
        return s;
    }

    // One-time import of the old files/theme.bin format.
    private static int migrateTheme(Context context) {
        File file = new File(context.getFilesDir(), "theme.bin");
        if (!file.exists()) return 0;
        try (FileInputStream fis = new FileInputStream(file)) {
            int val = fis.read();
            if (val >= 0 && val < 3) return val;
        } catch (Exception ignored) {
        }
        return 0;
    }

    void save(Context context) {
        SharedPreferences.Editor e = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        e.putInt(K_THEME, themeIdx);
        e.putInt(K_HISTORY_LIMIT, historyLimit);
        e.putInt(K_SCI_PACKS, sciPacks);
        e.putString(K_BASE_CCY, baseCurrency);
        e.putString(K_RATES, encodeRates());
        e.putString(K_HISTORY, join(history));
        e.putString(K_LAST_CONV, lastConversion);
        e.apply();
    }

    void addHistory(String entry) {
        history.remove(entry);
        history.add(entry);
        while (history.size() > historyLimit) history.remove(0);
    }

    void setHistoryLimit(int limit) {
        historyLimit = clamp(limit, MIN_HISTORY_LIMIT, MAX_HISTORY_LIMIT);
        while (history.size() > historyLimit) history.remove(0);
    }

    void clearHistory() {
        history.clear();
    }

    private String encodeRates() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> en : usdRates.entrySet()) {
            if (sb.length() > 0) sb.append(';');
            sb.append(en.getKey()).append(':').append(en.getValue());
        }
        return sb.toString();
    }

    private static String join(ArrayList<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String s : list) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(s);
        }
        return sb.toString();
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
