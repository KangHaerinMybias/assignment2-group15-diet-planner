package com.cjlu.dietplan.service;

import com.cjlu.dietplan.data.*;
import com.cjlu.dietplan.model.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public final class Planner {
    public static final List<String> SLOTS = List.of("Breakfast","Lunch","Dinner");
    private final Database db;
    public Planner(Database db) { this.db=db; }

    public List<Profile> members() { return db.transaction(MemberDao::list); }
    public int saveProfile(Profile profile) { return db.transaction(c -> MemberDao.save(c,profile)); }
    public List<FoodItem> foods() { return db.transaction(c -> List.copyOf(CatalogDao.foods(c).values())); }
    public Set<String> pantry(int member) { return db.transaction(c -> MemberDao.pantry(c,member)); }
    public void savePantry(int member, Set<String> ids) {
        db.transaction(c -> {
            MemberDao.get(c,member);
            if (!CatalogDao.foods(c).keySet().containsAll(ids)) throw new IllegalArgumentException("Choose food IDs from the catalogue.");
            MemberDao.replacePantry(c,member,ids);
            return null;
        });
    }

    public List<Recipe> matches(int member) { return db.transaction(c -> matches(c,member)); }
    private List<Recipe> matches(Connection c, int member) throws SQLException {
        Map<String,FoodItem> foods=CatalogDao.foods(c);
        RecipeMatcher matcher=new RecipeMatcher();
        CatalogDao.recipes(c,foods).values().forEach(matcher::addRecipe);
        DietaryPreference prefs=MemberDao.get(c,member).asUser().getPreference();
        List<FoodItem> available=MemberDao.pantry(c,member).stream().map(foods::get).toList();
        List<Recipe> found=matcher.matchRecipes(available,prefs);
        found.sort(Comparator.comparingInt((Recipe r) -> preferredCount(r,prefs)).reversed().thenComparing(Recipe::getName));
        return found;
    }
    private int preferredCount(Recipe recipe,DietaryPreference prefs) {
        return (int)prefs.getPreferredFoods().stream().filter(term -> recipe.getIngredientNames().stream()
                .anyMatch(n -> n.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT)))).count();
    }
    public void saveMeal(int member, LocalDate day, String slot, String recipe, double servings) {
        validateSlot(day,slot);
        if (!(servings > 0 && servings <= 10)) throw new IllegalArgumentException("Servings must be greater than zero and at most 10.");
        db.transaction(c -> {
            if (matches(c,member).stream().noneMatch(r -> r.getRecipeId().equals(recipe)))
                throw new IllegalArgumentException("This recipe no longer matches the saved pantry and dietary filters.");
            MealDao.put(c,member,day,slot,recipe,servings);
            return null;
        });
    }
    public List<Meal> meals(int member, LocalDate day) {
        Objects.requireNonNull(day);
        return db.transaction(c -> MealDao.meals(c,member,day,CatalogDao.recipes(c,CatalogDao.foods(c))));
    }
    public void removeMeal(int member,LocalDate day,String slot) {
        validateSlot(day,slot);
        db.transaction(c -> { MealDao.remove(c,member,day,slot); return null; });
    }
    private void validateSlot(LocalDate day,String slot) {
        if (day==null || !SLOTS.contains(slot)) throw new IllegalArgumentException("Choose a date and meal slot.");
    }
}
