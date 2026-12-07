package vanier.conference_management_system.dao;

import vanier.conference_management_system.database.DataAccessException;
import vanier.conference_management_system.database.Database;
import vanier.conference_management_system.model.Conference;
import vanier.conference_management_system.model.ConferenceStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Reads and writes conference records in SQLite. */
public class ConferenceDao {

    private static final Logger LOGGER = Logger.getLogger(ConferenceDao.class.getName());
    private static final String INSERT = "INSERT INTO conferences (title, description, venue, start_date, start_time, end_date, end_time, " + "registration_open_date, registration_close_date, capacity, status) " + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String SELECT_BY_ID = "SELECT * FROM conferences WHERE conference_id = ?";
    private static final String SELECT_ALL = "SELECT * FROM conferences ORDER BY start_date";
    private static final String SELECT_BY_STATUS = "SELECT * FROM conferences WHERE status = ? ORDER BY start_date";
    private static final String UPDATE = "UPDATE conferences SET title = ?, description = ?, venue = ?, start_date = ?, start_time = ?, end_date = ?, end_time = ?, " + " registration_open_date = ?, registration_close_date = ?, capacity = ?, status = ? " + "WHERE conference_id = ?";
    private static final String UPDATE_STATUS = "UPDATE conferences SET status = ? WHERE conference_id = ?";
    private static final String DELETE = "DELETE FROM conferences WHERE conference_id = ?";

    public Conference create(Conference conference) {
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            setFields(ps, conference);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    conference.setConferenceId(keys.getInt(1));
                }
            }
            return conference;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not create conference " + conference.getTitle(), e);
            throw new DataAccessException("Could not create conference", e);
        }
    }

    public Optional<Conference> findById(int conferenceId) {
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(SELECT_BY_ID)) {
            ps.setInt(1, conferenceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not find conference " + conferenceId, e);
            throw new DataAccessException("Could not find conference", e);
        }
    }

    public List<Conference> findAll() {
        List<Conference> conferences = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                conferences.add(mapRow(rs));
            }
            return conferences;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not list conferences", e);
            throw new DataAccessException("Could not list conferences", e);
        }
    }

    public List<Conference> findByStatus(ConferenceStatus status) {
        List<Conference> conferences = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(SELECT_BY_STATUS)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    conferences.add(mapRow(rs));
                }
            }
            return conferences;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not list conferences with status " + status, e);
            throw new DataAccessException("Could not list conferences", e);
        }
    }

    public boolean update(Conference conference) {
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(UPDATE)) {
            setFields(ps, conference);
            ps.setInt(12, conference.getConferenceId());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not update conference " + conference.getConferenceId(), e);
            throw new DataAccessException("Could not update conference", e);
        }
    }

    public boolean updateSafely(Conference conference) {
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int confirmed;
                try (PreparedStatement ps = connection.prepareStatement(
                        "SELECT COUNT(*) FROM registrations "
                                + "WHERE conference_id = ? AND status = 'CONFIRMED'")) {
                    ps.setInt(1, conference.getConferenceId());
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        confirmed = rs.getInt(1);
                    }
                }
                if (conference.getCapacity() < confirmed) {
                    throw new IllegalStateException(
                            "Capacity cannot be lower than the number of confirmed participants.");
                }
                if (conference.getStatus() == ConferenceStatus.OPEN
                        && confirmed == conference.getCapacity()) {
                    conference.setStatus(ConferenceStatus.FULL);
                } else if (conference.getStatus() == ConferenceStatus.FULL
                        && confirmed < conference.getCapacity()) {
                    conference.setStatus(ConferenceStatus.OPEN);
                }
                try (PreparedStatement ps = connection.prepareStatement(UPDATE)) {
                    setFields(ps, conference);
                    ps.setInt(12, conference.getConferenceId());
                    boolean updated = ps.executeUpdate() == 1;
                    connection.commit();
                    return updated;
                }
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                if (e instanceof SQLException se) {
                    throw new DataAccessException("Could not safely update conference", se);
                }
                throw (RuntimeException) e;
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not safely update conference " + conference.getConferenceId(), e);
            throw new DataAccessException("Could not safely update conference", e);
        }
    }

    public boolean updateStatus(int conferenceId, ConferenceStatus status) {
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(UPDATE_STATUS)) {
            ps.setString(1, status.name());
            ps.setInt(2, conferenceId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not update status of conference " + conferenceId, e);
            throw new DataAccessException("Could not update conference status", e);
        }
    }

    public boolean delete(int conferenceId) {
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(DELETE)) {
            ps.setInt(1, conferenceId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not delete conference " + conferenceId, e);
            throw new DataAccessException("Could not delete conference", e);
        }
    }

    public boolean deleteIfNoActiveRegistrations(int conferenceId) {
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement ps = connection.prepareStatement(
                        "SELECT COUNT(*) FROM registrations WHERE conference_id = ? "
                                + "AND status IN ('CONFIRMED', 'WAITLISTED')")) {
                    ps.setInt(1, conferenceId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) > 0) {
                            throw new IllegalStateException(
                                    "Cannot delete a conference with confirmed participants or a waiting list.");
                        }
                    }
                }
                try (PreparedStatement ps = connection.prepareStatement(DELETE)) {
                    ps.setInt(1, conferenceId);
                    boolean deleted = ps.executeUpdate() == 1;
                    connection.commit();
                    return deleted;
                }
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                if (e instanceof SQLException se) {
                    throw new DataAccessException("Could not safely delete conference", se);
                }
                throw (RuntimeException) e;
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not safely delete conference " + conferenceId, e);
            throw new DataAccessException("Could not safely delete conference", e);
        }
    }

    private void setFields(PreparedStatement ps, Conference c) throws SQLException {
        ps.setString(1, c.getTitle());
        ps.setString(2, c.getDescription());
        ps.setString(3, c.getVenue());
        ps.setString(4, c.getStartDate().toString());
        ps.setString(5, c.getStartTime().toString());
        ps.setString(6, c.getEndDate().toString());
        ps.setString(7, c.getEndTime().toString());
        ps.setString(8, c.getRegistrationOpenDate().toString());
        ps.setString(9, c.getRegistrationCloseDate().toString());
        ps.setInt(10, c.getCapacity());
        ps.setString(11, c.getStatus().name());
    }

    private Conference mapRow(ResultSet rs) throws SQLException {
        Conference c = new Conference();
        c.setConferenceId(rs.getInt("conference_id"));
        c.setTitle(rs.getString("title"));
        c.setDescription(rs.getString("description"));
        c.setVenue(rs.getString("venue"));
        c.setStartDate(LocalDate.parse(rs.getString("start_date")));
        c.setStartTime(java.time.LocalTime.parse(rs.getString("start_time")));
        c.setEndDate(LocalDate.parse(rs.getString("end_date")));
        c.setEndTime(java.time.LocalTime.parse(rs.getString("end_time")));
        c.setRegistrationOpenDate(LocalDate.parse(rs.getString("registration_open_date")));
        c.setRegistrationCloseDate(LocalDate.parse(rs.getString("registration_close_date")));
        c.setCapacity(rs.getInt("capacity"));
        c.setStatus(ConferenceStatus.valueOf(rs.getString("status")));
        c.setCreatedAt(rs.getString("created_at"));
        return c;
    }
}