package com.localrepair.dao;

import com.localrepair.config.DatabaseConnection;
import com.localrepair.model.Booking;
import com.localrepair.model.BookingStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * All booking queries live here.
 */
public class BookingDAO implements GenericDAO<Booking> {

    private static final String BASE = """
            SELECT b.id, b.customer_id, b.provider_id, b.category_id, b.booking_date, b.booking_time,
                   b.address, b.problem_description, b.price, b.status, b.created_at,
                   b.duration_minutes,
                   cu.name AS customer_name, pu.name AS provider_name, c.category_name
            FROM bookings b
            JOIN users cu ON cu.id = b.customer_id
            JOIN providers p ON p.id = b.provider_id
            JOIN users pu ON pu.id = p.user_id
            JOIN service_categories c ON c.id = b.category_id
            """;

    @Override
    public Optional<Booking> findById(int id) throws SQLException {
        List<Booking> bookings = query(BASE + " WHERE b.id = ?", statement -> statement.setInt(1, id));
        if (bookings.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(bookings.get(0));
    }

    @Override
    public List<Booking> findAll() throws SQLException {
        return findAll(null);
    }

    public List<Booking> findAll(BookingStatus status) throws SQLException {
        String sql = BASE;
        if (status != null) {
            sql += " WHERE b.status = ?";
        }
        sql += " ORDER BY b.created_at DESC, b.id DESC";
        String query = sql;
        return query(query, statement -> {
            if (status != null) {
                statement.setString(1, status.name());
            }
        });
    }

    public List<Booking> findByCustomer(int customerId, BookingStatus status) throws SQLException {
        String sql = BASE + " WHERE b.customer_id = ?";
        if (status != null) {
            sql += " AND b.status = ?";
        }
        sql += " ORDER BY b.created_at DESC, b.id DESC";
        String query = sql;
        return query(query, statement -> {
            statement.setInt(1, customerId);
            if (status != null) {
                statement.setString(2, status.name());
            }
        });
    }

    public List<Booking> findByProvider(int providerId, BookingStatus status) throws SQLException {
        String sql = BASE + " WHERE b.provider_id = ?";
        if (status != null) {
            sql += " AND b.status = ?";
        }
        sql += " ORDER BY b.created_at DESC, b.id DESC";
        String query = sql;
        return query(query, statement -> {
            statement.setInt(1, providerId);
            if (status != null) {
                statement.setString(2, status.name());
            }
        });
    }

    public List<Booking> findRecent(int limit) throws SQLException {
        return query(BASE + " ORDER BY b.created_at DESC, b.id DESC LIMIT ?", statement -> statement.setInt(1, limit));
    }

    public int insert(Booking booking) throws SQLException {
        String sql = """
                INSERT INTO bookings
                (customer_id, provider_id, category_id, booking_date, booking_time, address, problem_description,
                 price, duration_minutes, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, booking.getCustomerId());
            statement.setInt(2, booking.getProviderId());
            statement.setInt(3, booking.getCategoryId());
            statement.setDate(4, Date.valueOf(booking.getBookingDate()));
            statement.setTime(5, Time.valueOf(booking.getBookingTime()));
            statement.setString(6, booking.getAddress());
            statement.setString(7, booking.getProblemDescription());
            statement.setBigDecimal(8, booking.getPrice());
            statement.setInt(9, booking.getDurationMinutes());
            statement.setString(10, booking.getStatus().name());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("The database did not return an id for the new booking.");
        }
    }

    public boolean updateStatus(int bookingId, BookingStatus expected, BookingStatus next) throws SQLException {
        String sql = "UPDATE bookings SET status = ? WHERE id = ? AND status = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, next.name());
            statement.setInt(2, bookingId);
            statement.setString(3, expected.name());
            return statement.executeUpdate() == 1;
        }
    }

    public int countAll() throws SQLException {
        return scalarInt("SELECT COUNT(*) FROM bookings");
    }

    public int countByCategory(int categoryId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM bookings WHERE category_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, categoryId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    public int countActiveOnDate(int providerId, LocalDate date) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM bookings
                WHERE provider_id = ? AND booking_date = ?
                  AND status IN ('PENDING', 'ACCEPTED', 'IN_PROGRESS')
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, providerId);
            statement.setDate(2, Date.valueOf(date));
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    public Map<BookingStatus, Integer> countByStatus() throws SQLException {
        Map<BookingStatus, Integer> counts = new EnumMap<>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) {
            counts.put(status, 0);
        }
        String sql = "SELECT status, COUNT(*) AS total FROM bookings GROUP BY status";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                counts.put(BookingStatus.fromDatabase(resultSet.getString("status")), resultSet.getInt("total"));
            }
        }
        return counts;
    }

    public BigDecimal sumCompletedRevenue() throws SQLException {
        String sql = "SELECT COALESCE(SUM(price), 0) AS revenue FROM bookings WHERE status = 'COMPLETED'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return money(resultSet.getBigDecimal("revenue"));
        }
    }

    public Map<String, BigDecimal> completedRevenueByCategory() throws SQLException {
        String sql = """
                SELECT c.category_name, COALESCE(SUM(b.price), 0) AS revenue
                FROM service_categories c
                LEFT JOIN bookings b ON b.category_id = c.id AND b.status = 'COMPLETED'
                GROUP BY c.id, c.category_name
                ORDER BY c.category_name
                """;
        Map<String, BigDecimal> revenue = new LinkedHashMap<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                revenue.put(resultSet.getString("category_name"), money(resultSet.getBigDecimal("revenue")));
            }
        }
        return revenue;
    }

    private int scalarInt(String sql) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return resultSet.getInt(1);
        }
    }

    private List<Booking> query(String sql, Binder binder) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Booking> bookings = new ArrayList<>();
                while (resultSet.next()) {
                    bookings.add(map(resultSet));
                }
                return bookings;
            }
        }
    }

    private Booking map(ResultSet resultSet) throws SQLException {
        Booking booking = new Booking();
        booking.setId(resultSet.getInt("id"));
        booking.setCustomerId(resultSet.getInt("customer_id"));
        booking.setProviderId(resultSet.getInt("provider_id"));
        booking.setCategoryId(resultSet.getInt("category_id"));
        booking.setBookingDate(resultSet.getDate("booking_date").toLocalDate());
        booking.setBookingTime(resultSet.getTime("booking_time").toLocalTime());
        booking.setAddress(resultSet.getString("address"));
        booking.setProblemDescription(resultSet.getString("problem_description"));
        booking.setPrice(resultSet.getBigDecimal("price"));
        booking.setDurationMinutes(resultSet.getInt("duration_minutes"));
        booking.setStatus(BookingStatus.fromDatabase(resultSet.getString("status")));
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        booking.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        booking.setCustomerName(resultSet.getString("customer_name"));
        booking.setProviderName(resultSet.getString("provider_name"));
        booking.setCategoryName(resultSet.getString("category_name"));
        return booking;
    }

    private BigDecimal money(BigDecimal value) {
        BigDecimal safe = value == null ? BigDecimal.ZERO : value;
        return safe.setScale(2, RoundingMode.HALF_UP);
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement statement) throws SQLException;
    }
}
