CREATE TABLE users
(
    user_id                BIGINT UNSIGNED   NOT NULL AUTO_INCREMENT,
    first_name             VARCHAR(100)      NOT NULL,
    last_name              VARCHAR(100)      NOT NULL,
    email                  VARCHAR(255)      NOT NULL,
    password               VARCHAR(255)      NOT NULL,
    role                   VARCHAR(50)       NOT NULL,
    authentication_version SMALLINT UNSIGNED NOT NULL DEFAULT 0,
    avatar_key             VARCHAR(255)      NULL,
    avatar_url             VARCHAR(512)      NULL,
    avatar_updated_at      TIMESTAMP(6)      NULL,
    email_verified_at      TIMESTAMP(6)      NULL,
    password_changed_at    TIMESTAMP(6)      NULL,

    CONSTRAINT pk_users_user_id PRIMARY KEY (user_id),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_role CHECK (role IN ('USER', 'ADMIN'))
);

CREATE TABLE user_action_tokens
(
    action_id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id     BIGINT UNSIGNED NOT NULL,
    type        VARCHAR(32)     NOT NULL,
    jti         VARCHAR(36)     NOT NULL,
    token_hash  VARCHAR(100)    NOT NULL,
    status      VARCHAR(16)     NOT NULL,
    issued_at   TIMESTAMP(6)    NOT NULL,
    expires_at  TIMESTAMP(6)    NOT NULL,
    consumed_at TIMESTAMP(6)    NULL,
    ip_address  VARCHAR(64)     NULL,
    user_agent  VARCHAR(255)    NULL,

    CONSTRAINT pk_uat_action_id PRIMARY KEY (action_id),
    CONSTRAINT fk_uat_user_id FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT ck_uat_type CHECK (type IN ('VERIFY_EMAIL', 'RESET_PASSWORD', 'CHANGE_EMAIL', 'MFA_EMAIL')),
    CONSTRAINT uq_uat_jti UNIQUE KEY (jti),
    CONSTRAINT ck_uat_status CHECK (status IN ('PENDING', 'USED', 'EXPIRED', 'REVOKED')),

    INDEX idx_uat_user_id_status (user_id, status),
    INDEX idx_uat_status_expires_at (status, expires_at)
);

CREATE TABLE sessions
(
    session_id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id      BIGINT UNSIGNED NOT NULL,
    type         VARCHAR(16)     NOT NULL,
    jti          VARCHAR(36)     NOT NULL,
    token_hash   VARCHAR(100)    NOT NULL,
    status       VARCHAR(16)     NOT NULL,
    issued_at    TIMESTAMP(6)    NOT NULL,
    expires_at   TIMESTAMP(6)    NOT NULL,
    replaced_by  BIGINT UNSIGNED NULL,
    user_agent   VARCHAR(255)    NULL,
    ip_address   VARCHAR(64)     NULL,
    last_used_at TIMESTAMP(6)    NULL,

    CONSTRAINT pk_sessions_session_id PRIMARY KEY (session_id),
    CONSTRAINT fk_sessions_user_id FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT ck_sessions_type CHECK (type IN ('REFRESH')),
    CONSTRAINT uq_sessions_jti UNIQUE KEY (jti),
    CONSTRAINT ck_sessions_status CHECK (status IN ('ACTIVE', 'REVOKED', 'EXPIRED', 'REUSED')),
    CONSTRAINT fk_sessions_replaced_by FOREIGN KEY (replaced_by) REFERENCES sessions (session_id) ON DELETE SET NULL,

    INDEX idx_sessions_user_id_status (user_id, status),
    INDEX idx_sessions_status_expires_at (status, expires_at)
);

