package com.cjlu.dietplan.ui;

import com.cjlu.dietplan.model.*;
import com.cjlu.dietplan.service.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.*;
import java.util.*;
import java.util.List;
import static com.cjlu.dietplan.ui.Widgets.*;

/** Coordinates screen events. Planner owns eligibility and all persistence operations. */
public final class PlannerFrame extends JFrame {
    private final Planner planner;
    private final Forms forms;
    private final FoodLibrary library;
    private final RecipeGallery gallery;
    private final JTabbedPane tabs=new JTabbedPane();
    private final JComboBox<Profile> members=new JComboBox<>();
    private final JComboBox<Recipe> recipes=new JComboBox<>();
    private final JComboBox<String> slot=new JComboBox<>(Planner.SLOTS.toArray(String[]::new));
    private final JSpinner servings=new JSpinner(new SpinnerNumberModel(1.0,0.25,10.0,0.25));
    private final JSpinner date=new JSpinner(new SpinnerDateModel());
    private final JTable meals=table("Meal","Recipe","Servings","Energy (kcal)","Dietary filters");
    private final JLabel status=new JLabel(), pantryStatus=new JLabel();
    private final JTextArea detail=new JTextArea(3,40);
    private final JProgressBar[] bars=new JProgressBar[4];
    private final JButton edit,pantry,save,remove,suggest;
    private boolean reloading;
    private List<Meal> saved=List.of();

