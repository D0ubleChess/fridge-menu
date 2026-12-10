package dev.fridgemenu.db;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class RecipeCatalog {
    public record Ingredient(long id, String name, String category) {}
    public record Recipe(long id, String name, String category, int minutes, String coverKey,
                         List<Ingredient> ingredients) {
        public String ingredientIds() {
            return ingredients.stream().map(item -> Long.toString(item.id())).collect(Collectors.joining(","));
        }
    }
    public record Match(long id, String name, String category, int minutes, String coverKey,
                        Ingredient missingIngredient) {}
    public record Matches(List<Match> ready, List<Match> almost) {}

    private final DataSource source;

    public RecipeCatalog(DataSource source) {
        this.source = source;
    }

    public List<Ingredient> ingredients() throws SQLException {
        List<Ingredient> items = new ArrayList<>();
        try (Connection conn = source.getConnection(); Statement query = conn.createStatement();
             ResultSet rows = query.executeQuery("SELECT id, name, category FROM ingredient ORDER BY id")) {
            while (rows.next()) {
                items.add(new Ingredient(rows.getLong("id"), rows.getString("name"), rows.getString("category")));
            }
        }
        return items;
    }

    public List<Recipe> recipes() throws SQLException {
        String sql = """
                SELECT r.id, r.name, r.category, r.minutes, r.cover_key,
                       i.id AS ingredient_id, i.name AS ingredient_name, i.category AS ingredient_category
                FROM recipe r
                JOIN recipe_ingredient ri ON ri.recipe_id = r.id
                JOIN ingredient i ON i.id = ri.ingredient_id
                ORDER BY r.minutes, r.id, i.id
                """;
        List<Recipe> recipes = new ArrayList<>();
        try (Connection conn = source.getConnection(); Statement query = conn.createStatement();
             ResultSet rows = query.executeQuery(sql)) {
            Recipe recipe = null;
            while (rows.next()) {
                long id = rows.getLong("id");
                if (recipe == null || recipe.id() != id) {
                    recipe = new Recipe(id, rows.getString("name"), rows.getString("category"),
                            rows.getInt("minutes"), rows.getString("cover_key"), new ArrayList<>());
                    recipes.add(recipe);
                }
                recipe.ingredients().add(new Ingredient(rows.getLong("ingredient_id"),
                        rows.getString("ingredient_name"), rows.getString("ingredient_category")));
            }
        }
        return recipes;
    }

    public Matches matches(Set<Long> selected) throws SQLException {
        List<Match> ready = new ArrayList<>();
        List<Match> almost = new ArrayList<>();
        if (selected.isEmpty()) return new Matches(ready, almost);
        for (Recipe recipe : recipes()) {
            List<Ingredient> missing = recipe.ingredients().stream()
                    .filter(item -> !selected.contains(item.id())).limit(2).toList();
            if (missing.size() > 1) continue;
            Ingredient needed = missing.isEmpty() ? null : missing.get(0);
            Match match = new Match(recipe.id(), recipe.name(), recipe.category(), recipe.minutes(),
                    recipe.coverKey(), needed);
            if (needed == null) {
                ready.add(match);
            } else {
                almost.add(match);
            }
        }
        return new Matches(ready, almost);
    }
}
