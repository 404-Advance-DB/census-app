package com.census.dao;

import oracle.jdbc.OracleTypes;
import com.census.config.DatabaseConfig;
import com.census.model.Person;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class PersonDAO {
    private static final Logger LOGGER = Logger.getLogger(PersonDAO.class.getName());

    // Insert using stored procedure
    public void insertPersonProcedure(Person person) throws SQLException {
        String sql = "{call sp_insert_person(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)}";

        try (Connection conn = DatabaseConfig.getConnection();
             CallableStatement stmt = conn.prepareCall(sql)) {

            stmt.setInt(1, person.getPersonLineNumber() != null ? person.getPersonLineNumber() : getNextLineNumber(person.getHouseholdId()));
            stmt.setString(2, person.getFullName());
            stmt.setString(3, person.getRelationshipToHead());
            stmt.setString(4, person.getSex());
            stmt.setDate(5, person.getDateOfBirth() != null ?
                    new java.sql.Date(person.getDateOfBirth().getTime()) : null);
            stmt.setInt(6, person.getAge());
            stmt.setString(7, person.getNationality());
            stmt.setString(8, person.getBirthplaceRegion());
            stmt.setString(9, person.getReligion());
            stmt.setString(10, person.getEducationLevel());
            stmt.setString(11, person.getEmploymentStatus());
            stmt.setString(12, person.getOccupation());
            stmt.setLong(13, person.getHouseholdId());

            stmt.execute();
            LOGGER.info("Inserted person via procedure for household_id: " + person.getHouseholdId());
        } catch (SQLException e) {
            LOGGER.severe("Error in insertPersonProcedure: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
    }

    //  Insert record (Frontend)
    public Long insertPerson(Person person) throws SQLException {
        String sql = "INSERT INTO person (person_line_number, full_name, " +
                "relationship_to_head, sex, age, nationality, household_id) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql,
                     new String[]{"person_id"})) {

            // Get next line number for the household
            int lineNumber = getNextLineNumber(person.getHouseholdId());
            person.setPersonLineNumber(lineNumber);

            stmt.setInt(1, lineNumber);
            stmt.setString(2, person.getFullName());
            stmt.setString(3, person.getRelationshipToHead());
            stmt.setString(4, person.getSex());
            stmt.setInt(5, person.getAge());
            stmt.setString(6, person.getNationality());
            stmt.setLong(7, person.getHouseholdId());

            stmt.executeUpdate();
            LOGGER.info("Inserted person with line number: " + lineNumber + " for household_id: " + person.getHouseholdId());

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        } catch (SQLException e) {
            LOGGER.severe("Error in insertPerson: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
        return null;
    }

    // Retrieve using cursor
    public List<Person> getAllPersonsCursor() throws SQLException {
        List<Person> persons = new ArrayList<>();
        String sql = "{? = call sf_get_persons_cursor}";

        try (Connection conn = DatabaseConfig.getConnection();
             CallableStatement stmt = conn.prepareCall(sql)) {

            stmt.registerOutParameter(1, OracleTypes.CURSOR);
            stmt.execute();

            try (ResultSet rs = (ResultSet) stmt.getObject(1)) {
                int rowCount = 0;
                while (rs.next()) {
                    Person person = new Person();
                    person.setPersonId(rs.getLong("person_id"));
                    person.setFullName(rs.getString("full_name"));
                    person.setAge(rs.getInt("age"));
                    person.setHouseholdId(rs.getLong("household_id"));
                    // Skip household_number, region_name, district_name as they are not in Person class
                    persons.add(person);
                    rowCount++;
                }
                LOGGER.info("Retrieved " + rowCount + " persons from cursor");
            }
        } catch (SQLException e) {
            LOGGER.severe("Error in getAllPersonsCursor: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
        return persons;
    }

    // Retrieve record (Frontend)
    public List<Person> getPersonsByHousehold(Long householdId) throws SQLException {
        List<Person> persons = new ArrayList<>();
        String sql = "SELECT * FROM person WHERE household_id = ? " +
                "ORDER BY person_line_number";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, householdId);

            try (ResultSet rs = stmt.executeQuery()) {
                int rowCount = 0;
                while (rs.next()) {
                    persons.add(mapResultSetToPerson(rs));
                    rowCount++;
                }
                LOGGER.info("Retrieved " + rowCount + " persons for household_id: " + householdId);
            }
        } catch (SQLException e) {
            LOGGER.severe("Error in getPersonsByHousehold: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
        return persons;
    }

    // Update record (Frontend)
    public void updatePerson(Person person) throws SQLException {
        String sql = "UPDATE person SET full_name = ?, relationship_to_head = ?, " +
                "sex = ?, age = ?, nationality = ?, religion = ?, " +
                "education_level = ?, employment_status = ?, occupation = ? " +
                "WHERE person_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, person.getFullName());
            stmt.setString(2, person.getRelationshipToHead());
            stmt.setString(3, person.getSex());
            stmt.setInt(4, person.getAge());
            stmt.setString(5, person.getNationality());
            stmt.setString(6, person.getReligion());
            stmt.setString(7, person.getEducationLevel());
            stmt.setString(8, person.getEmploymentStatus());
            stmt.setString(9, person.getOccupation());
            stmt.setLong(10, person.getPersonId());

            int rowsAffected = stmt.executeUpdate();
            LOGGER.info("Updated " + rowsAffected + " person with ID: " + person.getPersonId());
            if (rowsAffected == 0) {
                throw new SQLException("No person found with ID: " + person.getPersonId());
            }
        } catch (SQLException e) {
            LOGGER.severe("Error in updatePerson: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
    }

    // Update using stored procedure
    public void updatePersonProcedure(Person person) throws SQLException {
        String sql = "{call sp_update_person(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)}";

        try (Connection conn = DatabaseConfig.getConnection();
             CallableStatement stmt = conn.prepareCall(sql)) {

            stmt.setLong(1, person.getPersonId());
            stmt.setString(2, person.getFullName());
            stmt.setString(3, person.getRelationshipToHead());
            stmt.setString(4, person.getSex());
            stmt.setInt(5, person.getAge());
            stmt.setString(6, person.getNationality());
            stmt.setString(7, person.getReligion());
            stmt.setString(8, person.getEducationLevel());
            stmt.setString(9, person.getEmploymentStatus());
            stmt.setString(10, person.getOccupation());

            stmt.execute();
            LOGGER.info("Updated person via procedure with ID: " + person.getPersonId());
        } catch (SQLException e) {
            LOGGER.severe("Error in updatePersonProcedure: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
    }

    // Delete record (Frontend)
    public void deletePerson(Long personId) throws SQLException {
        String sql = "DELETE FROM person WHERE person_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, personId);
            int rowsAffected = stmt.executeUpdate();
            LOGGER.info("Deleted " + rowsAffected + " person with ID: " + personId);
            if (rowsAffected == 0) {
                throw new SQLException("No person found with ID: " + personId);
            }
        } catch (SQLException e) {
            LOGGER.severe("Error in deletePerson: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
    }

    //  Delete using stored procedure
    public void deletePersonProcedure(Long personId) throws SQLException {
        String sql = "{call sp_delete_person(?)}";

        try (Connection conn = DatabaseConfig.getConnection();
             CallableStatement stmt = conn.prepareCall(sql)) {

            stmt.setLong(1, personId);
            stmt.execute();
            LOGGER.info("Deleted person via procedure with ID: " + personId);
        } catch (SQLException e) {
            LOGGER.severe("Error in deletePersonProcedure: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
    }

    // Join query to get person with household details
    public List<Map<String, Object>> getPersonsWithHouseholdDetails() throws SQLException {
        List<Map<String, Object>> results = new ArrayList<>();

        String sql = "SELECT p.person_id, p.full_name, p.age, p.sex, " +
                "h.household_number, h.type_of_residence, " +
                "s.structure_number, s.detailed_address, " +
                "r.region_name, d.district_name " +
                "FROM person p " +
                "JOIN household h ON p.household_id = h.household_id " +
                "JOIN structure s ON h.structure_id = s.structure_id " +
                "JOIN enumeration_area ea ON s.ea_id = ea.ea_id " +
                "JOIN locality l ON ea.locality_id = l.locality_id " +
                "JOIN district d ON l.district_id = d.district_id " +
                "JOIN region r ON d.region_id = r.region_id " +
                "ORDER BY r.region_name, d.district_name, h.household_number";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            int rowCount = 0;
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("person_id", rs.getLong("person_id"));
                row.put("full_name", rs.getString("full_name"));
                row.put("age", rs.getInt("age"));
                row.put("sex", rs.getString("sex"));
                row.put("household_number", rs.getString("household_number"));
                row.put("type_of_residence", rs.getString("type_of_residence"));
                row.put("structure_number", rs.getString("structure_number"));
                row.put("detailed_address", rs.getString("detailed_address"));
                row.put("region_name", rs.getString("region_name"));
                row.put("district_name", rs.getString("district_name"));
                results.add(row);
                rowCount++;
            }
            LOGGER.info("Retrieved " + rowCount + " rows for joined data query");
        } catch (SQLException e) {
            LOGGER.severe("Error in getPersonsWithHouseholdDetails: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
        return results;
    }

    // Helper method
    private int getNextLineNumber(Long householdId) throws SQLException {
        String sql = "SELECT COALESCE(MAX(person_line_number), 0) + 1 " +
                "FROM person WHERE household_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, householdId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    int lineNumber = rs.getInt(1);
                    LOGGER.info("Generated line number " + lineNumber + " for household_id: " + householdId);
                    return lineNumber;
                }
            }
        } catch (SQLException e) {
            LOGGER.severe("Error in getNextLineNumber: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
        return 1;
    }

    private Person mapResultSetToPerson(ResultSet rs) throws SQLException {
        Person person = new Person();
        person.setPersonId(rs.getLong("person_id"));
        person.setPersonLineNumber(rs.getInt("person_line_number"));
        person.setFullName(rs.getString("full_name"));
        person.setRelationshipToHead(rs.getString("relationship_to_head"));
        person.setSex(rs.getString("sex"));
        person.setDateOfBirth(rs.getDate("date_of_birth"));
        person.setAge(rs.getInt("age"));
        person.setNationality(rs.getString("nationality"));
        person.setBirthplaceRegion(rs.getString("birthplace_region"));
        person.setReligion(rs.getString("religion"));
        person.setEducationLevel(rs.getString("education_level"));
        person.setEmploymentStatus(rs.getString("employment_status"));
        person.setOccupation(rs.getString("occupation"));
        person.setHouseholdId(rs.getLong("household_id"));
        return person;
    }
}