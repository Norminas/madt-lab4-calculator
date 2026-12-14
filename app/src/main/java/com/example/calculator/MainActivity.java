package com.example.calculator;

import android.os.Build;
import android.os.Bundle;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.calculator.CalculatorViewModel.Panel;

import java.util.List;

public class MainActivity extends ComponentActivity {
    private CalculatorViewModel session;
    private Calculator calculator;
    private TextView display;
    private TextView expression;
    private final OnBackPressedCallback back = new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() {
            if (session.panel != Panel.NONE) showPanel(Panel.NONE);
            else toggleDisplay();
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        View screen = findViewById(R.id.screen);
        WindowCompat.getInsetsController(getWindow(), screen).setAppearanceLightStatusBars(true);
        WindowCompat.getInsetsController(getWindow(), screen).setAppearanceLightNavigationBars(true);
        ViewCompat.setOnApplyWindowInsetsListener(screen, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        session = new ViewModelProvider(this).get(CalculatorViewModel.class);
        calculator = session.calculator;
        getOnBackPressedDispatcher().addCallback(this, back);
        display = findViewById(R.id.display);
        expression = findViewById(R.id.expression);
        display.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            if ((r - l) != (oldR - oldL) || (b - t) != (oldB - oldT)) {
                display.post(this::fitDisplay);
            }
        });
        bindKeys();
        findViewById(R.id.history).setOnClickListener(v -> showPanel(Panel.HISTORY));
        findViewById(R.id.memory).setOnClickListener(v -> showPanel(Panel.MEMORY));
        findViewById(R.id.scrim).setOnClickListener(v -> showPanel(Panel.NONE));
        findViewById(R.id.menu).setOnClickListener(this::showMenu);
        findViewById(R.id.expand).setOnClickListener(v -> toggleDisplay());
        render();
        showPanel(session.panel);
    }

    private void bindKeys() {
        int[] digits = { R.id.digit0, R.id.digit1, R.id.digit2, R.id.digit3, R.id.digit4,
                R.id.digit5, R.id.digit6, R.id.digit7, R.id.digit8, R.id.digit9 };
        for (int digit = 0; digit < digits.length; digit++) {
            int number = digit;
            key(digits[digit], () -> calculator.digit(number));
        }
        key(R.id.decimal, calculator::decimal);
        key(R.id.change_sign, calculator::changeSign);
        key(R.id.backspace, calculator::backspace);
        key(R.id.clear_entry, calculator::clearEntry);
        key(R.id.clear, calculator::clear);
        key(R.id.add, () -> calculator.operator(Calculator.Op.ADD));
        key(R.id.subtract, () -> calculator.operator(Calculator.Op.SUBTRACT));
        key(R.id.multiply, () -> calculator.operator(Calculator.Op.MULTIPLY));
        key(R.id.divide, () -> calculator.operator(Calculator.Op.DIVIDE));
        key(R.id.square, calculator::square);
        key(R.id.square_root, calculator::squareRoot);
        key(R.id.reciprocal, calculator::reciprocal);
        key(R.id.percent, calculator::percent);
        key(R.id.equals_key, calculator::equalsPressed);
        key(R.id.memory_store, calculator::memoryStore);
        key(R.id.memory_recall, calculator::memoryRecall);
        key(R.id.memory_clear, calculator::memoryClear);
        key(R.id.memory_add, calculator::memoryAdd);
        key(R.id.memory_subtract, calculator::memorySubtract);
    }

    private void key(int id, Runnable action) {
        findViewById(id).setOnClickListener(v -> {
            action.run();
            render();
        });
    }

    private String localized(String text) {
        return text.replace(".", getString(R.string.decimal));
    }

    private void render() {
        expression.setText(localized(calculator.expression()));
        if (calculator.error() == null) {
            display.setText(localized(calculator.display()));
        } else {
            switch (calculator.error()) {
                case DIVIDE_BY_ZERO: display.setText(R.string.divide_by_zero); break;
                case NEGATIVE_ROOT: display.setText(R.string.negative_root); break;
                case OUT_OF_RANGE: display.setText(R.string.out_of_range); break;
            }
        }
        fitDisplay();
        for (int id : new int[]{ R.id.memory_clear, R.id.memory_recall, R.id.memory }) {
            findViewById(id).setEnabled(calculator.hasMemory());
        }
        for (int id : new int[]{ R.id.memory_add, R.id.memory_subtract, R.id.memory_store }) {
            findViewById(id).setEnabled(calculator.error() == null);
        }
    }

    interface DisplaySizeCheck {
        boolean fits(float sizePx);
    }

    static float largestFittingSize(float minPx, float maxPx, DisplaySizeCheck check) {
        if (maxPx <= minPx || check.fits(maxPx)) return maxPx;
        if (!check.fits(minPx)) return minPx;
        float low = minPx;
        float high = maxPx;
        for (int i = 0; i < 16; i++) {
            float mid = (low + high) * 0.5f;
            if (check.fits(mid)) low = mid;
            else high = mid;
        }
        return low;
    }

    // Works on API 24 as well as newer Android versions with built-in auto-sizing.
    private void fitDisplay() {
        boolean isError = calculator.error() != null;
        int targetMaxLines = isError ? 4 : 1;
        if (display.getMaxLines() != targetMaxLines) {
            display.setMaxLines(targetMaxLines);
        }
        int availableWidth = display.getWidth() - display.getPaddingLeft() - display.getPaddingRight();
        int availableHeight = display.getHeight() - display.getPaddingTop() - display.getPaddingBottom();
        if (availableWidth <= 0 || availableHeight <= 0) return;

        float max = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,
                session.expanded ? 88 : 52, getResources().getDisplayMetrics());
        float min = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                10, getResources().getDisplayMetrics());
        float ceiling = isError
                ? Math.min(availableHeight / 2.8f, max * 0.38f)
                : Math.min(max, availableHeight * 0.81f);

        CharSequence text = display.getText();
        float size = ceiling;
        if (text != null && text.length() > 0) {
            TextPaint paint = new TextPaint(display.getPaint());
            if (isError) {
                int breakStrategy = display.getBreakStrategy();
                int hyphenationFrequency = display.getHyphenationFrequency();
                size = largestFittingSize(min, ceiling, candidate -> {
                    paint.setTextSize(candidate);
                    StaticLayout.Builder builder = StaticLayout.Builder
                            .obtain(text, 0, text.length(), paint, availableWidth)
                            .setIncludePad(false)
                            .setBreakStrategy(breakStrategy)
                            .setHyphenationFrequency(hyphenationFrequency)
                            .setMaxLines(targetMaxLines);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        builder.setUseLineSpacingFromFallbacks(display.isFallbackLineSpacing());
                    }
                    StaticLayout layout = builder.build();
                    return layout.getHeight() <= availableHeight
                            && layout.getLineEnd(layout.getLineCount() - 1) == text.length();
                });
            } else {
                float maxLineWidth = Math.max(1, availableWidth - 1);
                size = largestFittingSize(min, ceiling, candidate -> {
                    paint.setTextSize(candidate);
                    return Layout.getDesiredWidth(text, paint) <= maxLineWidth;
                });
            }
        }
        if (Math.abs(display.getTextSize() - size) > 0.1f) {
            display.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        }
    }

    private void showMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(R.string.history).setOnMenuItemClickListener(item -> {
            showPanel(Panel.HISTORY);
            return true;
        });
        menu.getMenu().add(R.string.memory).setOnMenuItemClickListener(item -> {
            showPanel(Panel.MEMORY);
            return true;
        });
        menu.show();
    }

    private void toggleDisplay() {
        session.expanded = !session.expanded;
        showPanel(Panel.NONE);
    }

    private void showPanel(Panel panel) {
        session.panel = panel;
        boolean open = panel != Panel.NONE;
        if (open) session.expanded = false;
        back.setEnabled(open || session.expanded);
        ImageButton expand = findViewById(R.id.expand);
        expand.setImageResource(session.expanded ? R.drawable.ic_collapse : R.drawable.ic_expand);
        expand.setContentDescription(getString(session.expanded ? R.string.collapse : R.string.expand));
        findViewById(R.id.controls).setVisibility(session.expanded ? View.GONE : View.VISIBLE);
        findViewById(R.id.keypad).setVisibility(open ? View.GONE : View.VISIBLE);
        findViewById(R.id.panel).setVisibility(open ? View.VISIBLE : View.GONE);
        findViewById(R.id.scrim).setVisibility(open ? View.VISIBLE : View.GONE);
        findViewById(R.id.readout).setImportantForAccessibility(open
                ? View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                : View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        if (!open) {
            fitDisplay();
            return;
        }

        boolean history = panel == Panel.HISTORY;
        List<Calculator.Entry> entries = history ? calculator.history() : calculator.memory();
        ListView list = findViewById(R.id.panel_list);
        TextView empty = findViewById(R.id.empty);
        empty.setText(history ? R.string.no_history : R.string.no_memory);
        list.setEmptyView(empty);
        list.setAdapter(new EntryAdapter(entries));
        list.setOnItemClickListener((parent, view, index, id) -> {
            if (history) calculator.recallHistory(index);
            else calculator.recallMemory(index);
            showPanel(Panel.NONE);
            render();
        });

        View erase = findViewById(R.id.erase);
        erase.setEnabled(!entries.isEmpty());
        erase.setAlpha(entries.isEmpty() ? 0.35f : 1f);
        erase.setContentDescription(getString(history ? R.string.clear_history : R.string.memory_clear));
        erase.setOnClickListener(v -> {
            if (history) calculator.clearHistory();
            else calculator.memoryClear();
            showPanel(panel);
            render();
        });
    }

    private final class EntryAdapter extends ArrayAdapter<Calculator.Entry> {
        EntryAdapter(List<Calculator.Entry> entries) {
            super(MainActivity.this, R.layout.entry, entries);
        }

        @Override public View getView(int position, View row, ViewGroup parent) {
            if (row == null) row = getLayoutInflater().inflate(R.layout.entry, parent, false);
            Calculator.Entry entry = getItem(position);
            TextView formula = row.findViewById(R.id.row_expression);
            formula.setVisibility(entry.expression.isEmpty() ? View.GONE : View.VISIBLE);
            formula.setText(localized(entry.expression));
            TextView result = row.findViewById(R.id.row_result);
            result.setText(localized(DecimalMath.format(entry.result)));
            return row;
        }
    }
}
