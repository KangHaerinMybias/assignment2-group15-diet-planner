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
    public List<Recipe> recipes() { return db.transaction(c -> List.copyOf(CatalogDao.activeRecipes(c,CatalogDao.foods(c)).values())); }
    public void addFood(String name,double kcal,double protein,double carbs,double fat) {
        String label=name.strip().toLowerCase(Locale.ROOT);
        if (label.isEmpty() || label.length()>60) throw new IllegalArgumentException("Enter a food name of 1 to 60 characters.");
        for (double n:new double[]{protein,carbs,fat}) if (!(n>=0 && n<=100))
            throw new IllegalArgumentException("Each macronutrient must be 0–100 g per 100 g.");
        if (!(kcal>=0 && kcal<=1000)) throw new IllegalArgumentException("Energy must be 0–1000 kcal per 100 g.");
        db.transaction(c -> {
            if (CatalogDao.foods(c).values().stream().anyMatch(f -> f.getName().equalsIgnoreCase(label)))
                throw new IllegalArgumentException("A food with that name already exists.");
            CatalogDao.insert(c,new FoodItem(UUID.randomUUID().toString(),label,kcal,protein,carbs,fat));
            return null;
        });
    }
    public String addRecipe(String name,String directions,Map<String,Double> grams) {
        return saveRecipe(null,name,directions,grams);
    }
    public void deleteRecipe(String id) {
        db.transaction(c -> { CatalogDao.archiveRecipe(c,id); return null; });
    }
    /** Keep the previous version for meals that reference its original portion sizes. */
    public String saveRecipe(String previousId,String name,String directions,Map<String,Double> grams) {
        if (name.isBlank() || name.strip().length()>80 || directions.isBlank() || directions.strip().length()>240)
            throw new IllegalArgumentException("Enter a recipe name (1–80 characters) and directions (1–240).");
        if (grams.isEmpty() || grams.values().stream().anyMatch(g -> g==null || !(g>0 && g<=10000)))
            throw new IllegalArgumentException("Add at least one ingredient. Each quantity must be greater than 0 and at most 10,000 g.");
        return db.transaction(c -> {
            if (!CatalogDao.foods(c).keySet().containsAll(grams.keySet())) throw new IllegalArgumentException("Unknown ingredient.");
            if (previousId!=null) CatalogDao.archiveRecipe(c,previousId);
            return CatalogDao.addRecipe(c,name.strip(),directions.strip(),grams);
        });
    }
    public Set<String> pantry(int member) { return db.transaction(c -> MemberDao.pantry(c,member)); }
    /** Find foods by name: exact matches come first, then partial matches (case-insensitive). */
    public List<FoodItem> findFoods(String name) {
        String needle=name.strip().toLowerCase(Locale.ROOT);
        return db.transaction(c -> {
            List<FoodItem> exact=new ArrayList<>(), partial=new ArrayList<>();
            for (FoodItem food:CatalogDao.foods(c).values()) {
                String n=food.getName().toLowerCase(Locale.ROOT);
                if (n.equals(needle)) exact.add(food);
                else if (n.contains(needle)) partial.add(food);
            }
            exact.addAll(partial);
            return exact;
        });
    }
    public void savePantry(int member, Set<String> ids) {
        db.transaction(c -> {
            MemberDao.get(c,member);
            if (!CatalogDao.foods(c).keySet().containsAll(ids)) throw new IllegalArgumentException("Choose food IDs from the catalogue.");
            MemberDao.replacePantry(c,member,ids);
            return null;
        });
    }

    public List<Recipe> matches(int member) { return db.transaction(c -> matches(c,member)); }
    /** Closest partial matches ("similar dishes") with the ingredients still missing, best coverage first. */
    public List<RecipeMatch> nearMatches(int member, int limit) {
        return db.transaction(c -> {
            Map<String,FoodItem> foods=CatalogDao.foods(c);
            RecipeMatcher matcher=new RecipeMatcher();
            CatalogDao.activeRecipes(c,foods).values().forEach(matcher::addRecipe);
            DietaryPreference prefs=MemberDao.get(c,member).asUser().getPreference();
            List<FoodItem> available=MemberDao.pantry(c,member).stream().map(foods::get).toList();
            List<RecipeMatch> near=matcher.nearMatches(available,prefs);
            return List.copyOf(near.subList(0,Math.min(limit,near.size())));
        });
    }
    private List<Recipe> matches(Connection c, int member) throws SQLException {
        Map<String,FoodItem> foods=CatalogDao.foods(c);
        RecipeMatcher matcher=new RecipeMatcher();
        CatalogDao.activeRecipes(c,foods).values().forEach(matcher::addRecipe);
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
    /**
     * Rank the cookable recipes by how well a serving would cover what is still missing
     * from today's nutrition target. Each nutrient's coverage is capped at 100%, so a
     * balanced recipe outranks one that merely overshoots a single nutrient.
     */
    public List<RecipeSuggestion> suggestForDay(int member, LocalDate day, int limit) {
        Objects.requireNonNull(day);
        return db.transaction(c -> {
            NutritionGoal goal=new NutritionCalculator().calculateDailyGoal(MemberDao.get(c,member).asUser());
            NutritionInfo eaten=DaySummary.total(MealDao.meals(c,member,day,CatalogDao.recipes(c,CatalogDao.foods(c))));
            double[] remaining={
                    Math.max(0,goal.getDailyCalories()-eaten.getCalories()),
                    Math.max(0,goal.getDailyProtein()-eaten.getProtein()),
                    Math.max(0,goal.getDailyCarbohydrates()-eaten.getCarbohydrates()),
                    Math.max(0,goal.getDailyFat()-eaten.getFat())};
            boolean anyLeft=false;
            for (double r:remaining) anyLeft|=r>0;
            if (!anyLeft) return List.<RecipeSuggestion>of();
            List<RecipeSuggestion> suggestions=new ArrayList<>();
            for (Recipe r:matches(c,member)) {
                NutritionInfo n=r.calculateNutrition();
                double[] values={n.getCalories(),n.getProtein(),n.getCarbohydrates(),n.getFat()};
                double[] coverage=new double[4]; double score=0;
                for (int i=0;i<4;i++) {
                    coverage[i]=remaining[i]>0?Math.min(1,values[i]/remaining[i]):0;
                    score+=coverage[i];
                }
                suggestions.add(new RecipeSuggestion(r,score/4,coverage));
            }
            suggestions.sort(Comparator.comparingDouble(RecipeSuggestion::score).reversed()
                    .thenComparing(s -> s.recipe().getName()));
            return List.copyOf(suggestions.subList(0,Math.min(limit,suggestions.size())));
        });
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
    public void removeMeal(int member,LocalDate day,String slot,String recipeId) {
        validateSlot(day,slot);
        db.transaction(c -> { MealDao.remove(c,member,day,slot,recipeId); return null; });
    }
    private void validateSlot(LocalDate day,String slot) {
        if (day==null || !SLOTS.contains(slot)) throw new IllegalArgumentException("Choose a date and meal slot.");
    }
}
