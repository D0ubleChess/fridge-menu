SET NAMES utf8mb4;
START TRANSACTION;

-- 只向空的菜谱库写入整套样例。已有数据时保留其 ID、编辑结果和删除记录。
SET @seed_empty = NOT EXISTS (SELECT 1 FROM ingredient)
              AND NOT EXISTS (SELECT 1 FROM recipe)
              AND NOT EXISTS (SELECT 1 FROM recipe_ingredient);

INSERT INTO ingredient (id, name, category)
SELECT id, name, category FROM (VALUES
    ROW(1, '鸡蛋', '蛋奶'),       ROW(2, '番茄', '蔬菜'),
    ROW(3, '挂面', '主食'),       ROW(4, '青椒', '蔬菜'),
    ROW(5, '土豆', '蔬菜'),       ROW(6, '胡萝卜', '蔬菜'),
    ROW(7, '米饭', '主食'),       ROW(8, '玉米粒', '蔬菜'),
    ROW(9, '青豆', '蔬菜'),       ROW(10, '西兰花', '蔬菜'),
    ROW(11, '香菇', '菌菇'),      ROW(12, '豆腐', '豆制品'),
    ROW(13, '紫菜', '水产'),      ROW(14, '虾仁', '水产'),
    ROW(15, '小葱', '调味食材'),  ROW(16, '鸡胸肉', '肉类'),
    ROW(17, '黄瓜', '蔬菜'),      ROW(18, '蒜', '调味食材'),
    ROW(19, '南瓜', '蔬菜'),      ROW(20, '燕麦片', '主食')
) AS sample(id, name, category)
WHERE @seed_empty;

INSERT INTO recipe (id, name, category, summary, minutes, steps, cover_key)
SELECT id, name, category, summary, minutes, steps, cover_key FROM (VALUES
    ROW(1, '番茄炒蛋', '家常小炒', '先把鸡蛋炒成软块，再裹上番茄汁。', 12,
        JSON_ARRAY('番茄切块，鸡蛋加少许盐打散。', '热锅放油，倒入蛋液，凝成大块后盛出。', '用锅中余油把番茄炒出汁，倒回鸡蛋，翻匀后调盐。'), 'tomato-eggs.jpg'),
    ROW(2, '番茄鸡蛋面', '面饭主食', '番茄汤底配炒蛋和细挂面。', 18,
        JSON_ARRAY('番茄切小块，鸡蛋打散后用油炒熟，先盛出。', '翻炒番茄至出汁，加水煮沸后下挂面。', '按面条包装标示的时间煮熟，加入炒蛋，再次煮沸后调盐。'), 'tomato-egg-noodles.jpg'),
    ROW(3, '青椒炒蛋', '家常小炒', '脆嫩青椒配金黄蛋块。', 10,
        JSON_ARRAY('青椒去籽切条，鸡蛋加少许盐打散。', '热锅放油，倒入蛋液炒熟后盛出。', '翻炒青椒至断生，加入蛋块和少许盐拌匀。'), 'pepper-eggs.jpg'),
    ROW(4, '青椒土豆丝', '家常小炒', '两种蔬菜切成细丝，同锅快炒。', 15,
        JSON_ARRAY('土豆去皮切细丝，用清水漂去表面淀粉并沥干，青椒切丝。', '热锅放油，先炒土豆丝，加少量水翻炒至熟。', '加入青椒丝翻炒至断生，加盐拌匀。'), 'pepper-potatoes.jpg'),
    ROW(5, '三色蛋炒饭', '面饭主食', '胡萝卜、玉米和青豆拌入米饭，最后加炒蛋。', 18,
        JSON_ARRAY('胡萝卜切丁，与玉米粒、青豆一起煮熟后沥干。', '鸡蛋打散入油锅炒熟，拨到一边，加入蔬菜丁炒匀。', '加入熟米饭，边翻边压散，炒至全锅热透后调盐。'), 'vegetable-egg-rice.jpg'),
    ROW(6, '西兰花炒香菇', '家常小炒', '切片鲜香菇搭配小朵西兰花和蒜末。', 16,
        JSON_ARRAY('西兰花切小朵焯水沥干，香菇切片，蒜切末。', '热油炒香蒜末，加入香菇翻炒至熟。', '加入西兰花和少量水炒透，用盐调味。'), 'broccoli-shiitake.jpg'),
    ROW(7, '番茄豆腐汤', '汤羹', '用炒软的番茄做汤底，保留豆腐整块的口感。', 15,
        JSON_ARRAY('番茄切小块，豆腐切成容易入口的小方块。', '锅内放少量油炒软番茄，加水煮开。', '沿锅边放入豆腐，小火煮透后调盐。'), 'tomato-tofu-soup.jpg'),
    ROW(8, '虾仁紫菜蛋花汤', '汤羹', '虾仁配紫菜，出锅前淋蛋液和撒葱花。', 15,
        JSON_ARRAY('虾仁去虾线，小葱切碎，鸡蛋打散。', '水沸后加入虾仁，将其煮至中心熟透，再放紫菜。', '把蛋液细细淋入沸汤，等蛋花凝固，放葱花和盐。'), 'shrimp-seaweed-soup.jpg'),
    ROW(9, '黄瓜炒鸡丁', '家常小炒', '鸡胸肉切小丁，与黄瓜同炒。', 20,
        JSON_ARRAY('黄瓜、鸡胸肉分别切丁，蒜切末。', '油锅中炒香蒜末，放入鸡丁翻炒，加少量水焖至中心熟透。', '放入黄瓜丁，加盐后翻炒片刻。'), 'cucumber-chicken.jpg'),
    ROW(10, '南瓜燕麦粥', '面饭主食', '南瓜煮软压碎，让燕麦粥带上自然甜味。', 20,
        JSON_ARRAY('南瓜去皮去瓤，切成小块。', '南瓜加水煮至能用勺背压碎，轻压出部分南瓜泥。', '加入燕麦片，按包装标示的时间小火煮熟，期间搅拌。'), 'pumpkin-oatmeal.jpg'),
    ROW(11, '清汤鸡蛋面', '面饭主食', '一碗清汤挂面，配一只荷包蛋。', 12,
        JSON_ARRAY('水烧至微沸，鸡蛋先打入小碗，再轻轻滑入锅中。', '小火煮至蛋白定形后下挂面，轻轻拨散。', '待面条和荷包蛋均熟透，加盐和几滴油即可出锅。'), 'clear-egg-noodles.jpg'),
    ROW(12, '蒜香西兰花虾仁', '家常小炒', '西兰花和虾仁快炒，蒜末提供香气。', 18,
        JSON_ARRAY('西兰花切小朵焯水沥干，虾仁去虾线，蒜切末。', '热油炒香蒜末，放入虾仁，加少量水炒至中心熟透。', '倒入西兰花，翻炒均匀后加盐调味。'), 'garlic-broccoli-shrimp.jpg')
) AS sample(id, name, category, summary, minutes, steps, cover_key)
WHERE @seed_empty;

