package com.census.ui;

import com.census.config.DatabaseConfig;
import com.census.dao.HouseholdDAO;
import com.census.model.Household;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class HouseholdPanel extends JPanel {
    private static final Logger LOGGER = Logger.getLogger(HouseholdPanel.class.getName());
    private HouseholdDAO householdDAO;
    private JTable householdTable;
    private DefaultTableModel tableModel;

    // Form fields
    private JTextField txtHouseholdId;
    private JTextField txtHouseholdNumber;
    private JComboBox<String> cboTypeOfResidence;
    private JTextField txtStructureId;

    // Buttons
    private JButton btnInsert;
    private JButton btnRetrieve;
    private JButton btnUpdate;
    private JButton btnDelete;
    private JButton btnJoinQuery;
    private JButton btnClear;
    private JButton btnInsertProc;
    private JButton btnUpdateProc;
    private JButton btnDeleteProc;
    private JButton btnShowLogs;

    public HouseholdPanel() {
        householdDAO = new HouseholdDAO();
        setLayout(new BorderLayout());

        initializeComponents();
        layoutComponents();
        loadHouseholdData();
    }

    private void initializeComponents() {
        // Initialize form fields
        txtHouseholdId = new JTextField(10);
        txtHouseholdId.setEditable(false);
        txtHouseholdNumber = new JTextField(10);
        txtStructureId = new JTextField(10);
        String[] residenceTypes = {
                "Occupied housing unit", "Vacant housing unit", "Apartment",
                "Compound", "Institution", "Other"
        };
        cboTypeOfResidence = new JComboBox<>(residenceTypes);

        // Initialize buttons
        btnInsert = new JButton("Insert Record");
        btnRetrieve = new JButton("Retrieve Records");
        btnUpdate = new JButton("Update Record");
        btnDelete = new JButton("Delete Record");
        btnJoinQuery = new JButton("Show Full Details");
        btnClear = new JButton("Clear Form");
        btnInsertProc = new JButton("Insert via Procedure");
        btnUpdateProc = new JButton("Update via Procedure");
        btnDeleteProc = new JButton("Delete via Procedure");
        btnShowLogs = new JButton("Show Activity Logs");

        // Add action listeners
        btnInsert.addActionListener(this::insertHousehold);
        btnRetrieve.addActionListener(this::retrieveHouseholds);
        btnUpdate.addActionListener(this::updateHousehold);
        btnDelete.addActionListener(this::deleteHousehold);
        btnJoinQuery.addActionListener(this::showJoinedData);
        btnClear.addActionListener(e -> clearForm());
        btnInsertProc.addActionListener(this::insertHouseholdProcedure);
        btnUpdateProc.addActionListener(this::updateHouseholdProcedure);
        btnDeleteProc.addActionListener(this::deleteHouseholdProcedure);
        btnShowLogs.addActionListener(this::showActivityLogs);

        // Initialize table
        String[] columnNames = {"ID", "Household #", "Residence Type", "Structure ID"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        householdTable = new JTable(tableModel);
        householdTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        householdTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedHousehold();
            }
        });
    }

    private void layoutComponents() {
        // Top panel - Form
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Household Information"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        // Row 1
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Household ID:"), gbc);
        gbc.gridx = 1;
        formPanel.add(txtHouseholdId, gbc);

        gbc.gridx = 2;
        formPanel.add(new JLabel("Household Number:"), gbc);
        gbc.gridx = 3;
        formPanel.add(txtHouseholdNumber, gbc);

        // Row 2
        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Type of Residence:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2;
        formPanel.add(cboTypeOfResidence, gbc);

        gbc.gridx = 3; gbc.gridwidth = 1;
        formPanel.add(new JLabel("Structure ID:"), gbc);
        gbc.gridx = 4;
        formPanel.add(txtStructureId, gbc);

        JPanel buttonPanel = new JPanel(new GridLayout(2, 5, 10, 5)); // 2 rows, 5 columns
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        buttonPanel.add(btnInsert);
        buttonPanel.add(btnRetrieve);
        buttonPanel.add(btnUpdate);
        buttonPanel.add(btnDelete);
        buttonPanel.add(btnJoinQuery);
        buttonPanel.add(btnClear);
        buttonPanel.add(btnInsertProc);
        buttonPanel.add(btnUpdateProc);
        buttonPanel.add(btnDeleteProc);
        buttonPanel.add(btnShowLogs);

        JScrollPane buttonScrollPane = new JScrollPane(buttonPanel);
        buttonScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        buttonScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        buttonScrollPane.setBorder(null);

        // Center panel - Table
        JScrollPane tableScrollPane = new JScrollPane(householdTable);
        tableScrollPane.setPreferredSize(new Dimension(0, 400));

        // Main layout
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(formPanel, BorderLayout.CENTER);
        topPanel.add(buttonScrollPane, BorderLayout.SOUTH);

        add(topPanel, BorderLayout.NORTH);
        add(tableScrollPane, BorderLayout.CENTER);
    }

    private boolean isValidStructureId(Long structureId) {
        try {
            return householdDAO.isStructureIdValid(structureId);
        } catch (SQLException ex) {
            LOGGER.severe("Error validating structure_id: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error validating Structure ID: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private boolean isHouseholdNumberUnique(String householdNumber, Long structureId, Long householdId) {
        try {
            if (householdId == null) {
                return householdDAO.isHouseholdNumberUnique(householdNumber, structureId);
            }

            String sql = "SELECT COUNT(*) FROM household WHERE household_number = ? AND structure_id = ? AND household_id != ?";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, householdNumber);
                stmt.setLong(2, structureId);
                stmt.setLong(3, householdId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1) == 0;
                    }
                }
            }
        } catch (SQLException ex) {
            LOGGER.severe("Error validating household_number uniqueness: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error validating Household Number: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        return false;
    }

    private void insertHousehold(ActionEvent e) {
        try {
            if (txtHouseholdNumber.getText().trim().isEmpty() || txtStructureId.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Household Number and Structure ID are required",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Long structureId = Long.parseLong(txtStructureId.getText().trim());
            String householdNumber = txtHouseholdNumber.getText().trim();

            if (!isValidStructureId(structureId)) {
                JOptionPane.showMessageDialog(this,
                        "Invalid Structure ID: " + structureId + " does not exist",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!isHouseholdNumberUnique(householdNumber, structureId, null)) {
                JOptionPane.showMessageDialog(this,
                        "Household Number '" + householdNumber + "' already exists for Structure ID " + structureId,
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Household household = new Household();
            household.setHouseholdNumber(householdNumber);
            household.setTypeOfResidence((String) cboTypeOfResidence.getSelectedItem());
            household.setStructureId(structureId);

            Long householdId = householdDAO.insertHousehold(household);
            LOGGER.info("Inserted household with ID: " + householdId);

            JOptionPane.showMessageDialog(this,
                    "Household inserted successfully with ID: " + householdId,
                    "Success", JOptionPane.INFORMATION_MESSAGE);

            clearForm();
            loadHouseholdData();
        } catch (SQLException ex) {
            LOGGER.severe("Error inserting household: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error inserting household: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (NumberFormatException ex) {
            LOGGER.warning("Invalid Structure ID: " + txtStructureId.getText());
            JOptionPane.showMessageDialog(this,
                    "Structure ID must be a valid number",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error inserting household: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void insertHouseholdProcedure(ActionEvent e) {
        try {
            if (txtHouseholdNumber.getText().trim().isEmpty() || txtStructureId.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Household Number and Structure ID are required",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Long structureId = Long.parseLong(txtStructureId.getText().trim());
            String householdNumber = txtHouseholdNumber.getText().trim();

            if (!isValidStructureId(structureId)) {
                JOptionPane.showMessageDialog(this,
                        "Invalid Structure ID: " + structureId + " does not exist",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!isHouseholdNumberUnique(householdNumber, structureId, null)) {
                JOptionPane.showMessageDialog(this,
                        "Household Number '" + householdNumber + "' already exists for Structure ID " + structureId,
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Household household = new Household();
            household.setHouseholdNumber(householdNumber);
            household.setTypeOfResidence((String) cboTypeOfResidence.getSelectedItem());
            household.setStructureId(structureId);

            householdDAO.insertHouseholdProcedure(household);
            LOGGER.info("Inserted household via procedure");

            JOptionPane.showMessageDialog(this,
                    "Household inserted successfully via procedure",
                    "Success", JOptionPane.INFORMATION_MESSAGE);

            clearForm();
            loadHouseholdData();
        } catch (SQLException ex) {
            LOGGER.severe("Error inserting household via procedure: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error inserting household: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (NumberFormatException ex) {
            LOGGER.warning("Invalid Structure ID: " + txtStructureId.getText());
            JOptionPane.showMessageDialog(this,
                    "Structure ID must be a valid number",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error inserting household via procedure: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void retrieveHouseholds(ActionEvent e) {
        try {
            String structureIdStr = JOptionPane.showInputDialog(this,
                    "Enter Structure ID (leave empty for all):");

            if (structureIdStr != null && !structureIdStr.trim().isEmpty()) {
                try {
                    Long structureId = Long.parseLong(structureIdStr.trim());
                    if (!isValidStructureId(structureId)) {
                        JOptionPane.showMessageDialog(this,
                                "Invalid Structure ID: " + structureId + " does not exist",
                                "Validation Error", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    LOGGER.info("Retrieving households for structure_id: " + structureId);
                    List<Household> households = householdDAO.getHouseholdsByStructure(structureId);
                    loadHouseholdsToTable(households);
                    JOptionPane.showMessageDialog(this,
                            "Retrieved " + households.size() + " households for Structure ID: " + structureId,
                            "Success", JOptionPane.INFORMATION_MESSAGE);
                } catch (NumberFormatException ex) {
                    LOGGER.warning("Invalid Structure ID: " + structureIdStr);
                    JOptionPane.showMessageDialog(this,
                            "Structure ID must be a valid number",
                            "Validation Error", JOptionPane.WARNING_MESSAGE);
                }
            } else {
                LOGGER.info("Retrieving all households");
                loadHouseholdData();
            }
        } catch (SQLException ex) {
            LOGGER.severe("Error retrieving households: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error retrieving households: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error retrieving households: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateHousehold(ActionEvent e) {
        try {
            if (txtHouseholdId.getText().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Please select a household to update",
                        "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Long structureId = Long.parseLong(txtStructureId.getText().trim());
            String householdNumber = txtHouseholdNumber.getText().trim();
            Long householdId = Long.parseLong(txtHouseholdId.getText());

            if (!isValidStructureId(structureId)) {
                JOptionPane.showMessageDialog(this,
                        "Invalid Structure ID: " + structureId + " does not exist",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!isHouseholdNumberUnique(householdNumber, structureId, householdId)) {
                JOptionPane.showMessageDialog(this,
                        "Household Number '" + householdNumber + "' already exists for Structure ID " + structureId,
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Household household = new Household();
            household.setHouseholdId(householdId);
            household.setHouseholdNumber(householdNumber);
            household.setTypeOfResidence((String) cboTypeOfResidence.getSelectedItem());
            household.setStructureId(structureId);

            householdDAO.updateHousehold(household);
            LOGGER.info("Updated household with ID: " + household.getHouseholdId());

            JOptionPane.showMessageDialog(this,
                    "Household updated successfully",
                    "Success", JOptionPane.INFORMATION_MESSAGE);

            clearForm();
            loadHouseholdData();
        } catch (SQLException ex) {
            LOGGER.severe("Error updating household: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error updating household: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (NumberFormatException ex) {
            LOGGER.warning("Invalid Structure ID: " + txtStructureId.getText());
            JOptionPane.showMessageDialog(this,
                    "Structure ID must be a valid number",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error updating household: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateHouseholdProcedure(ActionEvent e) {
        try {
            if (txtHouseholdId.getText().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Please select a household to update",
                        "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Long structureId = Long.parseLong(txtStructureId.getText().trim());
            String householdNumber = txtHouseholdNumber.getText().trim();
            Long householdId = Long.parseLong(txtHouseholdId.getText());

            if (!isValidStructureId(structureId)) {
                JOptionPane.showMessageDialog(this,
                        "Invalid Structure ID: " + structureId + " does not exist",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!isHouseholdNumberUnique(householdNumber, structureId, householdId)) {
                JOptionPane.showMessageDialog(this,
                        "Household Number '" + householdNumber + "' already exists for Structure ID " + structureId,
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Household household = new Household();
            household.setHouseholdId(householdId);
            household.setHouseholdNumber(householdNumber);
            household.setTypeOfResidence((String) cboTypeOfResidence.getSelectedItem());
            household.setStructureId(structureId);

            householdDAO.updateHouseholdProcedure(household);
            LOGGER.info("Updated household via procedure with ID: " + household.getHouseholdId());

            JOptionPane.showMessageDialog(this,
                    "Household updated successfully via procedure",
                    "Success", JOptionPane.INFORMATION_MESSAGE);

            clearForm();
            loadHouseholdData();
        } catch (SQLException ex) {
            LOGGER.severe("Error updating household via procedure: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error updating household: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (NumberFormatException ex) {
            LOGGER.warning("Invalid Structure ID: " + txtStructureId.getText());
            JOptionPane.showMessageDialog(this,
                    "Structure ID must be a valid number",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error updating household via procedure: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteHousehold(ActionEvent e) {
        try {
            if (txtHouseholdId.getText().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Please select a household to delete",
                        "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int confirm = JOptionPane.showConfirmDialog(this,
                    "Are you sure you want to delete this household?",
                    "Confirm Delete", JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                Long householdId = Long.parseLong(txtHouseholdId.getText());
                householdDAO.deleteHousehold(householdId);
                LOGGER.info("Deleted household with ID: " + householdId);

                JOptionPane.showMessageDialog(this,
                        "Household deleted successfully",
                        "Success", JOptionPane.INFORMATION_MESSAGE);

                clearForm();
                loadHouseholdData();
            }
        } catch (SQLException ex) {
            LOGGER.severe("Error deleting household: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error deleting household: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error deleting household: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteHouseholdProcedure(ActionEvent e) {
        try {
            if (txtHouseholdId.getText().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Please select a household to delete",
                        "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int confirm = JOptionPane.showConfirmDialog(this,
                    "Are you sure you want to delete this household via procedure?",
                    "Confirm Delete", JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                Long householdId = Long.parseLong(txtHouseholdId.getText());
                householdDAO.deleteHouseholdProcedure(householdId);
                LOGGER.info("Deleted household via procedure with ID: " + householdId);

                JOptionPane.showMessageDialog(this,
                        "Household deleted successfully via procedure",
                        "Success", JOptionPane.INFORMATION_MESSAGE);

                clearForm();
                loadHouseholdData();
            }
        } catch (SQLException ex) {
            LOGGER.severe("Error deleting household via procedure: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error deleting household: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error deleting household via procedure: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showJoinedData(ActionEvent e) {
        try {
            List<Map<String, Object>> results = householdDAO.getHouseholdsWithStructureDetails();

            JFrame detailFrame = new JFrame("Household Details with Location");
            detailFrame.setSize(1000, 600);

            String[] columns = {"Household ID", "Household #", "Residence Type",
                    "Structure #", "Address", "Region", "District"};

            DefaultTableModel model = new DefaultTableModel(columns, 0);

            for (Map<String, Object> row : results) {
                model.addRow(new Object[]{
                        row.get("household_id"),
                        row.get("household_number"),
                        row.get("type_of_residence"),
                        row.get("structure_number"),
                        row.get("detailed_address"),
                        row.get("region_name"),
                        row.get("district_name")
                });
            }

            JTable table = new JTable(model);
            JScrollPane scrollPane = new JScrollPane(table);

            detailFrame.add(scrollPane);
            detailFrame.setLocationRelativeTo(this);
            detailFrame.setVisible(true);
        } catch (SQLException ex) {
            LOGGER.severe("Error loading joined data: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error loading joined data: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error loading joined data: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showActivityLogs(ActionEvent e) {
        try {
            List<Map<String, Object>> logs = householdDAO.getActivityLogs();

            JFrame logFrame = new JFrame("Activity Logs (Last 10)");
            logFrame.setSize(800, 400);

            String[] columns = {"Log ID", "Table", "Operation", "User", "Time", "Values Preview"};
            DefaultTableModel model = new DefaultTableModel(columns, 0);

            for (Map<String, Object> log : logs) {
                model.addRow(new Object[]{
                        log.get("log_id"),
                        log.get("table_name"),
                        log.get("operation"),
                        log.get("user_name"),
                        log.get("log_time"),
                        log.get("values_preview")
                });
            }

            JTable table = new JTable(model);
            JScrollPane scrollPane = new JScrollPane(table);

            logFrame.add(scrollPane);
            logFrame.setLocationRelativeTo(this);
            logFrame.setVisible(true);
        } catch (SQLException ex) {
            LOGGER.severe("Error retrieving activity logs: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error retrieving activity logs: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error retrieving activity logs: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadHouseholdData() {
        try {
            LOGGER.info("Loading all households using cursor");
            List<Household> households = householdDAO.getAllHouseholdsCursor();
            loadHouseholdsToTable(households);
            JOptionPane.showMessageDialog(this,
                    "Retrieved " + households.size() + " households",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            householdTable.repaint();
            tableModel.fireTableDataChanged();
        } catch (SQLException ex) {
            LOGGER.severe("Error loading data: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error loading data: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error loading data: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadHouseholdsToTable(List<Household> households) {
        tableModel.setRowCount(0);
        for (Household household : households) {
            tableModel.addRow(new Object[]{
                    household.getHouseholdId() != null ? household.getHouseholdId() : "",
                    household.getHouseholdNumber() != null ? household.getHouseholdNumber() : "",
                    household.getTypeOfResidence() != null ? household.getTypeOfResidence() : "",
                    household.getStructureId() != null ? household.getStructureId() : ""
            });
        }
        LOGGER.info("Table updated with " + households.size() + " rows");
    }

    private void loadSelectedHousehold() {
        int selectedRow = householdTable.getSelectedRow();
        if (selectedRow >= 0) {
            txtHouseholdId.setText(tableModel.getValueAt(selectedRow, 0) != null ?
                    tableModel.getValueAt(selectedRow, 0).toString() : "");
            txtHouseholdNumber.setText(tableModel.getValueAt(selectedRow, 1) != null ?
                    tableModel.getValueAt(selectedRow, 1).toString() : "");
            String residenceType = tableModel.getValueAt(selectedRow, 2) != null ?
                    tableModel.getValueAt(selectedRow, 2).toString() : "";
            cboTypeOfResidence.setSelectedItem(residenceType);
            txtStructureId.setText(tableModel.getValueAt(selectedRow, 3) != null ?
                    tableModel.getValueAt(selectedRow, 3).toString() : "");
        }
    }

    private void clearForm() {
        txtHouseholdId.setText("");
        txtHouseholdNumber.setText("");
        cboTypeOfResidence.setSelectedIndex(0);
        txtStructureId.setText("");
    }
}