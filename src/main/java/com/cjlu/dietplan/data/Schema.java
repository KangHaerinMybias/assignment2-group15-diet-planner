package com.cjlu.dietplan.data;

import java.sql.*;
import java.util.*;
import com.cjlu.dietplan.model.*;
import com.cjlu.dietplan.service.InMemoryFoodDatabase;

final class Schema {
    static void upgradeRecipeCatalogue(Connection c) throws SQLException {
        try (ResultSet columns = c.getMetaData().getColumns(null, "APP", "RECIPE", "ACTIVE")) {
            if (columns.next()) return;
        }
        try (Statement s = c.createStatement()) {
            s.executeUpdate("ALTER TABLE recipe ADD COLUMN active SMALLINT DEFAULT 1 NOT NULL");
        }
    }

    /**
     * Earlier versions keyed saved meals by (member, day, slot), allowing one recipe per
     * meal slot. Upgrade the primary key to include the recipe so a slot can hold several.
     */
    static void upgradeMealSlots(Connection c) throws SQLException {
        int pkColumns = 0;
        try (ResultSet keys = c.getMetaData().getPrimaryKeys(null, "APP", "MEAL")) {
            while (keys.next()) pkColumns++;
        }
        if (pkColumns == 4) return;
        try (Statement s = c.createStatement()) {
            s.executeUpdate("ALTER TABLE meal DROP PRIMARY KEY");
            s.executeUpdate("ALTER TABLE meal ALTER COLUMN recipe_id NOT NULL");
            s.executeUpdate("ALTER TABLE meal ADD CONSTRAINT meal_pk PRIMARY KEY(member_id, plan_day, slot, recipe_id)");
        }
    }

