package com.cjlu.dietplan.ui;

import com.cjlu.dietplan.model.*;
import com.cjlu.dietplan.service.Planner;
import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

public class PlannerFrame extends JFrame {
    private final Planner planner;
    private final JComboBox<Profile> members=new JComboBox<>();
    private final JTextField pantry=new JTextField(20), date=new JTextField(LocalDate.now().toString(),10);
    private final JComboBox<String> slot=new JComboBox<>(Planner.SLOTS.toArray(String[]::new));
    private final JComboBox<String> recipes=new JComboBox<>();
    private final JTextArea output=new JTextArea(12,57);
    public PlannerFrame(Planner planner) {
        super("Diet & Meal Planning System");
        this.planner=planner;
        JPanel panel=new JPanel(new GridLayout(0,1));
        panel.add(row(new JLabel("Member"),members,button("Register",this::register)));
        panel.add(row(new JLabel("Food IDs (comma separated)"),pantry,button("Save pantry",this::savePantry)));
        panel.add(row(new JLabel("Date (YYYY-MM-DD)"),date,slot,recipes,button("Save meal",this::saveMeal)));
        panel.add(button("Reload plan",this::refresh));
        add(panel,BorderLayout.NORTH); output.setEditable(false); add(new JScrollPane(output));
        planner.members().forEach(members::addItem);
        members.addActionListener(e -> refresh()); refresh();
        pack(); setDefaultCloseOperation(EXIT_ON_CLOSE); setLocationRelativeTo(null);
    }
    private JPanel row(Component... parts) {
        JPanel row=new JPanel(); for (Component p:parts) row.add(p); return row;
    }
    private JButton button(String title,Runnable work) {
        JButton b=new JButton(title);
        b.addActionListener(e -> { try { work.run(); } catch (RuntimeException ex) { JOptionPane.showMessageDialog(this,ex.getMessage()); }});
        return b;
    }
    private Profile member() {
        Profile p=(Profile)members.getSelectedItem();
        if (p==null) throw new IllegalArgumentException("Register a member first.");
        return p;
    }
    private void register() {
        String name=JOptionPane.showInputDialog(this,"Member name");
        if (name==null) return;
        int id=planner.saveProfile(new Profile(0,name,25,170,65,"","",""));
        members.removeAllItems(); planner.members().forEach(members::addItem);
        for (int i=0;i<members.getItemCount();i++) if (members.getItemAt(i).id()==id) members.setSelectedIndex(i);
    }
    private void savePantry() {
        Set<String> ids=new HashSet<>();
        for (String id:pantry.getText().split(",")) if (!id.isBlank()) ids.add(id.strip());
        planner.savePantry(member().id(),ids); refresh();
    }
    private void saveMeal() {
        if (recipes.getSelectedItem()==null) throw new IllegalArgumentException("Select a matching recipe.");
        planner.saveMeal(member().id(),LocalDate.parse(date.getText()),(String)slot.getSelectedItem(),(String)recipes.getSelectedItem(),1); refresh();
    }
    private void refresh() {
        recipes.removeAllItems(); output.setText(""); pantry.setText("");
        for (FoodItem f:planner.foods()) output.append(f.getFoodId()+"  "+f.getName()+"\n");
        if (members.getSelectedItem()==null) return;
        int id=member().id();
        pantry.setText(String.join(",",planner.pantry(id)));
        for (Recipe r:planner.matches(id)) recipes.addItem(r.getRecipeId());
        List<Meal> meals=planner.meals(id,LocalDate.parse(date.getText()));
        for (Meal m:meals) output.append(m.slot()+"  "+m.recipe().getName()+"\n");
    }
}
