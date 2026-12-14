package pe.edu.uni.pixelopina.servicio;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import pe.edu.uni.pixelopina.modelo.JuegoResumen;
import pe.edu.uni.pixelopina.modelo.Resena;

import java.awt.Color;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Exporta el ranking de juegos a PDF (OpenPDF) y las reseñas a CSV (abre en Excel). */
public class ReporteServicio {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color MORADO = new Color(124, 58, 237);

    public void exportarRankingPdf(Path destino, List<JuegoResumen> ranking, EstadisticaServicio.Indicadores ind) throws IOException {
        Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
        try (FileOutputStream out = new FileOutputStream(destino.toFile())) {
            PdfWriter.getInstance(doc, out);
            doc.open();
            Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, MORADO);
            Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10);
            Font negrita = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
            doc.add(new Paragraph("PixelOpina - Ranking de videojuegos", titulo));
            doc.add(new Paragraph("Generado el " + LocalDateTime.now().format(FMT), normal));
            doc.add(new Paragraph(String.format(Locale.US,
                    "Juegos: %d   Reseñas: %d   Usuarios: %d   Promedio global: %.2f   Reseñas positivas: %.0f%%",
                    ind.juegos(), ind.resenas(), ind.usuarios(), ind.promedioGlobal(), ind.porcentajePositivas()), normal));
            doc.add(Chunk.NEWLINE);

            PdfPTable tabla = new PdfPTable(new float[]{0.6f, 3.2f, 2.2f, 1.1f, 1.1f, 1.3f});
            tabla.setWidthPercentage(100);
            for (String h : new String[]{"#", "Juego", "Géneros", "Promedio", "Reseñas", "Puntaje"}) {
                PdfPCell c = new PdfPCell(new Phrase(h, negrita));
                c.setBackgroundColor(MORADO);
                c.setPadding(5);
                tabla.addCell(c);
            }
            int i = 1;
            for (JuegoResumen r : ranking) {
                Color fondo = i % 2 == 0 ? new Color(245, 243, 255) : Color.WHITE;
                celda(tabla, String.valueOf(i++), normal, fondo);
                celda(tabla, r.juego().titulo(), normal, fondo);
                celda(tabla, r.juego().generosTexto(), normal, fondo);
                celda(tabla, String.format(Locale.US, "%.2f", r.promedio()), normal, fondo);
                celda(tabla, String.valueOf(r.totalResenas()), normal, fondo);
                celda(tabla, String.format(Locale.US, "%.2f", r.puntajePonderado()), normal, fondo);
            }
            doc.add(tabla);
            doc.add(Chunk.NEWLINE);
            doc.add(new Paragraph("El puntaje usa la fórmula bayesiana WR = v/(v+m)·R + m/(v+m)·C "
                    + "para no favorecer a juegos con muy pocas reseñas.", FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8)));
        } catch (DocumentException e) {
            throw new IOException("No se pudo generar el PDF", e);
        } finally {
            if (doc.isOpen()) doc.close();
        }
    }

    private static void celda(PdfPTable t, String texto, Font f, Color fondo) {
        PdfPCell c = new PdfPCell(new Phrase(texto, f));
        c.setBackgroundColor(fondo);
        c.setPadding(4);
        t.addCell(c);
    }

    public void exportarResenasCsv(Path destino, List<Resena> resenas) throws IOException {
        try (Writer w = Files.newBufferedWriter(destino, StandardCharsets.UTF_8)) {
            w.write('\uFEFF'); // BOM para que Excel reconozca UTF-8
            w.write("id;juego;usuario;estrellas;titulo;texto;sentimiento;incoherente;fecha\n");
            for (Resena r : resenas) {
                w.write(String.join(";", String.valueOf(r.id()), csv(r.tituloJuego()), csv(r.nombreUsuario()),
                        String.valueOf(r.calificacion()), csv(r.titulo()), csv(r.texto()),
                        r.sentimiento() == null ? "" : r.sentimiento().getEtiqueta(),
                        r.esIncoherente() ? "SI" : "NO", r.fecha() == null ? "" : r.fecha().format(FMT)));
                w.write('\n');
            }
        }
    }

    private static String csv(String v) {
        return v == null ? "" : "\"" + v.replace("\"", "\"\"").replace('\n', ' ') + "\"";
    }
}