CREATE TABLE categories
(
    category_id        BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    slug               VARCHAR(255)    NOT NULL,
    title              VARCHAR(255)    NOT NULL,
    description        TEXT            NULL,
    parent_category_id BIGINT UNSIGNED NULL,
    created_at         TIMESTAMP(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_categories_category_id PRIMARY KEY (category_id),
    CONSTRAINT uq_categories_slug UNIQUE (slug),
    CONSTRAINT uq_categories_title UNIQUE (title),
    CONSTRAINT fk_categories_parent_category_id FOREIGN KEY (parent_category_id) REFERENCES categories (category_id) ON DELETE SET NULL,

    INDEX idx_categories_parent_category_id (parent_category_id)
);

CREATE TABLE images
(
    image_id    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    storage_key VARCHAR(255)    NOT NULL,
    mime_type   VARCHAR(64)     NOT NULL,
    width       INT UNSIGNED    NOT NULL,
    height      INT UNSIGNED    NOT NULL,
    bytes       BIGINT UNSIGNED NOT NULL,
    sha256      VARCHAR(64)     NOT NULL,
    created_at  TIMESTAMP(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_images_image_id PRIMARY KEY (image_id),
    CONSTRAINT uq_images_storage_key UNIQUE (storage_key),
    CONSTRAINT uq_images_sha256_width_height UNIQUE (sha256, width, height),

    INDEX idx_images_sha256 (sha256),
    INDEX idx_images_width_height (width, height)
);

CREATE TABLE recipes
(
    recipe_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    slug          VARCHAR(255)    NOT NULL,
    title         VARCHAR(255)    NOT NULL,
    total_minutes INT UNSIGNED    NOT NULL,
    description   TEXT            NULL,
    main_image_id BIGINT UNSIGNED NULL,
    status        VARCHAR(16)     NOT NULL DEFAULT 'PUBLISHED',
    category_id   BIGINT UNSIGNED NULL,
    created_at    TIMESTAMP(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    TIMESTAMP(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_recipes_recipe_id PRIMARY KEY (recipe_id),
    CONSTRAINT uq_recipes_slug UNIQUE (slug),
    CONSTRAINT fk_recipes_main_image_id FOREIGN KEY (main_image_id) REFERENCES images (image_id),
    CONSTRAINT ck_recipes_status CHECK (status IN ('DRAFT', 'PUBLISHED')),
    CONSTRAINT fk_recipes_category_id FOREIGN KEY (category_id) REFERENCES categories (category_id) ON DELETE SET NULL,

    INDEX idx_recipes_title (title),
    INDEX idx_recipes_status (status),
    INDEX idx_recipes_main_image_id (main_image_id),
    INDEX idx_recipes_category_id (category_id)
);

CREATE TABLE recipe_steps
(
    step_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    recipe_id   BIGINT UNSIGNED NOT NULL,
    step_number INT UNSIGNED    NOT NULL,
    text        TEXT            NULL,
    image_id    BIGINT UNSIGNED NULL,
    created_at  TIMESTAMP(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_recipe_steps_step_id PRIMARY KEY (step_id),
    CONSTRAINT uq_recipe_steps_recipe_id_step_number UNIQUE (recipe_id, step_number),
    CONSTRAINT fk_recipe_steps_recipe_id FOREIGN KEY (recipe_id) REFERENCES recipes (recipe_id) ON DELETE CASCADE,
    CONSTRAINT fk_recipe_steps_image_id FOREIGN KEY (image_id) REFERENCES images (image_id),

    INDEX idx_recipe_steps_recipe_id (recipe_id),
    INDEX idx_recipe_steps_image_id (image_id)
);

CREATE TABLE ingredients
(
    ingredient_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    title         VARCHAR(255)    NOT NULL,
    created_at    TIMESTAMP(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_ingredients_ingredient_id PRIMARY KEY (ingredient_id),
    CONSTRAINT uq_ingredients_title UNIQUE (title)
);

CREATE TABLE recipe_ingredients
(
    recipe_id     BIGINT UNSIGNED NOT NULL,
    ingredient_id BIGINT UNSIGNED NOT NULL,
    amount        DECIMAL(10, 3)  NULL,
    unit          VARCHAR(32)     NULL,
    note          VARCHAR(255)    NULL,
    position      INT UNSIGNED    NOT NULL DEFAULT 0,

    CONSTRAINT pk_recipe_ingredients PRIMARY KEY (recipe_id, ingredient_id, position),
    CONSTRAINT fk_recipe_ingredients_recipe_id FOREIGN KEY (recipe_id) REFERENCES recipes (recipe_id) ON DELETE CASCADE,
    CONSTRAINT fk_recipe_ingredients_ingredient_id FOREIGN KEY (ingredient_id) REFERENCES ingredients (ingredient_id),
    CONSTRAINT ck_recipe_ingredients_amount CHECK (amount IS NULL OR amount >= 0),

    INDEX idx_recipe_ingredients_recipe_id (recipe_id),
    INDEX idx_recipe_ingredients_ingredient_id (ingredient_id)
);

INSERT INTO categories (parent_category_id, slug, title)
VALUES (NULL, 'goryachie_bliuda', 'Горячие блюда'),
       (NULL, 'salad', 'Салаты'),
       (NULL, 'zakuski', 'Закуски'),
       (NULL, 'soup', 'Супы'),
       (NULL, 'vypechka', 'Выпечка'),
       (NULL, 'dessert', 'Десерты'),
       (NULL, 'napitki', 'Напитки'),
       (NULL, 'sousy', 'Соусы'),
       (NULL, 'zagotovki', 'Заготовки');

CREATE TABLE favorites
(
    user_id    BIGINT UNSIGNED NOT NULL,
    recipe_id  BIGINT UNSIGNED NOT NULL,
    created_at TIMESTAMP(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_favorites PRIMARY KEY (user_id, recipe_id),
    CONSTRAINT fk_favorites_user_id FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_favorites_recipe_id FOREIGN KEY (recipe_id) REFERENCES recipes (recipe_id) ON DELETE CASCADE,

    INDEX idx_favorites_user_id_created_at (user_id, created_at DESC),
    INDEX idx_favorites_recipe_id (recipe_id)
);

CREATE TABLE reviews
(
    review_id  BIGINT UNSIGNED        NOT NULL AUTO_INCREMENT,
    recipe_id  BIGINT UNSIGNED        NOT NULL,
    user_id    BIGINT UNSIGNED        NOT NULL,
    rating     DECIMAL(2, 1) UNSIGNED NOT NULL,
    comment    VARCHAR(500)           NOT NULL,
    status     VARCHAR(16)            NOT NULL DEFAULT 'PUBLISHED',
    created_at TIMESTAMP(6)           NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6)           NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_reviews_review_id PRIMARY KEY (review_id),
    CONSTRAINT fk_reviews_recipe_id FOREIGN KEY (recipe_id) REFERENCES recipes (recipe_id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_user_id FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT uq_reviews_recipe_id_user_id UNIQUE (recipe_id, user_id),
    CONSTRAINT ck_reviews_rating CHECK (rating >= 1.0 AND rating <= 5.0),
    CONSTRAINT ck_reviews_status CHECK (status IN ('PUBLISHED', 'HIDDEN')),

    INDEX idx_reviews_recipe_id_created_at (recipe_id, created_at DESC),
    INDEX idx_reviews_user_id (user_id)
);

ALTER TABLE recipes
    ADD COLUMN rating_count INT UNSIGNED NOT NULL DEFAULT 0,
    ADD COLUMN rating_sum   INT UNSIGNED NOT NULL DEFAULT 0;

ALTER TABLE recipes
    MODIFY COLUMN rating_sum DECIMAL(12, 1) UNSIGNED NOT NULL DEFAULT 0;

SELECT *
FROM users;
SELECT *
FROM user_action_tokens;
SELECT *
FROM sessions;
SELECT *
FROM images;
SELECT *
FROM categories;
SELECT *
FROM ingredients;
SELECT *
FROM recipes;
SELECT *
FROM recipe_ingredients;
SELECT *
FROM recipe_steps;
SELECT *
FROM favorites;
SELECT *
FROM reviews;

DROP TABLE sessions;
DROP TABLE user_action_tokens;
DROP TABLE users;

DROP TABLE recipe_ingredients;
DROP TABLE recipe_steps;
DROP TABLE recipes;
DROP TABLE ingredients;
DROP TABLE images;
DROP TABLE categories;
DROP TABLE reviews;


SELECT r.recipe_id AS recipeId, p.slug AS parentSlug, p.title AS parentTitle, c.slug AS leafSlug, c.title AS leafTitle
FROM recipes r
         JOIN categories c ON r.category_id = c.category_id
         LEFT JOIN categories p ON c.parent_category_id = p.category_id
WHERE r.recipe_id IN (1);


select *
from categories
where parent_category_id is not null;


SELECT *
FROM recipes r
         LEFT JOIN images i ON r.main_image_id = i.image_id
         LEFT JOIN categories c ON c.category_id = r.category_id
         LEFT JOIN categories p ON c.parent_category_id = p.category_id
WHERE r.slug = 'airan_iz_syvorotki-42325';

SELECT *
FROM recipes
WHERE title LIKE '%плов%';

SELECT *
FROM categories
WHERE parent_category_id = 1;


SELECT *
FROM recipes
ORDER BY created_at ASC;


