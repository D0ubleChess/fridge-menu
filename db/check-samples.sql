-- 样例验收：冰箱中有鸡蛋和番茄。把“挂面”加入 IN 列表可对照买齐后的结果。
SET NAMES utf8mb4;
WITH fridge AS (
    SELECT id FROM ingredient WHERE name IN ('鸡蛋', '番茄')
)
SELECT r.name AS recipe_name,
       COUNT(*) - COUNT(f.id) AS missing_count,
       GROUP_CONCAT(CASE WHEN f.id IS NULL THEN i.name END
                    ORDER BY i.id SEPARATOR '、') AS missing_ingredients
FROM recipe AS r
JOIN recipe_ingredient AS ri ON ri.recipe_id = r.id
JOIN ingredient AS i ON i.id = ri.ingredient_id
LEFT JOIN fridge AS f ON f.id = i.id
GROUP BY r.id, r.name, r.minutes
ORDER BY missing_count, r.minutes, r.id;
