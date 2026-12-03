package rba.ui.panels;

import rba.audit.AuditLogger;
import rba.model.AuditEvent;
import rba.model.EventType;
import rba.model.LogLevel;
import rba.service.SecuritySystem;
import rba.ui.Theme;
import rba.ui.components.Icons;
import rba.ui.components.ModernButton;
import rba.ui.components.RoundedPanel;
import rba.ui.components.Toast;
import rba.ui.components.UI;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Visor del registro de auditoría con filtros, exportación y vista del archivo de log. */
public class AuditPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private final AuditModel model = new AuditModel();
    private final JTable table = new JTable(model);
    private final TableRowSorter<AuditModel> sorter = new TableRowSorter<>(model);
    private final JTextField search = UI.textField(18);
    private final JComboBox<String> levelFilter;
    private final JComboBox<String> typeFilter;
    private final JCheckBox autoscroll = new JCheckBox("Auto-scroll", true);
    private final JTextArea raw = UI.monoArea(8);
    private final JLabel count = UI.muted("");

    public AuditPanel(SecuritySystem sys) {
        super(new BorderLayout());
        setOpaque(false);

        String[] levels = {"Todos los niveles", "INFO", "WARN", "ALERT", "CRITICAL", "WARN o superior"};
        levelFilter = UI.combo(levels);
        List<String> types = new ArrayList<>();
        types.add("Todos los eventos");
        for (EventType t : EventType.values()) types.add(t.name());
        typeFilter = UI.combo(types.toArray(new String[0]));

        ModernButton openLog = new ModernButton("Abrir log", Icons.Type.LIST, ModernButton.Style.SECONDARY);
        ModernButton openDir = new ModernButton("Carpeta", Icons.Type.FOLDER, ModernButton.Style.SECONDARY);
        ModernButton export = new ModernButton("Exportar CSV", Icons.Type.DOWNLOAD, ModernButton.Style.PRIMARY);
        openLog.addActionListener(e -> open(AuditLogger.getInstance().getCurrentLogFile()));
        openDir.addActionListener(e -> open(AuditLogger.getInstance().getLogDirectory()));
        export.addActionListener(e -> exportCsv());

        JPanel content = UI.transparent(new BorderLayout(0, 16));
        content.setBorder(UI.pad(20, 26, 20, 26));
        content.add(UI.pageHeader("Auditoría de seguridad",
                "Cada evento se escribe con marca de tiempo LocalDateTime en " + AuditLogger.getInstance().getCurrentLogFile().getFileName(),
                openLog, openDir, export), BorderLayout.NORTH);

        // filtros
        JPanel filters = UI.transparent(new FlowLayout(FlowLayout.LEFT, 10, 0));
        JLabel si = new JLabel(Icons.of(Icons.Type.SEARCH, 16, Theme.TEXT_DIM));
        filters.add(si);
        search.setPreferredSize(new Dimension(240, 38));
        search.setToolTipText("Busca en usuario, IP o detalle");
        filters.add(search);
        levelFilter.setPreferredSize(new Dimension(180, 38));
        typeFilter.setPreferredSize(new Dimension(210, 38));
        filters.add(levelFilter);
        filters.add(typeFilter);
        autoscroll.setOpaque(false);
        autoscroll.setForeground(Theme.TEXT_DIM);
        filters.add(autoscroll);
        filters.add(count);

        UI.styleTable(table);
        table.setRowSorter(sorter);
        table.getColumnModel().getColumn(2).setCellRenderer(new UI.PillRenderer(v -> Theme.logColor(LogLevel.valueOf(String.valueOf(v)))));
        UI.CellRenderer mono = new UI.CellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, s, f, r, c);
                setFont(Theme.mono(11.5f));
                if (!s) setForeground(c == 1 ? Theme.TEXT_DIM : Theme.CYAN);
                return this;
            }
        };
        table.getColumnModel().getColumn(1).setCellRenderer(mono);
        table.getColumnModel().getColumn(5).setCellRenderer(mono);
        int[] w = {50, 175, 95, 175, 90, 115, 520};
        for (int i = 0; i < w.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        table.getSelectionModel().addListSelectionListener(e -> {
            int r = table.getSelectedRow();
            if (r >= 0) {
                AuditEvent ev = model.events.get(table.convertRowIndexToModel(r));
                table.setToolTipText("<html><div style='width:420px'>" + ev.details() + "</div></html>");
            }
        });

        JPanel tablePart = UI.transparent(new BorderLayout(0, 12));
        tablePart.add(filters, BorderLayout.NORTH);
        tablePart.add(UI.tableCard(table), BorderLayout.CENTER);
        RoundedPanel tableCard = UI.card("Eventos registrados", null, tablePart);

        raw.setRows(8);
        raw.setLineWrap(false);
        raw.setForeground(new java.awt.Color(0xA5F3FC));
        JComponent rawScroll = UI.scroll(raw);
        RoundedPanel rawWrap = new RoundedPanel(new BorderLayout());
        rawWrap.setBackground(new java.awt.Color(0x070C16));
        rawWrap.radius(12);
        rawWrap.setBorder(UI.pad(4, 4, 4, 4));
        raw.setOpaque(false);
        rawWrap.add(rawScroll);
        RoundedPanel rawCard = UI.card("Vista del archivo de log", "Formato exacto de las líneas escritas en disco", rawWrap);
        rawCard.setPreferredSize(new Dimension(800, 230));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableCard, rawCard);
        split.setResizeWeight(0.72);
        split.setDividerSize(12);
        split.setOpaque(false);
        split.setBorder(null);
        split.setContinuousLayout(true);
        split.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
            @Override
            public javax.swing.plaf.basic.BasicSplitPaneDivider createDefaultDivider() {
                return new javax.swing.plaf.basic.BasicSplitPaneDivider(this) {
                    @Override public void paint(java.awt.Graphics g) {
                        g.setColor(Theme.BORDER_LIGHT);
                        g.fillRoundRect(getWidth() / 2 - 20, getHeight() / 2 - 2, 40, 4, 4, 4);
                    }
                };
            }
        });
        split.setBorder(null);
        content.add(split, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        DocumentListener dl = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilter(); }
            public void removeUpdate(DocumentEvent e) { applyFilter(); }
            public void changedUpdate(DocumentEvent e) { }
        };
        search.getDocument().addDocumentListener(dl);
        levelFilter.addActionListener(e -> applyFilter());
        typeFilter.addActionListener(e -> applyFilter());

        for (AuditEvent e : AuditLogger.getInstance().getEvents()) model.add(e);
        rebuildRaw();
        AuditLogger.getInstance().addListener(ev -> SwingUtilities.invokeLater(() -> {
            model.add(ev);
            appendRaw(ev);
            updateCount();
            if (autoscroll.isSelected() && table.getRowCount() > 0) {
                table.scrollRectToVisible(table.getCellRect(table.getRowCount() - 1, 0, true));
            }
        }));
        updateCount();
    }

    private void applyFilter() {
        String text = search.getText().trim().toLowerCase(Locale.ROOT);
        int lv = levelFilter.getSelectedIndex();
        String type = typeFilter.getSelectedIndex() == 0 ? null : String.valueOf(typeFilter.getSelectedItem());
        sorter.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends AuditModel, ? extends Integer> entry) {
                AuditEvent e = model.events.get(entry.getIdentifier());
                if (lv >= 1 && lv <= 4 && e.level().ordinal() != lv - 1) return false;
                if (lv == 5 && e.level() == LogLevel.INFO) return false;
                if (type != null && !e.type().name().equals(type)) return false;
                if (!text.isEmpty()) {
                    String hay = (e.username() + " " + e.ip() + " " + e.details() + " " + e.type()).toLowerCase(Locale.ROOT);
                    return hay.contains(text);
                }
                return true;
            }
        });
        updateCount();
    }

    private void updateCount() {
        count.setText("  " + table.getRowCount() + " de " + model.getRowCount() + " eventos");
    }

    private void rebuildRaw() {
        StringBuilder sb = new StringBuilder();
        List<AuditEvent> evs = AuditLogger.getInstance().getEvents();
        for (int i = Math.max(0, evs.size() - 300); i < evs.size(); i++) sb.append(AuditLogger.format(evs.get(i))).append('\n');
        raw.setText(sb.toString());
        raw.setCaretPosition(raw.getDocument().getLength());
    }

    private void appendRaw(AuditEvent e) {
        raw.append(AuditLogger.format(e) + "\n");
        if (raw.getLineCount() > 600) {
            try {
                raw.replaceRange("", 0, raw.getLineEndOffset(200));
            } catch (Exception ignored) {
            }
        }
        if (autoscroll.isSelected()) raw.setCaretPosition(raw.getDocument().getLength());
    }

    private void open(Path p) {
        try {
            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(p.toFile());
            else throw new UnsupportedOperationException();
        } catch (Exception ex) {
            Toast.show(this, "No se pudo abrir", p.toString(), Theme.DANGER, Icons.Type.CROSS, 4000);
        }
    }

    private void exportCsv() {
        JFileChooser fc = new JFileChooser(new File("."));
        fc.setSelectedFile(new File("auditoria-rba.csv"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                AuditLogger.getInstance().exportCsv(fc.getSelectedFile().toPath());
                Toast.show(this, "CSV exportado", fc.getSelectedFile().getAbsolutePath(), Theme.SUCCESS, Icons.Type.DOWNLOAD, 3500);
            } catch (Exception ex) {
                Toast.show(this, "Error al exportar", ex.getMessage(), Theme.DANGER, Icons.Type.CROSS, 4000);
            }
        }
    }

    @Override
    public void refresh() { updateCount(); }

    private static class AuditModel extends AbstractTableModel {
        private final String[] cols = {"#", "Timestamp", "Nivel", "Evento", "Usuario", "IP", "Detalle"};
        private final List<AuditEvent> events = new ArrayList<>();

        void add(AuditEvent e) {
            events.add(e);
            if (events.size() > 5000) {
                events.remove(0);
                fireTableRowsDeleted(0, 0);
            }
            fireTableRowsInserted(events.size() - 1, events.size() - 1);
        }

        @Override public int getRowCount() { return events.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }
        @Override public Class<?> getColumnClass(int c) { return c == 0 ? Long.class : String.class; }

        @Override
        public Object getValueAt(int r, int c) {
            AuditEvent e = events.get(r);
            return switch (c) {
                case 0 -> e.sequence();
                case 1 -> e.timestamp().format(TS);
                case 2 -> e.level().name();
                case 3 -> e.type().name();
                case 4 -> e.username();
                case 5 -> e.ip();
                default -> e.details();
            };
        }
    }
}
