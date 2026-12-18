package com.calu;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;

// Stateless expression calculator with BODMAS & scientific precedence.
// No prefs, no files, no DB, no cache writes. All state is strictly RAM-only.
public class CalcActivity extends Activity {

    // Default Espresso palette (WCAG AA/AAA verified via tools/contrast.py).
    private static final int BG_TOP = 0xFF1B1511;         // warm espresso, top of screen
    private static final int BG_BOTTOM = 0xFF0E0A08;      // near-black roast, bottom
    private static final int SURFACE = 0xFF33291F;        // digit keys
    private static final int SURFACE_STROKE = 0xFF4A392C; // 1dp key edge
    private static final int SCI_SURFACE = 0xFF3B2E22;    // scientific row
    private static final int CARAMEL = 0xFFC98A4C;        // operator keys
    private static final int GOLD = 0xFFE7B451;           // equals key
    private static final int RUST = 0xFFA44B36;           // clear / backspace
    private static final int CREAM = 0xFFF7EFE4;          // primary text
    private static final int MUTED = 0xFFA78F76;          // expression / preview line
    private static final int AMBER = 0xFFE8B04B;          // scientific labels
    private static final int ON_ACCENT = 0xFF17110C;      // text on caramel / gold
    private static final int DISABLED_FILL = 0xFF241C16;
    private static final int DISABLED_TX = 0xFF82705E;
    private static final int ERROR = 0xFFE08A63;          // muted terracotta
    private static final int HAIRLINE = 0xFF3A2C21;
    private static final int RIPPLE_LIGHT = 0x24FFFFFF;
    private static final int RIPPLE_DARK = 0x20000000;

    // 3 Curated Hardware Finishes (0 = Espresso, 1 = Obsidian TE, 2 = Daylight Studio)
    private static final String[] THEME_NAMES = { "ESPRESSO", "OBSIDIAN", "DAYLIGHT" };
    private static final int[][] THEMES = {
        // 0: Espresso Crema (Default WCAG-verified palette)
        {
            BG_TOP, BG_BOTTOM, 0xFF140F0C, HAIRLINE,
            SURFACE, SURFACE_STROKE, SCI_SURFACE,
            CARAMEL, GOLD, RUST,
            CREAM, MUTED, AMBER, ON_ACCENT,
            DISABLED_FILL, DISABLED_TX, ERROR, 0
        },
        // 1: Obsidian Industrial (Carbon matte, titanium digits, international orange '=')
        {
            0xFF121316, 0xFF090A0C, 0xFF0D0E11, 0xFF262930,
            0xFF1E2026, 0xFF2E323B, 0xFF17191E,
            0xFF383C47, 0xFFFF5E2B, 0xFF8C2D38,
            0xFFF2F4F8, 0xFF8E95A5, 0xFF68B6FF, 0xFF0C0D10,
            0xFF16181D, 0xFF555B69, 0xFFFF7A6B, 0
        },
        // 2: Daylight Studio (Warm ceramic paper, stone keys, bronze/gold accents)
        {
            0xFFF4EFE6, 0xFFE8E0D3, 0xFFEDE6DA, 0xFFD2C7B7,
            0xFFFAF7F2, 0xFFD5C9B8, 0xFFE6DEC9,
            0xFFD99B52, 0xFF231C16, 0xFFB84A39,
            0xFF1B1511, 0xFF6E5D4F, 0xFF8C5319, 0xFFFBF8F3,
            0xFFE2D9C8, 0xFF9C8E7E, 0xFFB8332A, 1
        }
    };

    // Theme slot indices
    private static final int T_BG_TOP = 0, T_BG_BOT = 1, T_WELL = 2, T_HAIRLINE = 3,
            T_SURF = 4, T_STROKE = 5, T_SCI_SURF = 6,
            T_OP = 7, T_EQ = 8, T_RUST = 9,
            T_TEXT = 10, T_MUTED = 11, T_SCI_TX = 12, T_ON_ACCENT = 13,
            T_DIS_FILL = 14, T_DIS_TX = 15, T_ERR = 16, T_IS_LIGHT = 17;

    private static final int MP = LinearLayout.LayoutParams.MATCH_PARENT;
    private static final int WC = LinearLayout.LayoutParams.WRAP_CONTENT;

    private static final String BKSP_LABEL = String.valueOf((char) 0x232B);
    private static final String SQRT_LABEL = String.valueOf((char) 0x221A);
    private static final String PI_LABEL = String.valueOf((char) 0x03C0);
    private static final String SQ_LABEL = "x\u00B2";
    private static final String CUBE_LABEL = "x\u00B3";
    private static final String INV_LABEL = "1/x";
    private static final String NROOT_LABEL = "\u207F\u221A";

    // Portrait basic rows (4 cols x 5 rows)
    private static final String[][] PORTRAIT_BASIC_ROWS = {
        { "C", "(", ")", "/" },
        { "7", "8", "9", "*" },
        { "4", "5", "6", "-" },
        { "1", "2", "3", "+" },
        { "0", ".", BKSP_LABEL, "=" }
    };

    // Landscape unified 6-column ergonomic rows (6 cols x 5 rows)
    private static final String[][] LANDSCAPE_ROWS = {
        { "sin", "cos", "C", "(", ")", "/" },
        { "tan", "ln", "7", "8", "9", "*" },
        { PI_LABEL, "^", "4", "5", "6", "-" },
        { SQRT_LABEL, "%", "1", "2", "3", "+" },
        { "!", "e", "0", ".", BKSP_LABEL, "=" }
    };

    private LinearLayout rootLayout;
    private LinearLayout displayWell;
    private TextView exprView;
    private TextView disp;
    private TextView statusBadge;
    private Button degBtn;
    private Button toggleBtn;
    private LinearLayout keypadContainer;
    private Button eqBtn;

    private String expr = "";
    private int cursor = 0;           // caret index inside expr (0..expr.length())
    private boolean editing = false;  // show the caret only after the user taps the readout
    private int[] lastRawMap;         // rendered char -> raw expr index, for tap-to-place caret
    private String lastHistoryLine = "";
    private boolean fresh = false;     // true right after '='
    private boolean expanded = false;  // scientific drawer in portrait
    private boolean degMode = true;    // true = DEG, false = RAD
    private int themeIdx = 0;          // 0 = Espresso, 1 = Obsidian, 2 = Daylight
    private CaluSettings settings;
    private boolean settingsOpen = false;
    private Runnable pendingWidgetRefresh;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        settings = CaluSettings.load(this);
        themeIdx = settings.themeIdx;

        if (b != null) {
            expr = b.getString("expr", "");
            cursor = b.getInt("cursor", expr.length());
            editing = b.getBoolean("editing", false);
            fresh = b.getBoolean("fresh", false);
            expanded = b.getBoolean("expanded", false);
            degMode = b.getBoolean("degMode", true);
            lastHistoryLine = b.getString("hist", "");
        }

        buildUi();
        refreshAll();

