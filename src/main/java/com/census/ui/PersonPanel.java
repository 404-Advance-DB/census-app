package com.census.ui;

import com.census.dao.PersonDAO;
import com.census.model.Person;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class PersonPanel extends JPanel {
    private static final Logger LOGGER = Logger.getLogger(PersonPanel.class.getName());
    private PersonDAO personDAO;
    private JTable personTable;
    private DefaultTableModel tableModel;

    // Form fields
    private JTextField txtPersonId;
    private JTextField txtFullName;
    private JComboBox<String> cboRelationship;
    private JComboBox<String> cboSex;
    private JTextField txtAge;
    private JTextField txtNationality;
    private JTextField txtReligion;
    private JTextField txtEducation;
    private JTextField txtEmployment;
    private JTextField txtOccupation;
    private JTextField txtHouseholdId;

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

    public PersonPanel() {
        personDAO = new PersonDAO();
        setLayout(new BorderLayout());

        initializeComponents();
        layoutComponents();
        loadPersonData();
    }

    private void initializeComponents() {
        // Initialize form fields
        txtPersonId = new JTextField(10);
        txtPersonId.setEditable(false);
        txtFullName = new JTextField(20);
        txtAge = new JTextField(5);
        txtNationality = new JTextField(20);
        txtNationality.setText("Ghanaian by birth");
        txtReligion = new JTextField(20);
        txtEducation = new JTextField(20);
        txtEmployment = new JTextField(20);
        txtOccupation = new JTextField(20);
        txtHouseholdId = new JTextField(10);

        // Initialize combo boxes
        String[] relationships = {
                "Head", "Spouse (Wife/Husband)", "Child (Son/Daughter)",
                "Parent/Parent in-law", "Son/Daughter in-law", "Grandchild",
                "Brother/Sister", "Step child", "Foster child",
                "Other relative", "Non-relative"
        };
        cboRelationship = new JComboBox<>(relationships);

        cboSex = new JComboBox<>(new String[]{"M", "F"});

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

        // action listeners
        btnInsert.addActionListener(this::insertPerson);
        btnRetrieve.addActionListener(this::retrievePersons);
        btnUpdate.addActionListener(this::updatePerson);
        btnDelete.addActionListener(this::deletePerson);
        btnJoinQuery.addActionListener(this::showJoinedData);
        btnClear.addActionListener(e -> clearForm());
        btnInsertProc.addActionListener(this::insertPersonProcedure);
        btnUpdateProc.addActionListener(this::updatePersonProcedure);
        btnDeleteProc.addActionListener(this::deletePersonProcedure);

        // Initialize table
        String[] columnNames = {"ID", "Line#", "Name", "Relationship",
                "Sex", "Age", "Nationality", "Household ID"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        personTable = new JTable(tableModel);
        personTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        personTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedPerson();
            }
        });
    }

    private void layoutComponents() {
        // Top panel - Form
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Person Information"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        // Row 1
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Person ID:"), gbc);
        gbc.gridx = 1;
        formPanel.add(txtPersonId, gbc);

        gbc.gridx = 2;
        formPanel.add(new JLabel("Full Name:"), gbc);
        gbc.gridx = 3;
        formPanel.add(txtFullName, gbc);

        gbc.gridx = 4;
        formPanel.add(new JLabel("Household ID:"), gbc);
        gbc.gridx = 5;
        formPanel.add(txtHouseholdId, gbc);

        // Row 2
        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Relationship:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2;
        formPanel.add(cboRelationship, gbc);

        gbc.gridx = 3; gbc.gridwidth = 1;
        formPanel.add(new JLabel("Sex:"), gbc);
        gbc.gridx = 4;
        formPanel.add(cboSex, gbc);

        gbc.gridx = 5;
        formPanel.add(new JLabel("Age:"), gbc);
        gbc.gridx = 6;
        formPanel.add(txtAge, gbc);

        // Row 3
        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("Nationality:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2;
        formPanel.add(txtNationality, gbc);

        gbc.gridx = 3; gbc.gridwidth = 1;
        formPanel.add(new JLabel("Religion:"), gbc);
        gbc.gridx = 4; gbc.gridwidth = 2;
        formPanel.add(txtReligion, gbc);

        // Row 4
        gbc.gridx = 0; gbc.gridy = 3;
        formPanel.add(new JLabel("Education:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2;
        formPanel.add(txtEducation, gbc);

        gbc.gridx = 3; gbc.gridwidth = 1;
        formPanel.add(new JLabel("Employment:"), gbc);
        gbc.gridx = 4; gbc.gridwidth = 2;
        formPanel.add(txtEmployment, gbc);

        // Row 5
        gbc.gridx = 0; gbc.gridy = 4;
        formPanel.add(new JLabel("Occupation:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 3;
        formPanel.add(txtOccupation, gbc);

        // Button panel with GridLayout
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
        buttonPanel.add(new JLabel());

        // Wrap button panel in JScrollPane
        JScrollPane buttonScrollPane = new JScrollPane(buttonPanel);
        buttonScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        buttonScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        buttonScrollPane.setBorder(null);

        // Center panel - Table
        JScrollPane scrollPane = new JScrollPane(personTable);
        scrollPane.setPreferredSize(new Dimension(0, 400));

        // Main layout
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(formPanel, BorderLayout.CENTER);
        topPanel.add(buttonScrollPane, BorderLayout.SOUTH);

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
    }


    private void insertPerson(ActionEvent e) {
        try {
            if (txtFullName.getText().trim().isEmpty() || txtHouseholdId.getText().trim().isEmpty() ||
                    txtAge.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Full Name, Household ID, and Age are required",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Person person = new Person();
            person.setFullName(txtFullName.getText().trim());
            person.setRelationshipToHead((String) cboRelationship.getSelectedItem());
            person.setSex((String) cboSex.getSelectedItem());
            person.setAge(Integer.parseInt(txtAge.getText().trim()));
            person.setNationality(txtNationality.getText().trim());
            person.setReligion(txtReligion.getText().trim());
            person.setEducationLevel(txtEducation.getText().trim());
            person.setEmploymentStatus(txtEmployment.getText().trim());
            person.setOccupation(txtOccupation.getText().trim());
            person.setHouseholdId(Long.parseLong(txtHouseholdId.getText().trim()));

            Long personId = personDAO.insertPerson(person);
            LOGGER.info("Inserted person with ID: " + personId);

            JOptionPane.showMessageDialog(this,
                    "Person inserted successfully with ID: " + personId,
                    "Success", JOptionPane.INFORMATION_MESSAGE);

            clearForm();
            loadPersonData();
        } catch (SQLException ex) {
            LOGGER.severe("Error inserting person: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error inserting person: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error inserting person: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Insert via stored procedure
    private void insertPersonProcedure(ActionEvent e) {
        try {
            if (txtFullName.getText().trim().isEmpty() || txtHouseholdId.getText().trim().isEmpty() ||
                    txtAge.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Full Name, Household ID, and Age are required",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Person person = new Person();
            person.setFullName(txtFullName.getText().trim());
            person.setRelationshipToHead((String) cboRelationship.getSelectedItem());
            person.setSex((String) cboSex.getSelectedItem());
            person.setAge(Integer.parseInt(txtAge.getText().trim()));
            person.setNationality(txtNationality.getText().trim());
            person.setReligion(txtReligion.getText().trim());
            person.setEducationLevel(txtEducation.getText().trim());
            person.setEmploymentStatus(txtEmployment.getText().trim());
            person.setOccupation(txtOccupation.getText().trim());
            person.setHouseholdId(Long.parseLong(txtHouseholdId.getText().trim()));

            personDAO.insertPersonProcedure(person);
            LOGGER.info("Inserted person via procedure");

            JOptionPane.showMessageDialog(this,
                    "Person inserted successfully via procedure",
                    "Success", JOptionPane.INFORMATION_MESSAGE);

            clearForm();
            loadPersonData();
        } catch (SQLException ex) {
            LOGGER.severe("Error inserting person via procedure: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error inserting person: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error inserting person via procedure: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }


    private void retrievePersons(ActionEvent e) {
        try {
            String householdIdStr = JOptionPane.showInputDialog(this,
                    "Enter Household ID (leave empty for all):");

            if (householdIdStr != null && !householdIdStr.trim().isEmpty()) {
                try {
                    Long householdId = Long.parseLong(householdIdStr.trim());
                    LOGGER.info("Retrieving persons for household_id: " + householdId);
                    List<Person> persons = personDAO.getPersonsByHousehold(householdId);
                    loadPersonsToTable(persons);
                    JOptionPane.showMessageDialog(this,
                            "Retrieved " + persons.size() + " persons for Household ID: " + householdId,
                            "Success", JOptionPane.INFORMATION_MESSAGE);
                } catch (NumberFormatException ex) {
                    LOGGER.warning("Invalid Household ID: " + householdIdStr);
                    JOptionPane.showMessageDialog(this,
                            "Household ID must be a valid number",
                            "Validation Error", JOptionPane.WARNING_MESSAGE);
                }
            } else {
                LOGGER.info("Retrieving all persons");
                loadPersonData();
            }
        } catch (SQLException ex) {
            LOGGER.severe("Error retrieving persons: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error retrieving persons: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error retrieving persons: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }


    private void updatePerson(ActionEvent e) {
        try {
            if (txtPersonId.getText().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Please select a person to update",
                        "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Person person = new Person();
            person.setPersonId(Long.parseLong(txtPersonId.getText()));
            person.setFullName(txtFullName.getText().trim());
            person.setRelationshipToHead((String) cboRelationship.getSelectedItem());
            person.setSex((String) cboSex.getSelectedItem());
            person.setAge(Integer.parseInt(txtAge.getText().trim()));
            person.setNationality(txtNationality.getText().trim());
            person.setReligion(txtReligion.getText().trim());
            person.setEducationLevel(txtEducation.getText().trim());
            person.setEmploymentStatus(txtEmployment.getText().trim());
            person.setOccupation(txtOccupation.getText().trim());

            personDAO.updatePerson(person);
            LOGGER.info("Updated person with ID: " + person.getPersonId());

            JOptionPane.showMessageDialog(this,
                    "Person updated successfully",
                    "Success", JOptionPane.INFORMATION_MESSAGE);

            clearForm();
            loadPersonData();
        } catch (SQLException ex) {
            LOGGER.severe("Error updating person: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error updating person: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error updating person: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Update via stored procedure
    private void updatePersonProcedure(ActionEvent e) {
        try {
            if (txtPersonId.getText().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Please select a person to update",
                        "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Person person = new Person();
            person.setPersonId(Long.parseLong(txtPersonId.getText()));
            person.setFullName(txtFullName.getText().trim());
            person.setRelationshipToHead((String) cboRelationship.getSelectedItem());
            person.setSex((String) cboSex.getSelectedItem());
            person.setAge(Integer.parseInt(txtAge.getText().trim()));
            person.setNationality(txtNationality.getText().trim());
            person.setReligion(txtReligion.getText().trim());
            person.setEducationLevel(txtEducation.getText().trim());
            person.setEmploymentStatus(txtEmployment.getText().trim());
            person.setOccupation(txtOccupation.getText().trim());

            personDAO.updatePersonProcedure(person);
            LOGGER.info("Updated person via procedure with ID: " + person.getPersonId());

            JOptionPane.showMessageDialog(this,
                    "Person updated successfully via procedure",
                    "Success", JOptionPane.INFORMATION_MESSAGE);

            clearForm();
            loadPersonData();
        } catch (SQLException ex) {
            LOGGER.severe("Error updating person via procedure: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error updating person: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error updating person via procedure: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deletePerson(ActionEvent e) {
        try {
            if (txtPersonId.getText().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Please select a person to delete",
                        "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int confirm = JOptionPane.showConfirmDialog(this,
                    "Are you sure you want to delete this person?",
                    "Confirm Delete", JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                Long personId = Long.parseLong(txtPersonId.getText());
                personDAO.deletePerson(personId);
                LOGGER.info("Deleted person with ID: " + personId);

                JOptionPane.showMessageDialog(this,
                        "Person deleted successfully",
                        "Success", JOptionPane.INFORMATION_MESSAGE);

                clearForm();
                loadPersonData();
            }
        } catch (SQLException ex) {
            LOGGER.severe("Error deleting person: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error deleting person: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error deleting person: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Delete via stored procedure
    private void deletePersonProcedure(ActionEvent e) {
        try {
            if (txtPersonId.getText().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Please select a person to delete",
                        "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int confirm = JOptionPane.showConfirmDialog(this,
                    "Are you sure you want to delete this person via procedure?",
                    "Confirm Delete", JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                Long personId = Long.parseLong(txtPersonId.getText());
                personDAO.deletePersonProcedure(personId);
                LOGGER.info("Deleted person via procedure with ID: " + personId);

                JOptionPane.showMessageDialog(this,
                        "Person deleted successfully via procedure",
                        "Success", JOptionPane.INFORMATION_MESSAGE);

                clearForm();
                loadPersonData();
            }
        } catch (SQLException ex) {
            LOGGER.severe("Error deleting person via procedure: [SQLCode: " + ex.getErrorCode() + "] " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Error deleting person: " + ex.getMessage() + " (SQLCode: " + ex.getErrorCode() + ")",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            LOGGER.severe("Unexpected error deleting person via procedure: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Unexpected error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Show joined data
    private void showJoinedData(ActionEvent e) {
        try {
            List<Map<String, Object>> results = personDAO.getPersonsWithHouseholdDetails();

            JFrame detailFrame = new JFrame("Person Details with Location");
            detailFrame.setSize(1000, 600);

            String[] columns = {"Person ID", "Name", "Age", "Sex",
                    "Household #", "Residence Type", "Structure #",
                    "Address", "Region", "District"};

            DefaultTableModel model = new DefaultTableModel(columns, 0);

            for (Map<String, Object> row : results) {
                model.addRow(new Object[]{
                        row.get("person_id"),
                        row.get("full_name"),
                        row.get("age"),
                        row.get("sex"),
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

    private void loadPersonData() {
        try {
            LOGGER.info("Loading all persons using cursor");
            List<Person> persons = personDAO.getAllPersonsCursor();
            loadPersonsToTable(persons);
            JOptionPane.showMessageDialog(this,
                    "Retrieved " + persons.size() + " persons",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            personTable.repaint();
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

    private void loadPersonsToTable(List<Person> persons) {
        tableModel.setRowCount(0); // Clear existing rows
        for (Person person : persons) {
            tableModel.addRow(new Object[]{
                    person.getPersonId() != null ? person.getPersonId() : "",
                    person.getPersonLineNumber() != null ? person.getPersonLineNumber() : "",
                    person.getFullName() != null ? person.getFullName() : "",
                    person.getRelationshipToHead() != null ? person.getRelationshipToHead() : "",
                    person.getSex() != null ? person.getSex() : "",
                    person.getAge() != null ? person.getAge() : "",
                    person.getNationality() != null ? person.getNationality() : "",
                    person.getHouseholdId() != null ? person.getHouseholdId() : ""
            });
        }
        LOGGER.info("Table updated with " + persons.size() + " rows");
    }

    private void loadSelectedPerson() {
        int selectedRow = personTable.getSelectedRow();
        if (selectedRow >= 0) {
            txtPersonId.setText(tableModel.getValueAt(selectedRow, 0) != null ?
                    tableModel.getValueAt(selectedRow, 0).toString() : "");
            txtFullName.setText(tableModel.getValueAt(selectedRow, 2) != null ?
                    tableModel.getValueAt(selectedRow, 2).toString() : "");
            String relationship = tableModel.getValueAt(selectedRow, 3) != null ?
                    tableModel.getValueAt(selectedRow, 3).toString() : "";
            cboRelationship.setSelectedItem(relationship);
            String sex = tableModel.getValueAt(selectedRow, 4) != null ?
                    tableModel.getValueAt(selectedRow, 4).toString() : "";
            cboSex.setSelectedItem(sex);
            txtAge.setText(tableModel.getValueAt(selectedRow, 5) != null ?
                    tableModel.getValueAt(selectedRow, 5).toString() : "");
            txtNationality.setText(tableModel.getValueAt(selectedRow, 6) != null ?
                    tableModel.getValueAt(selectedRow, 6).toString() : "");
            txtHouseholdId.setText(tableModel.getValueAt(selectedRow, 7) != null ?
                    tableModel.getValueAt(selectedRow, 7).toString() : "");
        }
    }

    private void clearForm() {
        txtPersonId.setText("");
        txtFullName.setText("");
        cboRelationship.setSelectedIndex(0);
        cboSex.setSelectedIndex(0);
        txtAge.setText("");
        txtNationality.setText("Ghanaian by birth");
        txtReligion.setText("");
        txtEducation.setText("");
        txtEmployment.setText("");
        txtOccupation.setText("");
        txtHouseholdId.setText("");
    }
}