    public PlannerFrame(Planner planner) {
        super("Diet & Meal Planning System");
        this.planner=planner; forms=new Forms(this,planner);
        edit=button("Edit member",() -> editMember(current()));
        pantry=button("Choose ingredients",() -> { if(forms.pantry(current())) refresh(); });
        save=button("Save meal",this::saveMeal);
        remove=button("Remove selected",this::removeMeal);
        suggest=button("Suggest for today",this::suggest);
        JPanel shell=new JPanel(new BorderLayout(0,8)); shell.setBackground(PAPER); shell.setBorder(pad(12,16)); setContentPane(shell);
        JPanel top=new JPanel(new BorderLayout()); top.setOpaque(false);
        top.add(heading("Meal planner",26),BorderLayout.WEST);
        members.setPreferredSize(new Dimension(180,27));
        top.add(row(new JLabel("Member"),members,button("New member",() -> editMember(null)),edit),BorderLayout.EAST);
        shell.add(top,BorderLayout.NORTH);
        library=new FoodLibrary(planner,forms,() -> { libraryRefresh(); refresh(); });
        gallery=new RecipeGallery(planner,this::useRecipeInPlan);
        tabs.addTab("Daily planner",plannerPanel()); tabs.addTab("Recipe gallery",gallery); tabs.addTab("Food library",library); shell.add(tabs);
        status.setBorder(pad(3,4)); shell.add(status,BorderLayout.SOUTH);
        members.addActionListener(e -> { if(!reloading) refresh(); });
        date.addChangeListener(e -> refresh());
        slot.addActionListener(e -> updateSave());
        recipes.addActionListener(e -> showRecipe());
        meals.getSelectionModel().addListSelectionListener(e -> remove.setEnabled(meals.getSelectedRow()>=0));
        setDefaultCloseOperation(EXIT_ON_CLOSE); setSize(950,695); setMinimumSize(new Dimension(790,630)); setLocationRelativeTo(null);
        libraryRefresh(); reloadMembers(0);
    }
    private JPanel plannerPanel() {
        JPanel panel=new JPanel(new BorderLayout(0,8)); panel.setBorder(pad(10,12));
        JPanel controls=new JPanel(); controls.setLayout(new BoxLayout(controls,BoxLayout.Y_AXIS));
        date.setEditor(new JSpinner.DateEditor(date,"yyyy-MM-dd"));
        date.setPreferredSize(new Dimension(130,28));
        slot.setPreferredSize(new Dimension(112,28));
        pantryStatus.setPreferredSize(new Dimension(235,28));
        ((JSpinner.DateEditor)date.getEditor()).getTextField().setEditable(false);
        controls.add(row(heading("Daily plan",19),new JLabel("Date"),date,pantry,pantryStatus));
        recipes.setRenderer(label(Recipe::getName)); recipes.setPreferredSize(new Dimension(200,27));
        controls.add(row(new JLabel("Recipe"),recipes,new JLabel("Meal"),slot,new JLabel("Servings"),servings,save,suggest));
        detail.setLineWrap(true); detail.setWrapStyleWord(true); detail.setEditable(false); detail.setOpaque(false);
        detail.setFont(new Font("Segoe UI",Font.PLAIN,13)); detail.setForeground(INK); detail.setBorder(pad(5,10));
        controls.add(detail); panel.add(controls,BorderLayout.NORTH);
        JPanel list=new JPanel(new BorderLayout(0,4)); list.add(row(heading("Saved meals",16),remove),BorderLayout.NORTH);
        meals.getColumnModel().getColumn(1).setPreferredWidth(180);
        list.add(new JScrollPane(meals)); panel.add(list);
        JPanel summary=new JPanel(new BorderLayout(0,3)); summary.add(heading("Daily totals / estimated targets",16),BorderLayout.NORTH);
        JPanel grid=new JPanel(new GridLayout(2,2,14,5));
        for (int i=0;i<4;i++) { bars[i]=new JProgressBar(); bars[i].setStringPainted(true); bars[i].setForeground(GREEN); grid.add(bars[i]); }
        summary.add(grid);
        summary.add(new JLabel("Course demo estimate uses the Project 1 male, light-activity formula."),BorderLayout.SOUTH);
        panel.add(summary,BorderLayout.SOUTH); return panel;
    }
    private void libraryRefresh() { library.refresh(); gallery.refresh(); }
    private void useRecipeInPlan(Recipe r) {
        tabs.setSelectedIndex(0);
        Profile member=current();
        if(member==null) {
            status.setText("Create a member to start a plan.");
            return;
        }
        for(int i=0;i<recipes.getItemCount();i++) {
            if(recipes.getItemAt(i).getRecipeId().equals(r.getRecipeId())) {
                recipes.setSelectedIndex(i);
                status.setText("Recipe \""+r.getName()+"\" selected. Pick a meal slot and save.");
                return;
            }
        }
        recipes.setSelectedIndex(-1);
        if(member.asUser().getPreference().isSuitable(r)) {
            detail.setText("\""+r.getName()+"\" needs ingredients that are not in your pantry yet. Add them with Choose ingredients first.");
        } else {
            detail.setText("\""+r.getName()+"\" is excluded by this member's dietary filters.");
        }
        status.setText("Select an available recipe to save a meal.");
    }
    private Profile current() { return (Profile)members.getSelectedItem(); }
    private LocalDate day() { return ((Date)date.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate(); }
    private void editMember(Profile profile) {
        Integer id=forms.profile(profile);
        if(id!=null) reloadMembers(id);
    }
    private void reloadMembers(int selected) {
        reloading=true;
        try {
            members.removeAllItems();
            for(Profile p:planner.members()) { members.addItem(p); if(p.id()==selected) members.setSelectedItem(p); }
        } finally { reloading=false; }
        refresh();
    }
    private void refresh() {
        try { loadDay(); } catch (RuntimeException ex) {
            saved=List.of(); edit.setEnabled(false); pantry.setEnabled(false); save.setEnabled(false); remove.setEnabled(false);
            ((DefaultTableModel)meals.getModel()).setRowCount(0); recipes.removeAllItems(); drawTotals(null);
            status.setText(ex.getMessage());
        }
    }
    private void loadDay() {
        Profile p=current(); recipes.removeAllItems();
        DefaultTableModel model=(DefaultTableModel)meals.getModel(); model.setRowCount(0);
        saved=List.of(); edit.setEnabled(p!=null); pantry.setEnabled(p!=null); remove.setEnabled(false);
        if(p==null) {
            pantryStatus.setText(""); status.setText("Create a member to start a plan.");
            detail.setText("Choose New member, then type the ingredients you have available.");
        } else {
            int count=planner.pantry(p.id()).size();
            pantryStatus.setText(count+" ingredients available");
            planner.matches(p.id()).forEach(recipes::addItem);
            saved=planner.meals(p.id(),day());
            for(Meal m:saved) model.addRow(new Object[]{m.slot(),m.recipe().getName(),m.servings(),
                    Math.round(m.nutrition().getCalories()),p.asUser().getPreference().isSuitable(m.recipe())?"Match":"Review filters"});
            status.setText(saved.size()+" meals saved for "+p.name()+" · "+day());
            showRecipe();
        }
        updateSave(); drawTotals(p);
    }
    private void drawTotals(Profile p) {
        NutritionInfo n=DaySummary.total(saved);
        NutritionGoal goal=p==null?null:new NutritionCalculator().calculateDailyGoal(p.asUser());
        String[] names={"Energy","Protein","Carbohydrate","Fat"}, units={"kcal","g","g","g"};
        double[] totals={n.getCalories(),n.getProtein(),n.getCarbohydrates(),n.getFat()};
        double[] targets=goal==null?new double[4]:new double[]{goal.getDailyCalories(),goal.getDailyProtein(),goal.getDailyCarbohydrates(),goal.getDailyFat()};
        for(int i=0;i<4;i++) {
            long pct=targets[i]>0?Math.round(100*totals[i]/targets[i]):0;
            bars[i].setValue((int)Math.min(100,pct));
            bars[i].setString(p==null?names[i]+" —":String.format("%s   %.0f / %.0f %s   (%d%%)",names[i],totals[i],targets[i],units[i],pct));
        }
    }
    private void showRecipe() {
        Recipe r=(Recipe)recipes.getSelectedItem();
        if (r==null) {
            Profile p=current();
            List<RecipeMatch> near=p==null?List.of():planner.nearMatches(p.id(),3);
            if (near.isEmpty()) detail.setText("No matching recipes. Browse recipes in the Food library, then type the ingredients you have. Matches also use the member’s saved dietary filters.");
            else {
                StringBuilder text=new StringBuilder("No recipe matches all your ingredients. Closest matches:\n");
                for (RecipeMatch m:near)
                    text.append("· ").append(m.recipe().getName())
                        .append(" (you have ").append(m.availableIngredients()).append(" of ").append(m.totalIngredients())
                        .append(") — add ").append(String.join(", ",m.missingIngredientNames())).append("\n");
                detail.setText(text.toString().strip());
            }
        }
        else detail.setText("Per serving: "+String.join(", ",r.getIngredients().stream().map(Object::toString).toList())
                +"\n"+r.getInstructions()+"  ·  "+r.calculateNutrition());
        updateSave();
    }
    private void updateSave() { save.setEnabled(current()!=null && recipes.getSelectedItem()!=null); }
    private void saveMeal() {
        Recipe r=(Recipe)recipes.getSelectedItem();
        try { servings.commitEdit(); } catch(java.text.ParseException ex) { throw new IllegalArgumentException("Enter 0.25 to 10 servings."); }
        planner.saveMeal(current().id(),day(),(String)slot.getSelectedItem(),r.getRecipeId(),((Number)servings.getValue()).doubleValue());
        refresh();
    }
    private void suggest() {
        Profile p=current();
        if(p==null) { status.setText("Create a member to start a plan."); return; }
        List<RecipeSuggestion> ideas=planner.suggestForDay(p.id(),day(),3);
        if(ideas.isEmpty()) detail.setText("Today's nutrition target is already covered. Nothing left to plan.");
        else {
            StringBuilder text=new StringBuilder("Suggested for the rest of today:\n");
            String[] names={"energy","protein","carbs","fat"};
            for (RecipeSuggestion s:ideas) {
                text.append("· ").append(s.recipe().getName()).append(" — covers");
                StringBuilder parts=new StringBuilder();
                for (int i=0;i<4;i++) if(s.coverage()[i]>0) parts.append(" ").append(Math.round(s.coverage()[i]*100)).append("% ").append(names[i]).append(",");
                if (parts.length()>0) parts.setLength(parts.length()-1); else parts.append(" very little");
                text.append(parts).append("\n");
            }
            detail.setText(text.toString().strip());
        }
    }
    private void removeMeal() {
        int i=meals.getSelectedRow();
        if(i<0) return;
        Meal m=saved.get(i);
        if(confirm("Remove "+m.recipe().getName()+" from "+day()+"?")) {
            planner.removeMeal(current().id(),day(),m.slot(),m.recipe().getRecipeId()); refresh();
        }
    }
    private boolean confirm(String prompt) {
        return JOptionPane.showConfirmDialog(this,prompt,"Update plan",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION;
    }
}
