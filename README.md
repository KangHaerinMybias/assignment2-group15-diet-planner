# Diet & Meal Planning System

Assignment 2 extends the supplied Group 15 console project with a Swing desktop planner and Apache Derby Embedded. The application starts with 45 foods, 36 recipes and an empty member list. No login is required.

## Start

On Windows, double-click **Run planner.cmd** in the extracted project folder. The handover includes the application JAR and its two runtime libraries in `target/`. Use Java 17 or newer. From the project folder on any platform:

```sh
mvn package
java -jar target/diet-plan-system-2.0.jar
```

Maven runs the JUnit 4 suite before packaging. A source-only checkout needs Maven and access to its dependency repository on the first build. The app creates its Derby database under `data/meal-planner` in the working directory. Start it from the same extracted folder each time to reopen your data. Only one process can open that embedded database at a time. Tests use disposable databases.

## Try a complete plan

1. Select **New member**, enter a name and review the example body data. Preferred, avoided and allergen keywords are optional. Separate them with commas.
2. In **Daily planner → Choose ingredients**, type `chicken breast, peanut` under **Type names**, or tick those foods under **Choose from list**. You can switch between the two modes before clicking **OK** to save. In **Recipe gallery**, select *Peanut Chicken* and click **Use in daily plan** to see its quantities and cooking directions.
3. Select **Lunch**, keep one serving, then **Save meal**. One serving totals 417.6 kcal. Change to two servings and confirm **Replace meal**. The energy total becomes 835.2 kcal.
4. Change the date and return. Restart the app from the same folder to check the saved lunch. **Edit member** and add *peanut* as an allergen keyword. The suggestion disappears. The saved lunch remains visible with **Review filters**, so you can remove or replace it.
5. Under **Food library**, select a food and change the portion in grams, or use **Add food** and **Create recipe** to extend the catalogue. Portions are specified per serving. Pantry choices record ingredient availability, without measuring stock or deducting quantities.
6. Select a recipe under **Recipe catalogue**. **Edit recipe** opens its name, directions and ingredient quantities. **Delete recipe** asks for confirmation before removing it from future suggestions. Previously saved meals retain their original recipe and nutrition.

Ingredient filters use case-insensitive text matching against catalogue names. The estimated daily targets reproduce the Assignment 1 classroom formula (male constant and light-activity factor).

## Source and tests

- `DesktopApp` opens the embedded store and starts Swing. `ui/PlannerFrame`, `Forms` and `FoodLibrary` handle interaction.
- `service/Planner` coordinates planning. The Project 1 `RecipeMatcher`, `DietaryPreference`, `Recipe` and `NutritionCalculator` supply the underlying rules.
- `data/Database` manages commit, rollback and close. `MemberDao`, `CatalogDao` and `MealDao` contain parameterised SQL. The legacy console entry point remains available as `Main`.
- `PlannerTest` exercises a real embedded database, including shutdown/reopen, write rollback and a stale recipe selection. Run `mvn test`, or run the regression alone with `mvn "-Dtest=PlannerTest#checksChangedAllergen" test`.

## Revision evidence

`38635ff` is the first working GUI. `bf8fc97` adds a failing case for a previously selected recipe after an allergen edit. `1b2b10c` enforces eligibility in the transaction that writes the meal. `a155a07` changes the pantry, recipe and day-planning screens. Use `git show <hash>` to inspect a change. The local commits identify the AI implementation work.
