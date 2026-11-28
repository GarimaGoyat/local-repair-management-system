package com.localrepair.dao;

import com.localrepair.config.DatabaseConnection;
import com.localrepair.model.ServiceProvider;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * All service-provider queries live here.
 */
public class ProviderDAO implements GenericDAO<ServiceProvider> {

    private static final String SELECT = """
            SELECT p.id AS provider_id, p.user_id, p.category_id, p.experience, p.service_price,
                   p.service_duration_minutes,
                   p.description, p.availability, u.name, u.email, u.password, u.phone, u.address,
                   u.created_at, c.category_name
            FROM providers p
            JOIN users u ON u.id = p.user_id
            JOIN service_categories c ON c.id = p.category_id
            """;

    @Override
    public Optional<ServiceProvider> findById(int id) throws SQLException {
        return one(SELECT + " WHERE p.id = ?", id);
    }

    public Optional<ServiceProvider> findByUserId(int userId) throws SQLException {
        return one(SELECT + " WHERE p.user_id = ?", userId);
    }

    public Optional<ServiceProvider> findByEmail(String email) throws SQLException {
        String sql = SELECT + " WHERE u.email = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(map(resultSet));
                }
                return Optional.empty();
            }
        }
    }

    @Override
    public List<ServiceProvider> findAll() throws SQLException {
        return list(SELECT + " ORDER BY u.name", statement -> {
        });
    }

    public List<ServiceProvider> searchAvailable(Integer categoryId, String keyword) throws SQLException {
        return search(categoryId, keyword, true);
    }

    public List<ServiceProvider> searchProviders(Integer categoryId, String keyword) throws SQLException {
        return search(categoryId, keyword, false);
    }

    private List<ServiceProvider> search(Integer categoryId, String keyword, boolean onlyAvailable) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT);
        sql.append(onlyAvailable ? " WHERE p.availability = 1" : " WHERE 1 = 1");
        List<Object> parameters = new ArrayList<>();
        if (categoryId != null) {
            sql.append(" AND p.category_id = ?");
            parameters.add(categoryId);
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(u.name) LIKE ? OR LOWER(c.category_name) LIKE ? OR LOWER(IFNULL(p.description, '')) LIKE ?)");
            String like = "%" + escapeLike(keyword.trim().toLowerCase()) + "%";
            parameters.add(like);
            parameters.add(like);
            parameters.add(like);
        }
        sql.append(" ORDER BY u.name");
        return list(sql.toString(), statement -> {
            for (int i = 0; i < parameters.size(); i++) {
                Object parameter = parameters.get(i);
                if (parameter instanceof Integer number) {
                    statement.setInt(i + 1, number);
                } else {
                    statement.setString(i + 1, String.valueOf(parameter));
                }
            }
        });
    }

    public int insert(Connection connection, ServiceProvider provider) throws SQLException {
        String sql = """
                INSERT INTO providers
                (user_id, category_id, experience, service_price, description, availability, service_duration_minutes)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, provider.getId());
            statement.setInt(2, provider.getCategoryId());
            statement.setInt(3, provider.getExperience());
            statement.setBigDecimal(4, provider.getServicePrice());
            statement.setString(5, provider.getDescription());
            statement.setBoolean(6, provider.isAvailable());
            statement.setInt(7, provider.getServiceDurationMinutes());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("The database did not return an id for the new provider.");
        }
    }

    public void update(Connection connection, ServiceProvider provider) throws SQLException {
        String sql = """
                UPDATE providers
                SET category_id = ?, experience = ?, service_price = ?, description = ?, availability = ?,
                    service_duration_minutes = ?
                WHERE id = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, provider.getCategoryId());
            statement.setInt(2, provider.getExperience());
            statement.setBigDecimal(3, provider.getServicePrice());
            statement.setString(4, provider.getDescription());
            statement.setBoolean(5, provider.isAvailable());
            statement.setInt(6, provider.getServiceDurationMinutes());
            statement.setInt(7, provider.getProviderId());
            statement.executeUpdate();
        }
    }

    public int countAll() throws SQLException {
        return count("SELECT COUNT(*) FROM providers");
    }

    public int countByCategory(int categoryId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM providers WHERE category_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, categoryId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    private Optional<ServiceProvider> one(String sql, int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(map(resultSet));
                }
                return Optional.empty();
            }
        }
    }

    private List<ServiceProvider> list(String sql, Binder binder) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<ServiceProvider> providers = new ArrayList<>();
                while (resultSet.next()) {
                    providers.add(map(resultSet));
                }
                return providers;
            }
        }
    }

    private int count(String sql) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return resultSet.getInt(1);
        }
    }

    private ServiceProvider map(ResultSet resultSet) throws SQLException {
        ServiceProvider provider = new ServiceProvider();
        provider.setProviderId(resultSet.getInt("provider_id"));
        provider.setId(resultSet.getInt("user_id"));
        provider.setCategoryId(resultSet.getInt("category_id"));
        provider.setExperience(resultSet.getInt("experience"));
        provider.setServicePrice(resultSet.getBigDecimal("service_price"));
        provider.setServiceDurationMinutes(resultSet.getInt("service_duration_minutes"));
        provider.setDescription(resultSet.getString("description"));
        provider.setAvailable(resultSet.getBoolean("availability"));
        provider.setName(resultSet.getString("name"));
        provider.setEmail(resultSet.getString("email"));
        provider.setPasswordHash(resultSet.getString("password"));
        provider.setPhone(resultSet.getString("phone"));
        provider.setAddress(resultSet.getString("address"));
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        provider.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        provider.setCategoryName(resultSet.getString("category_name"));
        return provider;
    }

    private String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement statement) throws SQLException;
    }
}
