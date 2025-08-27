package com.census;

import com.census.config.DatabaseConfig;
import com.census.ui.MainFrame;
import javax.swing.*;

public class CensusApplication {
    public static void main(String[] args) {

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            DatabaseConfig.closeDataSource();
        }));
    }
}