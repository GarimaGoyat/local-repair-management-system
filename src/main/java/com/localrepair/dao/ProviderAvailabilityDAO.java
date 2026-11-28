package com.localrepair.dao;

import com.localrepair.config.DatabaseConnection;
import com.localrepair.model.AvailabilityWindow;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class ProviderAvailabilityDAO {

    public Map<DayOfWeek, AvailabilityWindow> findWeekly(int providerId) throws SQLException {
        String sql = """
                SELECT day_of_week, start_time, end_time
                FROM provider_weekly_availability
                WHERE provider_id = ?
                ORDER BY day_of_week
                """;
        Map<DayOfWeek, AvailabilityWindow> schedule = new EnumMap<>(DayOfWeek.class);
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, providerId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    DayOfWeek day = DayOfWeek.of(results.getInt("day_of_week"));
                    schedule.put(day, new AvailabilityWindow(
                            results.getTime("start_time").toLocalTime(),
                            results.getTime("end_time").toLocalTime()));
                }
            }
        }
        return schedule;
    }

    public Optional<AvailabilityWindow> findWindow(int providerId, DayOfWeek day) throws SQLException {
        String sql = """
                SELECT start_time, end_time
                FROM provider_weekly_availability
                WHERE provider_id = ? AND day_of_week = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, providerId);
            statement.setInt(2, day.getValue());
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    return Optional.empty();
                }
                return Optional.of(new AvailabilityWindow(
                        results.getTime("start_time").toLocalTime(),
                        results.getTime("end_time").toLocalTime()));
            }
        }
    }

    public void replaceWeekly(int providerId, Map<DayOfWeek, AvailabilityWindow> schedule) throws SQLException {
        String deleteSql = "DELETE FROM provider_weekly_availability WHERE provider_id = ?";
        String insertSql = """
                INSERT INTO provider_weekly_availability (provider_id, day_of_week, start_time, end_time)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement delete = connection.prepareStatement(deleteSql)) {
                    delete.setInt(1, providerId);
                    delete.executeUpdate();
                }
                try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    for (Map.Entry<DayOfWeek, AvailabilityWindow> entry : schedule.entrySet()) {
                        insert.setInt(1, providerId);
                        insert.setInt(2, entry.getKey().getValue());
                        insert.setTime(3, Time.valueOf(entry.getValue().start()));
                        insert.setTime(4, Time.valueOf(entry.getValue().end()));
                        insert.addBatch();
                    }
                    insert.executeBatch();
                }
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        }
    }

    public List<LocalDate> findUnavailableDates(int providerId) throws SQLException {
        String sql = """
                SELECT unavailable_date
                FROM provider_unavailable_dates
                WHERE provider_id = ?
                ORDER BY unavailable_date
                """;
        List<LocalDate> dates = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, providerId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    dates.add(results.getDate("unavailable_date").toLocalDate());
                }
            }
        }
        return dates;
    }

    public boolean isDateUnavailable(int providerId, LocalDate date) throws SQLException {
        String sql = "SELECT 1 FROM provider_unavailable_dates WHERE provider_id = ? AND unavailable_date = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, providerId);
            statement.setDate(2, Date.valueOf(date));
            try (ResultSet results = statement.executeQuery()) {
                return results.next();
            }
        }
    }

    public void addUnavailableDate(int providerId, LocalDate date) throws SQLException {
        String sql = "INSERT INTO provider_unavailable_dates (provider_id, unavailable_date) VALUES (?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, providerId);
            statement.setDate(2, Date.valueOf(date));
            statement.executeUpdate();
        }
    }

    public void removeUnavailableDate(int providerId, LocalDate date) throws SQLException {
        String sql = "DELETE FROM provider_unavailable_dates WHERE provider_id = ? AND unavailable_date = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, providerId);
            statement.setDate(2, Date.valueOf(date));
            statement.executeUpdate();
        }
    }

    public boolean hasOverlappingBooking(int providerId, LocalDate date, LocalTime start, LocalTime end)
            throws SQLException {
        String sql = """
                SELECT 1
                FROM bookings
                WHERE provider_id = ?
                  AND booking_date = ?
                  AND status IN ('PENDING', 'ACCEPTED', 'IN_PROGRESS')
                  AND booking_time < ?
                  AND ADDTIME(booking_time, SEC_TO_TIME(duration_minutes * 60)) > ?
                LIMIT 1
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, providerId);
            statement.setDate(2, Date.valueOf(date));
            statement.setTime(3, Time.valueOf(end));
            statement.setTime(4, Time.valueOf(start));
            try (ResultSet results = statement.executeQuery()) {
                return results.next();
            }
        }
    }

    public Set<Integer> findAvailableProviderIds(List<Integer> providerIds, LocalDate date, LocalTime start)
            throws SQLException {
        if (providerIds.isEmpty()) {
            return Set.of();
        }
        String placeholders = String.join(", ", java.util.Collections.nCopies(providerIds.size(), "?"));
        String sql = """
                SELECT p.id
                FROM providers p
                JOIN provider_weekly_availability w
                  ON w.provider_id = p.id AND w.day_of_week = ?
                LEFT JOIN provider_unavailable_dates d
                  ON d.provider_id = p.id AND d.unavailable_date = ?
                WHERE p.id IN (%s)
                  AND p.availability = 1
                  AND p.service_duration_minutes BETWEEN 15 AND 480
                  AND MOD(p.service_duration_minutes, 15) = 0
                  AND ? >= w.start_time
                  AND ADDTIME(?, SEC_TO_TIME(p.service_duration_minutes * 60)) <= w.end_time
                  AND ADDTIME(?, SEC_TO_TIME(p.service_duration_minutes * 60)) > ?
                  AND d.provider_id IS NULL
                  AND NOT EXISTS (
                      SELECT 1
                      FROM bookings b
                      WHERE b.provider_id = p.id
                        AND b.booking_date = ?
                        AND b.status IN ('PENDING', 'ACCEPTED', 'IN_PROGRESS')
                        AND b.booking_time < ADDTIME(?, SEC_TO_TIME(p.service_duration_minutes * 60))
                        AND ADDTIME(b.booking_time, SEC_TO_TIME(b.duration_minutes * 60)) > ?
                  )
                """.formatted(placeholders);
        Set<Integer> availableIds = new HashSet<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            int index = 1;
            statement.setInt(index++, date.getDayOfWeek().getValue());
            statement.setDate(index++, Date.valueOf(date));
            for (int providerId : providerIds) {
                statement.setInt(index++, providerId);
            }
            statement.setTime(index++, Time.valueOf(start));
            statement.setTime(index++, Time.valueOf(start));
            statement.setTime(index++, Time.valueOf(start));
            statement.setTime(index++, Time.valueOf(start));
            statement.setDate(index++, Date.valueOf(date));
            statement.setTime(index++, Time.valueOf(start));
            statement.setTime(index, Time.valueOf(start));
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    availableIds.add(results.getInt("id"));
                }
            }
        }
        return availableIds;
    }
}