    static void create(Connection c) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE member (id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, name VARCHAR(60) NOT NULL, age INT NOT NULL, height DOUBLE NOT NULL, weight DOUBLE NOT NULL, preferred VARCHAR(240) NOT NULL, avoided VARCHAR(240) NOT NULL, allergens VARCHAR(240) NOT NULL)");
            s.executeUpdate("CREATE TABLE food (id VARCHAR(40) PRIMARY KEY, name VARCHAR(60) NOT NULL UNIQUE, kcal DOUBLE NOT NULL, protein DOUBLE NOT NULL, carbs DOUBLE NOT NULL, fat DOUBLE NOT NULL)");
            s.executeUpdate("CREATE TABLE recipe (id VARCHAR(8) PRIMARY KEY, name VARCHAR(80) NOT NULL, directions VARCHAR(240) NOT NULL, active SMALLINT DEFAULT 1 NOT NULL)");
            s.executeUpdate("CREATE TABLE ingredient (recipe_id VARCHAR(8) REFERENCES recipe, food_id VARCHAR(40) REFERENCES food, grams DOUBLE NOT NULL CHECK (grams > 0), PRIMARY KEY(recipe_id,food_id))");
            s.executeUpdate("CREATE TABLE pantry (member_id INT REFERENCES member, food_id VARCHAR(40) REFERENCES food, PRIMARY KEY(member_id,food_id))");
            s.executeUpdate("CREATE TABLE meal (member_id INT REFERENCES member, plan_day DATE NOT NULL, slot VARCHAR(12) NOT NULL, recipe_id VARCHAR(8) REFERENCES recipe, servings DOUBLE NOT NULL CHECK (servings > 0), PRIMARY KEY(member_id,plan_day,slot,recipe_id))");
        }
    }

    /**
     * Adds any catalogue entries missing from an existing database. This keeps a database
     * created by an older version usable after the food and recipe catalogues grow.
     */
    static void ensureCatalog(Connection c) throws SQLException {
        Map<String, String> foodIds = seedFoods(c);
        Set<String> existingRecipes = new HashSet<>();
        try (Statement s = c.createStatement(); ResultSet rows = s.executeQuery("SELECT id FROM recipe")) {
            // Archived versions still belong to the catalogue and must not be seeded again.
            while (rows.next()) existingRecipes.add(rows.getString(1));
        }
        for (RecipeSpec recipe : RECIPES) {
            if (!existingRecipes.contains(recipe.id)) insert(c, recipe, foodIds);
        }
    }

    private static Map<String, String> seedFoods(Connection c) throws SQLException {
        Map<String, String> idsByName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (FoodItem existing : CatalogDao.foods(c).values()) {
            idsByName.put(existing.getName(), existing.getFoodId());
        }
        Map<String, String> foodIds = new HashMap<>();
        for (FoodItem food : new InMemoryFoodDatabase().listAllFoods()) {
            // A user may have added this food under its own ID before the catalogue grew.
            String id = idsByName.get(food.getName());
            if (id == null) {
                CatalogDao.insert(c, food);
                id = food.getFoodId();
            }
            foodIds.put(food.getFoodId(), id);
        }
        return foodIds;
    }

    private static void insert(Connection c, RecipeSpec recipe, Map<String, String> foodIds) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("INSERT INTO recipe (id,name,directions) VALUES (?,?,?)");
             PreparedStatement q = c.prepareStatement("INSERT INTO ingredient VALUES (?,?,?)")) {
            p.setString(1, recipe.id); p.setString(2, recipe.name); p.setString(3, recipe.directions); p.executeUpdate();
            for (int i = 0; i < recipe.portions.length; i += 2) {
                q.setString(1, recipe.id);
                q.setString(2, foodIds.get((String) recipe.portions[i]));
                q.setDouble(3, ((Number) recipe.portions[i + 1]).doubleValue());
                q.addBatch();
            }
            q.executeBatch();
        }
    }

    private static final List<RecipeSpec> RECIPES = List.of(
            new RecipeSpec("R01", "Chicken & Rice Bowl", "Cook rice, grill chicken and steam broccoli.", "F01", 150, "F02", 120, "F04", 80),
            new RecipeSpec("R02", "Veggie Omelette", "Whisk eggs and cook with tomato and broccoli.", "F03", 100, "F05", 60, "F04", 50),
            new RecipeSpec("R03", "Salmon & Potato", "Bake salmon and serve with boiled potatoes.", "F06", 150, "F07", 200),
            new RecipeSpec("R04", "Tofu Veggie Bowl", "Stir-fry tofu with broccoli and tomato.", "F08", 120, "F04", 100, "F05", 50),
            new RecipeSpec("R05", "Peanut Chicken", "Cook the chicken through, then fold in crushed peanuts.", "F02", 150, "F09", 30),
            new RecipeSpec("R06", "Mapo Tofu", "Cook tofu with ground pork in a spicy sauce.", "F08", 300, "F12", 80, "F34", 15),
            new RecipeSpec("R07", "Stir-fried Broccoli", "Stir-fry broccoli with garlic.", "F04", 300, "F35", 15),
            new RecipeSpec("R08", "Tomato Egg Noodles", "Cook noodles, top with scrambled egg and tomato.", "F45", 200, "F03", 100, "F05", 150, "F34", 10),
            new RecipeSpec("R09", "Egg Fried Rice", "Stir-fry cooked rice with egg and green onion.", "F01", 300, "F03", 120, "F34", 15),
            new RecipeSpec("R10", "Beef & Potato Stew", "Braise beef with potato and carrot.", "F13", 300, "F07", 250, "F23", 100),
            new RecipeSpec("R11", "Garlic Water Spinach", "Stir-fry water spinach with garlic.", "F43", 350, "F35", 20),
            new RecipeSpec("R12", "Twice-cooked Pork", "Boil then stir-fry pork belly with pepper and cabbage.", "F10", 250, "F19", 100, "F20", 150),
            new RecipeSpec("R13", "Braised Eggplant", "Braise eggplant with garlic and green onion.", "F25", 350, "F35", 15, "F34", 10),
            new RecipeSpec("R14", "Home-style Tofu", "Pan-fry firm tofu, stir-fry with pepper and carrot.", "F37", 300, "F19", 80, "F23", 50),
            new RecipeSpec("R15", "Dry-fried Green Beans", "Dry-fry green beans with ground pork.", "F26", 300, "F12", 100),
            new RecipeSpec("R16", "Hot & Sour Potato Shreds", "Stir-fry potato shreds with green pepper, vinegar and chili.", "F07", 250, "F19", 60),
            new RecipeSpec("R17", "Blanched Shrimp", "Blanch shrimp with ginger and green onion.", "F16", 300, "F36", 15, "F34", 10),
            new RecipeSpec("R18", "Steamed Fish", "Steam fish with ginger and green onion.", "F15", 400, "F36", 15, "F34", 20),
            new RecipeSpec("R19", "Cola Chicken Wings", "Braise chicken wings in cola with ginger.", "F17", 400, "F36", 10),
            new RecipeSpec("R20", "Sweet & Sour Pork", "Deep-fry pork loin, coat in sweet and sour sauce.", "F11", 250, "F23", 30),
            new RecipeSpec("R21", "Moo Shu Pork", "Stir-fry pork, egg, wood ear and cucumber.", "F11", 150, "F03", 100, "F28", 40, "F22", 80),
            new RecipeSpec("R22", "Chive Scrambled Eggs", "Stir-fry chives with scrambled eggs.", "F38", 200, "F03", 150),
            new RecipeSpec("R23", "Garlic Sprout Pork", "Stir-fry garlic sprouts with sliced pork.", "F44", 250, "F11", 120),
            new RecipeSpec("R24", "Celery Beef", "Stir-fry celery with beef slices.", "F39", 250, "F13", 150),
            new RecipeSpec("R25", "Onion Beef", "Stir-fry onion with beef slices.", "F24", 200, "F13", 180),
            new RecipeSpec("R26", "Winter Melon Rib Soup", "Simmer pork ribs with winter melon and ginger.", "F40", 400, "F41", 300, "F36", 10),
            new RecipeSpec("R27", "Tomato Beef Brisket", "Braise beef brisket with tomato and potato.", "F14", 350, "F05", 200, "F07", 150),
            new RecipeSpec("R28", "Corn Rib Soup", "Simmer pork ribs with corn and carrot.", "F30", 250, "F40", 350, "F23", 80),
            new RecipeSpec("R29", "Mushroom Chicken Soup", "Simmer chicken thighs with mushroom and ginger.", "F18", 300, "F27", 150, "F36", 10),
            new RecipeSpec("R30", "Cucumber Salad", "Smash cucumber, toss with garlic and seasoning.", "F22", 300, "F35", 15),
            new RecipeSpec("R31", "Cabbage Tofu Stew", "Stew cabbage with firm tofu.", "F20", 300, "F37", 250),
            new RecipeSpec("R32", "Broccoli Shrimp", "Stir-fry broccoli with shrimp.", "F04", 250, "F16", 150),
            new RecipeSpec("R33", "Spinach Scrambled Eggs", "Stir-fry spinach with scrambled eggs.", "F21", 250, "F03", 120),
            new RecipeSpec("R34", "Lotus Root Stir-fry", "Stir-fry sliced lotus root with green pepper.", "F31", 300, "F19", 50),
            new RecipeSpec("R35", "Garlic Bok Choy", "Stir-fry bok choy with garlic.", "F42", 300, "F35", 15),
            new RecipeSpec("R36", "Pan-seared Salmon", "Pan-sear salmon with ginger.", "F06", 200, "F36", 10)
    );

    private static final class RecipeSpec {
        final String id;
        final String name;
        final String directions;
        final Object[] portions;

        RecipeSpec(String id, String name, String directions, Object... portions) {
            this.id = id;
            this.name = name;
            this.directions = directions;
            this.portions = portions;
        }
    }
}
