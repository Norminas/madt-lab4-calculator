package com.example.calculator;

import static com.example.calculator.DecimalMath.PRECISION;
import static com.example.calculator.DecimalMath.checked;
import static com.example.calculator.DecimalMath.divide;
import static com.example.calculator.DecimalMath.format;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A single calculator session. No Android classes or expression parsing are needed. */
public final class Calculator {
    public enum Op {
        ADD("+"), SUBTRACT("−"), MULTIPLY("×"), DIVIDE("÷");

        final String symbol;
        Op(String symbol) { this.symbol = symbol; }
    }

    public enum Error { DIVIDE_BY_ZERO, NEGATIVE_ROOT, OUT_OF_RANGE }

    public static final class Entry {
        public final String expression;
        public final BigDecimal result;

        Entry(String expression, BigDecimal result) {
            this.expression = expression;
            this.result = result;
        }
    }

    // Each pending step holds a number and the operator immediately after it.
    private static final class Step {
        final BigDecimal number;
        final String label;
        Op operator;

        Step(BigDecimal number, String label, Op operator) {
            this.number = number;
            this.label = label;
            this.operator = operator;
        }
    }

    private final List<Step> steps = new ArrayList<>();
    private final List<Entry> history = new ArrayList<>();
    private final List<Entry> memory = new ArrayList<>();
    private String input = "0"; // Keeps trailing zeros and a decimal point while editing.
    private BigDecimal value = BigDecimal.ZERO;
    private String label = "";
    private String completed = "";
    private boolean awaitingOperand;
    private Error error;

    public String display() { return input != null ? input : format(value); }
    public Error error() { return error; }
    public List<Entry> history() { return Collections.unmodifiableList(history); }
    public List<Entry> memory() { return Collections.unmodifiableList(memory); }
    public boolean hasMemory() { return !memory.isEmpty(); }

    private BigDecimal current() {
        return input == null ? value : new BigDecimal(input);
    }

    private String operand() {
        return label.isEmpty() ? format(current()) : label;
    }

    private String prefix() {
        StringBuilder text = new StringBuilder();
        for (Step step : steps) {
            text.append(step.label).append(' ').append(step.operator.symbol).append(' ');
        }
        return text.toString();
    }

    public String expression() {
        if (error != null) return "";
        if (steps.isEmpty()) return completed;
        return (prefix() + label).trim();
    }

    private void startInput() {
        if (error != null) clear();
        if (input == null || awaitingOperand) clearEntry();
    }

    public void digit(int digit) {
        startInput();
        if (input.equals("0")) {
            input = Integer.toString(digit);
        } else if (input.replace("-", "").replace(".", "").length() < 16) {
            input += digit;
        }
    }

    public void decimal() {
        startInput();
        if (!input.contains(".")) input += ".";
    }

    public void backspace() {
        if (input == null || awaitingOperand || error != null) return;
        input = input.substring(0, input.length() - 1);
        if (input.isEmpty() || input.equals("-")) input = "0";
        if (input.startsWith("-") && current().signum() == 0) input = input.substring(1);
    }

    public void changeSign() {
        if (error != null || awaitingOperand || current().signum() == 0) return;
        if (input != null) {
            input = input.startsWith("-") ? input.substring(1) : "-" + input;
        } else {
            setValue(value.negate());
        }
    }

    public void clearEntry() {
        if (error != null) steps.clear();
        setValue(BigDecimal.ZERO);
        input = "0";
    }

    public void clear() {
        steps.clear();
        clearEntry();
    }

    private void setValue(BigDecimal number) {
        value = number;
        input = null;
        label = "";
        completed = "";
        awaitingOperand = false;
        error = null;
    }

    public void operator(Op op) {
        if (error != null) return;
        if (awaitingOperand) {
            steps.get(steps.size() - 1).operator = op;
            return;
        }
        steps.add(new Step(current(), operand(), op));
        setValue(current());
        awaitingOperand = true;
    }

