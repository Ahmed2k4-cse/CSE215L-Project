import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;

// A dropdown with a fixed list of choices and a last choice, "Custom...".
// Choosing Custom... turns the dropdown into a typeable field; Esc in that field turns it back.
public class ChoiceField extends JPanel {

// Shows the dropdown with this value chosen (or nothing chosen if it is not in the list)

public static final String CUSTOM_LABEL = "Custom...";
    private static final String LIST_CARD = "list";
    private static final String TEXT_CARD = "text";

    private final CardLayout cards = new CardLayout();
    private final JComboBox<String> combo = new JComboBox<>();
    private final JTextField text = new JTextField();

    private final List<String> options = new ArrayList<>();
    private String lastChoice = "";
    private boolean custom = false;
    private boolean loading = false;
    private final boolean allowCustom;

    public ChoiceField() {
        this(true);
    }

    // Switches to custom text entry when Custom is selected.
    private void onComboChanged() {
        if (loading) {
            return;
        }
        Object item = combo.getSelectedItem();
        if (CUSTOM_LABEL.equals(item)) {
            showText("", true);
        } else {
            lastChoice = item == null ? "" : item.toString();
        }
    }

    // Rebuilds the dropdown from the current options.
    private void fillCombo() {
        loading = true;
        try {
            combo.removeAllItems();
            for (String o : options) {
                combo.addItem(o);
            }
            if (allowCustom) {
                combo.addItem(CUSTOM_LABEL);
            }
            combo.setSelectedIndex(-1);
        } finally {
            loading = false;
        }
    }

    // Displays the dropdown and selects a matching option.
    private void showList(String value) {
        custom = false;
        int index = value == null ? -1 : indexOf(value);
        loading = true;
        try {
            combo.setSelectedIndex(index);
        } finally {
            loading = false;
        }
        lastChoice = index < 0 ? "" : options.get(index);
        cards.show(this, LIST_CARD);
    }

    // Displays the custom text field.
    private void showText(String value, boolean focus) {
        custom = true;
        text.setText(value);
        cards.show(this, TEXT_CARD);
        if (focus) {
            text.requestFocusInWindow();
        }
    }

    // Finds an option without regard to letter case.
    private int indexOf(String value) {
        for (int i = 0; i < options.size(); i++) {
            if (options.get(i).equalsIgnoreCase(value.trim())) {
                return i;
            }
        }
        return -1;
    }

// With allowCustom false the dropdown has only the fixed choices (no Custom... choice)
    public ChoiceField(boolean allowCustom) {
        this.allowCustom = allowCustom;
        setLayout(cards);

        JPanel textRow = new JPanel(new BorderLayout(4, 0));
        textRow.add(text, BorderLayout.CENTER);
        text.setToolTipText("Type your own value. Press Esc to go back to the list.");
        text.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "backToList");
        text.getActionMap().put("backToList", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                backToList();
            }
        });

        add(combo, LIST_CARD);
        add(textRow, TEXT_CARD);

        combo.addActionListener(e -> onComboChanged());

        fillCombo();
        showList("");
    }

    // ---------- using the field ----------

    // The list of choices. The value that is chosen now stays if it is still in the new list.
    public void setOptions(List<String> newOptions) {
        String current = getValue();
        boolean wasCustom = custom;
        options.clear();
        if (newOptions != null) {
            for (String o : newOptions) {
                if (o != null && !o.trim().isEmpty() && !o.trim().equalsIgnoreCase(CUSTOM_LABEL)
                        && indexOf(o.trim()) < 0) {
                    options.add(o.trim());
                }
            }
        }
        fillCombo();
        if (!wasCustom) {
            showList(current);
        }
    }

    // What the user chose or typed, without spaces around it. Empty when nothing is chosen.
    public String getValue() {
        if (custom) {
            return text.getText().trim();
        }
        Object item = combo.getSelectedItem();
        if (item == null || CUSTOM_LABEL.equals(item)) {
            return "";
        }
        return item.toString();
    }

    // A value from the list is chosen in the list (ignoring capital letters).
    // Any other value is shown in the typeable field (or ignored when there is no Custom... choice). An empty value clears the field.
    public void setValue(String value) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty() || indexOf(v) >= 0 || !allowCustom) {
            showList(v);
        } else {
            showText(v, false);
        }
    }

    public void clear() {
        showList("");
    }

    // True while the typeable field is shown
    public boolean isCustom() {
        return custom;
    }

    // Leaves the typeable field and shows the dropdown with the earlier choice again
    public void backToList() {
        showList(lastChoice);
    }

    // ---------- inside ----------

}
