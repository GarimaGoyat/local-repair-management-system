package com.localrepair.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MoneyFormatter {

    private MoneyFormatter() {
    }

    public static String format(BigDecimal amount) {
        BigDecimal safe = amount == null ? BigDecimal.ZERO : amount;
        return "Rs. " + safe.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public static String plain(BigDecimal amount) {
        BigDecimal safe = amount == null ? BigDecimal.ZERO : amount;
        return safe.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
