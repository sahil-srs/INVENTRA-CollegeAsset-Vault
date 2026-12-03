package vault;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.JPanel;

/** Color-coded floor plan of the lab. Click a bench to select it. */
public class LabMapPanel extends JPanel implements DashboardWidget {
    static final Color GREEN = new Color(46, 160, 67);
    static final Color RED = new Color(207, 56, 70);
    static final Color AMBER = new Color(240, 160, 30);

    private final MaintenanceEngine engine;
    private String selectedId;
    private Consumer<String> listener = id -> { };

    public LabMapPanel(MaintenanceEngine engine) {
        this.engine = engine;
        setPreferredSize(new Dimension(640, 430));
        setBackground(new Color(245, 247, 250));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) { pick(e.getPoint()); }
        });
    }

    static Color colorOf(Status s) {
        switch (s) {
            case FAULT:      return RED;
            case INSPECTION: return AMBER;
            default:         return GREEN;
        }
    }

    public void setSelectionListener(Consumer<String> listener) { this.listener = listener; }
    public String getSelectedId() { return selectedId; }

    public void select(String id) {
        selectedId = id;
        repaint();
        listener.accept(id);
    }

    private Rectangle cell(int row, int col) {
        int pad = 16;
        int top = 46;
        int bottom = 46;
        int cw = (getWidth() - 2 * pad) / MaintenanceEngine.COLS;
        int ch = (getHeight() - top - bottom) / MaintenanceEngine.ROWS;
        return new Rectangle(pad + col * cw, top + row * ch, cw - 10, ch - 10);
    }

    private void pick(Point p) {
        for (Asset a : engine.assets()) {
            if (a.getRow() >= 0 && cell(a.getRow(), a.getCol()).contains(p)) {
                select(a.getId());
                return;
            }
        }
    }

    @Override
    public void render() { repaint(); }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setColor(new Color(25, 45, 80));
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.drawString("LIVE LAB 101 FLOOR MAP", 18, 28);

        for (Asset a : engine.assets()) {
            if (a.getRow() < 0) continue;

            Rectangle r = cell(a.getRow(), a.getCol());
            g.setColor(colorOf(a.getStatus()));
            g.fillRoundRect(r.x, r.y, r.width, r.height, 16, 16);

            if (a.getId().equals(selectedId)) {
                g.setColor(new Color(20, 90, 200));
                g.setStroke(new BasicStroke(4f));
                g.drawRoundRect(r.x, r.y, r.width, r.height, 16, 16);
            }

            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 16));
            centered(g, a.getId(), r, r.height / 2 - 2);
            g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            centered(g, a.getStatus().label(), r, r.height / 2 + 18);
        }

        int y = getHeight() - 24;
        legend(g, 18, y, GREEN, "Working");
        legend(g, 130, y, RED, "Fault reported");
        legend(g, 280, y, AMBER, "Under inspection");
        g.dispose();
    }

    private static void centered(Graphics2D g, String text, Rectangle r, int baseline) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, r.x + (r.width - fm.stringWidth(text)) / 2, r.y + baseline);
    }

    private static void legend(Graphics2D g, int x, int y, Color c, String text) {
        g.setColor(c);
        g.fillRoundRect(x, y - 12, 16, 16, 6, 6);
        g.setColor(new Color(60, 60, 60));
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g.drawString(text, x + 22, y + 1);
    }
}
