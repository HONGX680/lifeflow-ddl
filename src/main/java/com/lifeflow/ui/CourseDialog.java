package com.lifeflow.ui;

import com.lifeflow.DataLayer;
import com.lifeflow.common.ServiceResult;
import com.lifeflow.model.Course;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * 课程管理对话框：新增课程、启用或停用课程。
 */
public final class CourseDialog extends JDialog {
    private static final String[] COLUMNS = {"状态", "课程代码", "课程名称", "创建时间"};

    private final DataLayer layer;
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final HintTextField nameField = new HintTextField("课程名称");
    private final HintTextField codeField = new HintTextField("课程代码 如 JAVA-01");
    private final JLabel messageLabel = new JLabel(" ");
    private final AppButton addButton = new AppButton("添加课程", AppButton.Style.PRIMARY);
    private final AppButton toggleButton = new AppButton("停用课程", AppButton.Style.SECONDARY);
    private final List<Course> courses = new ArrayList<Course>();
    private boolean changed;

    private CourseDialog(Window owner, DataLayer layer) {
        super(owner, "课程管理", ModalityType.APPLICATION_MODAL);
        this.layer = layer;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent());
        pack();
        setMinimumSize(new Dimension(700, 480));
        setLocationRelativeTo(owner);
        setResizable(false);

