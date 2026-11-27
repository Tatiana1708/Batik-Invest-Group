package cm.batikinvest.group.common;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class MoneyFormatter {

    private static final DecimalFormat FORMAT;

    static {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.FRANCE);
        symbols.setGroupingSeparator(' ');
        FORMAT = new DecimalFormat("#,##0", symbols);
    }

    private MoneyFormatter() {
    }

    public static String label(BigDecimal amount, String currency) {
        if (amount == null) {
            return null;
        }
        return FORMAT.format(amount) + " " + (currency == null ? "XAF" : currency);
    }
}
