package com.lifeflow.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/**
 * 带圆角背景的卡片容器。
 */
public final class CardPanel extends JPanel {
    private final Color borderColor;
    private final int arc;

    public CardPanel(LayoutManager layout, Color background, Color borderColor) {
        this(layout, background, borderColor, 16);
    }

    public CardPanel(LayoutManager layout, Color background, Color borderColor, int arc) {
        super(layout);
        this.borderColor = borderColor;
        this.arc = arc;
        setOpaque(false);
        setBackground(background);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth() - 1;
            int height = getHeight() - 1;
            copy.setColor(getBackground());
            copy.fillRoundRect(0, 0, width, height, arc, arc);
            if (borderColor != null) {
                copy.setColor(borderColor);
                copy.drawRoundRect(0, 0, width, height, arc, arc);
            }
        } finally {
            copy.dispose();
        }
        super.paintComponent(graphics);
    }
}