    // Fold multiplication and division into the current term. Only commit
    // a term to the sum when the next + or − is reached.
    private BigDecimal evaluate(int count) {
        BigDecimal sum = BigDecimal.ZERO;
        BigDecimal term = steps.get(0).number;
        for (int i = 1; i < count; i++) {
            BigDecimal next = i < steps.size() ? steps.get(i).number : current();
            switch (steps.get(i - 1).operator) {
                case MULTIPLY:
                    term = checked(term.multiply(next, PRECISION));
                    break;
                case DIVIDE:
                    term = divide(term, next);
                    break;
                case ADD:
                    sum = checked(sum.add(term, PRECISION));
                    term = next;
                    break;
                case SUBTRACT:
                    sum = checked(sum.add(term, PRECISION));
                    term = next.negate();
                    break;
            }
        }
        return checked(sum.add(term, PRECISION));
    }

    public void equalsPressed() {
        if (error != null || steps.isEmpty() || awaitingOperand) return;
        calculate(() -> {
            String text = prefix() + operand() + " =";
            BigDecimal result = evaluate(steps.size() + 1);
            steps.clear();
            finish(text, result);
        });
    }

    // A standalone operation is complete immediately. Inside a longer
    // expression it transforms only the active operand until equals is pressed.
    private void finish(String text, BigDecimal result) {
        setValue(checked(result));
        if (steps.isEmpty()) {
            completed = text;
            history.add(0, new Entry(text, value));
        } else {
            label = text;
        }
    }

    private void calculate(Runnable operation) {
        if (error != null) return;
        try {
            operation.run();
        } catch (DecimalMath.DivisionByZero e) {
            error = Error.DIVIDE_BY_ZERO;
        } catch (ArithmeticException e) {
            error = Error.OUT_OF_RANGE;
        }
    }

    public void square() {
        calculate(() -> finish("(" + operand() + ")²", current().multiply(current(), PRECISION)));
    }

    public void squareRoot() {
        calculate(() -> {
            if (current().signum() < 0) {
                error = Error.NEGATIVE_ROOT;
            } else {
                finish("√(" + operand() + ")", DecimalMath.squareRoot(current()));
            }
        });
    }

    public void reciprocal() {
        calculate(() -> finish("1/(" + operand() + ")", divide(BigDecimal.ONE, current())));
    }

    public void percent() {
        calculate(() -> {
            BigDecimal fraction = current().movePointLeft(2);
            String text = operand() + "%";
            if (!steps.isEmpty()) {
                Op op = steps.get(steps.size() - 1).operator;
                if (op == Op.ADD || op == Op.SUBTRACT) {
                    // Keep the percentage base visible if more operators follow.
                    BigDecimal base = evaluate(steps.size());
                    fraction = base.multiply(fraction, PRECISION);
                    text = "(" + format(base) + " × " + text + ")";
                }
            }
            finish(text, fraction);
        });
    }

    public void clearHistory() { history.clear(); }

    public void recallHistory(int index) {
        Entry entry = history.get(index);
        steps.clear();
        setValue(entry.result);
        completed = entry.expression;
    }

    public void memoryStore() {
        calculate(() -> {
            BigDecimal currentValue = checked(current());
            memory.add(0, new Entry("", currentValue));
            value = currentValue;
            input = null;
        });
    }

    public void memoryClear() { memory.clear(); }
    public void memoryAdd() { adjustMemory(false); }
    public void memorySubtract() { adjustMemory(true); }

    private void adjustMemory(boolean subtract) {
        calculate(() -> {
            BigDecimal currentValue = checked(current());
            BigDecimal old = hasMemory() ? memory.get(0).result : BigDecimal.ZERO;
            BigDecimal delta = subtract ? currentValue.negate() : currentValue;
            Entry entry = new Entry("", checked(old.add(delta, PRECISION)));
            if (hasMemory()) memory.set(0, entry);
            else memory.add(entry);
            value = currentValue;
            input = null;
        });
    }

    public void memoryRecall() {
        if (hasMemory()) recallMemory(0);
    }

    public void recallMemory(int index) {
        if (error != null) clear();
        setValue(memory.get(index).result);
    }
}
