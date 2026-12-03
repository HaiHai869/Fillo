package com.example.fillo.data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Money is stored as a whole number of agorot (1 ILS = 100 agorot) to avoid
 * floating point rounding errors.
 */
public final class Money {

    public static final String SHEKEL = "₪";

    private Money() {
    }

    /** Formats an absolute amount, e.g. 124050 -> "₪1,240.5". */
    public static String format(long agorot) {
        DecimalFormat df = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.US));
        return SHEKEL + df.format(BigDecimal.valueOf(Math.abs(agorot), 2));
    }

    /** Value for an edit field, without symbol or grouping, e.g. 124050 -> "1240.5". */
    public static String plain(long agorot) {
        return BigDecimal.valueOf(agorot, 2).stripTrailingZeros().toPlainString();
    }

    /**
     * Parses user input like "45", "45.5", "45,5" or "1,240.50".
     *
     * @return the amount in agorot, or -1 when the text is not a valid amount.
     */
    public static long parse(String text) {
        if (text == null) return -1;
        String s = text.trim().replace(" ", "").replace(SHEKEL, "");
        if (s.isEmpty()) return -1;
        if (s.contains(".") && s.contains(",")) {
            s = s.replace(",", "");
        } else if (s.contains(",")) {
            int idx = s.lastIndexOf(',');
            // "1,240" is grouping, "12,5" is a decimal comma
            s = (s.length() - idx - 1 == 3) ? s.replace(",", "") : s.replace(',', '.');
        }
        try {
            BigDecimal value = new BigDecimal(s);
            if (value.signum() < 0) return -1;
            return value.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            return -1;
        }
    }
}
