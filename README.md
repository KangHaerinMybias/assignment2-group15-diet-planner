# Diet & Meal Planning System

CUI (console) implementation of the Assignment 1 design
(COMP603 / ENSE600 — Program Design & Construction, 2026 CJLU).

## Build & run (Maven, JDK 21)

```bash
cd diet-plan-system
mvn clean compile exec:java
```

On a machine where `exec:java` is unavailable (e.g. a JDK installed at a drive
root), use the equivalent plain-Java commands:

```bash
mvn clean compile
java -cp target/classes com.cjlu.dietplan.Main
```

## Build & run without Maven (plain javac)

```bash
cd diet-plan-system/src/main/java
javac -encoding UTF-8 -d out com/cjlu/dietplan/Main.java
java -cp out com.cjlu.dietplan.Main
```

## Package layout (14 classes — Iteration 2 final design)

- `model/` (entities + value object)
  - `User`, `DietaryPreference`, `NutritionGoal`, `Recipe`, `RecipeIngredient`, `FoodItem`
  - `NutritionInfo` — immutable nutrition value object (calories / protein / carbohydrates / fat)
- `service/` (services + interface + abstract class)
  - `FoodRepository` — interface over the food database (DIP)
  - `FoodDatabase` — abstract; implements `findFood` / `searchFoodByName` / `addFood` /
    `updateFood` / `save` once on top of the two hooks `loadAllFoods()` / `writeAllFoods()` (template method)
  - `InMemoryFoodDatabase`, `PersistentFoodDatabase` — the two storage strategies
  - `Admin`, `NutritionCalculator`, `RecipeMatcher`
- `Main` — interactive console menu that wires the layers together

To switch storage, change `new InMemoryFoodDatabase()` to `new PersistentFoodDatabase()`
in `Main.main`; the rest of the program is unchanged.
