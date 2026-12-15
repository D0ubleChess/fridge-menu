package dev.fridgemenu.web.admin;

import dev.fridgemenu.db.CatalogEditor.RecipeData;
import dev.fridgemenu.db.RecipeCatalog.Detail;
import dev.fridgemenu.db.RecipeCatalog.Ingredient;
import jakarta.servlet.http.HttpServletRequest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

public record RecipeForm(String name, String category, String summary, String minutes,
                         String steps, List<Line> lines) {
    public record Line(String ingredientId, String amount) {
        public boolean matches(long id) {
            return Long.toString(id).equals(ingredientId);
        }
    }

    static RecipeForm blank() {
        return new RecipeForm("", "", "", "", "", List.of(new Line("", "")));
    }

    static RecipeForm from(Detail detail) {
        var recipe = detail.info();
        var lines = detail.portions().stream()
                .map(item -> new Line(Long.toString(item.id()), item.amount())).toList();
        return new RecipeForm(recipe.name(), recipe.category(), recipe.summary(),
                Integer.toString(recipe.minutes()), String.join("\n", detail.steps()), lines);
    }

    static RecipeForm read(HttpServletRequest request) {
        String[] ids = request.getParameterValues("ingredientId");
        String[] amounts = request.getParameterValues("amount");
        List<Line> lines = new ArrayList<>();
        int idCount = ids == null ? 0 : ids.length;
        int amountCount = amounts == null ? 0 : amounts.length;
        for (int i = 0; i < Math.max(idCount, amountCount); i++) {
            lines.add(new Line(i < idCount ? ids[i] : "", i < amountCount ? amounts[i].strip() : ""));
        }
        if (lines.isEmpty()) lines.add(new Line("", ""));
        return new RecipeForm(AdminPages.text(request, "name"), AdminPages.text(request, "category"),
                AdminPages.text(request, "summary"), AdminPages.text(request, "minutes"),
                AdminPages.text(request, "steps"), lines);
    }

    String validationError(List<Ingredient> ingredients) {
        if (name.isBlank() || name.length() > 100) return "菜名需填写 1 至 100 个字。";
        if (category.isBlank() || category.length() > 20) return "菜品分类需填写 1 至 20 个字。";
        if (summary.length() > 255) return "简介最多 255 个字。";
        int time = minutes.matches("[0-9]{1,5}") ? Integer.parseInt(minutes) : 0;
        if (time < 1 || time > 65535) return "用时需填写 1 至 65535 之间的整数。";
        if (steps.isBlank()) return "请至少填写一个做法步骤。";
        Set<String> available = new HashSet<>();
        for (Ingredient item : ingredients) available.add(Long.toString(item.id()));
        Set<String> selected = new HashSet<>();
        for (Line line : lines) {
            if (!available.contains(line.ingredientId())) return "请为每一行选择有效的食材。";
            if (!selected.add(line.ingredientId())) return "同一种食材只需填写一次，请合并重复行。";
            if (line.amount().isBlank() || line.amount().length() > 40) return "每种食材的用量需填写 1 至 40 个字。";
        }
        return null;
    }

    RecipeData toData() {
        var amounts = new LinkedHashMap<Long, String>();
        for (Line line : lines) amounts.put(Long.parseLong(line.ingredientId()), line.amount());
        var instructions = steps.lines().map(String::strip).filter(step -> !step.isBlank()).toList();
        return new RecipeData(name, category, summary, Integer.parseInt(minutes), instructions, amounts);
    }
}
