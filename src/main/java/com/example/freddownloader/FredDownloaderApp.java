package com.example.freddownloader;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.nio.file.Path;

public final class FredDownloaderApp {
    private FredDownloaderApp() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                FlatLightLaf.setup();
                AppConfig config = AppConfig.load(Path.of("config", "fred.properties"));
                MainWindow window = new MainWindow(new FredClient(config.apiKey()));
                window.setVisible(true);
            } catch (Exception exception) {
                JOptionPane.showMessageDialog(
                        null,
                        exception.getMessage(),
                        "FRED Downloader",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}
