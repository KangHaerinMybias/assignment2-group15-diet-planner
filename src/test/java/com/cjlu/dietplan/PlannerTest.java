package com.cjlu.dietplan;

import com.cjlu.dietplan.data.*;
import com.cjlu.dietplan.model.*;
import com.cjlu.dietplan.service.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;
import static org.junit.Assert.*;

public class PlannerTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();
    private final LocalDate day=LocalDate.of(2026,12,1);
    private Database db;
    private Planner planner;
    private int member;
    private String url;

    @Before public void prepare() {
        url="jdbc:derby:"+temporary.getRoot().toPath().resolve("planner").toAbsolutePath();
        open();
        member=planner.saveProfile(profile(0,""));
        planner.savePantry(member,Set.of("F01","F02","F04","F09"));
    }
    private void open() {
        db=new Database(url+";create=true");
        db.initialize();
        planner=new Planner(db);
    }
    @After public void shutDown() {
        SQLException closed=assertThrows(SQLException.class,() -> DriverManager.getConnection(url+";shutdown=true"));
        assertEquals("08006",closed.getSQLState());
    }
    private Profile profile(int id,String allergen) {
        return new Profile(id,"Test member",28,170,65,"peanut","",allergen);
    }
    private void save(String recipe,double servings) { planner.saveMeal(member,day,"Lunch",recipe,servings); }
    private List<String> recipeIds() { return planner.matches(member).stream().map(Recipe::getRecipeId).toList(); }

    @Test public void ranksPreferredFood() { assertEquals(List.of("R05","R01"),recipeIds()); }

    @Test public void editsRecipeWithoutChangingSavedMeals() {
        save("R05",1);
        String revised=planner.saveRecipe("R05","Rice plate","Steam the rice.",Map.of("F01",200.0));
        assertFalse(recipeIds().contains("R05"));
        assertTrue(recipeIds().contains(revised));
        assertThrows(IllegalArgumentException.class,() -> save("R05",1));
        Recipe result=planner.recipes().stream().filter(r -> r.getRecipeId().equals(revised)).findFirst().orElseThrow();
        assertEquals("Rice plate",result.getName());
        assertEquals("Steam the rice.",result.getInstructions());
        assertEquals(260,result.calculateNutrition().getCalories(),0.001);
        Meal lunch=planner.meals(member,day).get(0);
        assertEquals("Peanut Chicken",lunch.recipe().getName());
        assertEquals(417.6,lunch.nutrition().getCalories(),0.001);
    }

    @Test public void deletionPersistsAndKeepsSavedMeals() {
        save("R05",1);
        planner.deleteRecipe("R05");
        shutDown(); open();
        assertEquals(4,planner.recipes().size());
        assertFalse(recipeIds().contains("R05"));
        assertThrows(IllegalArgumentException.class,() -> save("R05",1));
        assertThrows(IllegalArgumentException.class,() -> planner.saveRecipe("R05","Stale edit","Cook.",Map.of("F01",10.0)));
        assertEquals("R05",planner.meals(member,day).get(0).recipe().getRecipeId());
    }

    @Test public void upgradesExistingRecipeCatalogue() {
        save("R05",1);
        db.transaction(c -> {
            try (var statement=c.createStatement()) {
                statement.executeUpdate("ALTER TABLE recipe DROP COLUMN active");
            }
            return null;
        });
        shutDown(); open();
        assertEquals(5,planner.recipes().size());
        planner.deleteRecipe("R05");
        assertEquals(417.6,planner.meals(member,day).get(0).nutrition().getCalories(),0.001);
    }

    @Test public void checksChangedAllergen() {
        assertTrue(recipeIds().contains("R05"));
        save("R01",1);
        planner.saveProfile(profile(member,"  PeAnUt  "));
        assertThrows(IllegalArgumentException.class,() -> save("R05",1));
        assertEquals("R01",planner.meals(member,day).get(0).recipe().getRecipeId());
    }

    @Test public void survivesRestart() {
        save("R05",1.5);
        shutDown();
        open();
        assertEquals(1,planner.members().size());
        assertEquals(9,planner.foods().size());
        assertEquals(4,planner.pantry(member).size());
        Meal stored=planner.meals(member,day).get(0);
        assertEquals("R05",stored.recipe().getRecipeId());
        assertEquals(1.5,stored.servings(),0);
    }

    @Test public void isolatesDaysAndMembers() {
        save("R05",1);
        int other=planner.saveProfile(profile(0,""));
        assertTrue(planner.meals(other,day).isEmpty());
        assertTrue(planner.meals(member,day.plusDays(1)).isEmpty());
        assertTrue(planner.pantry(other).isEmpty());
    }

    @Test public void replacesOneSlot() {
        save("R01",1); save("R05",2);
        List<Meal> meals=planner.meals(member,day);
        assertEquals(1,meals.size());
        // 150 g chicken at 165 kcal/100 g plus 30 g peanut at 567 kcal/100 g.
        assertEquals(835.2,meals.get(0).nutrition().getCalories(),0.0001);
        planner.removeMeal(member,day,"Lunch");
        assertTrue(planner.meals(member,day).isEmpty());
    }

    @Test public void boundsServings() {
        for (double invalid:new double[]{0,-0.5,Double.NaN,10.01})
            assertThrows(IllegalArgumentException.class,() -> save("R05",invalid));
        save("R05",10);
        assertEquals(10,planner.meals(member,day).get(0).servings(),0);
    }

    @Test public void rollsBackFailedWrite() {
        save("R01",1);
        assertThrows(IllegalStateException.class,() -> db.transaction(c -> {
            MealDao.put(c,member,day,"Lunch","MISSING",1);
            return null;
        }));
        assertEquals("R01",planner.meals(member,day).get(0).recipe().getRecipeId());
    }

    @Test public void needsEveryIngredient() {
        planner.savePantry(member,Set.of("F02"));
        assertTrue(recipeIds().isEmpty());
    }

    @Test public void plansCustomRecipe() {
        planner.addFood("Oats",380,13,67,7);
        String oats=planner.foods().stream().filter(f -> f.getName().equals("oats")).findFirst().orElseThrow().getFoodId();
        String recipe=planner.addRecipe("Oat bowl","Cook the oats.",Map.of(oats,50.0));
        assertFalse(recipeIds().contains(recipe));
        planner.savePantry(member,Set.of(oats));
        assertEquals(List.of(recipe),recipeIds());
        save(recipe,1.5);
        planner.saveMeal(member,day,"Breakfast",recipe,0.5);
        NutritionInfo totals=DaySummary.total(planner.meals(member,day));
        assertEquals(380,totals.getCalories(),0.0001);
        assertEquals(13,totals.getProtein(),0.0001);
        assertEquals(67,totals.getCarbohydrates(),0.0001);
        assertEquals(7,totals.getFat(),0.0001);
    }

    @Test public void rejectsDuplicateFood() {
        assertThrows(IllegalArgumentException.class,() -> planner.addFood(" RICE ",130,2.7,28,0.3));
        assertEquals(9,planner.foods().size());
    }
}
