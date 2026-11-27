package cm.renova.gestion.service;

import cm.renova.gestion.domain.CommercialDocument;
import cm.renova.gestion.domain.CompanySettings;
import cm.renova.gestion.domain.DocumentLine;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;

/** DOC-08 : modele PDF coherent avec les totaux calcules par le serveur. */
@Service
@RequiredArgsConstructor
public class PdfService {

    private static final Font COMPANY = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15);
    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13);
    private static final Font BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);
    private static final Font NORMAL = FontFactory.getFont(FontFactory.HELVETICA, 9);
    private static final Font SMALL = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.DARK_GRAY);

    private final SettingsService settingsService;
    private final DocumentService documentService;

    /** Charge le document et ses relations dans la transaction avant de rendre le PDF. */
    @Transactional(readOnly = true)
    public byte[] documentById(Long id) {
        CommercialDocument document = documentService.requireDocument(id);
        document.getLines().size();
        if (document.getParty() != null) {
            document.getParty().getName();
        }
        return document(document);
    }

    public byte[] document(CommercialDocument document) {
        CompanySettings settings = settingsService.current();
        Document pdf = new Document(PageSize.A4, 40, 40, 40, 50);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfWriter.getInstance(pdf, out);
            pdf.open();

            Paragraph company = new Paragraph(settings.getCompanyName(), COMPANY);
            pdf.add(company);
            if (settings.getAddress() != null) {
                pdf.add(new Paragraph(settings.getAddress(), SMALL));
            }
            String contact = buildContact(settings);
            if (!contact.isBlank()) {
                pdf.add(new Paragraph(contact, SMALL));
            }
            if (settings.getTaxId() != null) {
                pdf.add(new Paragraph("Identifiant fiscal : " + settings.getTaxId(), SMALL));
            }
            pdf.add(new Paragraph(" "));

            pdf.add(new Paragraph(label(document), TITLE));
            pdf.add(new Paragraph("Numero : " + (document.getNumber() == null ? "brouillon" : document.getNumber()),
                    NORMAL));
            pdf.add(new Paragraph("Date : " + document.getIssueDate(), NORMAL));
            if (document.getDueDate() != null) {
                pdf.add(new Paragraph("Echeance : " + document.getDueDate(), NORMAL));
            }
            if (document.getValidUntil() != null) {
                pdf.add(new Paragraph("Validite : " + document.getValidUntil(), NORMAL));
            }
            if (document.getParty() != null) {
                pdf.add(new Paragraph(" "));
                pdf.add(new Paragraph(document.getType().name().startsWith("BON") ? "Fournisseur" : "Client", BOLD));
                pdf.add(new Paragraph(document.getParty().getName(), NORMAL));
                if (document.getParty().getAddress() != null) {
                    pdf.add(new Paragraph(document.getParty().getAddress(), SMALL));
                }
                String partyContact = (document.getParty().getPhone() == null ? "" : document.getParty().getPhone())
                        + (document.getParty().getEmail() == null ? "" : " / " + document.getParty().getEmail());
                if (!partyContact.isBlank()) {
                    pdf.add(new Paragraph(partyContact, SMALL));
                }
            }
            pdf.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(new float[]{4.2f, 1.3f, 1.9f, 1.2f, 1.2f, 2f});
            table.setWidthPercentage(100);
            addHeader(table, "Designation");
            addHeader(table, "Qte");
            addHeader(table, "P.U.");
            addHeader(table, "Remise");
            addHeader(table, "TVA");
            addHeader(table, "Total HT");
            for (DocumentLine line : document.getLines()) {
                addCell(table, line.getDesignation(), Element.ALIGN_LEFT);
                addCell(table, quantity(line.getQuantity()), Element.ALIGN_RIGHT);
                addCell(table, amount(line.getUnitPrice(), settings.getCurrency()), Element.ALIGN_RIGHT);
                addCell(table, percent(line.getDiscountRate()), Element.ALIGN_RIGHT);
                addCell(table, percent(line.getVatRate()), Element.ALIGN_RIGHT);
                addCell(table, amount(line.netAmount(), settings.getCurrency()), Element.ALIGN_RIGHT);
            }
            pdf.add(table);
            pdf.add(new Paragraph(" "));

            PdfPTable totals = new PdfPTable(new float[]{3f, 1.6f});
            totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totals.setWidthPercentage(45);
            addTotal(totals, "Sous-total HT", amount(document.getSubtotal(), settings.getCurrency()), false);
            if (document.getDiscountAmount().signum() > 0) {
                addTotal(totals, "Remise", "- " + amount(document.getDiscountAmount(), settings.getCurrency()), false);
            }
            if (settings.isVatEnabled() && document.getTaxTotal().signum() > 0) {
                addTotal(totals, "TVA", amount(document.getTaxTotal(), settings.getCurrency()), false);
            }
            addTotal(totals, "Total", amount(document.getTotal(), settings.getCurrency()), true);
            pdf.add(totals);

            if (document.getNotes() != null && !document.getNotes().isBlank()) {
                pdf.add(new Paragraph(" "));
                pdf.add(new Paragraph("Observations : " + document.getNotes(), NORMAL));
            }
            if (settings.getBankDetails() != null && !settings.getBankDetails().isBlank()) {
                pdf.add(new Paragraph(" "));
                pdf.add(new Paragraph("Coordonnees bancaires : " + settings.getBankDetails(), SMALL));
            }
            if (settings.getInvoiceFooter() != null && !settings.getInvoiceFooter().isBlank()) {
                pdf.add(new Paragraph(settings.getInvoiceFooter(), SMALL));
            }
            pdf.close();
            return out.toByteArray();
        } catch (DocumentException | IOException ex) {
            throw new IllegalStateException("Generation PDF impossible", ex);
        }
    }

    private void addHeader(PdfPTable table, String label) {
        PdfPCell cell = new PdfPCell(new Phrase(label, BOLD));
        cell.setBackgroundColor(new Color(235, 238, 242));
        cell.setPadding(5);
        table.addCell(cell);
    }

    private void addCell(PdfPTable table, String text, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "" : text, NORMAL));
        cell.setHorizontalAlignment(alignment);
        cell.setPadding(4);
        table.addCell(cell);
    }

    private void addTotal(PdfPTable table, String label, String value, boolean strong) {
        Font font = strong ? BOLD : NORMAL;
        PdfPCell labelCell = new PdfPCell(new Phrase(label, font));
        labelCell.setBorder(strong ? com.lowagie.text.Rectangle.TOP : com.lowagie.text.Rectangle.NO_BORDER);
        labelCell.setPadding(4);
        PdfPCell valueCell = new PdfPCell(new Phrase(value, font));
        valueCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        valueCell.setBorder(strong ? com.lowagie.text.Rectangle.TOP : com.lowagie.text.Rectangle.NO_BORDER);
        valueCell.setPadding(4);
        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    private String label(CommercialDocument document) {
        return switch (document.getType()) {
            case DEVIS -> "DEVIS";
            case FACTURE -> "FACTURE";
            case RECU -> "RECU DE PAIEMENT";
            case BON_COMMANDE -> "BON DE COMMANDE";
        };
    }

    private String buildContact(CompanySettings settings) {
        StringBuilder builder = new StringBuilder();
        if (settings.getPhone() != null) {
            builder.append("Tel : ").append(settings.getPhone());
        }
        if (settings.getEmail() != null) {
            if (builder.length() > 0) {
                builder.append(" / ");
            }
            builder.append(settings.getEmail());
        }
        return builder.toString();
    }

    private String quantity(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    private String amount(BigDecimal value, String currency) {
        BigDecimal safe = value == null ? BigDecimal.ZERO : value;
        java.text.DecimalFormat format = new java.text.DecimalFormat("#,##0.00");
        return format.format(safe) + " " + currency;
    }

    private String percent(BigDecimal value) {
        return value == null || value.signum() == 0 ? "-" : value.stripTrailingZeros().toPlainString() + " %";
    }
}
