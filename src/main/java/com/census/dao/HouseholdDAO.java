package com.census.dao;

import com.census.config.DatabaseConfig;
import com.census.model.Household;
import oracle.jdbc.OracleTypes;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class HouseholdDAO {
    private static final Logger LOGGER = Logger.getLogger(HouseholdDAO.class.getName());

    private void logActivity(String operation, Household household, Long householdId) throws SQLException {
        String sql = "INSERT INTO user_activity_log (table_name, operation, record_id, user_name, old_values, new_values) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        String newValues = household != null ?
                "household_id:" + (householdId != null ? householdId : household.getHouseholdId()) +
                        ",household_number:" + (household.getHouseholdNumber() != null ? household.getHouseholdNumber() : "null") +
                        ",type_of_residence:" + (household.getTypeOfResidence() != null ? household.getTypeOfResidence() : "null") +
                        ",structure_id:" + (household.getStructureId() != null ? household.getStructureId() : "null") :
                "none";
        String oldValues = null;

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, "HOUSEHOLD");
            stmt.setString(2, operation);
            stmt.setObject(3, householdId != null ? householdId : (household != null ? household.getHouseholdId() : null));
            stmt.setString(4, "CENSUS_DB");
            stmt.setString(5, oldValues);
            stmt.setString(6, newValues);
            stmt.executeUpdate();
            LOGGER.info("Logged " + operation + " for household_id: " + (householdId != null ? householdId : (household != null ? household.getHouseholdId() : "null")));
        } catch (SQLException e) {
            LOGGER.severe("Error logging activity: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
    }

    public boolean isStructureIdValid(Long structureId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM structure WHERE structure_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, structureId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            LOGGER.severe("Error in isStructureIdValid: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
        return false;
    }

    public boolean isHouseholdNumberUnique(String householdNumber, Long structureId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM household WHERE household_number = ? AND structure_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, householdNumber);
            stmt.setLong(2, structureId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) == 0;
                }
            }
        } catch (SQLException e) {
            LOGGER.severe("Error in isHouseholdNumberUnique: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
        return false;
    }

    // Insert using stored procedure
    public void insertHouseholdProcedure(Household household) throws SQLException {
        String sql = "{call sp_insert_household(?, ?, ?)}";

        try (Connection conn = DatabaseConfig.getConnection();
             CallableStatement stmt = conn.prepareCall(sql)) {

            stmt.setString(1, household.getHouseholdNumber());
            stmt.setString(2, household.getTypeOfResidence());
            stmt.setLong(3, household.getStructureId());

            stmt.execute();
            LOGGER.info("Inserted household via procedure with number: " + household.getHouseholdNumber());
            logActivity("INSERT_PROC", household, null);
        } catch (SQLException e) {
            LOGGER.severe("Error in insertHouseholdProcedure: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
    }

    // Insert record (Frontend)
    public Long insertHousehold(Household household) throws SQLException {
        String sql = "INSERT INTO household (household_number, type_of_residence, structure_id) " +
                "VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, new String[]{"household_id"})) {

            stmt.setString(1, household.getHouseholdNumber());
            stmt.setString(2, household.getTypeOfResidence());
            stmt.setLong(3, household.getStructureId());

            stmt.executeUpdate();
            LOGGER.info("Inserted household with number: " + household.getHouseholdNumber());

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    Long householdId = rs.getLong(1);
                    logActivity("INSERT", household, householdId);
                    return householdId;
                }
            }
        } catch (SQLException e) {
            LOGGER.severe("Error in insertHousehold: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
        return null;
    }

    // Retrieve using cursor
    public List<Household> getAllHouseholdsCursor() throws SQLException {
        List<Household> households = new ArrayList<>();
        String sql = "{? = call sf_get_households_cursor}";

        try (Connection conn = DatabaseConfig.getConnection();
             CallableStatement stmt = conn.prepareCall(sql)) {

            stmt.registerOutParameter(1, OracleTypes.CURSOR);
            stmt.execute();

            try (ResultSet rs = (ResultSet) stmt.getObject(1)) {
                int rowCount = 0;
                while (rs.next()) {
                    Household household = new Household();
                    household.setHouseholdId(rs.getLong("household_id"));
                    household.setHouseholdNumber(rs.getString("household_number"));
                    household.setTypeOfResidence(rs.getString("type_of_residence"));
                    household.setStructureId(rs.getLong("structure_id"));
                    households.add(household);
                    rowCount++;
                }
                LOGGER.info("Retrieved " + rowCount + " households from cursor");
                logActivity("RETRIEVE", new Household(), null);
            }
        } catch (SQLException e) {
            LOGGER.severe("Error in getAllHouseholdsCursor: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
        return households;
    }

    // Retrieve record (Frontend)
    public List<Household> getHouseholdsByStructure(Long structureId) throws SQLException {
        List<Household> households = new ArrayList<>();
        String sql = "SELECT * FROM household WHERE structure_id = ? ORDER BY household_number";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, structureId);

            try (ResultSet rs = stmt.executeQuery()) {
                int rowCount = 0;
                while (rs.next()) {
                    households.add(mapResultSetToHousehold(rs));
                    rowCount++;
                }
                LOGGER.info("Retrieved " + rowCount + " households for structure_id: " + structureId);
                Household temp = new Household();
                temp.setStructureId(structureId);
                logActivity("RETRIEVE_BY_STRUCTURE", temp, null);
            }
        } catch (SQLException e) {
            LOGGER.severe("Error in getHouseholdsByStructure: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
        return households;
    }

    // Update record (Frontend)
    public void updateHousehold(Household household) throws SQLException {
        String sql = "UPDATE household SET household_number = ?, type_of_residence = ?, structure_id = ? " +
                "WHERE household_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, household.getHouseholdNumber());
            stmt.setString(2, household.getTypeOfResidence());
            stmt.setLong(3, household.getStructureId());
            stmt.setLong(4, household.getHouseholdId());

            int rowsAffected = stmt.executeUpdate();
            LOGGER.info("Updated " + rowsAffected + " household with ID: " + household.getHouseholdId());
            if (rowsAffected == 0) {
                throw new SQLException("No household found with ID: " + household.getHouseholdId());
            }
            logActivity("UPDATE", household, household.getHouseholdId());
        } catch (SQLException e) {
            LOGGER.severe("Error in updateHousehold: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
    }

    // Update using stored procedure
    public void updateHouseholdProcedure(Household household) throws SQLException {
        String sql = "{call sp_update_household(?, ?, ?, ?)}";

        try (Connection conn = DatabaseConfig.getConnection();
             CallableStatement stmt = conn.prepareCall(sql)) {

            stmt.setLong(1, household.getHouseholdId());
            stmt.setString(2, household.getHouseholdNumber());
            stmt.setString(3, household.getTypeOfResidence());
            stmt.setLong(4, household.getStructureId());

            stmt.execute();
            LOGGER.info("Updated household via procedure with ID: " + household.getHouseholdId());
            logActivity("UPDATE_PROC", household, household.getHouseholdId());
        } catch (SQLException e) {
            LOGGER.severe("Error in updateHouseholdProcedure: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
    }

    // Delete record (Frontend)
    public void deleteHousehold(Long householdId) throws SQLException {
        String sql = "DELETE FROM household WHERE household_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, householdId);
            int rowsAffected = stmt.executeUpdate();
            LOGGER.info("Deleted " + rowsAffected + " household with ID: " + householdId);
            if (rowsAffected == 0) {
                throw new SQLException("No household found with ID: " + householdId);
            }
            Household temp = new Household();
            temp.setHouseholdId(householdId);
            logActivity("DELETE", temp, householdId);
        } catch (SQLException e) {
            LOGGER.severe("Error in deleteHousehold: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
    }

    // Delete using stored procedure
    public void deleteHouseholdProcedure(Long householdId) throws SQLException {
        String sql = "{call sp_delete_household(?)}";

        try (Connection conn = DatabaseConfig.getConnection();
             CallableStatement stmt = conn.prepareCall(sql)) {

            stmt.setLong(1, householdId);
            stmt.execute();
            LOGGER.info("Deleted household via procedure with ID: " + householdId);
            Household temp = new Household();
            temp.setHouseholdId(householdId);
            logActivity("DELETE_PROC", temp, householdId);
        } catch (SQLException e) {
            LOGGER.severe("Error in deleteHouseholdProcedure: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
    }

    // Join query to get household with structure details
    public List<Map<String, Object>> getHouseholdsWithStructureDetails() throws SQLException {
        List<Map<String, Object>> results = new ArrayList<>();

        String sql = "SELECT h.household_id, h.household_number, h.type_of_residence, " +
                "s.structure_number, s.detailed_address, r.region_name, d.district_name " +
                "FROM household h " +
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
                row.put("household_id", rs.getLong("household_id"));
                row.put("household_number", rs.getString("household_number"));
                row.put("type_of_residence", rs.getString("type_of_residence"));
                row.put("structure_number", rs.getString("structure_number"));
                row.put("detailed_address", rs.getString("detailed_address"));
                row.put("region_name", rs.getString("region_name"));
                row.put("district_name", rs.getString("district_name"));
                results.add(row);
                rowCount++;
            }
            LOGGER.info("Retrieved " + rowCount + " rows for joined household data query");
            logActivity("RETRIEVE_JOIN", new Household(), null);
        } catch (SQLException e) {
            LOGGER.severe("Error in getHouseholdsWithStructureDetails: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
        return results;
    }

    // Retrieve activity logs
    public List<Map<String, Object>> getActivityLogs() throws SQLException {
        List<Map<String, Object>> logs = new ArrayList<>();
        String sql = "SELECT * FROM (" +
                "SELECT log_id, table_name, operation, record_id, user_name, " +
                "TO_CHAR(operation_date, 'DD-MON HH24:MI') as log_time, " +
                "SUBSTR(new_values, 1, 50) || '...' as values_preview " +
                "FROM user_activity_log " +
                "WHERE table_name = 'HOUSEHOLD' " +
                "ORDER BY log_id DESC" +
                ") WHERE ROWNUM <= 10";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Map<String, Object> log = new HashMap<>();
                log.put("log_id", rs.getLong("log_id"));
                log.put("table_name", rs.getString("table_name"));
                log.put("operation", rs.getString("operation"));
                log.put("record_id", rs.getLong("record_id"));
                log.put("user_name", rs.getString("user_name"));
                log.put("log_time", rs.getString("log_time"));
                log.put("values_preview", rs.getString("values_preview"));
                logs.add(log);
            }
            LOGGER.info("Retrieved " + logs.size() + " activity logs");
        } catch (SQLException e) {
            LOGGER.severe("Error retrieving activity logs: [SQLCode: " + e.getErrorCode() + "] " + e.getMessage());
            throw e;
        }
        return logs;
    }

    private Household mapResultSetToHousehold(ResultSet rs) throws SQLException {
        Household household = new Household();
        household.setHouseholdId(rs.getLong("household_id"));
        household.setHouseholdNumber(rs.getString("household_number"));
        household.setTypeOfResidence(rs.getString("type_of_residence"));
        household.setStructureId(rs.getLong("structure_id"));
        return household;
    }
}