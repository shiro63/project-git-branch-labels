package local.branchlabels;

import com.intellij.ui.JBColor;
import com.intellij.ui.SimpleTextAttributes;

import java.awt.Color;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.CRC32;

final class BranchColors {
    static final SimpleTextAttributes DIRTY = regular(new JBColor(0x925700, 0xFFC36B));
    private static final Map<String, SimpleTextAttributes> COLORS = new ConcurrentHashMap<>();

    static SimpleTextAttributes forBranch(String name) {
        return COLORS.computeIfAbsent(name, BranchColors::calculate);
    }

    private static SimpleTextAttributes calculate(String name) {
        Color color = switch (name) {
            case "master" -> new JBColor(0x24673D, 0x88D5A2);
            case "main" -> new JBColor(0x11665D, 0x7AD7C7);
            case "release" -> new JBColor(0x175E96, 0x7FC2FF);
            default -> {
                CRC32 hash = new CRC32();
                hash.update(name.getBytes(StandardCharsets.UTF_8));
                float hue = (float) ((hash.getValue() / 4294967296.0 + 1.0 / 6.0) % 1.0);
                yield new JBColor(Color.getHSBColor(hue, 0.72f, 0.47f),
                                  Color.getHSBColor(hue, 0.357f, 1.0f));
            }
        };
        return regular(color);
    }

    private static SimpleTextAttributes regular(Color color) {
        return new SimpleTextAttributes(SimpleTextAttributes.STYLE_PLAIN, color);
    }

    private BranchColors() {}
}
