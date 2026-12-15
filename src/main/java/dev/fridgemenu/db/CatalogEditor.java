package dev.fridgemenu.db;

import com.google.gson.Gson;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

public final class CatalogEditor {
    public record RecipeData(String name, String category, String summary, int minutes,
                             List<String> steps, Map<Long, String> amounts) {}

    private static final Gson JSON = new Gson();
    private final DataSource source;

    public CatalogEditor(DataSource source) {
        this.source = source;
    }

    public boolean saveIngredient(Long id, String name, String category) throws SQLException {
        String sql = id == null
                ? "INSERT INTO ingredient (name, category) VALUES (?, ?)"
                : "UPDATE ingredient SET name = ?, category = ? WHERE id = ?";
        try (Connection conn = source.getConnection(); PreparedStatement query = conn.prepareStatement(sql)) {
            query.setString(1, name);
            query.setString(2, category);
            if (id != null) query.setLong(3, id);
            return query.executeUpdate() == 1;
        }
    }

    public boolean deleteIngredient(long id) throws SQLException {
        try (Connection conn = source.getConnection();
             PreparedStatement query = conn.prepareStatement("DELETE FROM ingredient WHERE id = ?")) {
            query.setLong(1, id);
            return query.executeUpdate() == 1;
        }
    }

    public boolean deleteRecipe(long id) throws SQLException {
        try (Connection conn = source.getConnection();
             PreparedStatement query = conn.prepareStatement("DELETE FROM recipe WHERE id = ?")) {
            query.setLong(1, id);
            return query.executeUpdate() == 1;
        }
    }

    public boolean saveRecipe(Long id, RecipeData data) throws SQLException {
        try (Connection conn = source.getConnection()) {
            conn.setAutoCommit(false);
            try {
                long recipeId = writeRecipe(conn, id, data);
                if (recipeId == 0) {
                    conn.rollback();
                    return false;
                }
                replacePortions(conn, recipeId, data.amounts());
                conn.commit();
                return true;
            } catch (SQLException | RuntimeException exception) {
                conn.rollback();
                throw exception;
            }
        }
    }

    private long writeRecipe(Connection conn, Long id, RecipeData data) throws SQLException {
        String sql = id == null
                ? "INSERT INTO recipe (name, category, summary, minutes, steps) VALUES (?, ?, ?, ?, ?)"
                : "UPDATE recipe SET name = ?, category = ?, summary = ?, minutes = ?, steps = ? WHERE id = ?";
        try (PreparedStatement query = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            query.setString(1, data.name());
            query.setString(2, data.category());
            query.setString(3, data.summary());
            query.setInt(4, data.minutes());
            query.setString(5, JSON.toJson(data.steps()));
            if (id != null) query.setLong(6, id);
            if (query.executeUpdate() == 0) return 0;
            if (id != null) return id;
            try (ResultSet keys = query.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("无法取得新增菜谱编号");
                return keys.getLong(1);
            }
        }
    }

    private void replacePortions(Connection conn, long recipeId, Map<Long, String> amounts) throws SQLException {
        try (PreparedStatement clear = conn.prepareStatement("DELETE FROM recipe_ingredient WHERE recipe_id = ?")) {
            clear.setLong(1, recipeId);
            clear.executeUpdate();
        }
        String sql = "INSERT INTO recipe_ingredient (recipe_id, ingredient_id, amount) VALUES (?, ?, ?)";
        try (PreparedStatement add = conn.prepareStatement(sql)) {
            add.setLong(1, recipeId);
            for (var portion : amounts.entrySet()) {
                add.setLong(2, portion.getKey());
                add.setString(3, portion.getValue());
                add.addBatch();
            }
            add.executeBatch();
        }
    }
}
