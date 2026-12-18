import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JTextField;

// Console test for ChoiceField (the dropdown with a Custom... choice).
public class ChoiceFieldTest {

    static int failures = 0;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) {
            failures++;
        }
    }

    static Object field(Object o, String name) throws Exception {
        Field f = ChoiceField.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }

    @SuppressWarnings("unchecked")
    static JComboBox<String> combo(ChoiceField c) throws Exception {
        return (JComboBox<String>) field(c, "combo");
    }

    static JTextField text(ChoiceField c) throws Exception {
        return (JTextField) field(c, "text");
    }

    static boolean listShown(ChoiceField c) throws Exception {
        return combo(c).isVisible() && !text(c).getParent().isVisible();
    }

    static boolean textShown(ChoiceField c) throws Exception {
        return !combo(c).isVisible() && text(c).getParent().isVisible();
    }

    // Presses Esc in the typeable field and checks that the dropdown comes back
    static boolean escapeWorks(ChoiceField c) throws Exception {
        combo(c).setSelectedItem(ChoiceField.CUSTOM_LABEL);
        boolean typed = c.isCustom();
        javax.swing.Action back = text(c).getActionMap().get("backToList");
        back.actionPerformed(null);
        return typed && back != null && !c.isCustom() && listShown(c);
    }

    public static void main(String[] args) throws Exception {
        ChoiceField c = new ChoiceField();
        c.setOptions(Arrays.asList("Cash", "Card", "Bank transfer"));

        check("starts on the list with nothing chosen", listShown(c) && !c.isCustom() && c.getValue().isEmpty());
        check("list cannot be typed in", !combo(c).isEditable());
        JComboBox<String> box = combo(c);
        check("list has the options and Custom... last", box.getItemCount() == 4
                && box.getItemAt(0).equals("Cash") && box.getItemAt(3).equals(ChoiceField.CUSTOM_LABEL));
        check("getOptions does not include Custom...", c.getOptions().equals(Arrays.asList("Cash", "Card", "Bank transfer")));

        // choosing from the list
        box.setSelectedItem("Card");
        check("choosing an option gives that value", c.getValue().equals("Card") && listShown(c));

        // Custom...
        box.setSelectedItem(ChoiceField.CUSTOM_LABEL);
        check("choosing Custom... shows the typeable field", c.isCustom() && textShown(c));
        check("typeable field starts empty and value is empty", text(c).getText().isEmpty() && c.getValue().isEmpty());
        text(c).setText("  Gift card  ");
        check("typed value is returned without spaces", c.getValue().equals("Gift card"));
        text(c).setText("   ");
        check("only spaces gives an empty value", c.getValue().isEmpty());

        // back to the list
        text(c).setText("Something");
        c.backToList();
        check("backToList returns to the dropdown", listShown(c) && !c.isCustom());
        check("backToList restores the earlier choice", c.getValue().equals("Card"));
        box.setSelectedItem(ChoiceField.CUSTOM_LABEL);
        check("Custom... again starts with an empty field", text(c).getText().isEmpty());
        c.backToList();
        check("Esc in the typeable field goes back to the list", escapeWorks(c));

        // setValue
        c.setValue("cash");
        check("setValue ignores capital letters and uses the list's spelling", c.getValue().equals("Cash") && listShown(c));
        c.setValue("Mobile banking");
        check("setValue with an unknown value opens the typeable field", c.isCustom() && textShown(c)
                && c.getValue().equals("Mobile banking"));
        c.setValue("Bank transfer");
        check("setValue with a listed value goes back to the list", !c.isCustom() && c.getValue().equals("Bank transfer"));
        c.setValue("");
        check("setValue empty clears to the list", !c.isCustom() && c.getValue().isEmpty() && listShown(c));
        c.setValue(null);
        check("setValue null is the same as empty", !c.isCustom() && c.getValue().isEmpty());
        c.setValue("Other thing");
        c.clear();
        check("clear leaves custom mode and empties", !c.isCustom() && c.getValue().isEmpty() && listShown(c));

        // setOptions
        c.setValue("Card");
        c.setOptions(Arrays.asList("Cash", "Card", "Crypto"));
        check("setOptions keeps the choice when it is still there", c.getValue().equals("Card") && !c.isCustom());
        c.setOptions(Arrays.asList("Cash", "Crypto"));
        check("setOptions clears the choice when it is gone", c.getValue().isEmpty() && !c.isCustom());
        c.setValue("Own value");
        c.setOptions(Arrays.asList("Cash", "Own value"));
        check("setOptions keeps a typed custom value and stays typeable", c.isCustom() && c.getValue().equals("Own value"));
        c.clear();
        List<String> messy = new ArrayList<>(Arrays.asList("A", "a", "  ", null, "Custom...", "B ", "b"));
        c.setOptions(messy);
        check("setOptions drops blanks, duplicates and Custom...", c.getOptions().equals(Arrays.asList("A", "B")));
        c.setOptions(null);
        check("setOptions with null leaves only Custom...", c.getOptions().isEmpty() && combo(c).getItemCount() == 1);
        c.setValue("x");
        check("with no options every value is custom", c.isCustom() && c.getValue().equals("x"));

        // a field without Custom...
        ChoiceField plain = new ChoiceField(false);
        plain.setOptions(Arrays.asList("A", "B"));
        check("no Custom... choice in the list", combo(plain).getItemCount() == 2);
        plain.setValue("b");
        check("plain field selects a listed value", plain.getValue().equals("B") && !plain.isCustom());
        plain.setValue("zzz");
        check("plain field ignores an unknown value", plain.getValue().isEmpty() && !plain.isCustom());
        plain.setOptions(null);
        check("plain field with no options is empty", combo(plain).getItemCount() == 0);

        System.out.println(failures == 0 ? "ALL GOOD" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
