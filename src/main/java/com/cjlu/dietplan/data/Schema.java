package com.cjlu.dietplan.data;

import java.sql.*;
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

    static void create(Connection c) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE member (id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, name VARCHAR(60) NOT NULL, age INT NOT NULL, height DOUBLE NOT NULL, weight DOUBLE NOT NULL, preferred VARCHAR(240) NOT NULL, avoided VARCHAR(240) NOT NULL, allergens VARCHAR(240) NOT NULL)");
            s.executeUpdate("CREATE TABLE food (id VARCHAR(40) PRIMARY KEY, name VARCHAR(60) NOT NULL UNIQUE, kcal DOUBLE NOT NULL, protein DOUBLE NOT NULL, carbs DOUBLE NOT NULL, fat DOUBLE NOT NULL)");
            s.executeUpdate("CREATE TABLE recipe (id VARCHAR(8) PRIMARY KEY, name VARCHAR(80) NOT NULL, directions VARCHAR(240) NOT NULL, active SMALLINT DEFAULT 1 NOT NULL)");
            s.executeUpdate("CREATE TABLE ingredient (recipe_id VARCHAR(8) REFERENCES recipe, food_id VARCHAR(40) REFERENCES food, grams DOUBLE NOT NULL CHECK (grams > 0), PRIMARY KEY(recipe_id,food_id))");
            s.executeUpdate("CREATE TABLE pantry (member_id INT REFERENCES member, food_id VARCHAR(40) REFERENCES food, PRIMARY KEY(member_id,food_id))");
            s.executeUpdate("CREATE TABLE meal (member_id INT REFERENCES member, plan_day DATE NOT NULL, slot VARCHAR(12) NOT NULL, recipe_id VARCHAR(8) REFERENCES recipe, servings DOUBLE NOT NULL CHECK (servings > 0), PRIMARY KEY(member_id,plan_day,slot))");
        }
        for (FoodItem food : new InMemoryFoodDatabase().listAllFoods()) CatalogDao.insert(c, food);
        recipe(c, "R01","Chicken & Rice Bowl","Cook rice, grill chicken and steam broccoli.", "F01",150,"F02",120,"F04",80);
        recipe(c, "R02","Veggie Omelette","Whisk eggs and cook with tomato and broccoli.", "F03",100,"F05",60,"F04",50);
        recipe(c, "R03","Salmon & Potato","Bake salmon and serve with boiled potatoes.", "F06",150,"F07",200);
        recipe(c, "R04","Tofu Veggie Bowl","Stir-fry tofu with broccoli and tomato.", "F08",120,"F04",100,"F05",50);
        recipe(c, "R05","Peanut Chicken","Cook the chicken through, then fold in crushed peanuts.", "F02",150,"F09",30);
    }

    private static void recipe(Connection c, String id, String name, String directions, Object... portions) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("INSERT INTO recipe (id,name,directions) VALUES (?,?,?)");
             PreparedStatement q = c.prepareStatement("INSERT INTO ingredient VALUES (?,?,?)")) {
            p.setString(1,id); p.setString(2,name); p.setString(3,directions); p.executeUpdate();
            for (int i=0; i<portions.length; i+=2) {
                q.setString(1,id); q.setString(2,(String) portions[i]); q.setInt(3,(int) portions[i+1]); q.addBatch();
            }
            q.executeBatch();
        }
    }
}
