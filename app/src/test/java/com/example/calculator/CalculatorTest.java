package com.example.calculator;

import static com.example.calculator.Calculator.Op.ADD;
import static com.example.calculator.Calculator.Op.DIVIDE;
import static com.example.calculator.Calculator.Op.MULTIPLY;
import static com.example.calculator.Calculator.Op.SUBTRACT;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CalculatorTest {
    private final Calculator calculator = new Calculator();

    private void enter(String number) {
        for (char key : number.toCharArray()) {
            if (key == '.') {
                calculator.decimal();
            } else {
                calculator.digit(key - '0');
            }
        }
    }

    private void assertDisplay(String expected) {
        assertNull(calculator.error());
        assertEquals(expected, calculator.display());
    }

    @Test
    public void additionShowsTheExpressionAndRecordsItOnce() {
        enter("12");
        calculator.operator(ADD);
        enter("8");
        calculator.equalsPressed();
        assertDisplay("20");
        assertFalse(calculator.expression().isEmpty());
        assertEquals(1, calculator.history().size());

        calculator.equalsPressed();
        assertEquals(1, calculator.history().size());
    }

    @Test
    public void multiplicationTakesPrecedenceOverAddition() {
        enter("2");
        calculator.operator(ADD);
        enter("3");
        calculator.operator(MULTIPLY);
        enter("4");
        calculator.equalsPressed();
        assertDisplay("14");
    }

    @Test
    public void errorsHideThePreviousExpressionButKeepValidHistory() {
        enter("12");
        calculator.operator(SUBTRACT);
        enter("12");
        calculator.equalsPressed();
        calculator.reciprocal();
        assertEquals(Calculator.Error.DIVIDE_BY_ZERO, calculator.error());
        assertEquals("", calculator.expression());
        assertEquals(1, calculator.history().size());
        calculator.recallHistory(0);
        assertEquals("12 − 12 =", calculator.expression());
    }

    @Test
    public void backspacingANegativeFractionKeepsTheDecimalWithoutNegativeZero() {
        enter("0.05");
        calculator.changeSign();
        calculator.backspace();
        assertDisplay("0.0");
        calculator.backspace();
        assertDisplay("0.");
        enter("4");
        assertDisplay("0.4");
    }

    @Test
    public void percentageHistoryIdentifiesTheBaseWhenMultiplicationFollows() {
        enter("200");
        calculator.operator(ADD);
        enter("10");
        calculator.percent();
        calculator.operator(MULTIPLY);
        enter("2");
        calculator.equalsPressed();
        assertDisplay("240");
        assertEquals("200 + (200 × 10%) × 2 =", calculator.history().get(0).expression);
    }

    @Test(expected = ArithmeticException.class)
    public void roundedDisplayCannotExceedTheSupportedExponent() {
        DecimalMath.checked(new java.math.BigDecimal("9.9999999999999999E999"));
    }

    @Test
    public void changingOperatorReplacesThePreviousOne() {
        enter("12");
        calculator.operator(ADD);
        calculator.operator(SUBTRACT);
        enter("5");
        calculator.equalsPressed();
        assertDisplay("7");
    }

    @Test
    public void percentageAfterAChainUsesTheEvaluatedSubtotal() {
        enter("2");
        calculator.operator(ADD);
        enter("3");
        calculator.operator(MULTIPLY);
        enter("4");
        calculator.operator(ADD);
        enter("10");
        calculator.percent();
        assertDisplay("1.4");
        calculator.equalsPressed();
        assertDisplay("15.4");
    }

    @Test
    public void largeAndSmallSquareRootsRetainPrecision() {
        enter("0");
        calculator.squareRoot();
        assertDisplay("0");
        enter("2");
        calculator.squareRoot();
        calculator.square();
        assertDisplay("2");
        enter("0.000000000001");
        calculator.square();
        calculator.squareRoot();
        assertDisplay("1E-12");
        calculator.reciprocal();
        calculator.squareRoot();
        assertDisplay("1000000");
    }

    @Test
    public void overflowIsBoundedAndDigitRecoversWithoutSavingAnError() {
        enter("999");
        for (int i = 0; i < 10; i++) calculator.square();
        assertEquals(Calculator.Error.OUT_OF_RANGE, calculator.error());
        assertEquals(8, calculator.history().size());
        calculator.memoryStore();
        assertFalse(calculator.hasMemory());
        enter("7");
        assertDisplay("7");
    }

    @Test
    public void divisionAndMultiplicationRunLeftToRightBeforeSubtraction() {
        // 20 - (6 / 3 * 2) + 1
        enter("20");
        calculator.operator(SUBTRACT);
        enter("6");
        calculator.operator(DIVIDE);
        enter("3");
        calculator.operator(MULTIPLY);
        enter("2");
        calculator.operator(ADD);
        enter("1");
        calculator.equalsPressed();
        assertDisplay("17");
    }

    @Test
    public void decimalAdditionDoesNotLeaveBinaryRoundingArtifacts() {
        enter("0.1");
        calculator.operator(ADD);
        enter("0.2");
        calculator.equalsPressed();
        assertDisplay("0.3");
    }

    @Test
    public void decimalKeyIsAcceptedOnceAndBackspaceRemovesOneCharacter() {
        enter("12.3.4");
        assertDisplay("12.34");
        calculator.backspace();
        assertDisplay("12.3");
        calculator.backspace();
        calculator.backspace();
        assertDisplay("12");
    }

    @Test
    public void entryStopsAtSixteenDigits() {
        enter("12345678901234567");
        assertDisplay("1234567890123456");
    }

    @Test
    public void clearEntryKeepsThePendingOperationButClearResetsIt() {
        enter("12");
        calculator.operator(ADD);
        enter("86");
        calculator.clearEntry();
        assertDisplay("0");
        enter("8");
        calculator.equalsPressed();
        assertDisplay("20");

        calculator.operator(MULTIPLY);
        enter("6");
        calculator.clear();
        assertDisplay("0");
        enter("3");
        calculator.operator(ADD);
        enter("4");
        calculator.equalsPressed();
        assertDisplay("7");
    }

    @Test
    public void signChangeAppliesToTheCurrentOperand() {
        enter("4");
        calculator.operator(ADD);
        enter("7");
        calculator.changeSign();
        assertDisplay("-7");
        calculator.equalsPressed();
        assertDisplay("-3");
    }

    @Test
    public void squareOfNegativeNumberIsPositive() {
        enter("5");
        calculator.changeSign();
        calculator.square();
        assertDisplay("25");
    }

    @Test
    public void squareRootWorksOnAFractionalOperand() {
        enter("0.04");
        calculator.squareRoot();
        assertDisplay("0.2");
    }

    @Test
    public void unaryOperationCanBeUsedInsideAnExpression() {
        enter("2");
        calculator.operator(ADD);
        enter("9");
        calculator.squareRoot();
        calculator.equalsPressed();
        assertDisplay("5");
    }

    @Test
    public void standalonePercentageIsAHundredthOfTheEntry() {
        enter("10");
        calculator.percent();
        assertDisplay("0.1");
    }

    @Test
    public void additionAndSubtractionUsePercentOfTheBase() {
        assertPercentage(ADD, "220");
        calculator.clear();
        assertPercentage(SUBTRACT, "180");
    }

    @Test
    public void multiplicationAndDivisionUsePercentAsAFraction() {
        assertPercentage(MULTIPLY, "20");
        calculator.clear();
        assertPercentage(DIVIDE, "2000");
    }

    private void assertPercentage(Calculator.Op operation, String expected) {
        enter("200");
        calculator.operator(operation);
        enter("10");
        calculator.percent();
        calculator.equalsPressed();
        assertDisplay(expected);
    }

    @Test
    public void divisionByZeroDoesNotEnterHistoryAndClearAllowsRecovery() {
        enter("5");
        calculator.operator(DIVIDE);
        enter("0");
        calculator.equalsPressed();
        assertEquals(Calculator.Error.DIVIDE_BY_ZERO, calculator.error());
        assertTrue(calculator.history().isEmpty());

        calculator.clear();
        enter("9");
        calculator.operator(DIVIDE);
        enter("3");
        calculator.equalsPressed();
        assertDisplay("3");
    }

    @Test
    public void reciprocalOfZeroFailsWithoutAddingHistory() {
        enter("0");
        calculator.reciprocal();
        assertEquals(Calculator.Error.DIVIDE_BY_ZERO, calculator.error());
        assertTrue(calculator.history().isEmpty());
    }

    @Test
    public void negativeRootReportsAnErrorWithoutLosingEarlierHistory() {
        enter("5");
        calculator.square();
        calculator.clear();
        enter("9");
        calculator.changeSign();
        calculator.squareRoot();
        assertEquals(Calculator.Error.NEGATIVE_ROOT, calculator.error());
        assertEquals(1, calculator.history().size());
    }

    @Test
    public void historyRecallsTheTwoReferenceExamplesNewestFirst() {
        enter("8");
        calculator.reciprocal();
        assertDisplay("0.125");
        assertEquals(1, calculator.history().size());
        calculator.clear();
        enter("12");
        calculator.operator(ADD);
        enter("8");
        calculator.equalsPressed();
        assertEquals(2, calculator.history().size());

        calculator.clear();
        calculator.recallHistory(0);
        assertDisplay("20");
        calculator.recallHistory(1);
        assertDisplay("0.125");
        calculator.clearHistory();
        assertTrue(calculator.history().isEmpty());
    }

    @Test
    public void memorySurvivesClearAndSupportsAdditionSubtractionAndRecall() {
        assertFalse(calculator.hasMemory());
        enter("12");
        calculator.memoryStore();
        assertTrue(calculator.hasMemory());
        calculator.clear();
        enter("7");
        calculator.memoryAdd();
        calculator.clear();
        enter("4");
        calculator.memorySubtract();
        calculator.clear();
        calculator.memoryRecall();
        assertDisplay("15");
        calculator.memoryClear();
        assertFalse(calculator.hasMemory());
    }

    @Test
    public void memoryOperationsStartAFreshEntryWithoutClearing() {
        enter("12");
        calculator.memoryStore();
        assertDisplay("12");
        calculator.backspace();
        assertDisplay("12");

        enter("7");
        assertDisplay("7");
        calculator.memoryAdd();
        enter("4");
        assertDisplay("4");
        calculator.memorySubtract();
        calculator.memoryRecall();
        assertDisplay("15");

        calculator.memoryClear();
        enter("12");
        calculator.memoryAdd();
        enter(".5");
        assertDisplay("0.5");
        calculator.memoryAdd();
        calculator.memoryRecall();
        assertDisplay("12.5");
    }

    @Test
    public void memoryStorePreservesPendingAndCompletedExpressions() {
        enter("10");
        calculator.operator(ADD);
        enter("5");
        calculator.memoryStore();
        calculator.equalsPressed();
        assertDisplay("15");
        calculator.memoryRecall();
        assertDisplay("5");

        calculator.clear();
        enter("10");
        calculator.operator(ADD);
        enter("5");
        calculator.memoryStore();
        enter("7");
        calculator.equalsPressed();
        assertDisplay("17");

        calculator.clear();
        enter("12");
        calculator.operator(ADD);
        enter("8");
        calculator.equalsPressed();
        calculator.memoryStore();
        assertDisplay("20");
        assertEquals("12 + 8 =", calculator.expression());
        enter("3");
        assertDisplay("3");
    }

    @Test
    public void memoryOverflowLeavesStoredValueIntact() {
        enter("4000000000000000");
        for (int i = 0; i < 6; i++) calculator.square();
        calculator.operator(MULTIPLY);
        enter("20");
        calculator.equalsPressed();
        String stored = calculator.display();

        calculator.memoryStore();
        calculator.memoryAdd();
        assertEquals(Calculator.Error.OUT_OF_RANGE, calculator.error());

        calculator.clear();
        calculator.memoryRecall();
        assertDisplay(stored);
    }

    @Test
    public void largestFittingSizeConvergesUnderStepDiscontinuityAndRespectsBounds() {
        assertEquals(52f, MainActivity.largestFittingSize(10f, 52f, size -> true), 0.001f);

        float fitted = MainActivity.largestFittingSize(10f, 156f, size -> size <= 23.4f);
        assertTrue(fitted <= 23.4f);
        assertEquals(23.4f, fitted, 0.01f);

        assertEquals(10f, MainActivity.largestFittingSize(10f, 52f, size -> false), 0.001f);
        assertEquals(8f, MainActivity.largestFittingSize(10f, 8f, size -> false), 0.001f);
    }
}
