package com.coffeehub.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public final class BigDecimalUtils {

    public static final int MONEY_SCALE = 2;
    public static final RoundingMode MONEY_ROUNDING = RoundingMode.HALF_UP;

    /** Decimal places for riel (KHR has no cents). */
    public static final int RIEL_SCALE = 0;

    /** Decimal places kept by {@link #divide} before the final rounding, so division does not lose cents early. */
    private static final int DIVISION_SCALE = 10;

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    private BigDecimalUtils() {
    }

    public static BigDecimal of(String amount) {
        return new BigDecimal(amount.strip());
    }

    public static BigDecimal valueOrZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public static BigDecimal add(BigDecimal first, BigDecimal second) {
        return valueOrZero(first).add(valueOrZero(second));
    }

    public static BigDecimal subtract(BigDecimal first, BigDecimal second) {
        return valueOrZero(first).subtract(valueOrZero(second));
    }

    public static BigDecimal multiply(BigDecimal first, BigDecimal second) {
        return valueOrZero(first).multiply(valueOrZero(second));
    }

    public static BigDecimal multiply(BigDecimal unitPrice, int quantity) {
        return valueOrZero(unitPrice).multiply(BigDecimal.valueOf(quantity));
    }

    public static BigDecimal divide(BigDecimal dividend, BigDecimal divisor) {
        if (isZero(divisor)) {
            throw new ArithmeticException("Cannot divide by zero.");
        }
        return valueOrZero(dividend).divide(divisor, DIVISION_SCALE, MONEY_ROUNDING);
    }

    public static BigDecimal sum(Collection<BigDecimal> amounts) {
        BigDecimal total = BigDecimal.ZERO;
        if (amounts == null) {
            return total;
        }
        for (BigDecimal amount : amounts) {
            total = total.add(valueOrZero(amount));
        }
        return total;
    }

    public static BigDecimal percentOf(BigDecimal amount, BigDecimal percent) {
        return multiply(amount, percent).divide(ONE_HUNDRED);
    }

    public static BigDecimal roundMoney(BigDecimal amount) {
        return roundMoney(amount, MONEY_SCALE);
    }

    public static BigDecimal roundMoney(BigDecimal amount, int scale) {
        return valueOrZero(amount).setScale(scale, MONEY_ROUNDING);
    }

    public static boolean isZero(BigDecimal value) {
        return valueOrZero(value).signum() == 0;
    }

    public static boolean isPositive(BigDecimal value) {
        return valueOrZero(value).signum() > 0;
    }

    public static boolean isNegative(BigDecimal value) {
        return valueOrZero(value).signum() < 0;
    }

    public static boolean isEqual(BigDecimal first, BigDecimal second) {
        return valueOrZero(first).compareTo(valueOrZero(second)) == 0;
    }

    public static boolean isGreaterThan(BigDecimal first, BigDecimal second) {
        return valueOrZero(first).compareTo(valueOrZero(second)) > 0;
    }

    public static BigDecimal max(BigDecimal first, BigDecimal second) {
        return valueOrZero(first).max(valueOrZero(second));
    }

    public static BigDecimal min(BigDecimal first, BigDecimal second) {
        return valueOrZero(first).min(valueOrZero(second));
    }

    public static BigDecimal of(long amount) {
        return BigDecimal.valueOf(amount);
    }

    public static BigDecimal parseOrNull(String amount) {
        String stripped = StringUtils.stripToNull(amount);
        if (stripped == null) {
            return null;
        }
        try {
            return new BigDecimal(stripped);
        } catch (NumberFormatException ex) {
            // "not a number" is an expected answer of this method, so it becomes null instead of an error
            return null;
        }
    }

    public static BigDecimal negate(BigDecimal value) {
        return valueOrZero(value).negate();
    }

    public static BigDecimal abs(BigDecimal value) {
        return valueOrZero(value).abs();
    }

    public static boolean isGreaterThanOrEqual(BigDecimal first, BigDecimal second) {
        return valueOrZero(first).compareTo(valueOrZero(second)) >= 0;
    }

    public static boolean isLessThan(BigDecimal first, BigDecimal second) {
        return valueOrZero(first).compareTo(valueOrZero(second)) < 0;
    }

    public static boolean isLessThanOrEqual(BigDecimal first, BigDecimal second) {
        return valueOrZero(first).compareTo(valueOrZero(second)) <= 0;
    }

    public static boolean isBetween(BigDecimal value, BigDecimal min, BigDecimal max) {
        return isGreaterThanOrEqual(value, min) && isLessThanOrEqual(value, max);
    }

    public static <T> BigDecimal sum(Collection<T> items, Function<T, BigDecimal> amountOf) {
        BigDecimal total = BigDecimal.ZERO;
        if (items == null) {
            return total;
        }
        for (T item : items) {
            total = total.add(valueOrZero(amountOf.apply(item)));
        }
        return total;
    }

    public static BigDecimal average(Collection<BigDecimal> amounts) {
        if (amounts == null || amounts.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return divide(sum(amounts), BigDecimal.valueOf(amounts.size()));
    }

    public static BigDecimal percentage(BigDecimal part, BigDecimal total) {
        if (isZero(total)) {
            return BigDecimal.ZERO;
        }
        return divide(part, total).multiply(ONE_HUNDRED);
    }

    public static BigDecimal addPercent(BigDecimal amount, BigDecimal percent) {
        return add(amount, percentOf(amount, percent));
    }

    public static BigDecimal subtractPercent(BigDecimal amount, BigDecimal percent) {
        return subtract(amount, percentOf(amount, percent));
    }

    public static List<BigDecimal> splitEvenly(BigDecimal total, int parts, int scale) {
        if (parts < 1 || isNegative(total)) {
            throw new IllegalArgumentException("Need at least one part and a total that is not negative.");
        }
        BigDecimal roundedTotal = roundMoney(total, scale);
        BigDecimal partCount = BigDecimal.valueOf(parts);
        BigDecimal share = roundedTotal.divide(partCount, scale, RoundingMode.DOWN);
        BigDecimal smallestUnit = BigDecimal.ONE.movePointLeft(scale);
        BigDecimal leftover = roundedTotal.subtract(share.multiply(partCount));
        int partsWithExtraUnit = leftover.divide(smallestUnit).intValueExact();

        List<BigDecimal> shares = new ArrayList<>();
        for (int index = 0; index < parts; index++) {
            shares.add(index < partsWithExtraUnit ? share.add(smallestUnit) : share);
        }
        return shares;
    }

    public static String formatMoney(BigDecimal amount) {
        return formatMoney(amount, MONEY_SCALE);
    }

    public static String formatMoney(BigDecimal amount, int scale) {
        String pattern = scale > 0 ? "#,##0." + "0".repeat(scale) : "#,##0";
        // DecimalFormat is not thread-safe, so a new one is made per call
        DecimalFormat format = new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.ROOT));
        return format.format(roundMoney(amount, scale));
    }

    public static String toPlainText(BigDecimal amount) {
        return valueOrZero(amount).stripTrailingZeros().toPlainString();
    }
}