        nameField.addActionListener(event -> addCourse());
        codeField.addActionListener(event -> addCourse());
        addButton.addActionListener(event -> addCourse());
        toggleButton.addActionListener(event -> toggleSelectedCourse());
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateToggleButton();
            }
        });
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                nameField.requestFocusInWindow();
            }
        });
        reload(null);
    }

    public static boolean show(Window owner, DataLayer layer) {
        CourseDialog dialog = new CourseDialog(owner, layer);
        dialog.setVisible(true);
        return dialog.changed;
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(UiTheme.SURFACE);
        root.setBorder(UiTheme.padding(22, 24, 18, 24));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel text = new JPanel(new BorderLayout());
        text.setOpaque(false);
        JLabel title = UiTheme.label("课程管理", Font.BOLD, 22, UiTheme.TEXT);
        JLabel subtitle = UiTheme.label("维护课程名称与课程代码；停用后不再出现在新建任务的课程列表中",
                Font.PLAIN, 13, UiTheme.TEXT_MUTED);
        text.add(title, BorderLayout.NORTH);
        text.add(subtitle, BorderLayout.SOUTH);
        heading.add(text, BorderLayout.CENTER);
        root.add(heading, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);

        CardPanel formCard = new CardPanel(new FlowLayout(FlowLayout.LEFT, 8, 10),
                UiTheme.SURFACE_ALT, UiTheme.BORDER, 12);
        formCard.setBorder(UiTheme.padding(6, 12, 6, 12));
        JLabel newLabel = UiTheme.label("新增课程", Font.BOLD, 13, UiTheme.TEXT);
        nameField.setPreferredSize(new Dimension(170, 34));
        codeField.setPreferredSize(new Dimension(170, 34));
        styleInput(nameField);
        styleInput(codeField);
        formCard.add(newLabel);
        formCard.add(nameField);
        formCard.add(codeField);
        formCard.add(addButton);
        center.add(formCard, BorderLayout.NORTH);

        styleTable();
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.getViewport().setBackground(UiTheme.SURFACE);
        center.add(scroll, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        messageLabel.setFont(UiTheme.font(Font.PLAIN, 12));
        messageLabel.setForeground(UiTheme.TEXT_MUTED);
        AppButton closeButton = new AppButton("关闭", AppButton.Style.SECONDARY);
        closeButton.addActionListener(event -> dispose());
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        footer.add(messageLabel, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(toggleButton);
        buttons.add(closeButton);
        footer.add(buttons, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);

        updateToggleButton();
        return root;
    }

    private void styleInput(JTextField field) {
        if (field.getBorder() == null) {
            field.setBorder(UiTheme.padding(6, 8, 6, 8));
        } else {
            field.setBorder(BorderFactory.createCompoundBorder(field.getBorder(),
                    UiTheme.padding(5, 7, 5, 7)));
        }
        field.setFont(UiTheme.font(Font.PLAIN, 14));
    }

    private void styleTable() {
        table.setFont(UiTheme.font(Font.PLAIN, 13));
        table.setRowHeight(32);
        table.setShowGrid(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(UiTheme.PRIMARY_SOFT);
        table.setSelectionForeground(UiTheme.TEXT);
        table.setFillsViewportHeight(true);
        table.setBackground(UiTheme.SURFACE);
        table.setForeground(UiTheme.TEXT);
        table.setPreferredScrollableViewportSize(new Dimension(600, 260));
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setBackground(UiTheme.SURFACE_ALT);
        table.getTableHeader().setForeground(UiTheme.TEXT_MUTED);
        table.getTableHeader().setFont(UiTheme.font(Font.BOLD, 12));

        DefaultTableCellRenderer cell = new DefaultTableCellRenderer();
        cell.setBorder(UiTheme.padding(0, 10, 0, 10));
        cell.setFont(UiTheme.font(Font.PLAIN, 13));
        table.setDefaultRenderer(Object.class, cell);

        DefaultTableCellRenderer status = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable source, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component component = super.getTableCellRendererComponent(
                        source, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(UiTheme.padding(0, 10, 0, 10));
                setFont(UiTheme.font(Font.BOLD, 13));
                if (!isSelected) {
                    setForeground("启用".equals(value) ? UiTheme.SUCCESS : UiTheme.TEXT_MUTED);
                }
                return component;
            }
        };
        table.getColumnModel().getColumn(0).setCellRenderer(status);
        table.getColumnModel().getColumn(0).setPreferredWidth(64);
        table.getColumnModel().getColumn(1).setPreferredWidth(130);
        table.getColumnModel().getColumn(2).setPreferredWidth(280);
        table.getColumnModel().getColumn(3).setPreferredWidth(150);
    }

    private void reload(Long selectCourseId) {
        try {
            courses.clear();
            courses.addAll(layer.courseService().listCourses(true));
            tableModel.setRowCount(0);
            int selectedRow = -1;
            for (int index = 0; index < courses.size(); index++) {
                Course course = courses.get(index);
                tableModel.addRow(new Object[] {
                        course.isActive() ? "启用" : "停用",
                        course.getCode(),
                        course.getName(),
                        UiSupport.formatDateTime(course.getCreatedAt())
                });
                if (selectCourseId != null && selectCourseId.equals(course.getId())) {
                    selectedRow = index;
                }
            }
            if (selectedRow >= 0) {
                table.setRowSelectionInterval(selectedRow, selectedRow);
                table.scrollRectToVisible(table.getCellRect(selectedRow, 0, true));
            }
            updateToggleButton();
        } catch (RuntimeException exception) {
            setMessage("加载课程失败：" + exception.getMessage(), UiTheme.DANGER);
        }
    }

    private Course selectedCourse() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= courses.size()) {
            return null;
        }
        return courses.get(modelRow);
    }

    private void updateToggleButton() {
        Course course = selectedCourse();
        if (course == null) {
            toggleButton.setEnabled(false);
            toggleButton.setText("停用课程");
        } else {
            toggleButton.setEnabled(true);
            toggleButton.setText(course.isActive() ? "停用课程" : "启用课程");
        }
    }

    private void addCourse() {
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        String code = codeField.getText() == null ? "" : codeField.getText().trim();
        if (name.isEmpty()) {
            setMessage("课程名称不能为空", UiTheme.DANGER);
            nameField.requestFocusInWindow();
            return;
        }
        if (code.isEmpty()) {
            setMessage("课程代码不能为空", UiTheme.DANGER);
            codeField.requestFocusInWindow();
            return;
        }
        for (Course course : courses) {
            if (course.getCode().equalsIgnoreCase(code)) {
                setMessage("课程代码已存在：" + code, UiTheme.DANGER);
                codeField.requestFocusInWindow();
                return;
            }
        }
        try {
            ServiceResult<Course> result = layer.courseService().createCourse(name, code);
            if (!result.isOk()) {
                setMessage(result.getMessage(), UiTheme.DANGER);
                return;
            }
            changed = true;
            nameField.setText("");
            codeField.setText("");
            reload(result.getValue().getId());
            setMessage("课程已添加：" + result.getValue().getCode(), UiTheme.SUCCESS);
            nameField.requestFocusInWindow();
        } catch (RuntimeException exception) {
            setMessage("添加课程失败：" + exception.getMessage(), UiTheme.DANGER);
        }
    }

    private void toggleSelectedCourse() {
        Course course = selectedCourse();
        if (course == null) {
            setMessage("请先选择一门课程", UiTheme.DANGER);
            return;
        }
        try {
            boolean target = !course.isActive();
            ServiceResult<Void> result =
                    layer.courseService().setActive(course.getId(), target);
            if (!result.isOk()) {
                setMessage(result.getMessage(), UiTheme.DANGER);
                return;
            }
            changed = true;
            reload(course.getId());
            setMessage(target ? "课程已启用" : "课程已停用", UiTheme.SUCCESS);
        } catch (RuntimeException exception) {
            setMessage("更新课程状态失败：" + exception.getMessage(), UiTheme.DANGER);
        }
    }

    private void setMessage(String message, java.awt.Color color) {
        messageLabel.setText(message == null || message.isBlank() ? " " : message);
        messageLabel.setForeground(color);
    }
}
