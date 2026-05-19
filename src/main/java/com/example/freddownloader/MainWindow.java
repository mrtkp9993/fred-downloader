package com.example.freddownloader;

import com.formdev.flatlaf.extras.FlatSVGIcon;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.XYPlot;
import org.jfree.data.time.Day;
import org.jfree.data.time.TimeSeries;
import org.jfree.data.time.TimeSeriesCollection;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

public class MainWindow extends JFrame {
    private static final String[] UNITS = {"lin", "chg", "ch1", "pch", "pc1", "pca", "cch", "cca", "log"};
    private static final String[] FREQUENCIES = {"", "d", "w", "bw", "m", "q", "sa", "a", "wef", "weth", "wew", "wetu", "wem", "wesu", "wesa", "bwew", "bwem"};
    private static final String[] AGGREGATION_METHODS = {"avg", "sum", "eop"};
    private static final String[] SORT_ORDERS = {"asc", "desc"};

    private final FredClient fredClient;
    private final JTextField searchField = new JTextField(28);
    private final JButton searchButton = new JButton("Search");
    private final JButton loadButton = new JButton("Load Observations");
    private final JButton exportButton = new JButton("Export Excel");
    private final JComboBox<String> unitsCombo = new JComboBox<>(UNITS);
    private final JComboBox<String> frequencyCombo = new JComboBox<>(FREQUENCIES);
    private final JComboBox<String> aggregationCombo = new JComboBox<>(AGGREGATION_METHODS);
    private final JComboBox<String> sortCombo = new JComboBox<>(SORT_ORDERS);
    private final JLabel statusLabel = new JLabel("Ready");
    private final SeriesTableModel seriesTableModel = new SeriesTableModel();
    private final ObservationTableModel observationTableModel = new ObservationTableModel();
    private final JTable seriesTable = new JTable(seriesTableModel);
    private final JTable observationTable = new JTable(observationTableModel);
    private final TimeSeriesCollection chartDataset = new TimeSeriesCollection();
    private final ChartPanel chartPanel;
    private ObservationResult currentResult;

