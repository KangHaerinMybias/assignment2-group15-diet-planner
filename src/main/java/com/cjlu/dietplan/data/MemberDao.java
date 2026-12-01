package com.cjlu.dietplan.data;

import com.cjlu.dietplan.model.Profile;
import java.sql.*;
import java.util.*;

public final class MemberDao {
    private static Profile read(ResultSet r) throws SQLException {
        return new Profile(r.getInt("id"),r.getString("name"),r.getInt("age"),r.getDouble("height"),r.getDouble("weight"),
                r.getString("preferred"),r.getString("avoided"),r.getString("allergens"));
    }
    public static List<Profile> list(Connection c) throws SQLException {
        List<Profile> result = new ArrayList<>();
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT * FROM member ORDER BY name,id")) {
            while (r.next()) result.add(read(r));
        }
        return result;
    }
    public static Profile get(Connection c, int id) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT * FROM member WHERE id=?")) {
            p.setInt(1,id);
            try (ResultSet r=p.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Select an existing member.");
                return read(r);
            }
        }
    }
    public static int save(Connection c, Profile m) throws SQLException {
        boolean create = m.id()==0;
        String sql = create ? "INSERT INTO member(name,age,height,weight,preferred,avoided,allergens) VALUES (?,?,?,?,?,?,?)" :
                "UPDATE member SET name=?,age=?,height=?,weight=?,preferred=?,avoided=?,allergens=? WHERE id=?";
        try (PreparedStatement p = c.prepareStatement(sql, create ? Statement.RETURN_GENERATED_KEYS : Statement.NO_GENERATED_KEYS)) {
            p.setString(1,m.name()); p.setInt(2,m.age()); p.setDouble(3,m.height()); p.setDouble(4,m.weight());
            p.setString(5,m.preferred()); p.setString(6,m.avoided()); p.setString(7,m.allergens());
            if (!create) p.setInt(8,m.id());
            if (p.executeUpdate()!=1) throw new IllegalArgumentException("The member no longer exists.");
            if (!create) return m.id();
            try (ResultSet keys = p.getGeneratedKeys()) { keys.next(); return keys.getInt(1); }
        }
    }
    public static Set<String> pantry(Connection c, int member) throws SQLException {
        Set<String> result = new HashSet<>();
        try (PreparedStatement p=c.prepareStatement("SELECT food_id FROM pantry WHERE member_id=?")) {
            p.setInt(1,member);
            try (ResultSet r=p.executeQuery()) { while (r.next()) result.add(r.getString(1)); }
        }
        return result;
    }
    public static void replacePantry(Connection c, int member, Set<String> foodIds) throws SQLException {
        try (PreparedStatement del=c.prepareStatement("DELETE FROM pantry WHERE member_id=?");
             PreparedStatement add=c.prepareStatement("INSERT INTO pantry VALUES (?,?)")) {
            del.setInt(1,member); del.executeUpdate();
            for (String id:foodIds) { add.setInt(1,member); add.setString(2,id); add.addBatch(); }
            add.executeBatch();
        }
    }
}
