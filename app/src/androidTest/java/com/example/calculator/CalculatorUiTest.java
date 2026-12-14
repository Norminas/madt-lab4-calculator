package com.example.calculator;

import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.anything;
import static org.hamcrest.Matchers.containsString;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.text.Layout;
import android.widget.TextView;

import androidx.test.espresso.DataInteraction;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class CalculatorUiTest {
    @Rule
    public final ActivityScenarioRule<MainActivity> activity =
            new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void referenceCalculationsSurviveRecreationAndCanBeRecalled() {
        tap(R.id.digit8, R.id.reciprocal);
        onView(withId(R.id.display)).check(matches(anyOf(withText("0.125"), withText("0,125"))));
        tap(R.id.clear, R.id.digit1, R.id.digit2, R.id.add, R.id.digit8, R.id.equals_key);
        expectDisplay("20");

        activity.getScenario().recreate();
        tap(R.id.history);
        historyRow(0).check(matches(hasDescendant(allOf(withId(R.id.row_result), withText("20")))));
        historyRow(0).check(matches(hasDescendant(allOf(withId(R.id.row_expression),
                withText(containsString("12")), withText(containsString("8"))))));
        historyRow(1).check(matches(hasDescendant(allOf(withId(R.id.row_result),
                anyOf(withText("0.125"), withText("0,125"))))));
        historyRow(1).perform(click());
        tap(R.id.multiply, R.id.digit8, R.id.equals_key);
        expectDisplay("1");
    }

    @Test
    public void unfinishedExpressionKeepsItsOperandsAndPrecedenceOnRecreation() {
        tap(R.id.digit2, R.id.add, R.id.digit3, R.id.multiply, R.id.digit4);
        activity.getScenario().recreate();
        expectDisplay("4");
        tap(R.id.equals_key);
        expectDisplay("14");
    }

    @Test
    public void percentageDependsOnThePendingOperator() {
        tap(R.id.digit2, R.id.digit0, R.id.digit0, R.id.add,
                R.id.digit1, R.id.digit0, R.id.percent, R.id.equals_key);
        expectDisplay("220");
        tap(R.id.clear, R.id.digit2, R.id.digit0, R.id.digit0, R.id.multiply,
                R.id.digit1, R.id.digit0, R.id.percent, R.id.equals_key);
        expectDisplay("20");
    }

    @Test
    public void backspaceAndClearEntryPreserveThePendingOperation() {
        tap(R.id.digit9, R.id.digit3, R.id.backspace, R.id.subtract,
                R.id.digit7, R.id.clear_entry, R.id.digit4, R.id.equals_key);
        expectDisplay("5");
    }

    @Test
    public void clearRecoversFromDivisionByZero() {
        tap(R.id.digit9, R.id.divide, R.id.digit0, R.id.equals_key);
        onView(withId(R.id.display)).check(matches(allOf(isDisplayed(), withText(R.string.divide_by_zero))));
        tap(R.id.clear);
        expectDisplay("0");
        tap(R.id.digit9, R.id.square_root);
        expectDisplay("3");
    }

    @Test
    public void storedNumberCanBeUsedAfterClearingTheCalculation() {
        tap(R.id.digit7, R.id.memory_store, R.id.clear, R.id.digit2,
                R.id.multiply, R.id.memory_recall, R.id.equals_key);
        expectDisplay("14");
    }

    @Test
    public void memoryOperationsStartAFreshEntryWithoutClearing() {
        tap(R.id.digit1, R.id.digit2, R.id.memory_add,
                R.id.digit7, R.id.memory_add,
                R.id.digit4, R.id.memory_subtract,
                R.id.memory_recall);
        expectDisplay("15");
    }

    @Test
    public void longNumberStaysSingleLineAndNegativeRootFitsDisplay() {
        tap(R.id.digit1, R.id.digit2, R.id.digit3, R.id.digit4,
                R.id.digit5, R.id.digit6, R.id.digit7, R.id.digit8,
                R.id.digit9, R.id.digit0, R.id.digit1, R.id.digit2,
                R.id.digit3, R.id.digit4, R.id.digit5, R.id.digit6);
        onView(withId(R.id.display)).check((view, error) -> {
            if (error != null) throw error;
            TextView text = (TextView) view;
            assertEquals(1, text.getLineCount());
        });

        tap(R.id.clear, R.id.digit9, R.id.change_sign, R.id.square_root);
        onView(withId(R.id.display)).check(matches(allOf(isDisplayed(), withText(R.string.negative_root))));
        onView(withId(R.id.display)).check((view, error) -> {
            if (error != null) throw error;
            TextView text = (TextView) view;
            Layout layout = text.getLayout();
            assertNotNull(layout);
            assertTrue(layout.getHeight() <= text.getHeight());
            assertEquals(text.getText().length(), layout.getLineEnd(layout.getLineCount() - 1));
        });
    }

    private static void tap(int... keys) {
        for (int key : keys) {
            onView(withId(key)).perform(click());
        }
    }

    private static void expectDisplay(String text) {
        onView(withId(R.id.display)).check(matches(allOf(isDisplayed(), withText(text))));
    }

    private static DataInteraction historyRow(int position) {
        return onData(anything()).inAdapterView(withId(R.id.panel_list)).atPosition(position);
    }
}