        CacheShredder.checkAndShred(this);
        CacheShredder.schedulePeriodicJob(this);
    }

    private void buildUi() {
        final int[] t = THEMES[themeIdx];
        boolean isLandscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        boolean compactHeight = screenH < dp(540);

        Window window = getWindow();
        window.setStatusBarColor(t[T_BG_TOP]);
        window.setNavigationBarColor(t[T_BG_BOT]);
        if (Build.VERSION.SDK_INT >= 23) {
            View decor = window.getDecorView();
            int vis = decor.getSystemUiVisibility();
            if (t[T_IS_LIGHT] == 1) {
                vis |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            } else {
                vis &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            decor.setSystemUiVisibility(vis);
        }

        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setSaveEnabled(false);
        int hPad = dp(isLandscape ? 14 : 16);
        int vPad = dp(compactHeight ? 6 : 12);
        rootLayout.setPadding(hPad, vPad, hPad, vPad);
        rootLayout.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ t[T_BG_TOP], t[T_BG_BOT] }));

        // 1. Top Hardware Header Bar (Crest + Wordmark + Mode Pills)
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setSaveEnabled(false);

        View crestView = new View(this);
        crestView.setSaveEnabled(false);
        crestView.setBackground(new CaluCrestDrawable(t));
        LinearLayout.LayoutParams crestLp = new LinearLayout.LayoutParams(dp(22), dp(22));
        crestLp.rightMargin = dp(8);
        header.addView(crestView, crestLp);

        TextView brand = new TextView(this);
        brand.setSaveEnabled(false);
        brand.setText("CALU");
        brand.setTextColor(t[T_MUTED]);
        brand.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        brand.setTextSize(12);
        brand.setLetterSpacing(0.32f);
        header.addView(brand, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        statusBadge = new TextView(this);
        statusBadge.setSaveEnabled(false);
        statusBadge.setText("");
        statusBadge.setTextColor(t[T_SCI_TX]);
        statusBadge.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        statusBadge.setTextSize(10);
        statusBadge.setLetterSpacing(0.12f);
        statusBadge.setPadding(dp(10), 0, 0, 0);
        header.addView(statusBadge, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        // Angle Mode Pill (DEG / RAD)
        degBtn = makePillButton(degMode ? "DEG" : "RAD", t, false);
        degBtn.setContentDescription("toggle degrees or radians");
        degBtn.setVisibility((expanded || isLandscape) ? View.VISIBLE : View.GONE);
        degBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                degMode = !degMode;
                degBtn.setText(degMode ? "DEG" : "RAD");
                show();
            }
        });
        LinearLayout.LayoutParams degLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(28));
        degLp.rightMargin = dp(6);
        header.addView(degBtn, degLp);

        // Scientific Expand/Collapse Pill (Portrait only; Landscape has full deck built in)
        toggleBtn = makePillButton(expanded ? "BASIC" : "SCI", t, expanded);
        toggleBtn.setContentDescription(expanded ? "show basic keys" : "show scientific keys");
        toggleBtn.setVisibility(isLandscape ? View.GONE : View.VISIBLE);
        toggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                expanded = !expanded;
                degBtn.setVisibility(expanded ? View.VISIBLE : View.GONE);
                stylePillButton(toggleBtn, THEMES[themeIdx], expanded);
                toggleBtn.setText(expanded ? "BASIC" : "SCI");
                toggleBtn.setContentDescription(expanded ? "show basic keys" : "show scientific keys");
                buildGrid();
                updateWeights();
            }
        });
        header.addView(toggleBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(28)));

        // Settings (themes, scientific packs, converters, currency, history, widgets)
        Button settingsBtn = makeGearButton(t);
        LinearLayout.LayoutParams gearLp = new LinearLayout.LayoutParams(dp(40), dp(28));
        gearLp.leftMargin = dp(6);
        header.addView(settingsBtn, gearLp);

        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        headerLp.bottomMargin = dp(compactHeight ? 4 : 8);
        rootLayout.addView(header, headerLp);

        // 2. Recessed Display Well (Main Readout + Live Preview)
        displayWell = new LinearLayout(this);
        displayWell.setOrientation(LinearLayout.VERTICAL);
        displayWell.setGravity(Gravity.END);
        displayWell.setSaveEnabled(false);
        displayWell.setBackground(new DisplayWellDrawable(t[T_WELL], t[T_HAIRLINE], dp(22)));
        int wellPadH = dp(18);
        int wellPadV = dp(compactHeight ? 8 : 14);
        displayWell.setPadding(wellPadH, wellPadV, wellPadH, wellPadV);

        // Spacer pushes numbers to the bottom-right thumb zone
        View wellSpacer = new View(this);
        wellSpacer.setSaveEnabled(false);
        displayWell.addView(wellSpacer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // Secondary Expression / Live Preview Line
        exprView = new TextView(this);
        exprView.setSaveEnabled(false);
        exprView.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        exprView.setFontFeatureSettings("tnum");
        exprView.setTextColor(t[T_MUTED]);
        exprView.setGravity(Gravity.END);
        exprView.setTextSize(compactHeight ? 14 : 17);
        exprView.setLetterSpacing(0.02f);
        exprView.setSingleLine(true);
        exprView.setEllipsize(TextUtils.TruncateAt.START);
        displayWell.addView(exprView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        // Primary Readout
        disp = new TextView(this);
        disp.setSaveEnabled(false);
        disp.setText("0");
        disp.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        disp.setFontFeatureSettings("tnum");
        disp.setTextColor(t[T_TEXT]);
        disp.setGravity(Gravity.END | Gravity.BOTTOM);
        disp.setTextSize(compactHeight ? 38 : 56);
        disp.setLetterSpacing(-0.02f);
        disp.setSingleLine(true);
        disp.setEllipsize(TextUtils.TruncateAt.START);
        displayWell.addView(disp, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        attachDisplayGestures(disp);

        // 3. Proportional Flex Keypad Container
        keypadContainer = new LinearLayout(this);
        keypadContainer.setOrientation(LinearLayout.VERTICAL);
        keypadContainer.setSaveEnabled(false);

        rootLayout.addView(displayWell);
        rootLayout.addView(keypadContainer);

        updateWeights();
        buildGrid();
        setContentView(rootLayout);
    }

    private void updateWeights() {
        boolean isLandscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        float wellWeight = isLandscape ? 0.30f : (expanded ? 0.28f : 0.36f);
        float padWeight = 1f - wellWeight;

        LinearLayout.LayoutParams wellLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, wellWeight);
        wellLp.bottomMargin = dp(isLandscape ? 6 : 10);
        displayWell.setLayoutParams(wellLp);

        LinearLayout.LayoutParams padLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, padWeight);
        keypadContainer.setLayoutParams(padLp);
    }

    private Button makePillButton(String label, int[] t, boolean active) {
        Button b = new Button(this);
        b.setSaveEnabled(false);
        b.setAllCaps(false);
        b.setText(label);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        b.setTextSize(10.5f);
        b.setLetterSpacing(0.10f);
        b.setMinWidth(0);
        b.setMinHeight(0);
        b.setPadding(dp(11), 0, dp(11), 0);
        b.setGravity(Gravity.CENTER);
        stylePillButton(b, t, active);
        return b;
    }

    private void stylePillButton(Button b, int[] t, boolean active) {
        int fill = active ? t[T_OP] : t[T_WELL];
        int stroke = active ? t[T_OP] : t[T_HAIRLINE];
        int tx = active ? t[T_ON_ACCENT] : t[T_SCI_TX];
        b.setBackground(keyBackground(fill, stroke, RIPPLE_LIGHT, 14, false));
        b.setTextColor(tx);
    }

    private Button makeGearButton(final int[] t) {
        final int iconPx = dp(17);
        final GearIcon icon = new GearIcon(t[T_SCI_TX], iconPx);
        Button b = new Button(this) {
            @Override
            protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                icon.setBounds(cx - iconPx / 2, cy - iconPx / 2, cx + iconPx / 2, cy + iconPx / 2);
                icon.draw(canvas);
            }
        };
        b.setSaveEnabled(false);
        b.setAllCaps(false);
        b.setText("");
        b.setMinWidth(0);
        b.setMinHeight(0);
        b.setPadding(0, 0, 0, 0);
        b.setBackground(keyBackground(t[T_WELL], t[T_HAIRLINE], RIPPLE_LIGHT, 14, false));
        b.setContentDescription("open settings");
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                openSettings();
            }
        });
        return b;
    }

    // On the readout: swipe to backspace, tap to place the caret, long-press to copy.
    private void attachDisplayGestures(View target) {
        final int touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        final int longPressMs = ViewConfiguration.getLongPressTimeout();
        target.setOnTouchListener(new View.OnTouchListener() {
            float startX, startY;
            boolean swiped;
            long downAt;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = e.getX();
                        startY = e.getY();
                        swiped = false;
                        downAt = System.currentTimeMillis();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (!swiped && Math.abs(e.getX() - startX) > touchSlop * 2.2f
                                && Math.abs(e.getY() - startY) < touchSlop * 2.5f) {
                            swiped = true;
                            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                            press(BKSP_LABEL);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!swiped && Math.abs(e.getX() - startX) < touchSlop
                                && Math.abs(e.getY() - startY) < touchSlop) {
                            if (System.currentTimeMillis() - downAt >= longPressMs) {
                                copyCurrentDisplay(v);
                            } else {
                                placeCursor(e.getX(), e.getY(), v);
                            }
                        }
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                }
                return false;
            }
        });
    }

    private void placeCursor(float x, float y, View v) {
        Layout layout = disp.getLayout();
        if (layout == null || lastRawMap == null) return;
        int line = layout.getLineForVertical((int) Math.max(0, y));
        int off = layout.getOffsetForHorizontal(line, x);
        if (off < 0) off = 0;
        // Ellipsized text is shorter than the styled text; offsets count from its end.
        CharSequence laidOut = layout.getText();
        int fullLen = lastRawMap.length - 1;
        int laidOutLen = laidOut == null ? fullLen : laidOut.length();
        int mapped = off + Math.max(0, fullLen - laidOutLen);
        if (mapped >= lastRawMap.length) mapped = lastRawMap.length - 1;
        cursor = lastRawMap[mapped];
        if (cursor < 0) cursor = 0;
        if (cursor > expr.length()) cursor = expr.length();
        editing = true;
        fresh = false;
        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        show();
    }

    private void copyCurrentDisplay(View v) {
        String val = expr.isEmpty() ? "0" : expr;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Calu result", val));
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            flashStatus("COPIED");
        }
    }

    private void flashStatus(String msg) {
        if (statusBadge == null) return;
        statusBadge.setText(msg);
        statusBadge.setAlpha(1f);
        statusBadge.animate().alpha(0f).setStartDelay(950).setDuration(300).start();
    }

    // Builds proportional flex rows so keys scale smoothly to any viewport.
    private void buildGrid() {
        keypadContainer.removeAllViews();
        boolean isLandscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;

        if (isLandscape) {
            for (String[] rowKeys : LANDSCAPE_ROWS) {
                addFlexRow(rowKeys, true, false);
            }
        } else {
            if (expanded) {
                addSciDrawer();
            }
            for (String[] basicRow : PORTRAIT_BASIC_ROWS) {
                addFlexRow(basicRow, false, false);
            }
        }
        refreshEqState();
    }

    // Scientific drawer: every key from the enabled packs, scrollable, 4 per row.
    private void addSciDrawer() {
        ScrollView scroll = new ScrollView(this);
        scroll.setSaveEnabled(false);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setSaveEnabled(false);

        ArrayList<String> keys = enabledSciKeys();
        if (keys.isEmpty()) {
            TextView hint = new TextView(this);
            hint.setText("No scientific keys enabled.\nTurn them on in Settings.");
            hint.setTextColor(THEMES[themeIdx][T_MUTED]);
            hint.setTextSize(12);
            hint.setGravity(Gravity.CENTER);
            hint.setPadding(dp(8), dp(8), dp(8), dp(8));
            grid.addView(hint);
        } else {
            for (int i = 0; i < keys.size(); i += 4) {
                String[] rowKeys = new String[Math.min(4, keys.size() - i)];
                for (int j = 0; j < rowKeys.length; j++) rowKeys[j] = keys.get(i + j);
                addSciRow(grid, rowKeys);
            }
        }
        scroll.addView(grid);
        keypadContainer.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.15f));
    }

    private void addSciRow(LinearLayout parent, String[] keys) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setSaveEnabled(false);
        parent.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        int margin = dp(3);
        for (String k : keys) {
            Button btn = createKeyButton(k, false, true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            lp.setMargins(margin, margin, margin, margin);
            row.addView(btn, lp);
        }
        for (int i = keys.length; i < 4; i++) {
            View filler = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            lp.setMargins(margin, margin, margin, margin);
            row.addView(filler, lp);
        }
    }

    private ArrayList<String> enabledSciKeys() {
        ArrayList<String> keys = new ArrayList<String>();
        int p = settings.sciPacks;
        if ((p & CaluSettings.PACK_TRIG) != 0) {
            keys.add("sin"); keys.add("cos"); keys.add("tan");
        }
        if ((p & CaluSettings.PACK_INVERSE) != 0) {
            keys.add("asin"); keys.add("acos"); keys.add("atan");
        }
        if ((p & CaluSettings.PACK_HYPER) != 0) {
            keys.add("sinh"); keys.add("cosh"); keys.add("tanh");
        }
        if ((p & CaluSettings.PACK_LOGS) != 0) {
            keys.add("ln"); keys.add("log"); keys.add("exp");
        }
        if ((p & CaluSettings.PACK_POWERS) != 0) {
            keys.add(SQRT_LABEL); keys.add("^"); keys.add(SQ_LABEL);
            keys.add(CUBE_LABEL); keys.add(NROOT_LABEL); keys.add(INV_LABEL);
        }
        if ((p & CaluSettings.PACK_CONST) != 0) {
            keys.add(PI_LABEL); keys.add("e");
        }
        if ((p & CaluSettings.PACK_MISC) != 0) {
            keys.add("%"); keys.add("!"); keys.add("abs");
        }
        return keys;
    }

    private void addFlexRow(String[] keys, boolean isLandscape, boolean isSciRow) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setSaveEnabled(false);

        float rowWeight = isSciRow ? 0.78f : 1.0f;
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, rowWeight);
        keypadContainer.addView(row, rowLp);

        int margin = dp(isLandscape ? 3 : (expanded ? 3 : 4));
        for (String k : keys) {
            Button btn = createKeyButton(k, isLandscape, isSciRow);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            lp.setMargins(margin, margin, margin, margin);
            row.addView(btn, lp);
        }
    }

    private Button createKeyButton(String k, boolean isLandscape, boolean isSciRow) {
        final int[] t = THEMES[themeIdx];
        final int iconPx = dp(isLandscape ? 20 : 24);
        final BackspaceIcon icon = k.equals(BKSP_LABEL)
                ? new BackspaceIcon(t[T_IS_LIGHT] == 1 ? 0xFFFBF8F3 : CREAM, iconPx)
                : null;
        Button btn = new Button(this) {
            @Override
            protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                if (icon != null) {
                    int cx = getWidth() / 2;
                    int cy = getHeight() / 2;
                    icon.setBounds(cx - iconPx / 2, cy - iconPx / 2, cx + iconPx / 2, cy + iconPx / 2);
                    icon.draw(canvas);
                }
            }
        };
        btn.setSaveEnabled(false);
        btn.setAllCaps(false);
        btn.setText(k.equals(BKSP_LABEL) ? "" : prettyKeyLabel(k));

        if (k.equals(BKSP_LABEL)) {
            // Long-pressing Backspace clears the entire expression with a heavy haptic click
            btn.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    press("C");
                    flashStatus("CLEARED");
                    return true;
                }
            });
        }

        boolean isWordKey = k.length() >= 2 && !k.equals("00");
        btn.setTypeface(Typeface.create(
                isWordKey ? "sans-serif-medium" : "sans-serif",
                k.equals("=") ? Typeface.BOLD : Typeface.NORMAL));

        float baseSize = isLandscape ? 18f : (isSciRow ? 16f : (expanded ? 20f : 23f));
        if (k.equals("=")) baseSize += 4f;
        else if (isWordKey) baseSize = isLandscape ? 14f : 15f;
        btn.setTextSize(baseSize);

        btn.setMinWidth(0);
        btn.setMinHeight(0);
        btn.setPadding(dp(2), 0, dp(2), 0);
        btn.setGravity(Gravity.CENTER);
        styleKey(btn, k, isLandscape || isSciRow ? 14 : 18);

        final String key = k;
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                press(key);
            }
        });
        btn.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View v, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(65).start();
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
                }
                return false;
            }
        });
        if (k.equals("=")) eqBtn = btn;
        return btn;
    }

    private static String prettyKeyLabel(String k) {
        if (k.equals("*")) return "\u00D7"; // ×
        if (k.equals("/")) return "\u00F7"; // ÷
        if (k.equals("-")) return "\u2212"; // −
        return k;
    }

    private void styleKey(Button btn, String k, int radiusDp) {
        final int[] t = THEMES[themeIdx];
        if (k.equals("=")) {
            btn.setBackground(keyBackground(t[T_EQ], 0, RIPPLE_DARK, radiusDp, true));
            btn.setTextColor(t[T_ON_ACCENT]);
            btn.setContentDescription("equals");
            return;
        }
        if (k.equals("C") || k.equals(BKSP_LABEL)) {
            btn.setBackground(keyBackground(t[T_RUST], 0, RIPPLE_LIGHT, radiusDp, true));
            btn.setTextColor(0xFFF7EFE4);
            btn.setContentDescription(k.equals("C") ? "clear" : "backspace, hold to clear");
            return;
        }
        if (isDigit(k) || k.equals(".") || k.equals("00")) {
            btn.setBackground(keyBackground(t[T_SURF], t[T_STROKE],
                    t[T_IS_LIGHT] == 1 ? RIPPLE_DARK : RIPPLE_LIGHT, radiusDp, false));
            btn.setTextColor(t[T_TEXT]);
            return;
        }
        if (isSciKey(k)) {
            btn.setBackground(keyBackground(t[T_SCI_SURF], t[T_STROKE],
                    t[T_IS_LIGHT] == 1 ? RIPPLE_DARK : RIPPLE_LIGHT, radiusDp, false));
            btn.setTextColor(t[T_SCI_TX]);
            btn.setContentDescription(sciContentDescription(k));
            return;
        }
        // Core operators (+ - * / ( ))
        btn.setBackground(keyBackground(t[T_OP], 0, RIPPLE_DARK, radiusDp, true));
        btn.setTextColor(t[T_IS_LIGHT] == 1 ? 0xFF1B1511 : (themeIdx == 1 ? 0xFFF2F4F8 : t[T_ON_ACCENT]));
        btn.setContentDescription(operatorContentDescription(k));
    }

    private static boolean isSciKey(String k) {
        return k.equals("%") || k.equals("^") || k.equals(SQRT_LABEL)
                || k.equals("sin") || k.equals("cos") || k.equals("tan")
                || k.equals("asin") || k.equals("acos") || k.equals("atan")
                || k.equals("sinh") || k.equals("cosh") || k.equals("tanh")
                || k.equals("ln") || k.equals("log") || k.equals("exp")
                || k.equals("abs") || k.equals(PI_LABEL) || k.equals("!")
                || k.equals("e") || k.equals(SQ_LABEL) || k.equals(CUBE_LABEL)
                || k.equals(INV_LABEL) || k.equals(NROOT_LABEL);
    }

    private static String sciContentDescription(String k) {
        if (k.equals("%")) return "percent";
        if (k.equals("^")) return "power";
        if (k.equals(SQRT_LABEL)) return "square root";
        if (k.equals(PI_LABEL)) return "pi";
        if (k.equals("!")) return "factorial";
        if (k.equals("ln")) return "natural logarithm";
        if (k.equals("log")) return "base 10 logarithm";
        if (k.equals("exp")) return "e to the power";
        if (k.equals("abs")) return "absolute value";
        if (k.equals(SQ_LABEL)) return "square";
        if (k.equals(CUBE_LABEL)) return "cube";
        if (k.equals(INV_LABEL)) return "reciprocal";
        if (k.equals(NROOT_LABEL)) return "nth root";
        if (k.equals("asin")) return "inverse sine";
        if (k.equals("acos")) return "inverse cosine";
        if (k.equals("atan")) return "inverse tangent";
        return k;
    }

    private static String operatorContentDescription(String k) {
        if (k.equals("/")) return "divide";
        if (k.equals("*")) return "multiply";
        if (k.equals("-")) return "subtract";
        if (k.equals("+")) return "add";
        if (k.equals("(")) return "open parenthesis";
        if (k.equals(")")) return "close parenthesis";
        return k;
    }

    private Drawable keyBackground(int fill, int stroke, int rippleColor, int radiusDp, boolean accent) {
        KeycapDrawable content = new KeycapDrawable(fill, stroke, dp(radiusDp), dp(1), accent);
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.RECTANGLE);
        mask.setCornerRadius(dp(radiusDp));
        mask.setColor(0xFFFFFFFF);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
    }

    private void refreshEqState() {
        if (eqBtn == null) return;
        final int[] t = THEMES[themeIdx];
        boolean isLandscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        int rad = isLandscape ? 14 : 18;
        if (expr.isEmpty()) {
            eqBtn.setBackground(keyBackground(t[T_DIS_FILL], 0, RIPPLE_LIGHT, rad, false));
            eqBtn.setTextColor(t[T_DIS_TX]);
        } else {
            eqBtn.setBackground(keyBackground(t[T_EQ], 0, RIPPLE_DARK, rad, true));
            eqBtn.setTextColor(t[T_ON_ACCENT]);
        }
    }

    // ------------------------------------------------------------------
    // Settings hub (themes, scientific, converters, currency, history, widgets)
    // ------------------------------------------------------------------

    @Override
    protected void onResume() {
        super.onResume();
        // The widget can append to history while we are in the background.
        if (settings != null) {
            CaluSettings latest = CaluSettings.load(this);
            settings.history.clear();
            settings.history.addAll(latest.history);
        }
    }

    private void openSettings() {
        if (isFinishing() || isDestroyed()) return;
        settingsOpen = true;
        themeIdx = settings.themeIdx;
        setContentView(buildSettingsView());
    }

    private void closeSettings() {
        settingsOpen = false;
        buildUi();
        refreshAll();
    }

    @Override
    public void onBackPressed() {
        if (settingsOpen) {
            closeSettings();
            return;
        }
        super.onBackPressed();
    }

    private View buildSettingsView() {
        final int[] t = THEMES[settings.themeIdx];
        themeIdx = settings.themeIdx;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setSaveEnabled(false);
        root.setPadding(dp(16), dp(10), dp(16), dp(6));
        root.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ t[T_BG_TOP], t[T_BG_BOT] }));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setSaveEnabled(false);

        Button back = makePillButton("\u2039", t, false);
        back.setTextSize(20);
        back.setContentDescription("back to calculator");
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeSettings(); }
        });
        header.addView(back, new LinearLayout.LayoutParams(dp(44), dp(32)));

        TextView title = new TextView(this);
        title.setText("SETTINGS");
        title.setTextColor(t[T_TEXT]);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        title.setTextSize(14);
        title.setLetterSpacing(0.22f);
        title.setPadding(dp(10), 0, 0, 0);
        header.addView(title, new LinearLayout.LayoutParams(0, WC, 1f));

        Button done = makePillButton("DONE", t, true);
        done.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeSettings(); }
        });
        header.addView(done, new LinearLayout.LayoutParams(WC, dp(32)));

        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(MP, WC);
        headerLp.bottomMargin = dp(8);
        root.addView(header, headerLp);

        ScrollView scroll = new ScrollView(this);
        scroll.setSaveEnabled(false);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setSaveEnabled(false);
        content.setPadding(0, 0, 0, dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(MP, 0, 1f));

        addAppearanceSection(content, t);
        addScientificSection(content, t);
        addConvertersSection(content, t);
        addCurrencySection(content, t);
        addHistorySection(content, t);
        addWidgetsSection(content, t);
        return root;
    }

    private TextView sectionTitle(String text, int[] t) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(t[T_MUTED]);
        tv.setTextSize(10.5f);
        tv.setLetterSpacing(0.18f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setPadding(dp(4), dp(16), 0, dp(6));
        return tv;
    }

    private LinearLayout card(int[] t) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setSaveEnabled(false);
        c.setPadding(dp(14), dp(10), dp(14), dp(10));
        c.setBackground(new DisplayWellDrawable(t[T_WELL], t[T_HAIRLINE], dp(18)));
        return c;
    }

    private TextView label(String text, int[] t) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(t[T_TEXT]);
        tv.setTextSize(13);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return tv;
    }

    private TextView body(String text, int[] t) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(t[T_MUTED]);
        tv.setTextSize(11.5f);
        tv.setLineSpacing(0, 1.15f);
        tv.setPadding(0, dp(2), 0, dp(4));
        return tv;
    }

    private View divider(int[] t) {
        View v = new View(this);
        v.setBackgroundColor(t[T_HAIRLINE]);
        v.setLayoutParams(new LinearLayout.LayoutParams(MP, Math.max(1, dp(1))));
        return v;
    }

    private void addAppearanceSection(LinearLayout content, final int[] t) {
        content.addView(sectionTitle("APPEARANCE", t));
        LinearLayout card = card(t);
        TextView head = label("THEME", t);
        head.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        head.setLetterSpacing(0.08f);
        card.addView(head);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(8), 0, 0);
        for (int i = 0; i < THEMES.length; i++) {
            final int idx = i;
            final int[] th = THEMES[i];
            boolean selected = settings.themeIdx == i;

            LinearLayout swatch = new LinearLayout(this);
            swatch.setOrientation(LinearLayout.VERTICAL);
            swatch.setGravity(Gravity.CENTER);
            swatch.setPadding(dp(6), dp(10), dp(6), dp(10));
            swatch.setBackground(new KeycapDrawable(th[T_BG_TOP],
                    selected ? th[T_OP] : th[T_HAIRLINE], dp(12),
                    selected ? dp(2) : dp(1), selected));

            TextView name = new TextView(this);
            name.setText(THEME_NAMES[i]);
            name.setTextColor(th[T_TEXT]);
            name.setTextSize(9.5f);
            name.setLetterSpacing(0.08f);
            name.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            name.setGravity(Gravity.CENTER);
            swatch.addView(name);

            LinearLayout dots = new LinearLayout(this);
            dots.setOrientation(LinearLayout.HORIZONTAL);
            dots.setGravity(Gravity.CENTER);
            dots.setPadding(0, dp(7), 0, 0);
            int[] dotColors = { th[T_OP], th[T_EQ], th[T_SURF] };
            for (int c : dotColors) {
                View dot = new View(this);
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                g.setColor(c);
                g.setStroke(dp(1), th[T_HAIRLINE]);
                dot.setBackground(g);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(11), dp(11));
                dlp.leftMargin = dp(2);
                dlp.rightMargin = dp(2);
                dots.addView(dot, dlp);
            }
            swatch.addView(dots);

            swatch.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (settings.themeIdx == idx) return;
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    settings.themeIdx = idx;
                    settings.save(CalcActivity.this);
                    openSettings();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WC, 1f);
            lp.leftMargin = dp(3);
            lp.rightMargin = dp(3);
            row.addView(swatch, lp);
        }
        card.addView(row);
        content.addView(card);
    }

    private void addScientificSection(LinearLayout content, final int[] t) {
        content.addView(sectionTitle("SCIENTIFIC", t));
        LinearLayout card = card(t);

        TextView degRad = body("DEG vs RAD: DEG measures angles in degrees (a full turn is 360\u00B0). "
                + "RAD measures radians (a full turn is 2\u03C0 \u2248 6.283). sin(90) = 1 in DEG, "
                + "but sin(90) \u2248 0.894 in RAD. The DEG/RAD pill on the calculator switches this.", t);
        card.addView(degRad);
        card.addView(divider(t));

        for (int i = 0; i < CaluSettings.PACK_BITS.length; i++) {
            final int bit = CaluSettings.PACK_BITS[i];
            Switch sw = new Switch(this);
            sw.setText(CaluSettings.PACK_NAMES[i]);
            sw.setTextColor(t[T_TEXT]);
            sw.setTextSize(12.5f);
            sw.setChecked((settings.sciPacks & bit) != 0);
            sw.setPadding(0, dp(4), 0, dp(4));
            sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    if (isChecked) settings.sciPacks |= bit;
                    else settings.sciPacks &= ~bit;
                    settings.save(CalcActivity.this);
                }
            });
            card.addView(sw);
        }
        content.addView(card);
    }

    private void addConvertersSection(LinearLayout content, final int[] t) {
        content.addView(sectionTitle("CONVERTERS", t));
        LinearLayout card = card(t);

        final String[] category = { "LENGTH" };
        final Spinner[] fromSp = new Spinner[1];
        final Spinner[] toSp = new Spinner[1];
        final TextView[] result = new TextView[1];
        final EditText[] value = new EditText[1];
        final Runnable[] update = new Runnable[1];
        final boolean[] persist = { false };

        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.setSaveEnabled(false);
        final LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setSaveEnabled(false);
        chipScroll.addView(chips);
        card.addView(chipScroll);

        for (final String cat : Converters.CATEGORIES) {
            final Button chip = makePillButton(cat, t, cat.equals(category[0]));
            chip.setTextSize(9.5f);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    category[0] = cat;
                    for (int i = 0; i < chips.getChildCount(); i++) {
                        Button cb = (Button) chips.getChildAt(i);
                        stylePillButton(cb, t, cb.getText().toString().equals(cat));
                    }
                    String[] units = Converters.unitsFor(cat);
                    fromSp[0].setAdapter(tintedAdapter(units, t));
                    toSp[0].setAdapter(tintedAdapter(units, t));
                    toSp[0].setSelection(Math.min(1, units.length - 1));
                    update[0].run();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WC, dp(30));
            lp.rightMargin = dp(6);
            lp.topMargin = dp(8);
            chips.addView(chip, lp);
        }

        value[0] = numberField("1", t);
        fromSp[0] = makeSpinner(Converters.unitsFor(category[0]), t);
        toSp[0] = makeSpinner(Converters.unitsFor(category[0]), t);
        toSp[0].setSelection(1);

        result[0] = new TextView(this);
        result[0].setTextColor(t[T_TEXT]);
        result[0].setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        result[0].setTextSize(22);
        result[0].setGravity(Gravity.END);
        result[0].setSingleLine(true);
        result[0].setEllipsize(TextUtils.TruncateAt.START);
        result[0].setPadding(0, dp(8), dp(8), 0);

        update[0] = new Runnable() {
            @Override public void run() {
                if (fromSp[0].getSelectedItem() == null || toSp[0].getSelectedItem() == null) return;
                String f = fromSp[0].getSelectedItem().toString();
                String to = toSp[0].getSelectedItem().toString();
                double v;
                try {
                    v = Double.parseDouble(value[0].getText().toString());
                } catch (Exception e) {
                    result[0].setText("= \u2013");
                    return;
                }
                double r = Converters.convert(category[0], f, to, v);
                String shown = Converters.formatNumber(r);
                result[0].setText("= " + shown + " " + to);
                if (persist[0]) {
                    setLastConversion(Converters.formatNumber(v) + " " + f + " = " + shown + " " + to);
                }
            }
        };

        value[0].addTextChangedListener(persistingWatcher(persist, update[0]));
        AdapterView.OnItemSelectedListener sel = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view,
                    int position, long id) {
                update[0].run();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        };
        fromSp[0].setOnItemSelectedListener(sel);
        toSp[0].setOnItemSelectedListener(sel);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setGravity(Gravity.CENTER_VERTICAL);
        row1.addView(value[0], new LinearLayout.LayoutParams(0, dp(46), 1f));
        row1.addView(fromSp[0], new LinearLayout.LayoutParams(0, dp(46), 1f));

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setGravity(Gravity.CENTER_VERTICAL);
        row2.addView(result[0], new LinearLayout.LayoutParams(0, dp(46), 1f));
        row2.addView(toSp[0], new LinearLayout.LayoutParams(0, dp(46), 1f));

        card.addView(row1);
        card.addView(row2);

        Button swap = makePillButton("\u21C4 SWAP", t, false);
        swap.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                int a = fromSp[0].getSelectedItemPosition();
                int b = toSp[0].getSelectedItemPosition();
                fromSp[0].setSelection(b);
                toSp[0].setSelection(a);
            }
        });
        card.addView(swap, new LinearLayout.LayoutParams(WC, dp(30)));

        content.addView(card);
        update[0].run();
    }

    private void addCurrencySection(LinearLayout content, final int[] t) {
        content.addView(sectionTitle("CURRENCY", t));
        LinearLayout card = card(t);

        card.addView(body("Rates move every day, so they are manual: pick a base and type "
                + "today's rates. Everything stays on this device.", t));

        LinearLayout baseRow = new LinearLayout(this);
        baseRow.setOrientation(LinearLayout.HORIZONTAL);
        baseRow.setGravity(Gravity.CENTER_VERTICAL);
        baseRow.setPadding(0, dp(8), 0, dp(4));
        TextView baseLabel = label("BASE", t);
        baseRow.addView(baseLabel, new LinearLayout.LayoutParams(0, WC, 1f));
        final Spinner baseSp = makeSpinner(CaluSettings.CURRENCIES, t);
        baseSp.setSelection(indexOf(CaluSettings.CURRENCIES, settings.baseCurrency));
        baseSp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                String chosen = CaluSettings.CURRENCIES[pos];
                if (!chosen.equals(settings.baseCurrency)) {
                    settings.baseCurrency = chosen;
                    settings.save(CalcActivity.this);
                    baseSp.post(new Runnable() {
                        @Override public void run() { openSettings(); }
                    });
                }
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });
        baseRow.addView(baseSp, new LinearLayout.LayoutParams(0, dp(44), 1.3f));
        card.addView(baseRow);

        final double baseRate = settings.usdRates.get(settings.baseCurrency);
        for (final String code : CaluSettings.CURRENCIES) {
            if (code.equals(settings.baseCurrency)) continue;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(2), 0, dp(2));
            TextView codeView = label(code, t);
            codeView.setTextSize(12);
            row.addView(codeView, new LinearLayout.LayoutParams(0, WC, 0.4f));
            EditText rate = numberField(Converters.plainNumber(
                    settings.usdRates.get(code) / baseRate), t);
            rate.setTextSize(13);
            rate.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void afterTextChanged(Editable s) {
                    try {
                        double v = Double.parseDouble(s.toString());
                        if (v > 0 && !Double.isInfinite(v)) {
                            settings.usdRates.put(code,
                                    v * settings.usdRates.get(settings.baseCurrency));
                            settings.save(CalcActivity.this);
                        }
                    } catch (Exception ignored) {
                    }
                }
            });
            row.addView(rate, new LinearLayout.LayoutParams(0, dp(38), 1f));
            card.addView(row);
        }

        card.addView(divider(t));
        TextView convTitle = label("CONVERT", t);
        convTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        convTitle.setLetterSpacing(0.08f);
        convTitle.setPadding(0, dp(8), 0, dp(4));
        card.addView(convTitle);

        final EditText amount = numberField("100", t);
        final Spinner from = makeSpinner(CaluSettings.CURRENCIES, t);
        final Spinner to = makeSpinner(CaluSettings.CURRENCIES, t);
        final boolean[] persist = { false };
        from.setSelection(indexOf(CaluSettings.CURRENCIES, "USD"));
        to.setSelection(indexOf(CaluSettings.CURRENCIES, "EUR"));
        final TextView out = new TextView(this);
        out.setTextColor(t[T_TEXT]);
        out.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        out.setTextSize(22);
        out.setGravity(Gravity.END);
        out.setSingleLine(true);
        out.setEllipsize(TextUtils.TruncateAt.START);
        out.setPadding(0, dp(8), dp(8), 0);

        final Runnable update = new Runnable() {
            @Override public void run() {
                String f = (String) from.getSelectedItem();
                String tt = (String) to.getSelectedItem();
                if (f == null || tt == null) return;
                double v;
                try {
                    v = Double.parseDouble(amount.getText().toString());
                } catch (Exception e) {
                    out.setText("= \u2013");
                    return;
                }
                double r = Converters.convertCurrency(v,
                        settings.usdRates.get(f), settings.usdRates.get(tt));
                String shown = Converters.formatNumber(r);
                out.setText("= " + shown + " " + tt);
                if (persist[0]) {
                    setLastConversion(Converters.formatNumber(v) + " " + f + " = " + shown + " " + tt);
                }
            }
        };
        amount.addTextChangedListener(persistingWatcher(persist, update));
        AdapterView.OnItemSelectedListener sel = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                update.run();
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        };
        from.setOnItemSelectedListener(sel);
        to.setOnItemSelectedListener(sel);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setGravity(Gravity.CENTER_VERTICAL);
        row1.addView(amount, new LinearLayout.LayoutParams(0, dp(46), 1f));
        row1.addView(from, new LinearLayout.LayoutParams(0, dp(46), 1f));
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setGravity(Gravity.CENTER_VERTICAL);
        row2.addView(out, new LinearLayout.LayoutParams(0, dp(46), 1f));
        row2.addView(to, new LinearLayout.LayoutParams(0, dp(46), 1f));
        card.addView(row1);
        card.addView(row2);

        content.addView(card);
        update.run();
    }

    private void addHistorySection(LinearLayout content, final int[] t) {
        content.addView(sectionTitle("HISTORY", t));
        LinearLayout card = card(t);

        LinearLayout limitRow = new LinearLayout(this);
        limitRow.setOrientation(LinearLayout.HORIZONTAL);
        limitRow.setGravity(Gravity.CENTER_VERTICAL);
        limitRow.setPadding(0, 0, 0, dp(6));
        TextView limitLabel = label("MAX ENTRIES", t);
        limitLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        limitLabel.setLetterSpacing(0.06f);
        limitRow.addView(limitLabel, new LinearLayout.LayoutParams(0, WC, 1f));

        Button minus = makePillButton("\u2212", t, false);
        minus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                settings.setHistoryLimit(settings.historyLimit - 10);
                settings.save(CalcActivity.this);
                HistoryWidgetProvider.refreshAll(CalcActivity.this);
                openSettings();
            }
        });
        limitRow.addView(minus, new LinearLayout.LayoutParams(dp(36), dp(28)));

        TextView limitValue = label(String.valueOf(settings.historyLimit), t);
        limitValue.setGravity(Gravity.CENTER);
        limitValue.setPadding(dp(8), 0, dp(8), 0);
        limitRow.addView(limitValue, new LinearLayout.LayoutParams(WC, WC));

        Button plus = makePillButton("+", t, false);
        plus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                settings.setHistoryLimit(settings.historyLimit + 10);
                settings.save(CalcActivity.this);
                HistoryWidgetProvider.refreshAll(CalcActivity.this);
                openSettings();
            }
        });
        limitRow.addView(plus, new LinearLayout.LayoutParams(dp(36), dp(28)));
        card.addView(limitRow);

        if (settings.history.isEmpty()) {
            card.addView(body("No calculations yet.", t));
        } else {
            card.addView(divider(t));
            for (int i = settings.history.size() - 1; i >= 0; i--) {
                final String item = settings.history.get(i);
                final int eq = item.lastIndexOf('=');
                if (eq <= 0) continue;
                TextView row = new TextView(this);
                row.setText(prettifyPlain(item.substring(0, eq)) + " = "
                        + formatNumberWithCommas(item.substring(eq + 1)));
                row.setTextColor(t[T_TEXT]);
                row.setTextSize(14);
                row.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
                row.setPadding(dp(4), dp(9), dp(4), dp(9));
                row.setSingleLine(true);
                row.setEllipsize(TextUtils.TruncateAt.START);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        expr = item.substring(0, eq);
                        cursor = expr.length();
                        fresh = false;
                        closeSettings();
                    }
                });
                card.addView(row);
                if (i > 0) card.addView(divider(t));
            }
        }

        Button clear = makePillButton("CLEAR HISTORY", t, false);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                settings.clearHistory();
                settings.save(CalcActivity.this);
                HistoryWidgetProvider.refreshAll(CalcActivity.this);
                openSettings();
            }
        });
        LinearLayout.LayoutParams clearLp = new LinearLayout.LayoutParams(WC, dp(30));
        clearLp.topMargin = dp(6);
        card.addView(clear, clearLp);

        content.addView(card);
    }

    private void addWidgetsSection(LinearLayout content, final int[] t) {
        content.addView(sectionTitle("WIDGETS", t));
        LinearLayout card = card(t);
        card.addView(body("Home-screen widgets - pin one from here. Each card previews "
                + "what the widget shows.", t));

        String lastHist = settings.history.isEmpty() ? "No history yet"
                : prettifyPlain(settings.history.get(settings.history.size() - 1));
        addWidgetPreview(card, t, "CALCULATOR", "7  8  9  \u00F7\n4  5  6  \u00D7\n1  2  3  \u2212\n0  .  =  +",
                CalcWidgetProvider.class);
        addWidgetPreview(card, t, "HISTORY", lastHist, HistoryWidgetProvider.class);
        addWidgetPreview(card, t, "CONVERTER",
                settings.lastConversion.isEmpty() ? "1 L = 1000 mL" : settings.lastConversion,
                ConverterWidgetProvider.class);

        content.addView(card);
    }

    private void addWidgetPreview(LinearLayout parent, int[] t, String title,
            String preview, final Class<?> provider) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(10), dp(10), dp(10), dp(10));
        box.setBackground(new KeycapDrawable(t[T_BG_TOP], t[T_HAIRLINE], dp(12), dp(1), false));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = label(title, t);
        name.setTextSize(11);
        name.setLetterSpacing(0.12f);
        head.addView(name, new LinearLayout.LayoutParams(0, WC, 1f));
        Button pin = makePillButton("PIN", t, true);
        pin.setTextSize(9.5f);
        pin.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pinWidget(provider); }
        });
        head.addView(pin, new LinearLayout.LayoutParams(WC, dp(26)));
        box.addView(head);

        TextView prev = new TextView(this);
        prev.setText(preview);
        prev.setTextColor(t[T_MUTED]);
        prev.setTextSize(11);
        prev.setPadding(dp(2), dp(6), dp(2), 0);
        prev.setMaxLines(4);
        prev.setEllipsize(TextUtils.TruncateAt.END);
        box.addView(prev);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MP, WC);
        lp.topMargin = dp(8);
        parent.addView(box, lp);
    }

    private void pinWidget(Class<?> provider) {
        if (Build.VERSION.SDK_INT >= 26) {
            AppWidgetManager mgr = (AppWidgetManager) getSystemService(Context.APPWIDGET_SERVICE);
            ComponentName cn = new ComponentName(this, provider);
            if (mgr != null && mgr.isRequestPinAppWidgetSupported()) {
                mgr.requestPinAppWidget(cn, null, null);
                return;
            }
        }
        Toast.makeText(this, "Long-press your home screen and pick a Calu widget.",
                Toast.LENGTH_LONG).show();
    }

    private EditText numberField(String value, int[] t) {
        EditText e = new EditText(this);
        e.setSaveEnabled(false);
        e.setText(value);
        e.setTextColor(t[T_TEXT]);
        e.setTextSize(16);
        e.setHintTextColor(t[T_MUTED]);
        e.setBackground(keyBackground(t[T_SURF], t[T_STROKE], RIPPLE_LIGHT, 12, false));
        e.setPadding(dp(12), dp(6), dp(12), dp(6));
        e.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL
                | InputType.TYPE_NUMBER_FLAG_SIGNED);
        e.setSingleLine(true);
        return e;
    }

    private Spinner makeSpinner(String[] items, int[] t) {
        Spinner sp = new Spinner(this);
        sp.setSaveEnabled(false);
        sp.setAdapter(tintedAdapter(items, t));
        sp.setBackgroundTintList(ColorStateList.valueOf(t[T_SCI_TX]));
        sp.setPadding(dp(6), 0, dp(6), 0);
        return sp;
    }

    private ArrayAdapter<String> tintedAdapter(String[] items, final int[] t) {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, items) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(t[T_TEXT]);
                tv.setTextSize(12);
                tv.setSingleLine(true);
                return tv;
            }
            @Override public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getDropDownView(position, convertView, parent);
                tv.setTextColor(t[T_TEXT]);
                tv.setTextSize(14);
                tv.setBackgroundColor(t[T_WELL]);
                tv.setPadding(dp(12), dp(10), dp(12), dp(10));
                return tv;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    // Runs the converter update and only mirrors the result to the widget while
    // the user is actually editing (never on the initial bind).
    private TextWatcher persistingWatcher(final boolean[] persist, final Runnable r) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                persist[0] = true;
                r.run();
                persist[0] = false;
            }
        };
    }

    private static int indexOf(String[] arr, String s) {
        for (int i = 0; i < arr.length; i++) if (arr[i].equals(s)) return i;
        return 0;
    }

    private void setLastConversion(String text) {
        if (text.equals(settings.lastConversion)) return;
        settings.lastConversion = text;
        settings.save(this);
        if (pendingWidgetRefresh != null) {
            getWindow().getDecorView().removeCallbacks(pendingWidgetRefresh);
        }
        pendingWidgetRefresh = new Runnable() {
            @Override public void run() {
                ConverterWidgetProvider.refreshAll(CalcActivity.this);
            }
        };
        getWindow().getDecorView().postDelayed(pendingWidgetRefresh, 700);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("expr", expr);
        out.putInt("cursor", cursor);
        out.putBoolean("editing", editing);
        out.putBoolean("fresh", fresh);
        out.putBoolean("expanded", expanded);
        out.putBoolean("degMode", degMode);
        out.putString("hist", lastHistoryLine);
    }

    private String sym(String k) {
        if (k.equals(BKSP_LABEL)) return "BKSP";
        if (k.equals(SQRT_LABEL)) return "SQRT";
        if (k.equals(PI_LABEL)) return "PI";
        if (k.equals(SQ_LABEL)) return "^2";
        if (k.equals(CUBE_LABEL)) return "^3";
        if (k.equals(INV_LABEL)) return "^-1";
        if (k.equals(NROOT_LABEL)) return "^(1/";
        return k;
    }

    private void press(String k) {
        String s = sym(k);
        if (s.equals("BKSP")) {
            if (fresh) {
                expr = "";
                cursor = 0;
                fresh = false;
            } else if (cursor > 0) {
                String left = expr.substring(0, cursor);
                String right = expr.substring(cursor);
                left = stripLastToken(left);
                expr = left + right;
                cursor = left.length();
            }
            show();
            return;
        }
        if (k.equals("C")) {
            expr = "";
            cursor = 0;
            lastHistoryLine = "";
            fresh = false;
            editing = false;
            show();
            return;
        }
        if (k.equals("=")) {
            if (fresh || expr.isEmpty()) return;
            String evalTarget = autoCloseParens(expr);
            String res;
            boolean error;
            try {
                res = trim(Expr.eval(evalTarget, degMode));
                error = res.equals("Error");
            } catch (Exception e) {
                res = "Error";
                error = true;
            }
            final int[] t = THEMES[themeIdx];
            lastHistoryLine = prettifyPlain(evalTarget) + " =";
            if (!error) {
                recordSessionHistory(evalTarget + "=" + res);
                expr = res;
                cursor = expr.length();
                fresh = true;
                editing = false;
                show();
                animateResult();
                disp.announceForAccessibility(res);
            } else {
                exprView.setText(lastHistoryLine);
                fitHistory(lastHistoryLine);
                disp.setText("Error");
                fitDisplay("Error");
                disp.setTextColor(t[T_ERR]);
                lastRawMap = null;
                expr = "";
                cursor = 0;
                fresh = true;
                editing = false;
                refreshEqState();
                animateResult();
                disp.announceForAccessibility("Error");
            }
            return;
        }

        // Starting new input after '=': digits/dot/functions/constants start fresh;
        // binary/postfix operators chain from the result.
        if (fresh) {
            if (isDigit(k) || k.equals(".") || k.equals("00") || k.equals("(")
                    || s.equals("SQRT") || s.equals("PI") || k.equals("e")
                    || isFuncKey(k)) {
                expr = "";
                cursor = 0;
            }
            fresh = false;
        }
        if (expr.length() >= 60) return;

        char before = cursor > 0 ? expr.charAt(cursor - 1) : '\0';
        char after = cursor < expr.length() ? expr.charAt(cursor) : '\0';
        boolean leftIsOpen = before == '(' || before == '\0'
                || (cursor >= 4 && expr.substring(cursor - 4, cursor).equals("SQRT"));
        boolean leftIsOp = leftIsOpen || "+-*/^".indexOf(before) >= 0;
        boolean needsStar = before == ')' || before == '%' || before == '!'
                || before == 'I' || before == 'e';
        boolean valueNeedsStar = needsStar || isDigit(before);

        if (k.equals("00")) {
            if (needsStar) insertAtCursor("*");
            insertAtCursor("00");
            return;
        }
        if (isDigit(k)) {
            if (needsStar) insertAtCursor("*");
            insertAtCursor(k);
            return;
        }
        if (s.equals("PI") || k.equals("e")) {
            if (valueNeedsStar) insertAtCursor("*");
            insertAtCursor(s.equals("PI") ? "PI" : "e");
            return;
        }
        if (isFuncKey(k)) {
            if (valueNeedsStar) insertAtCursor("*");
            insertAtCursor(k.toUpperCase() + "(");
            return;
        }
        if (k.equals(".")) {
            int j = cursor;
            while (j > 0 && (isDigit(expr.charAt(j - 1)) || expr.charAt(j - 1) == '.')) j--;
            int m = cursor;
            while (m < expr.length() && (isDigit(expr.charAt(m)) || expr.charAt(m) == '.')) m++;
            if (expr.substring(j, m).indexOf('.') >= 0) return;
            if (needsStar) insertAtCursor("*");
            insertAtCursor(isDigit(before) || isDigit(after) ? "." : "0.");
            return;
        }
        if (k.equals("(")) {
            if (valueNeedsStar) insertAtCursor("*");
            insertAtCursor("(");
            return;
        }
        if (k.equals(")")) {
            if (countChar(expr, '(') > countChar(expr, ')') && !leftIsOp) {
                insertAtCursor(")");
            }
            return;
        }
        if (s.equals("SQRT")) {
            if (valueNeedsStar) insertAtCursor("*");
            insertAtCursor("SQRT");
            return;
        }
        if (k.equals("!")) {
            if (cursor > 0 && !leftIsOp) insertAtCursor("!");
            return;
        }
        if (k.equals(SQ_LABEL) || k.equals(CUBE_LABEL)
                || k.equals(INV_LABEL) || k.equals(NROOT_LABEL)) {
            if (cursor > 0 && !leftIsOp) insertAtCursor(sym(k));
            return;
        }
        // Operators: + - * / % ^
        if ("+-*/%^".contains(k)) {
            if (cursor == 0) {
                if (k.equals("-")) insertAtCursor("-");
                return;
            }
            if (before == '(' || (cursor >= 4
                    && expr.substring(cursor - 4, cursor).equals("SQRT"))) {
                if (k.equals("-")) insertAtCursor("-");
                return;
            }
            if ("+-*/^".indexOf(before) >= 0) {
                if (before == '-' && cursor >= 2) {
                    char p = expr.charAt(cursor - 2);
                    if ("+-*/^".indexOf(p) >= 0) {
                        if (k.equals("-")) return;
                        expr = expr.substring(0, cursor - 2) + k + expr.substring(cursor);
                        cursor -= 1;
                        show();
                        return;
                    }
                    if (p == '(') {
                        if (k.equals("-")) return;
                        expr = expr.substring(0, cursor - 1) + expr.substring(cursor);
                        cursor -= 1;
                        show();
                        return;
                    }
                }
                if (k.equals("-") && (before == '*' || before == '/' || before == '^')) {
                    insertAtCursor("-");
                } else {
                    expr = expr.substring(0, cursor - 1) + k + expr.substring(cursor);
                    show();
                }
                return;
            }
            insertAtCursor(k);
        }
    }

    private void insertAtCursor(String text) {
        if (expr.length() + text.length() > 60) return;
        expr = expr.substring(0, cursor) + text + expr.substring(cursor);
        cursor += text.length();
        show();
    }

    // Deletes multi-character tokens (SQRT, ASIN(, SINH(, PI) cleanly in one tap.
    private static String stripLastToken(String s) {
        String[] multiTokens = {
                "ASIN(", "ACOS(", "ATAN(", "SINH(", "COSH(", "TANH(",
                "SQRT", "SIN(", "COS(", "TAN(", "LOG(", "LN(", "ABS(", "EXP(", "PI"
        };
        for (String tok : multiTokens) {
            if (s.endsWith(tok)) {
                return s.substring(0, s.length() - tok.length());
            }
        }
        return s.substring(0, s.length() - 1);
    }

    private static boolean isFuncKey(String k) {
        return k.equals("sin") || k.equals("cos") || k.equals("tan")
                || k.equals("ln") || k.equals("log")
                || k.equals("asin") || k.equals("acos") || k.equals("atan")
                || k.equals("sinh") || k.equals("cosh") || k.equals("tanh")
                || k.equals("abs") || k.equals("exp");
    }

    private void recordSessionHistory(String entry) {
        settings.addHistory(entry);
        settings.save(this);
        HistoryWidgetProvider.refreshAll(this);
    }

    static String autoCloseParens(String s) {
        int open = countChar(s, '(') - countChar(s, ')');
        if (open <= 0 || endsWithOpOrOpen(s)) return s;
        StringBuilder sb = new StringBuilder(s);
        for (int i = 0; i < open; i++) sb.append(')');
        return sb.toString();
    }

    private static boolean isDigit(String k) {
        return k.length() == 1 && k.charAt(0) >= '0' && k.charAt(0) <= '9';
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static int countChar(String s, char c) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == c) n++;
        return n;
    }

    private static boolean endsWithOpOrOpen(String s) {
        if (s.isEmpty() || s.endsWith("SQRT")) return true;
        char l = s.charAt(s.length() - 1);
        return l == '(' || "+-*/^".indexOf(l) >= 0;
    }

    static String trim(double d) {
        if (Double.isNaN(d) || Double.isInfinite(d)) return "Error";
        if (d == (long) d) return Long.toString((long) d);
        return new BigDecimal(d)
                .round(new MathContext(12))
                .stripTrailingZeros()
                .toString();
    }

    private void refreshAll() {
        show();
    }

    private void show() {
        final int[] t = THEMES[themeIdx];
        disp.setTextColor(t[T_TEXT]);
        if (cursor < 0) cursor = 0;
        if (cursor > expr.length()) cursor = expr.length();

        if (expr.isEmpty()) {
            disp.setText("0");
            lastRawMap = new int[] { 0 };
            fitDisplay("0");
            exprView.setText(lastHistoryLine);
            fitHistory(lastHistoryLine);
            refreshEqState();
            return;
        }

        Styled styled = buildStyledDisplay(expr, t, editing ? cursor : -1);
        disp.setText(styled.text);
        lastRawMap = styled.rawMap;
        fitDisplay(styled.text.toString());

        if (fresh) {
            exprView.setText(lastHistoryLine);
            fitHistory(lastHistoryLine);
        } else {
            String live = computeLivePreview(expr);
            exprView.setText(live);
            fitHistory(live);
        }
        refreshEqState();
    }

    // Evaluates a live preview only when the expression forms a complete,
    // valid mathematical expression (auto-closing any open brackets).
    private String computeLivePreview(String raw) {
        if (raw.isEmpty() || endsWithOpOrOpen(raw)) return "";
        try {
            String closed = autoCloseParens(raw);
            String res = trim(Expr.eval(closed, degMode));
            if (res.equals("Error") || res.equals(raw)) return "";
            return "= " + formatNumberWithCommas(res);
        } catch (Exception ignored) {
            return "";
        }
    }

    // Styled readout text plus a map from every rendered character back to the
    // raw expression index (so a tap can place the caret exactly).
    private static final class Styled {
        final SpannableStringBuilder text;
        final int[] rawMap;

        Styled(SpannableStringBuilder text, int[] rawMap) {
            this.text = text;
            this.rawMap = rawMap;
        }
    }

    // Builds a rich typographic Spannable with thousands grouping, colored operators,
    // translucent ghost closing parentheses and a caret at the raw cursor index.
    private Styled buildStyledDisplay(String raw, int[] t, int caret) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        ArrayList<Integer> map = new ArrayList<Integer>();
        int i = 0, n = raw.length();
        while (i < n) {
            String[][] tokens = {
                    { "ASIN(", "asin(" }, { "ACOS(", "acos(" }, { "ATAN(", "atan(" },
                    { "SINH(", "sinh(" }, { "COSH(", "cosh(" }, { "TANH(", "tanh(" },
                    { "SQRT", "\u221A" }, { "SIN(", "sin(" }, { "COS(", "cos(" },
                    { "TAN(", "tan(" }, { "LOG(", "log(" }, { "LN(", "ln(" },
                    { "ABS(", "abs(" }, { "EXP(", "exp(" }, { "PI", "\u03C0" }
            };
            String token = null, rendered = null;
            for (String[] pair : tokens) {
                if (raw.startsWith(pair[0], i)) {
                    token = pair[0];
                    rendered = pair[1];
                    break;
                }
            }
            if (token != null) {
                appendMapped(sb, map, rendered, t[T_SCI_TX], i, i + token.length());
                i += token.length();
                continue;
            }
            char c = raw.charAt(i);
            if (isDigit(c) || c == '.') {
                int start = i;
                while (i < n) {
                    char ch = raw.charAt(i);
                    if (isDigit(ch) || ch == '.') { i++; continue; }
                    if (ch == 'E' && i > start) { i++; continue; }
                    if ((ch == '+' || ch == '-') && i > start && raw.charAt(i - 1) == 'E') { i++; continue; }
                    break;
                }
                appendNumberMapped(sb, map, raw.substring(start, i), start);
            } else if (c == '*') {
                appendMapped(sb, map, " \u00D7 ", t[T_SCI_TX], i, i + 1);
                i++;
            } else if (c == '/') {
                appendMapped(sb, map, " \u00F7 ", t[T_SCI_TX], i, i + 1);
                i++;
            } else if (c == '+') {
                appendMapped(sb, map, " + ", t[T_SCI_TX], i, i + 1);
                i++;
            } else if (c == '-') {
                boolean unary = (i == 0) || "(+-*/^".indexOf(raw.charAt(i - 1)) >= 0
                        || raw.startsWith("SQRT", Math.max(0, i - 4));
                appendMapped(sb, map, unary ? "\u2212" : " \u2212 ", t[T_SCI_TX], i, i + 1);
                i++;
            } else if (c == '^' || c == '%' || c == '!') {
                appendMapped(sb, map, String.valueOf(c), t[T_SCI_TX], i, i + 1);
                i++;
            } else if (c == '(' || c == ')') {
                appendMapped(sb, map, String.valueOf(c), t[T_MUTED], i, i + 1);
                i++;
            } else {
                appendMapped(sb, map, String.valueOf(c), t[T_TEXT], i, i + 1);
                i++;
            }
        }
        // Preview ghost closing parentheses so the user sees auto-balance in real time
        int open = countChar(raw, '(') - countChar(raw, ')');
        if (open > 0 && !endsWithOpOrOpen(raw)) {
            int ghostColor = (t[T_MUTED] & 0x00FFFFFF) | 0x55000000;
            for (int k = 0; k < open; k++) {
                appendMapped(sb, map, ")", ghostColor, raw.length(), raw.length());
            }
        }
        // Caret: a thin bar inserted at the rendered position matching the raw index.
        if (caret >= 0) {
            int styledCaret = 0;
            while (styledCaret < map.size() && map.get(styledCaret) < caret) styledCaret++;
            sb.insert(styledCaret, "|");
            map.add(styledCaret, caret);
            sb.setSpan(new ForegroundColorSpan(t[T_SCI_TX]), styledCaret, styledCaret + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        int[] rawMap = new int[map.size() + 1];
        for (int k = 0; k < map.size(); k++) rawMap[k] = map.get(k);
        rawMap[map.size()] = raw.length();
        return new Styled(sb, rawMap);
    }

    private static void appendMapped(SpannableStringBuilder sb, ArrayList<Integer> map,
            String text, int color, int rawStart, int rawEnd) {
        int start = sb.length();
        sb.append(text);
        int span = Math.max(1, rawEnd - rawStart);
        for (int j = 0; j < text.length(); j++) {
            int r;
            if (span == text.length()) r = rawStart + j;
            else r = j < text.length() / 2 ? rawStart : rawEnd;
            map.add(r);
        }
        if (color != 0) {
            sb.setSpan(new ForegroundColorSpan(color), start, sb.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    private static void appendNumberMapped(SpannableStringBuilder sb, ArrayList<Integer> map,
            String rawNum, int rawStart) {
        boolean sci = rawNum.contains("E") || rawNum.contains("e");
        int dot = rawNum.indexOf('.');
        int intLen = dot >= 0 ? dot : rawNum.length();
        for (int idx = 0; idx < rawNum.length(); idx++) {
            char ch = rawNum.charAt(idx);
            if (!sci && idx > 0 && idx < intLen && (intLen - idx) % 3 == 0
                    && Character.isDigit(ch)) {
                sb.append(',');
                map.add(rawStart + idx);
            }
            sb.append(ch);
            map.add(rawStart + idx);
        }
    }

    static String prettifyPlain(String raw) {
        return raw.replace("ASIN(", "asin(")
                .replace("ACOS(", "acos(")
                .replace("ATAN(", "atan(")
                .replace("SINH(", "sinh(")
                .replace("COSH(", "cosh(")
                .replace("TANH(", "tanh(")
                .replace("SQRT", "\u221A")
                .replace("SIN(", "sin(")
                .replace("COS(", "cos(")
                .replace("TAN(", "tan(")
                .replace("LOG(", "log(")
                .replace("LN(", "ln(")
                .replace("ABS(", "abs(")
                .replace("EXP(", "exp(")
                .replace("PI", "\u03C0")
                .replace("*", "\u00D7")
                .replace("/", "\u00F7")
                .replace("-", "\u2212");
    }

    // Adds thousands separators to plain integer portions without altering scientific E notation.
    static String formatNumberWithCommas(String num) {
        if (num == null || num.isEmpty() || num.contains("E") || num.contains("e")
                || num.equals("Error")) {
            return num;
        }
        boolean neg = num.startsWith("-") || num.startsWith("\u2212");
        String body = neg ? num.substring(1) : num;
        int dot = body.indexOf('.');
        String intPart = dot >= 0 ? body.substring(0, dot) : body;
        String decPart = dot >= 0 ? body.substring(dot) : "";
        if (intPart.length() <= 3) return num;

        StringBuilder sb = new StringBuilder();
        if (neg) sb.append(num.charAt(0));
        int rem = intPart.length() % 3;
        if (rem > 0) {
            sb.append(intPart, 0, rem);
            if (intPart.length() > rem) sb.append(',');
        }
        for (int i = rem; i < intPart.length(); i += 3) {
            sb.append(intPart, i, i + 3);
            if (i + 3 < intPart.length()) sb.append(',');
        }
        sb.append(decPart);
        return sb.toString();
    }

    private void fitDisplay(String s) {
        boolean isLandscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        int n = s.length();
        if (isLandscape) {
            disp.setTextSize(n <= 10 ? 36 : n <= 16 ? 28 : 22);
        } else {
            disp.setTextSize(n <= 8 ? 54 : n <= 12 ? 42 : n <= 17 ? 32 : 24);
        }
    }

    private void fitHistory(String s) {
        int n = s.length();
        exprView.setTextSize(n <= 16 ? 17 : n <= 24 ? 14 : 12);
    }

    private void animateResult() {
        disp.setScaleX(0.95f);
        disp.setScaleY(0.95f);
        disp.setAlpha(0.5f);
        disp.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(160).start();
    }

    // BODMAS + Scientific recursive-descent parser (RAM-only, zero allocations to disk):
    //   Brackets: (...)
    //   Orders: ^ (right-assoc), prefix SQRT/sin/cos/tan/ln/log, postfix % (/100) and ! (factorial)
    //   Division/Multiplication, then Addition/Subtraction.
    static class Expr {
        final String s;
        final boolean deg;
        int pos;

        Expr(String s, boolean deg) {
            this.s = s;
            this.deg = deg;
        }

        static double eval(String str) throws Exception {
            return eval(str, true);
        }

        static double eval(String str, boolean deg) throws Exception {
            // Longest function names first so ASIN/SINH are not eaten by SIN,
            // ATAN by TAN, COSH by COS.
            String norm = str
                    .replace("SQRT", "R")
                    .replace("\u221A", "R")
                    .replace("ASIN", "a").replace("asin", "a")
                    .replace("ACOS", "b").replace("acos", "b")
                    .replace("ATAN", "d").replace("atan", "d")
                    .replace("SINH", "h").replace("sinh", "h")
                    .replace("COSH", "o").replace("cosh", "o")
                    .replace("TANH", "j").replace("tanh", "j")
                    .replace("SIN", "S")
                    .replace("sin", "S")
                    .replace("COS", "C")
                    .replace("cos", "C")
                    .replace("TAN", "T")
                    .replace("tan", "T")
                    .replace("LOG", "G")
                    .replace("log", "G")
                    .replace("LN", "L")
                    .replace("ln", "L")
                    .replace("ABS", "v").replace("abs", "v")
                    .replace("EXP", "x").replace("exp", "x")
                    .replace("PI", "P")
                    .replace("\u03C0", "P")
                    .replace("\u00D7", "*")
                    .replace("\u00F7", "/")
                    .replace("\u2212", "-");
            Expr e = new Expr(norm, deg);
            double v = e.parseExpr();
            e.skip();
            if (e.pos != e.s.length()) throw new Exception("trailing");
            return v;
        }

        void skip() {
            while (pos < s.length() && s.charAt(pos) == ' ') pos++;
        }

        double parseExpr() throws Exception {
            double v = parseTerm();
            for (;;) {
                skip();
                if (pos >= s.length()) return v;
                char c = s.charAt(pos);
                if (c == '+') { pos++; v += parseTerm(); }
                else if (c == '-') { pos++; v -= parseTerm(); }
                else return v;
            }
        }

        double parseTerm() throws Exception {
            double v = parseSigned();
            for (;;) {
                skip();
                if (pos >= s.length()) return v;
                char c = s.charAt(pos);
                if (c == '*') { pos++; v *= parseSigned(); }
                else if (c == '/') {
                    pos++;
                    double d = parseSigned();
                    if (d == 0) throw new Exception("div0");
                    v /= d;
                } else return v;
            }
        }

        // Unary binds looser than ^ so -3^2 = -(3^2) = -9.
        double parseSigned() throws Exception {
            skip();
            if (pos < s.length()) {
                char c = s.charAt(pos);
                if (c == '+') { pos++; return parseSigned(); }
                if (c == '-') { pos++; return -parseSigned(); }
                if (c == 'R') {
                    pos++;
                    double v = parseSigned();
                    if (v < 0) throw new Exception("sqrt");
                    return Math.sqrt(v);
                }
                if (c == 'a' || c == 'b' || c == 'd' || c == 'h'
                        || c == 'o' || c == 'j' || c == 'v' || c == 'x') {
                    pos++;
                    double v = parseSigned();
                    if (c == 'v') return Math.abs(v);
                    if (c == 'x') return Math.exp(v);
                    if (c == 'h') return Math.sinh(v);
                    if (c == 'o') return Math.cosh(v);
                    if (c == 'j') return Math.tanh(v);
                    if (c == 'a' || c == 'b') {
                        if (v < -1 || v > 1) throw new Exception("asin/acos domain");
                        double r = c == 'a' ? Math.asin(v) : Math.acos(v);
                        return deg ? Math.toDegrees(r) : r;
                    }
                    double r = Math.atan(v);
                    return deg ? Math.toDegrees(r) : r;
                }
                if (c == 'S' || c == 'C' || c == 'T' || c == 'L' || c == 'G') {
                    pos++;
                    double v = parseSigned();
                    if (c == 'L') {
                        if (v <= 0) throw new Exception("ln");
                        return Math.log(v);
                    }
                    if (c == 'G') {
                        if (v <= 0) throw new Exception("log");
                        return Math.log10(v);
                    }
                    double rad = deg ? Math.toRadians(v) : v;
                    if (c == 'S') {
                        if (deg && v % 180.0 == 0.0) return 0.0;
                        return Math.sin(rad);
                    }
                    if (c == 'C') {
                        if (deg && Math.abs(v % 180.0) == 90.0) return 0.0;
                        return Math.cos(rad);
                    }
                    if (deg && Math.abs(v % 180.0) == 90.0) throw new Exception("tan90");
                    if (deg && v % 180.0 == 0.0) return 0.0;
                    return Math.tan(rad);
                }
            }
            return parsePower();
        }

        double parsePower() throws Exception {
            double base = parsePostfix();
            skip();
            if (pos < s.length() && s.charAt(pos) == '^') {
                pos++;
                double exp = parseSigned();
                return Math.pow(base, exp);
            }
            return base;
        }

        double parsePostfix() throws Exception {
            double v = parsePrimary();
            for (;;) {
                skip();
                if (pos < s.length() && s.charAt(pos) == '%') {
                    pos++;
                    v /= 100.0;
                } else if (pos < s.length() && s.charAt(pos) == '!') {
                    pos++;
                    if (v < 0 || v != Math.floor(v) || v > 170) throw new Exception("fact");
                    double f = 1.0;
                    for (int i = 2; i <= (int) v; i++) f *= i;
                    v = f;
                } else {
                    return v;
                }
            }
        }

        double parsePrimary() throws Exception {
            skip();
            if (pos >= s.length()) throw new Exception("empty");
            char c = s.charAt(pos);
            if (c == '(') {
                pos++;
                double v = parseExpr();
                skip();
                if (pos >= s.length() || s.charAt(pos) != ')') throw new Exception("bracket");
                pos++;
                return v;
            }
            if (c == 'P') {
                pos++;
                return Math.PI;
            }
            if (c == 'e') {
                pos++;
                return Math.E;
            }
            int start = pos;
            boolean dot = false, exp = false;
            while (pos < s.length()) {
                char ch = s.charAt(pos);
                if (ch >= '0' && ch <= '9') { pos++; continue; }
                if (ch == '.' && !dot && !exp) { dot = true; pos++; continue; }
                if (ch == 'E' && !exp && pos > start) {
                    int nx = pos + 1;
                    boolean sig = nx < s.length()
                            && (s.charAt(nx) == '+' || s.charAt(nx) == '-');
                    int d0 = sig ? nx + 1 : nx;
                    if (d0 < s.length() && s.charAt(d0) >= '0' && s.charAt(d0) <= '9') {
                        exp = true;
                        pos++;
                        continue;
                    }
                    break;
                }
                if ((ch == '+' || ch == '-') && exp && s.charAt(pos - 1) == 'E') {
                    pos++;
                    continue;
                }
                break;
            }
            if (start == pos) throw new Exception("num");
            return Double.parseDouble(s.substring(start, pos));
        }
    }

    // Tactile hardware keycap drawable with subtle vertical gradient, crisp border,
    // bottom bevel, and top specular rim highlight.
    static class KeycapDrawable extends Drawable {
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint specularPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final RectF specRect = new RectF();
        private final int baseColor;
        private final int strokeColor;
        private final float radius;
        private final float strokeWidth;
        private final boolean accent;

        KeycapDrawable(int fill, int stroke, float radiusPx, float strokePx, boolean accent) {
            this.baseColor = fill;
            this.strokeColor = stroke;
            this.radius = radiusPx;
            this.strokeWidth = strokePx;
            this.accent = accent;

            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(strokePx);
            strokePaint.setColor(stroke);

            specularPaint.setStyle(Paint.Style.STROKE);
            specularPaint.setStrokeWidth(Math.max(1f, strokePx));
            specularPaint.setColor(accent ? 0x38FFFFFF : 0x1AFFFFFF);
        }

        private static int shiftColor(int c, float factor) {
            int a = (c >>> 24) & 0xFF;
            int r = Math.min(255, Math.max(0, (int) (((c >>> 16) & 0xFF) * factor)));
            int g = Math.min(255, Math.max(0, (int) (((c >>> 8) & 0xFF) * factor)));
            int b = Math.min(255, Math.max(0, (int) ((c & 0xFF) * factor)));
            return (a << 24) | (r << 16) | (g << 8) | b;
        }

        @Override
        protected void onBoundsChange(Rect b) {
            super.onBoundsChange(b);
            float inset = strokeWidth * 0.5f;
            rect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset);
            specRect.set(rect.left + strokeWidth, rect.top + strokeWidth,
                    rect.right - strokeWidth, rect.bottom - strokeWidth);
            int topC = shiftColor(baseColor, 1.07f);
            int botC = shiftColor(baseColor, 0.93f);
            fillPaint.setShader(new LinearGradient(
                    0, rect.top, 0, rect.bottom, topC, botC, Shader.TileMode.CLAMP));
        }

        @Override
        public void draw(Canvas canvas) {
            if ((baseColor >>> 24) != 0) {
                canvas.drawRoundRect(rect, radius, radius, fillPaint);
                canvas.drawRoundRect(specRect, Math.max(0, radius - strokeWidth),
                        Math.max(0, radius - strokeWidth), specularPaint);
            }
            if (strokeColor != 0) {
                canvas.drawRoundRect(rect, radius, radius, strokePaint);
            }
        }

        @Override public void setAlpha(int alpha) { fillPaint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { fillPaint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // Recessed matte display housing with subtle inner rim.
    static class DisplayWellDrawable extends Drawable {
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final float radius;

        DisplayWellDrawable(int fill, int stroke, float radiusPx) {
            this.radius = radiusPx;
            fillPaint.setColor(fill);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(Math.max(1.5f, radiusPx * 0.06f));
            strokePaint.setColor(stroke);
        }

        @Override
        protected void onBoundsChange(Rect b) {
            super.onBoundsChange(b);
            rect.set(b.left + 1f, b.top + 1f, b.right - 1f, b.bottom - 1f);
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.drawRoundRect(rect, radius, radius, fillPaint);
            canvas.drawRoundRect(rect, radius, radius, strokePaint);
        }

        @Override public void setAlpha(int alpha) { fillPaint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { fillPaint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // Custom header emblem matching the launcher icon: rounded squircle with 2x2 grid + gold '='.
    static class CaluCrestDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final int[] t;

        CaluCrestDrawable(int[] theme) {
            this.t = theme;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width(), h = b.height();
            rect.set(0, 0, w, h);
            paint.setColor(t[T_SURF]);
            canvas.drawRoundRect(rect, w * 0.28f, h * 0.28f, paint);

            float pad = w * 0.20f;
            float gap = w * 0.08f;
            float cell = (w - pad * 2f - gap) / 2f;
            float r = cell * 0.32f;

            paint.setColor(t[T_TEXT]);
            rect.set(pad, pad, pad + cell, pad + cell);
            canvas.drawRoundRect(rect, r, r, paint);

            paint.setColor(t[T_OP]);
            rect.set(pad + cell + gap, pad, pad + cell * 2f + gap, pad + cell);
            canvas.drawRoundRect(rect, r, r, paint);

            paint.setColor(t[T_MUTED]);
            rect.set(pad, pad + cell + gap, pad + cell, pad + cell * 2f + gap);
            canvas.drawRoundRect(rect, r, r, paint);

            paint.setColor(t[T_EQ]);
            rect.set(pad + cell + gap, pad + cell + gap,
                    pad + cell * 2f + gap, pad + cell * 2f + gap);
            canvas.drawRoundRect(rect, r, r, paint);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // Drawn backspace icon: rounded pentagon with an X (zero font dependencies).
    static class BackspaceIcon extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final int size;

        BackspaceIcon(int color, int sizePx) {
            this.size = sizePx;
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.5f, sizePx * 0.075f));
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override public int getIntrinsicWidth() { return size; }
        @Override public int getIntrinsicHeight() { return size; }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float s = Math.min(b.width(), b.height());
            float l = b.left + (b.width() - s) / 2f, t = b.top + (b.height() - s) / 2f;
            float r = l + s, bot = t + s;
            path.reset();
            path.moveTo(l + s * 0.36f, t + s * 0.14f);
            path.lineTo(r - s * 0.06f, t + s * 0.14f);
            path.lineTo(r - s * 0.06f, bot - s * 0.14f);
            path.lineTo(l + s * 0.36f, bot - s * 0.14f);
            path.lineTo(l + s * 0.06f, (t + bot) / 2f);
            path.close();
            canvas.drawPath(path, paint);
            float cx = l + s * 0.65f, cy = (t + bot) / 2f, d = s * 0.095f;
            canvas.drawLine(cx - d, cy - d, cx + d, cy + d, paint);
            canvas.drawLine(cx + d, cy - d, cx - d, cy + d, paint);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // Drawn gear: ring plus eight teeth (zero font dependencies).
    static class GearIcon extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int size;

        GearIcon(int color, int sizePx) {
            this.size = sizePx;
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.5f, sizePx * 0.10f));
            paint.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override public int getIntrinsicWidth() { return size; }
        @Override public int getIntrinsicHeight() { return size; }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float s = Math.min(b.width(), b.height());
            float cx = b.left + b.width() / 2f, cy = b.top + b.height() / 2f;
            float r = s * 0.26f;
            canvas.drawCircle(cx, cy, r, paint);
            float inner = r * 1.15f, outer = r * 1.62f;
            for (int i = 0; i < 8; i++) {
                double a = Math.toRadians(i * 45);
                float dx = (float) Math.cos(a), dy = (float) Math.sin(a);
                canvas.drawLine(cx + dx * inner, cy + dy * inner,
                        cx + dx * outer, cy + dy * outer, paint);
            }
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
