package com.lifeflow.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

/**
 * 支持主要、次要、危险和幽灵四种外观的圆角按钮。
 */
public final class AppButton extends JButton {
    public enum Style {
        PRIMARY(new Color(0x2563EB), new Color(0x1D4ED8), new Color(0x1E40AF),
                new Color(0xF3F4F6), Color.WHITE, Color.WHITE, new Color(0x9CA3AF)),
        SECONDARY(Color.WHITE, new Color(0xEFF6FF), new Color(0xDBEAFE),
                new Color(0xF3F4F6), new Color(0x1F2937), new Color(0x1F2937),
                new Color(0x9CA3AF)),
        DANGER(new Color(0xDC2626), new Color(0xB91C1C), new Color(0x991B1B),
                new Color(0xF3F4F6), Color.WHITE, Color.WHITE, new Color(0x9CA3AF)),
        GHOST(new Color(0, 0, 0, 0), new Color(0xF1F5F9), new Color(0xE2E8F0),
                new Color(0, 0, 0, 0), new Color(0x374151), new Color(0x111827),
                new Color(0x9CA3AF));

        private final Color normal;
        private final Color hover;
        private final Color pressed;
        private final Color disabled;
        private final Color foreground;
        private final Color hoverForeground;
        private final Color disabledForeground;

        Style(Color normal, Color hover, Color pressed, Color disabled,
                Color foreground, Color hoverForeground, Color disabledForeground) {
            this.normal = normal;
            this.hover = hover;
            this.pressed = pressed;
            this.disabled = disabled;
            this.foreground = foreground;
            this.hoverForeground = hoverForeground;
            this.disabledForeground = disabledForeground;
        }
    }

    private final Style style;

    public AppButton(String text, Style style) {
        super(text);
        this.style = style;
        setFont(UiTheme.font(Font.BOLD, 13));
        setForeground(style.foreground);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setMargin(new Insets(8, 14, 8, 14));
        setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setRolloverEnabled(true);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill;
            if (!isEnabled()) {
                fill = style.disabled;
            } else if (getModel().isPressed()) {
                fill = style.pressed;
            } else if (getModel().isRollover()) {
                fill = style.hover;
            } else {
                fill = style.normal;
            }
            copy.setColor(fill);
            copy.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            if (style == Style.SECONDARY) {
                copy.setColor(UiTheme.BORDER);
                copy.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            }
        } finally {
            copy.dispose();
        }
        if (!isEnabled()) {
            setForeground(style.disabledForeground);
        } else if (getModel().isRollover()) {
            setForeground(style.hoverForeground);
        } else {
            setForeground(style.foreground);
        }
        super.paintComponent(graphics);
    }
}
