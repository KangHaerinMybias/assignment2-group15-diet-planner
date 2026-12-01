package com.cjlu.dietplan;

import com.cjlu.dietplan.model.DietaryPreference;
import com.cjlu.dietplan.model.FoodItem;
import com.cjlu.dietplan.model.NutritionGoal;
import com.cjlu.dietplan.model.NutritionInfo;
import com.cjlu.dietplan.model.Recipe;
import com.cjlu.dietplan.model.User;
import com.cjlu.dietplan.service.Admin;
import com.cjlu.dietplan.service.FoodDatabase;
import com.cjlu.dietplan.service.FoodRepository;
import com.cjlu.dietplan.service.InMemoryFoodDatabase;
import com.cjlu.dietplan.service.NutritionCalculator;
import com.cjlu.dietplan.service.RecipeMatcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

/**
 * Interactive CUI for the Diet & Meal Planning System.
 *
 * <p>Storage is pluggable: replace {@code new InMemoryFoodDatabase()} with
 * {@code new PersistentFoodDatabase()} to read/write {@code foods.csv} instead —
 * the rest of the program is unchanged (LSP).</p>
 */
public class Main {

    private static final Scanner SCANNER = new Scanner(System.in);

    private static FoodDatabase database;
    private static FoodRepository repository;
    private static NutritionCalculator calculator;
    private static RecipeMatcher matcher;
    private static Admin admin;
    private static User user;

    public static void main(String[] args) {
        database = new InMemoryFoodDatabase();
        repository = database;
        calculator = new NutritionCalculator();
        matcher = new RecipeMatcher();
        admin = new Admin(repository);

        seedRecipes();

        boolean running = true;
        while (running) {
            printMenu();
            String choice = readLine("Choice: ").trim();
            switch (choice) {
                case "1" -> registerMember();
                case "2" -> setBodyData();
                case "3" -> setPreferences();
                case "4" -> enterIngredients();
                case "5" -> recommend();
                case "6" -> showDatabase();
                case "0" -> running = false;
                default -> System.out.println("Unknown option.");
            }
        }
        System.out.println("Bye.");
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("=== Diet & Meal Planning System ===");
        System.out.println("1. Register a member");
        System.out.println("2. Set body data & daily goal");
        System.out.println("3. Set dietary preferences");
        System.out.println("4. Enter available ingredients");
        System.out.println("5. Recommend recipes");
        System.out.println("6. Show food database");
        System.out.println("0. Exit");
    }

    private static void registerMember() {
        String name = readLine("Name: ").trim();
        if (name.isEmpty()) {
            System.out.println("Name cannot be empty.");
            return;
        }
        user = new User(name);
        admin.registerMember(user);
        System.out.println("Registered: " + user);
    }

    private static void setBodyData() {
        requireUser("Register a member first.");
        int age = readInt("Age: ");
        double height = readDouble("Height (cm): ");
        double weight = readDouble("Weight (kg): ");
        user.setBody(age, height, weight);
        NutritionGoal goal = calculator.calculateDailyGoal(user);
        user.setGoal(goal);
        System.out.println("Calculated " + goal);
    }

    private static void setPreferences() {
        requireUser("Register a member first.");
        List<String> preferred = readList("Preferred foods (comma separated, empty = none): ");
        List<String> restricted = readList("Restricted foods (comma separated, empty = none): ");
        List<String> allergens = readList("Allergens (comma separated, empty = none): ");
        DietaryPreference preference = new DietaryPreference();
        preference.updatePreferences(preferred, restricted, allergens);
        user.setPreferences(preference);
        System.out.println("Saved: " + preference);
    }

    private static void enterIngredients() {
        requireUser("Register a member first.");
        List<String> names = readList("Ingredients you have (comma separated): ");
        List<FoodItem> available = new ArrayList<>();
        for (String name : names) {
            List<FoodItem> found = repository.searchFoodByName(name.trim());
            if (found.isEmpty()) {
                System.out.println("  Not in database: " + name);
            } else {
                available.add(found.get(0));
                System.out.println("  Added: " + found.get(0).getName());
            }
        }
        user.setAvailableIngredients(available);
        System.out.println("Available ingredients: " + user.getAvailableIngredients());
    }

    private static void recommend() {
        requireUser("Register a member first.");
        List<Recipe> recommendations = user.viewRecommendations(matcher);
        if (recommendations.isEmpty()) {
            System.out.println("No recipes match your ingredients and preferences.");
            return;
        }
        System.out.println("Recommended recipes:");
        for (Recipe recipe : recommendations) {
            NutritionInfo nutrition = recipe.calculateNutrition();
            System.out.println("  - " + recipe);
            System.out.println("      Nutrition: " + nutrition);
            System.out.println("      How: " + recipe.getInstructions());
        }
    }

    private static void showDatabase() {
        System.out.println("Food database:");
        for (FoodItem food : database.listAllFoods()) {
            System.out.println("  " + food);
        }
    }

    private static void seedRecipes() {
        FoodItem rice = repository.findFood("F01");
        FoodItem chicken = repository.findFood("F02");
        FoodItem egg = repository.findFood("F03");
        FoodItem broccoli = repository.findFood("F04");
        FoodItem tomato = repository.findFood("F05");
        FoodItem salmon = repository.findFood("F06");
        FoodItem potato = repository.findFood("F07");
        FoodItem tofu = repository.findFood("F08");
        FoodItem peanut = repository.findFood("F09");

        Recipe chickenRice = new Recipe("R01", "Chicken & Rice Bowl", "Cook rice, grill chicken, serve together.");
        chickenRice.addIngredient(rice, 150);
        chickenRice.addIngredient(chicken, 120);
        chickenRice.addIngredient(broccoli, 80);
        matcher.addRecipe(chickenRice);

        Recipe veggieOmelette = new Recipe("R02", "Veggie Omelette", "Whisk eggs, fry with tomato and broccoli.");
        veggieOmelette.addIngredient(egg, 100);
        veggieOmelette.addIngredient(tomato, 60);
        veggieOmelette.addIngredient(broccoli, 50);
        matcher.addRecipe(veggieOmelette);

        Recipe salmonPlate = new Recipe("R03", "Salmon & Potato", "Bake salmon, boil potatoes.");
        salmonPlate.addIngredient(salmon, 150);
        salmonPlate.addIngredient(potato, 200);
        matcher.addRecipe(salmonPlate);

        Recipe tofuBowl = new Recipe("R04", "Tofu Veggie Bowl", "Stir-fry tofu with broccoli and tomato.");
        tofuBowl.addIngredient(tofu, 120);
        tofuBowl.addIngredient(broccoli, 100);
        tofuBowl.addIngredient(tomato, 50);
        matcher.addRecipe(tofuBowl);

        Recipe peanutChicken = new Recipe("R05", "Peanut Chicken", "Stir-fry chicken with crushed peanuts.");
        peanutChicken.addIngredient(chicken, 150);
        peanutChicken.addIngredient(peanut, 30);
        matcher.addRecipe(peanutChicken);
    }

    private static void requireUser(String message) {
        if (user == null) {
            System.out.println(message);
            throw new IllegalStateException(message);
        }
    }

    private static String readLine(String prompt) {
        System.out.print(prompt);
        return SCANNER.nextLine();
    }

    private static int readInt(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(readLine(prompt).trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    private static double readDouble(String prompt) {
        while (true) {
            try {
                return Double.parseDouble(readLine(prompt).trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }

    private static List<String> readList(String prompt) {
        String raw = readLine(prompt).trim();
        if (raw.isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(raw.split("\\s*,\\s*")));
    }
}
