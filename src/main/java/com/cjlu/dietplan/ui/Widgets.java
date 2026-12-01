package com.cjlu.dietplan.ui;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.function.Function;

final class Widgets {
    static final Color INK=new Color(30,54,47), GREEN=new Color(38,98,74), PAPER=new Color(248,250,247);
    static Border pad(int y,int x) { return new EmptyBorder(y,x,y,x); }
    static JPanel row(Component... items) {
        JPanel p=new JPanel(new FlowLayout(FlowLayout.LEFT,8,4));
        p.setOpaque(false);
        for(Component item:items) p.add(item);
        return p;
    }
    static JLabel heading(String text,int size) {
        JLabel l=new JLabel(text); l.setForeground(INK); l.setFont(new Font("Segoe UI",Font.BOLD,size)); return l;
    }
    static JButton button(String label,Runnable action) {
        JButton b=new JButton(label);
        b.addActionListener(e -> {
            try { action.run(); }
            catch (RuntimeException ex) { JOptionPane.showMessageDialog(b,ex.getMessage(),"Could not finish",JOptionPane.WARNING_MESSAGE); }
        });
        return b;
    }
    static <T> ListCellRenderer<T> label(Function<T,String> display) {
        DefaultListCellRenderer renderer=new DefaultListCellRenderer();
        return (list,value,i,sel,focus) -> renderer.getListCellRendererComponent(list,value==null?"":display.apply(value),i,sel,focus);
    }
    static JTable table(String... columns) {
        JTable t=new JTable(new DefaultTableModel(columns,0) {
            @Override public boolean isCellEditable(int r,int c) { return false; }
        });
        t.setRowHeight(27); t.setFillsViewportHeight(true); t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setReorderingAllowed(false); return t;
    }
    static JScrollPane scroll(Component content,int width,int height) {
        JScrollPane pane=new JScrollPane(content);
        pane.setPreferredSize(new Dimension(width,height)); return pane;
    }
}
