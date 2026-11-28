package com.localrepair.dao;

import com.localrepair.config.DatabaseConnection;
import com.localrepair.model.ServiceCategory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * All service-category queries live here.
 */
public class ServiceCategoryDAO implements GenericDAO<ServiceCategory> {

    @Override
    public Optional<ServiceCategory> findById(int id) throws SQLException {
        String sql = "SELECT id, category_name, description FROM service_categories WHERE id = ?";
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

    public Optional<ServiceCategory> findByName(String name) throws SQLException {
        String sql = "SELECT id, category_name, description FROM service_categories WHERE LOWER(category_name) = LOWER(?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(map(resultSet));
                }
                return Optional.empty();
            }
        }
    }

    @Override
    public List<ServiceCategory> findAll() throws SQLException {
        String sql = "SELECT id, category_name, description FROM service_categories ORDER BY category_name";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<ServiceCategory> categories = new ArrayList<>();
            while (resultSet.next()) {
                categories.add(map(resultSet));
            }
            return categories;
        }
    }

    public int insert(ServiceCategory category) throws SQLException {
        String sql = "INSERT INTO service_categories (category_name, description) VALUES (?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, category.getCategoryName());
            statement.setString(2, category.getDescription());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("The database did not return an id for the new category.");
        }
    }

    public void update(ServiceCategory category) throws SQLException {
        String sql = "UPDATE service_categories SET category_name = ?, description = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, category.getCategoryName());
            statement.setString(2, category.getDescription());
            statement.setInt(3, category.getId());
            statement.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM service_categories WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    private ServiceCategory map(ResultSet resultSet) throws SQLException {
        ServiceCategory category = new ServiceCategory();
        category.setId(resultSet.getInt("id"));
        category.setCategoryName(resultSet.getString("category_name"));
        category.setDescription(resultSet.getString("description"));
        return category;
    }
}
