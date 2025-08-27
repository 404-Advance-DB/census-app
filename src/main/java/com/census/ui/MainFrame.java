package com.census.ui;

import javax.swing.*;
import java.awt.*;

public class MainFrame extends JFrame {
    private JTabbedPane tabbedPane;
    private PersonPanel personPanel;
    private HouseholdPanel householdPanel;

    public MainFrame() {
        setTitle("Census Database Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        initializeComponents();
        layoutComponents();

        setSize(1200, 800);
        setLocationRelativeTo(null);
    }

    private void initializeComponents() {
        tabbedPane = new JTabbedPane();
        personPanel = new PersonPanel();
        householdPanel = new HouseholdPanel();

        tabbedPane.addTab("Persons", personPanel);
        tabbedPane.addTab("Households", householdPanel);
    }

    private void layoutComponents() {
        add(createHeaderPanel(), BorderLayout.NORTH);
        add(tabbedPane, BorderLayout.CENTER);
        add(createStatusPanel(), BorderLayout.SOUTH);
    }

    private JPanel createHeaderPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        panel.setBackground(new Color(0, 102, 204));

        JLabel titleLabel = new JLabel("Ghana Census Database Management System");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(Color.WHITE);

        panel.add(titleLabel);
        panel.setPreferredSize(new Dimension(0, 60));

        return panel;
    }

    private JPanel createStatusPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBorder(BorderFactory.createEtchedBorder());

        JLabel statusLabel = new JLabel("Ready");
        panel.add(statusLabel);

        return panel;
    }
}