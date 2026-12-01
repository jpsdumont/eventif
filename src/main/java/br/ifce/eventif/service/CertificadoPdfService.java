package br.ifce.eventif.service;

import br.ifce.eventif.dto.CertificadoView;
import br.ifce.eventif.model.Inscricao;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Service;

/** EX03: gera o certificado em PDF a partir do mesmo CertificadoView da página HTML. */
@Service
public class CertificadoPdfService {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Color VERDE = new Color(25, 135, 84);

    public byte[] gerar(CertificadoView cert) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4.rotate(), 50, 50, 50, 50);
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            doc.open();

            // moldura
            var cb = writer.getDirectContent();
            cb.setColorStroke(VERDE);
            cb.setLineWidth(4);
            cb.rectangle(25, 25, doc.getPageSize().getWidth() - 50, doc.getPageSize().getHeight() - 50);
            cb.stroke();

            doc.add(centro("INSTITUTO FEDERAL DO CEARÁ", FontFactory.getFont(FontFactory.HELVETICA, 12, Color.GRAY), 4));
            doc.add(centro("CERTIFICADO", FontFactory.getFont(FontFactory.TIMES_BOLD, 40, VERDE), 20));
            doc.add(centro("Certificamos que", FontFactory.getFont(FontFactory.HELVETICA, 14), 6));
            doc.add(centro(cert.getParticipante(), FontFactory.getFont(FontFactory.TIMES_BOLDITALIC, 28), 14));

            var ev = cert.getEvento();
            Paragraph texto = new Paragraph(
                    "participou do evento " + ev.getTitulo() + ", realizado de " + ev.getDataInicio().format(DATA)
                            + " a " + ev.getDataFim().format(DATA) + " em " + ev.getLocal()
                            + ", com carga horária total de " + cert.getTotalHoras() + " horas.",
                    FontFactory.getFont(FontFactory.HELVETICA, 14));
            texto.setAlignment(Element.ALIGN_CENTER);
            texto.setSpacingAfter(16);
            doc.add(texto);

            PdfPTable tabela = new PdfPTable(new float[] {6, 2, 2});
            tabela.setWidthPercentage(80);
            cabecalho(tabela, "Atividade com presença", "Tipo", "Carga horária");
            for (Inscricao i : cert.getAtividadesComPresenca()) {
                tabela.addCell(celula(i.getAtividade().getTitulo(), false));
                tabela.addCell(celula(i.getAtividade().getTipo().getRotulo(), false));
                tabela.addCell(celula(i.getAtividade().getCargaHoraria() + " h", true));
            }
            doc.add(tabela);

            Paragraph org = new Paragraph("Organizador: " + ev.getOrganizador().getNome(),
                    FontFactory.getFont(FontFactory.HELVETICA, 11, Color.GRAY));
            org.setAlignment(Element.ALIGN_CENTER);
            org.setSpacingBefore(18);
            doc.add(org);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar o PDF do certificado", e);
        }
    }

    private Paragraph centro(String texto, Font fonte, float depois) {
        Paragraph p = new Paragraph(texto, fonte);
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingAfter(depois);
        return p;
    }

    private void cabecalho(PdfPTable t, String... titulos) {
        for (String titulo : titulos) {
            PdfPCell c = new PdfPCell(new Phrase(titulo, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE)));
            c.setBackgroundColor(VERDE);
            c.setPadding(5);
            t.addCell(c);
        }
    }

    private PdfPCell celula(String texto, boolean direita) {
        PdfPCell c = new PdfPCell(new Phrase(texto, FontFactory.getFont(FontFactory.HELVETICA, 11)));
        c.setPadding(5);
        if (direita) {
            c.setHorizontalAlignment(Element.ALIGN_RIGHT);
        }
        return c;
    }
}
