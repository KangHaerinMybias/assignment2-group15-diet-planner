package com.cjlu.dietplan.data;

import com.cjlu.dietplan.model.*;
import java.sql.*;
import java.util.*;

public final class CatalogDao {
    public static String addRecipe(Connection c,String name,String directions,Map<String,Double> grams) throws SQLException {
        Set<String> used=recipes(c,foods(c)).keySet();
        String id;
        do { id=UUID.randomUUID().toString().substring(0,8); } while (used.contains(id));
        try (PreparedStatement p=c.prepareStatement("INSERT INTO recipe (id,name,directions) VALUES (?,?,?)");
             PreparedStatement ingredient=c.prepareStatement("INSERT INTO ingredient VALUES (?,?,?)")) {
            p.setString(1,id); p.setString(2,name); p.setString(3,directions); p.executeUpdate();
            for (var entry:grams.entrySet()) {
                ingredient.setString(1,id); ingredient.setString(2,entry.getKey());
                ingredient.setDouble(3,entry.getValue()); ingredient.addBatch();
            }
            ingredient.executeBatch();
        }
        return id;
    }
    public static Map<String,FoodItem> foods(Connection c) throws SQLException {
        Map<String,FoodItem> result = new LinkedHashMap<>();
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT id,name,kcal,protein,carbs,fat FROM food ORDER BY name")) {
            while (r.next()) result.put(r.getString(1), new FoodItem(r.getString(1),r.getString(2),r.getDouble(3),r.getDouble(4),r.getDouble(5),r.getDouble(6)));
        }
        return result;
    }
    public static void insert(Connection c, FoodItem f) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("INSERT INTO food VALUES (?,?,?,?,?,?)")) {
            p.setString(1,f.getFoodId()); p.setString(2,f.getName()); p.setDouble(3,f.getCaloriesPer100g());
            p.setDouble(4,f.getProteinPer100g()); p.setDouble(5,f.getCarbohydratesPer100g()); p.setDouble(6,f.getFatPer100g());
            p.executeUpdate();
        }
    }
    public static Map<String,Recipe> recipes(Connection c, Map<String,FoodItem> foods) throws SQLException {
        return loadRecipes(c, foods, false);
    }
    public static Map<String,Recipe> activeRecipes(Connection c, Map<String,FoodItem> foods) throws SQLException {
        return loadRecipes(c, foods, true);
    }
    public static void archiveRecipe(Connection c, String id) throws SQLException {
        try (PreparedStatement p=c.prepareStatement("UPDATE recipe SET active=0 WHERE id=? AND active=1")) {
            p.setString(1,id);
            if (p.executeUpdate()!=1) throw new IllegalArgumentException("This recipe is no longer in the catalogue.");
        }
    }
    private static Map<String,Recipe> loadRecipes(Connection c, Map<String,FoodItem> foods, boolean activeOnly) throws SQLException {
        Map<String,Recipe> result = new LinkedHashMap<>();
        String sql = "SELECT r.id,r.name,r.directions,i.food_id,i.grams FROM recipe r JOIN ingredient i ON i.recipe_id=r.id"
                + (activeOnly ? " WHERE r.active=1" : "") + " ORDER BY r.name,i.food_id";
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            while (r.next()) {
                String id = r.getString(1);
                if (!result.containsKey(id)) result.put(id,new Recipe(id,r.getString(2),r.getString(3)));
                result.get(id).addIngredient(foods.get(r.getString(4)),r.getDouble(5));
            }
        }
        return result;
    }
}
