package com.cjlu.dietplan.data;

import com.cjlu.dietplan.model.*;
import java.time.LocalDate;
import java.sql.*;
import java.util.*;

public final class MealDao {
    public static List<Meal> meals(Connection c, int member, LocalDate date, Map<String,Recipe> recipes) throws SQLException {
        List<Meal> result=new ArrayList<>();
        try (PreparedStatement p=c.prepareStatement("SELECT slot,recipe_id,servings FROM meal WHERE member_id=? AND plan_day=? ORDER BY CASE slot WHEN 'Breakfast' THEN 1 WHEN 'Lunch' THEN 2 ELSE 3 END, recipe_id")) {
            p.setInt(1,member); p.setDate(2,java.sql.Date.valueOf(date));
            try (ResultSet r=p.executeQuery()) { while (r.next()) result.add(new Meal(r.getString(1),recipes.get(r.getString(2)),r.getDouble(3))); }
        }
        return result;
    }
    public static void remove(Connection c, int member, LocalDate day, String slot, String recipe) throws SQLException {
        try (PreparedStatement p=c.prepareStatement("DELETE FROM meal WHERE member_id=? AND plan_day=? AND slot=? AND recipe_id=?")) {
            p.setInt(1,member); p.setDate(2,java.sql.Date.valueOf(day)); p.setString(3,slot); p.setString(4,recipe); p.executeUpdate();
        }
    }
    public static void put(Connection c,int member,LocalDate day,String slot,String recipe,double servings) throws SQLException {
        try (PreparedStatement u=c.prepareStatement("UPDATE meal SET servings=? WHERE member_id=? AND plan_day=? AND slot=? AND recipe_id=?")) {
            u.setDouble(1,servings); u.setInt(2,member); u.setDate(3,java.sql.Date.valueOf(day)); u.setString(4,slot); u.setString(5,recipe);
            if (u.executeUpdate()>0) return;
        }
        try (PreparedStatement p=c.prepareStatement("INSERT INTO meal VALUES (?,?,?,?,?)")) {
            p.setInt(1,member); p.setDate(2,java.sql.Date.valueOf(day)); p.setString(3,slot); p.setString(4,recipe); p.setDouble(5,servings); p.executeUpdate();
        }
    }
}
