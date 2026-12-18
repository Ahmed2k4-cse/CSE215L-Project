import java.awt.Color;

// One shared palette, so the pie and bar charts use the same colour for the same position.
public final class ChartColors {

    private static final Color[] PALETTE = {
        new Color(0x2E86DE), // blue
        new Color(0xF39C12), // orange
        new Color(0x27AE60), // green
        new Color(0xE74C3C), // red
        new Color(0x8E44AD), // purple
        new Color(0x16A085), // teal
        new Color(0xF78FB3), // pink
        new Color(0x7F8C8D), // grey
        new Color(0xB7950B), // gold
        new Color(0x34495E)  // navy
    };

    private ChartColors() {
    }

    // Returns a palette color, cycling when the index is larger than the palette.
    public static Color get(int index) {
        return PALETTE[Math.floorMod(index, PALETTE.length)];
    }

}
