package com.sportbooking.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Small helpers for writing values into JSP pages safely. */
public class HtmlUtil {

    private HtmlUtil() {}

    /** Escape text before printing it into HTML, so user input cannot inject tags. */
    public static String esc(Object value) {
        if (value == null) {
            return "";
        }
        return value.toString()
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    /** 26 -> "26.00" */
    public static String money(BigDecimal amount) {
        return amount == null ? "0.00" : amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
