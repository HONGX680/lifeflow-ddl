package com.lifeflow.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.FontUIResource;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

/**
 * 界面统一使用的字体、颜色和间距。
 */
public final class UiTheme {
    public static final Color BACKGROUND = new Color(0xF4F6FB);
    public static final Color SURFACE = Color.WHITE;
    public static final Color SURFACE_ALT = new Color(0xF8FAFC);
    public static final Color PRIMARY = new Color(0x2563EB);
    public static final Color PRIMARY_DARK = new Color(0x1E3A8A);
    public static final Color PRIMARY_SOFT = new Color(0xEFF6FF);
    public static final Color TEXT = new Color(0x1F2937);
    public static final Color TEXT_MUTED = new Color(0x6B7280);
    public static final Color BORDER = new Color(0xE2E8F0);
    public static final Color SUCCESS = new Color(0x15803D);
    public static final Color WARNING = new Color(0xB45309);
    public static final Color DANGER = new Color(0xB91C1C);
    public static final Color HINT = new Color(0x94A3B8);

    private static final String FONT_FAMILY = resolveFontFamily();

    private UiTheme() {
    }

    public static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }

    public static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(style, size));
        label.setForeground(color);
        return label;
    }

    public static Border padding(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    /**
     * 让 Swing 默认字体跟随界面，避免不同组件字体大小不一致。
     */
    public static void installFonts() {
        FontUIResource base = new FontUIResource(font(Font.PLAIN, 13));
        List<Object> keys = new ArrayList<Object>();
        Enumeration<Object> enumeration = UIManager.getDefaults().keys();
        while (enumeration.hasMoreElements()) {
            keys.add(enumeration.nextElement());
        }
        for (Object key : keys) {
            if (UIManager.get(key) instanceof FontUIResource) {
                UIManager.put(key, base);
            }
        }
        UIManager.put("OptionPane.messageFont", base);
        UIManager.put("OptionPane.buttonFont", base);
        UIManager.put("Table.rowHeight", 34);
        UIManager.put("Table.showHorizontalLines", false);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new java.awt.Dimension(0, 0));
        UIManager.put("ScrollBar.width", 12);
    }

    private static String resolveFontFamily() {
        String[] preferred = {
                "Microsoft YaHei UI",
                "Microsoft YaHei",
                "PingFang SC",
                "Noto Sans CJK SC",
                "Source Han Sans SC",
                "SansSerif"
        };
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames();
        for (String candidate : preferred) {
            for (String family : available) {
                if (family.equalsIgnoreCase(candidate)) {
                    return family;
                }
            }
        }
        return Font.SANS_SERIF;
    }
}
