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
    public record RecipeChange(boolean saved, String previousCover) {}

    @FunctionalInterface
    private interface RecipeWrite {
        void execute(Connection conn) throws SQLException;
    }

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

    public boolean usesCover(String key) throws SQLException {
        try (Connection conn = source.getConnection();
             PreparedStatement query = conn.prepareStatement("SELECT 1 FROM recipe WHERE cover_key = ? LIMIT 1")) {
            query.setString(1, key);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next();
            }
        }
    }

    public RecipeChange deleteRecipe(long id) throws SQLException {
        return changeRecipe(id, conn -> {
            try (PreparedStatement query = conn.prepareStatement("DELETE FROM recipe WHERE id = ?")) {
                query.setLong(1, id);
                query.executeUpdate();
            }
        });
    }

    public RecipeChange saveRecipe(Long id, RecipeData data, String coverKey) throws SQLException {
        return changeRecipe(id, conn -> {
            long recipeId = writeRecipe(conn, id, data, coverKey);
            replacePortions(conn, recipeId, data.amounts());
        });
    }

    private RecipeChange changeRecipe(Long id, RecipeWrite write) throws SQLException {
        try (Connection conn = source.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 在同一事务内取到本次真正替换的封面，避免并发编辑时误删或遗漏图片。
                String previousCover = id == null ? null : lockCover(conn, id);
                if (id != null && previousCover == null) {
                    conn.rollback();
                    return new RecipeChange(false, null);
                }
                write.execute(conn);
                conn.commit();
                return new RecipeChange(true, previousCover);
            } catch (SQLException | RuntimeException exception) {
                conn.rollback();
                throw exception;
            }
        }
    }

    private String lockCover(Connection conn, long id) throws SQLException {
        try (PreparedStatement query = conn.prepareStatement("SELECT cover_key FROM recipe WHERE id = ? FOR UPDATE")) {
            query.setLong(1, id);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? rows.getString(1) : null;
            }
        }
    }

    private long writeRecipe(Connection conn, Long id, RecipeData data, String coverKey) throws SQLException {
        String sql = id == null
                ? """
                  INSERT INTO recipe (name, category, summary, minutes, steps, cover_key)
                  VALUES (?, ?, ?, ?, ?, COALESCE(?, DEFAULT(cover_key)))
                  """
                : """
                  UPDATE recipe SET name = ?, category = ?, summary = ?, minutes = ?, steps = ?,
                         cover_key = COALESCE(?, cover_key) WHERE id = ?
                  """;
        try (PreparedStatement query = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            query.setString(1, data.name());
            query.setString(2, data.category());
            query.setString(3, data.summary());
            query.setInt(4, data.minutes());
            query.setString(5, JSON.toJson(data.steps()));
            query.setString(6, coverKey);
            if (id != null) query.setLong(7, id);
            query.executeUpdate();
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
