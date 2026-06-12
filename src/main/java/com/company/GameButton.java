package com.company;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class GameButton extends JButton {

    private boolean hover;
    private boolean pressed;

    public GameButton(String text) {
        super(text);

        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setForeground(Color.WHITE);
        setFont(new Font("Segoe UI", Font.BOLD, 18));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                pressed = true;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        int w = getWidth();
        int h = getHeight();

        // тень
        g2.setColor(new Color(0, 0, 0, 80));
        g2.fillRoundRect(4, 4, w - 4, h - 4, 25, 25);

        Color c1;
        Color c2;

        if (pressed) {
            c1 = new Color(90, 70, 255);
            c2 = new Color(120, 80, 255);
        } else if (hover) {
            c1 = new Color(255, 120, 50);
            c2 = new Color(255, 60, 120);
        } else {
            c1 = new Color(255, 170, 0);
            c2 = new Color(255, 80, 0);
        }

        g2.setPaint(new GradientPaint(0, 0, c1, 0, h, c2));
        g2.fillRoundRect(0, 0, w - 4, h - 4, 25, 25);

        // блик
        g2.setColor(new Color(255, 255, 255, 50));
        g2.fillRoundRect(3, 3, w - 10, h / 2, 20, 20);

        g2.dispose();

        super.paintComponent(g);
    }
}