INSERT INTO recipe_ingredient (recipe_id, ingredient_id, amount)
SELECT recipe_id, ingredient_id, amount FROM (VALUES
    -- 番茄炒蛋、番茄鸡蛋面、青椒炒蛋
    ROW(1, 1, '2 个'), ROW(1, 2, '2 个'),
    ROW(2, 1, '1 个'), ROW(2, 2, '1 个'), ROW(2, 3, '80 克'),
    ROW(3, 4, '2 个'), ROW(3, 1, '2 个'),
    -- 青椒土豆丝、三色蛋炒饭、西兰花炒香菇
    ROW(4, 4, '1 个'), ROW(4, 5, '1 个'),
    ROW(5, 7, '1 碗'), ROW(5, 1, '1 个'), ROW(5, 6, '半根'), ROW(5, 8, '30 克'), ROW(5, 9, '30 克'),
    ROW(6, 10, '150 克'), ROW(6, 11, '4 朵'), ROW(6, 18, '1 瓣'),
    -- 番茄豆腐汤、虾仁紫菜蛋花汤、黄瓜炒鸡丁
    ROW(7, 2, '1 个'), ROW(7, 12, '150 克'),
    ROW(8, 14, '80 克'), ROW(8, 13, '3 克'), ROW(8, 1, '1 个'), ROW(8, 15, '1 根'),
    ROW(9, 16, '150 克'), ROW(9, 17, '1 根'), ROW(9, 18, '1 瓣'),
    -- 南瓜燕麦粥、清汤鸡蛋面、蒜香西兰花虾仁
    ROW(10, 19, '150 克'), ROW(10, 20, '40 克'),
    ROW(11, 3, '80 克'), ROW(11, 1, '1 个'),
    ROW(12, 10, '150 克'), ROW(12, 14, '100 克'), ROW(12, 18, '1 瓣')
) AS sample(recipe_id, ingredient_id, amount)
WHERE @seed_empty;

COMMIT;