    public MainWindow(FredClient fredClient) {
        super("FRED Downloader");
        this.fredClient = fredClient;
        JFreeChart chart = ChartFactory.createTimeSeriesChart("No series loaded", "Date", "Value", chartDataset, false, true, false);
        XYPlot plot = chart.getXYPlot();
        plot.setDomainPannable(true);
        plot.setRangePannable(true);
        chartPanel = new ChartPanel(chart);
        chartPanel.setMouseWheelEnabled(true);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        loadWindowIcon().ifPresent(this::setIconImage);
        setSize(1160, 760);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));
        add(buildTopPanel(), BorderLayout.NORTH);
        add(buildMainPanel(), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
        wireActions();
        updateActionState(true);
    }

    private JPanel buildTopPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));

        JPanel controlsPanel = new JPanel(new BorderLayout(8, 8));
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.add(new JLabel("Search"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(loadButton);
        searchPanel.add(exportButton);

        JPanel filtersPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filtersPanel.add(new JLabel("Units"));
        filtersPanel.add(unitsCombo);
        filtersPanel.add(new JLabel("Frequency"));
        filtersPanel.add(frequencyCombo);
        filtersPanel.add(new JLabel("Aggregation"));
        filtersPanel.add(aggregationCombo);
        filtersPanel.add(new JLabel("Sort"));
        filtersPanel.add(sortCombo);

        controlsPanel.add(searchPanel, BorderLayout.NORTH);
        controlsPanel.add(filtersPanel, BorderLayout.SOUTH);

        panel.add(controlsPanel, BorderLayout.CENTER);
        return panel;
    }

    private JSplitPane buildMainPanel() {
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBorder(BorderFactory.createTitledBorder("Series"));
        seriesTable.setAutoCreateRowSorter(true);
        seriesTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        leftPanel.add(new JScrollPane(seriesTable), BorderLayout.CENTER);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Chart", chartPanel);
        tabs.addTab("Data", new JScrollPane(observationTable));

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, tabs);
        splitPane.setResizeWeight(0.42);
        splitPane.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        return splitPane;
    }

    private void wireActions() {
        searchButton.addActionListener(this::search);
        searchField.addActionListener(this::search);
        loadButton.addActionListener(this::loadObservations);
        exportButton.addActionListener(this::exportExcel);
        frequencyCombo.addActionListener(event -> aggregationCombo.setEnabled(!selected(frequencyCombo).isBlank()));
        aggregationCombo.setEnabled(false);
    }

    private void search(ActionEvent event) {
        String query = searchField.getText().trim();
        if (query.isBlank()) {
            showError("Enter search text.");
            return;
        }
        setBusy("Searching FRED...");
        new SwingWorker<List<FredSeries>, Void>() {
            @Override
            protected List<FredSeries> doInBackground() throws Exception {
                return fredClient.searchSeries(query);
            }

            @Override
            protected void done() {
                try {
                    List<FredSeries> series = get();
                    seriesTableModel.setSeries(series);
                    statusLabel.setText("Found " + series.size() + " series.");
                } catch (Exception exception) {
                    showError(rootMessage(exception));
                } finally {
                    updateActionState(true);
                }
            }
        }.execute();
    }

    private void loadObservations(ActionEvent event) {
        FredSeries series = selectedSeries();
        if (series == null) {
            showError("Select a series first.");
            return;
        }

        ObservationRequest request = new ObservationRequest(
                series.id(),
                selected(unitsCombo),
                selected(frequencyCombo),
                selected(aggregationCombo),
                selected(sortCombo)
        );
        setBusy("Loading observations for " + series.id() + "...");
        new SwingWorker<ObservationResult, Void>() {
            @Override
            protected ObservationResult doInBackground() throws Exception {
                return fredClient.getObservations(request);
            }

            @Override
            protected void done() {
                try {
                    currentResult = get();
                    observationTableModel.setObservations(currentResult.observations());
                    updateChart(currentResult);
                    statusLabel.setText("Loaded " + currentResult.observations().size() + " observations for " + currentResult.series().id() + ".");
                } catch (Exception exception) {
                    showError(rootMessage(exception));
                } finally {
                    updateActionState(true);
                }
            }
        }.execute();
    }

    private void exportExcel(ActionEvent event) {
        if (currentResult == null) {
            showError("Load observations before exporting.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(currentResult.series().id() + ".xlsx"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            ExcelExporter.export(currentResult, chooser.getSelectedFile().toPath());
            statusLabel.setText("Exported " + chooser.getSelectedFile().getName() + ".");
        } catch (Exception exception) {
            showError(rootMessage(exception));
        }
    }

    private void updateChart(ObservationResult result) {
        TimeSeries timeSeries = new TimeSeries(result.series().id());
        for (FredObservation observation : result.observations()) {
            if (observation.numericValue().isPresent()) {
                timeSeries.addOrUpdate(
                        new Day(observation.date().getDayOfMonth(), observation.date().getMonthValue(), observation.date().getYear()),
                        observation.numericValue().getAsDouble()
                );
            }
        }
        chartDataset.removeAllSeries();
        chartDataset.addSeries(timeSeries);
        chartPanel.getChart().setTitle(result.series().id() + " - " + result.series().title());
    }

    private FredSeries selectedSeries() {
        int viewRow = seriesTable.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        return seriesTableModel.get(seriesTable.convertRowIndexToModel(viewRow));
    }

    private void setBusy(String message) {
        updateActionState(false);
        statusLabel.setText(message);
    }

    private void updateActionState(boolean enabled) {
        searchButton.setEnabled(enabled);
        loadButton.setEnabled(enabled);
        exportButton.setEnabled(enabled && currentResult != null);
    }

    private void showError(String message) {
        statusLabel.setText(message);
        JOptionPane.showMessageDialog(this, message, "FRED Downloader", JOptionPane.ERROR_MESSAGE);
    }

    private static String selected(JComboBox<String> comboBox) {
        Object selectedItem = comboBox.getSelectedItem();
        return selectedItem == null ? "" : selectedItem.toString();
    }

    private static String rootMessage(Exception exception) {
        Throwable throwable = exception;
        while (throwable.getCause() != null) {
            throwable = throwable.getCause();
        }
        return throwable.getMessage();
    }

    private static java.util.Optional<Image> loadWindowIcon() {
        URL iconUrl = MainWindow.class.getResource("/logos/favicon.png");
        if (iconUrl == null) {
            return java.util.Optional.empty();
        }
        try {
            return java.util.Optional.ofNullable(ImageIO.read(iconUrl));
        } catch (IOException exception) {
            return java.util.Optional.empty();
        }
    }

    private static final class SeriesTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "Title", "Frequency", "Units", "Seasonal Adj.", "Start", "End", "Popularity"};
        private List<FredSeries> series = new ArrayList<>();

        void setSeries(List<FredSeries> series) {
            this.series = List.copyOf(series);
            fireTableDataChanged();
        }

        FredSeries get(int row) {
            return series.get(row);
        }

        @Override
        public int getRowCount() {
            return series.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            FredSeries item = series.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> item.id();
                case 1 -> item.title();
                case 2 -> item.frequency();
                case 3 -> item.units();
                case 4 -> item.seasonalAdjustment();
                case 5 -> item.observationStart();
                case 6 -> item.observationEnd();
                case 7 -> item.popularity();
                default -> "";
            };
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 7 ? Integer.class : String.class;
        }
    }

    private static final class ObservationTableModel extends AbstractTableModel {
        private final String[] columns = {"Date", "Value"};
        private List<FredObservation> observations = new ArrayList<>();

        void setObservations(List<FredObservation> observations) {
            this.observations = List.copyOf(observations);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return observations.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            FredObservation observation = observations.get(rowIndex);
            return columnIndex == 0 ? observation.date() : observation.rawValue();
        }
    }
}
