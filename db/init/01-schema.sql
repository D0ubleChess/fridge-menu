SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS ingredient (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(60) NOT NULL,
    category VARCHAR(20) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_ingredient_name (name),
    CHECK (CHAR_LENGTH(TRIM(name)) > 0),
    CHECK (category IN ('蔬菜', '蛋奶', '主食', '豆制品', '水产', '肉类', '菌菇', '调味食材'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS recipe (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(20) NOT NULL,
    summary VARCHAR(255) NOT NULL,
    minutes SMALLINT UNSIGNED NOT NULL,
    steps JSON NOT NULL,
    cover_key VARCHAR(180) NOT NULL DEFAULT 'pantry.jpg',
    PRIMARY KEY (id),
    CHECK (CHAR_LENGTH(TRIM(name)) > 0),
    CHECK (CHAR_LENGTH(TRIM(category)) > 0),
    CHECK (minutes > 0),
    CHECK (JSON_TYPE(steps) = 'ARRAY' AND JSON_LENGTH(steps) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS recipe_ingredient (
    recipe_id INT UNSIGNED NOT NULL,
    ingredient_id INT UNSIGNED NOT NULL,
    amount VARCHAR(40) NOT NULL,
    PRIMARY KEY (recipe_id, ingredient_id),
    KEY ix_recipe_ingredient_ingredient (ingredient_id),
    CONSTRAINT fk_recipe_ingredient_recipe FOREIGN KEY (recipe_id)
        REFERENCES recipe (id) ON DELETE CASCADE,
    CONSTRAINT fk_recipe_ingredient_ingredient FOREIGN KEY (ingredient_id)
        REFERENCES ingredient (id) ON DELETE RESTRICT,
    CHECK (CHAR_LENGTH(TRIM(amount)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS admin_user (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_admin_username (username),
    CHECK (CHAR_LENGTH(TRIM(username)) > 0),
    CHECK (CHAR_LENGTH(TRIM(password_hash)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
