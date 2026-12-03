package vault;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/** Small bar chart of how many assets are working, faulty and under inspection. */
public class StatusChartPanel extends JPanel implements DashboardWidget {
    private final MaintenanceEngine engine;

    public StatusChartPanel(MaintenanceEngine engine) {
        this.engine = engine;
        setPreferredSize(new Dimension(300, 150));
        setBackground(Color.WHITE);
    }

    @Override
    public void render() { repaint(); }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        Status[] order = {Status.WORKING, Status.FAULT, Status.INSPECTION};
        int max = Math.max(1, engine.total());
        int barW = 60;
        int gap = (getWidth() - order.length * barW) / (order.length + 1);
        int base = getHeight() - 28;
        int maxH = base - 24;

        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        FontMetrics fm = g.getFontMetrics();

        for (int i = 0; i < order.length; i++) {
            int n = engine.count(order[i]);
            int h = (int) Math.round((double) n / max * maxH);
            int x = gap + i * (barW + gap);

            g.setColor(LabMapPanel.colorOf(order[i]));
            g.fillRoundRect(x, base - h, barW, Math.max(h, 2), 8, 8);

            g.setColor(new Color(50, 50, 50));
            String count = String.valueOf(n);
            g.drawString(count, x + (barW - fm.stringWidth(count)) / 2, base - h - 5);

            String label = order[i].label();
            g.drawString(label, x + (barW - fm.stringWidth(label)) / 2, base + 16);
        }
        g.setColor(new Color(180, 180, 180));
        g.drawLine(8, base, getWidth() - 8, base);
        g.dispose();
    }
}
