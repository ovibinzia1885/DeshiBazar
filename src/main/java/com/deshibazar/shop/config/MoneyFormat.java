package com.deshibazar.shop.config;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Used in the pages as @money.format(...). Decimals are shown only when there are any. */
@Component("money")
public class MoneyFormat {

    public String format(BigDecimal amount) {
        String pattern = amount.stripTrailingZeros().scale() > 0 ? "#,##0.00" : "#,##0";
        return "৳" + new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.ENGLISH)).format(amount);
    }
}
