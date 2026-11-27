package cm.renova.gestion.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Regles de calcul monetaire (cf. 7.2 du cahier des charges) :
 * arrondi commercial a 2 decimales, HALF_UP, applique a chaque etape.
 */
public final class Money {

    public static final int SCALE = 2;

    private Money() {
    }

    public static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public static BigDecimal round(BigDecimal value) {
        return nz(value).setScale(SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal percentage(BigDecimal base, BigDecimal rate) {
        return round(nz(base).multiply(nz(rate)).divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
    }

    public static BigDecimal multiply(BigDecimal left, BigDecimal right) {
        return round(nz(left).multiply(nz(right)));
    }

    public static BigDecimal positive(BigDecimal value, String field) {
        if (value == null || value.signum() <= 0) {
            throw ApiException.badRequest("Le champ " + field + " doit etre strictement positif.");
        }
        return round(value);
    }

    public static BigDecimal zeroIfNegative(BigDecimal value) {
        return nz(value).signum() < 0 ? BigDecimal.ZERO : round(value);
    }
}
