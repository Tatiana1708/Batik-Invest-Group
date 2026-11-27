package cm.renova.gestion.service;

import cm.renova.gestion.common.Money;
import cm.renova.gestion.domain.DocumentLine;

import java.math.BigDecimal;
import java.util.List;

/**
 * 7.2 : montant ligne = quantite x prix unitaire apres remise de ligne ;
 * total document = sous-total apres remise globale + taxes arrondies a 2 decimales.
 * La remise globale est repartie au prorata avant calcul de la taxe.
 */
public final class DocumentCalculator {

    private DocumentCalculator() {
    }

    public record Totals(BigDecimal subtotal, BigDecimal discountAmount, BigDecimal taxTotal,
                         BigDecimal total) {
    }

    public static Totals calculate(List<DocumentLine> lines, BigDecimal globalDiscountRate) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal taxBeforeDiscount = BigDecimal.ZERO;
        for (DocumentLine line : lines) {
            subtotal = subtotal.add(line.netAmount());
            taxBeforeDiscount = taxBeforeDiscount.add(line.taxAmount());
        }
        subtotal = Money.round(subtotal);
        BigDecimal rate = Money.nz(globalDiscountRate);
        BigDecimal discountAmount = Money.percentage(subtotal, rate);
        BigDecimal taxableBase = Money.round(subtotal.subtract(discountAmount));
        BigDecimal taxTotal = Money.percentage(taxBeforeDiscount, BigDecimal.valueOf(100).subtract(rate));
        BigDecimal total = Money.round(taxableBase.add(taxTotal));
        return new Totals(subtotal, discountAmount, taxTotal, total);
    }
}
