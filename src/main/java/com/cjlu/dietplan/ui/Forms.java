package com.cjlu.dietplan.ui;

import com.cjlu.dietplan.model.*;
import com.cjlu.dietplan.service.Planner;
import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.Supplier;
import static com.cjlu.dietplan.ui.Widgets.*;

final class Forms {
    private final Component parent;
    private final Planner planner;
    Forms(Component parent,Planner planner) { this.parent=parent; this.planner=planner; }

    private <T> T edit(String title,JComponent panel,Supplier<T> submit) {
        while (JOptionPane.showConfirmDialog(parent,panel,title,JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION) {
            try { return submit.get(); }
            catch (IllegalArgumentException ex) { JOptionPane.showMessageDialog(parent,ex.getMessage(),"Check your entry",JOptionPane.WARNING_MESSAGE); }
        }
        return null;
    }
    private JPanel fields(String[] labels,JComponent... inputs) {
        JPanel p=new JPanel(new GridLayout(0,2,10,7));
        for (int i=0;i<labels.length;i++) { p.add(new JLabel(labels[i])); p.add(inputs[i]); }
        return p;
    }
    private static double number(JTextField field,String label) {
        try { return Double.parseDouble(field.getText().strip()); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException("Enter a number for "+label+"."); }
    }
    Integer profile(Profile base) {
        JTextField name=new JTextField(base==null?"":base.name(),20);
        JSpinner age=new JSpinner(new SpinnerNumberModel(base==null?25:base.age(),18,100,1));
        JTextField height=new JTextField(base==null?"170":String.valueOf(base.height()));
        JTextField weight=new JTextField(base==null?"65":String.valueOf(base.weight()));
        JTextField preferred=new JTextField(base==null?"":base.preferred()), avoided=new JTextField(base==null?"":base.avoided()),
                allergens=new JTextField(base==null?"":base.allergens());
        JPanel form=fields(new String[]{"Name","Age (years)","Height (cm)","Weight (kg)","Preferred ingredients","Avoided ingredients","Allergen keywords"},
                name,age,height,weight,preferred,avoided,allergens);
        JPanel panel=new JPanel(new BorderLayout(0,10)); panel.add(form);
        panel.add(new JLabel("Separate keywords with commas. Filters match text in ingredient names."),BorderLayout.SOUTH);
        return edit(base==null?"New member":"Edit member",panel,() -> {
            try { age.commitEdit(); } catch(java.text.ParseException ex) { throw new IllegalArgumentException("Enter an age from 18 to 100."); }
            return planner.saveProfile(new Profile(base==null?0:base.id(),name.getText(),(Integer)age.getValue(),
                    number(height,"height"),number(weight,"weight"),preferred.getText(),avoided.getText(),allergens.getText()));
        });
    }
    boolean pantry(Profile member) {
        List<FoodItem> foods=planner.foods();
        Set<String> saved=planner.pantry(member.id());
        Map<FoodItem,JCheckBox> boxes=new LinkedHashMap<>();
        JPanel checklist=new JPanel(new GridLayout(0,2,8,2));
        for (FoodItem food:foods) {
            JCheckBox box=new JCheckBox(food.getName(),saved.contains(food.getFoodId()));
            checklist.add(box);
            boxes.put(food,box);
        }

        JTextArea input=new JTextArea(8,38);
        input.setLineWrap(true);
        input.setWrapStyleWord(true);
        Runnable showNames=() -> {
            List<String> names=new ArrayList<>();
            boxes.forEach((food,box) -> { if (box.isSelected()) names.add(food.getName()); });
            input.setText(String.join("\n",names));
            input.setCaretPosition(0);
        };
        showNames.run();
        JPanel typed=new JPanel(new BorderLayout(0,6));
        typed.add(new JLabel("Separate ingredient names with commas or new lines."),BorderLayout.NORTH);
        typed.add(scroll(input,520,240));
        JScrollPane choices=scroll(checklist,520,240);
        choices.getVerticalScrollBar().setUnitIncrement(20);
        CardLayout layout=new CardLayout();
        JPanel cards=new JPanel(layout);
        cards.add(typed,"text");
        cards.add(choices,"list");

        JRadioButton type=new JRadioButton("Type names",true);
        JRadioButton check=new JRadioButton("Choose from list");
        ButtonGroup modes=new ButtonGroup();
        modes.add(type); modes.add(check);
        type.addActionListener(e -> {
            // Clicking the active mode must not overwrite a draft.
            if (choices.isVisible()) {
                showNames.run();
                layout.show(cards,"text");
            }
        });
        check.addActionListener(e -> {
            if (!typed.isVisible()) return;
            if (applyTypedPantry(input.getText(),boxes)) layout.show(cards,"list");
            else type.setSelected(true);
        });

        JPanel panel=new JPanel(new BorderLayout(0,8));
        panel.add(row(type,check),BorderLayout.NORTH);
        panel.add(cards);
        while (JOptionPane.showConfirmDialog(parent,panel,"Available ingredients · "+member.name(),
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION) {
            if (type.isSelected() && !applyTypedPantry(input.getText(),boxes)) continue;
            Set<String> selected=new HashSet<>();
            boxes.forEach((food,box) -> { if (box.isSelected()) selected.add(food.getFoodId()); });
            planner.savePantry(member.id(),selected);
            return true;
        }
        return false;
    }

    private boolean applyTypedPantry(String text,Map<FoodItem,JCheckBox> boxes) {
        Set<String> selected=new HashSet<>();
        List<String> unknown=new ArrayList<>();
        for (String line:text.split("\\R")) {
            // An existing catalogue name may itself contain a comma.
            Optional<FoodItem> exact=boxes.keySet().stream()
                    .filter(food -> food.getName().equalsIgnoreCase(line.strip())).findFirst();
            if (exact.isPresent()) {
                selected.add(exact.get().getFoodId());
                continue;
            }
            for (String token:line.split("[,，、]")) {
                String term=token.strip();
                if (term.isEmpty()) continue;
                List<FoodItem> found=planner.findFoods(term);
                if (found.isEmpty()) { unknown.add(term); continue; }
                FoodItem chosen=found.get(0);
                if (found.size()>1 && !chosen.getName().equalsIgnoreCase(term)) {
                    chosen=pickFood(term,found);
                    if (chosen==null) return false;
                }
                selected.add(chosen.getFoodId());
            }
        }
        if (!unknown.isEmpty()) {
            String prompt="Not in the catalogue: "+String.join(", ",unknown)+". Continue without these ingredients?";
            if (JOptionPane.showConfirmDialog(parent,prompt,"Unknown ingredients",
                    JOptionPane.YES_NO_OPTION,JOptionPane.QUESTION_MESSAGE)!=JOptionPane.YES_OPTION) return false;
        }
        boxes.forEach((food,box) -> box.setSelected(selected.contains(food.getFoodId())));
        return true;
    }
    private FoodItem pickFood(String term,List<FoodItem> candidates) {
        JList<FoodItem> list=new JList<>(candidates.toArray(FoodItem[]::new));
        list.setCellRenderer(label(FoodItem::getName));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setSelectedIndex(0);
        int result=JOptionPane.showConfirmDialog(parent,scroll(list,300,170),
                "Several foods match \""+term+"\" — pick one",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE);
        return result==JOptionPane.OK_OPTION?list.getSelectedValue():null;
    }
    boolean food() {
        JTextField name=new JTextField(24), kcal=new JTextField(10),p=new JTextField(10),c=new JTextField(10),f=new JTextField(10);
        JPanel form=fields(new String[]{"Food name","Energy (kcal)","Protein (g)","Carbohydrate (g)","Fat (g)"},name,kcal,p,c,f);
        return Boolean.TRUE.equals(edit("Add food · values per 100 g",form,() -> {
            planner.addFood(name.getText(),number(kcal,"energy"),number(p,"protein"),number(c,"carbohydrate"),number(f,"fat")); return true;
        }));
    }
    String recipe(Recipe original) {
        JTextField name=new JTextField(original==null ? "" : original.getName(),24);
        JTextField directions=new JTextField(original==null ? "" : original.getInstructions(),30);
        Map<String,Double> quantities=new HashMap<>();
        if (original!=null) {
            for (RecipeIngredient part:original.getIngredients())
                quantities.put(part.getFoodItem().getFoodId(),part.getQuantityGrams());
        }
        JPanel amounts=new JPanel(new GridLayout(0,4,10,6));
        List<FoodItem> foods=planner.foods();
        Map<FoodItem,JTextField> inputs=new LinkedHashMap<>();
        for(FoodItem food:foods) {
            Double amount=quantities.get(food.getFoodId());
            JTextField qty=new JTextField(amount==null ? "" : amount.toString(),8); inputs.put(food,qty);
            amounts.add(new JLabel(food.getName()+" (g)")); amounts.add(qty);
        }
        JPanel panel=new JPanel(new BorderLayout(0,10));
        panel.add(fields(new String[]{"Recipe name","Cooking directions"},name,directions),BorderLayout.NORTH);
        panel.add(scroll(amounts,640,420)); panel.add(new JLabel("Enter grams for one serving. Leave unused ingredients blank."),BorderLayout.SOUTH);
        return edit(original==null ? "Create recipe" : "Edit recipe",panel,() -> {
            Map<String,Double> grams=new LinkedHashMap<>();
            inputs.forEach((food,field) -> { if (!field.getText().isBlank()) grams.put(food.getFoodId(),number(field,food.getName())); });
            return planner.saveRecipe(original==null ? null : original.getRecipeId(),name.getText(),directions.getText(),grams);
        });
    }
}
