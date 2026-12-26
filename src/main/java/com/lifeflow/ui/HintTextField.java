package com.lifeflow.ui;

import javax.swing.JTextField;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 空内容时显示浅色提示文本的输入框。
 */
public final class HintTextField extends JTextField {
    private final String hint;

    public HintTextField(String hint) {
        this.hint = hint;
        setFont(UiTheme.font(java.awt.Font.PLAIN, 13));
        setForeground(UiTheme.TEXT);
    }

    public HintTextField(String hint, int columns) {
        this(hint);
        setColumns(columns);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (getText().isEmpty() && hint != null && !hint.isEmpty()) {
            Graphics2D copy = (Graphics2D) graphics.create();
            try {
                copy.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                copy.setColor(UiTheme.HINT);
                copy.setFont(getFont());
                int offset = getInsets().left + 2;
                int baseline = (getHeight() - getFontMetrics(getFont()).getHeight()) / 2
                        + getFontMetrics(getFont()).getAscent();
                copy.drawString(hint, offset, baseline);
            } finally {
                copy.dispose();
            }
        }
    }
}
