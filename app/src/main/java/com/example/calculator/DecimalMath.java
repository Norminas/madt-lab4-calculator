package com.example.calculator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/** Decimal arithmetic shared by the keypad, expression evaluator and memory. */
final class DecimalMath {
    static final MathContext PRECISION = MathContext.DECIMAL128;
    private static final MathContext DISPLAY = new MathContext(16, RoundingMode.HALF_EVEN);
    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    private DecimalMath() {}

    static BigDecimal checked(BigDecimal value) {
        if (value.signum() == 0) return BigDecimal.ZERO;
        value = value.stripTrailingZeros();
        int exponent = value.precision() - value.scale() - 1;
        if (exponent < -999 || exponent > 999) throw new ArithmeticException();
        if (exponent == 999 && value.round(DISPLAY).abs().compareTo(BigDecimal.ONE.scaleByPowerOfTen(1000)) >= 0) {
            throw new ArithmeticException();
        }
        return value;
    }

    static String format(BigDecimal value) {
        BigDecimal rounded = value.round(DISPLAY).stripTrailingZeros();
        int exponent = rounded.precision() - rounded.scale() - 1;
        if (exponent >= 16 || exponent < -8) {
            return rounded.scaleByPowerOfTen(-exponent).toPlainString() + "E" + exponent;
        }
        return rounded.toPlainString();
    }

    static BigDecimal divide(BigDecimal a, BigDecimal b) {
        if (b.signum() == 0) throw new DivisionByZero();
        return checked(a.divide(b, PRECISION));
    }

    // Newton's method. A power-of-ten starting estimate keeps the number of
    // iterations small even for values far outside the range of a double.
    static BigDecimal squareRoot(BigDecimal value) {
        if (value.signum() == 0) return BigDecimal.ZERO;
        int exponent = value.precision() - value.scale() - 1;
        BigDecimal guess = BigDecimal.ONE.scaleByPowerOfTen(Math.floorDiv(exponent, 2));
        for (int step = 0; step < 20; step++) {
            BigDecimal next = guess.add(value.divide(guess, PRECISION))
                    .divide(TWO, PRECISION);
            if (next.compareTo(guess) == 0) break;
            guess = next;
        }
        return checked(guess);
    }

    static final class DivisionByZero extends ArithmeticException {}
}
