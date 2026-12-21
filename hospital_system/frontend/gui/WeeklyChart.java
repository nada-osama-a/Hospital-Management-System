package gui;

import javax.swing.*;
import java.awt.*;

/**
 * Small bar chart (no external library). One bar per day, one bar highlighted.
 */
public class WeeklyChart extends JPanel {

    private static final long serialVersionUID = 1L;

    private String[] labels = new String[0];
    private int[] values = new int[0];
    private int highlight = -1;

    public WeeklyChart() {
        setBackground(Theme.CARD);
        setPreferredSize(new Dimension(400, 180));
        getAccessibleContext().setAccessibleName("Weekly appointments chart");
    }

    public void setData(String[] labels, int[] values, int highlight) {
        this.labels = labels;
        this.values = values;
        this.highlight = highlight;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int n = values.length;

        int max = 0;
        for (int v : values) {
            max = Math.max(max, v);
        }

        if (n == 0 || max == 0) {
            g.setFont(Theme.BASE);
            g.setColor(Theme.MUTED);
            String msg = "No appointments this week";
            int tw = g.getFontMetrics().stringWidth(msg);
            g.drawString(msg, (w - tw) / 2, h / 2);
            g.dispose();
            return;
        }

        int left = 12, right = 12, top = 20, bottom = 24;
        int slot = (w - left - right) / n;
        int barW = Math.max(10, slot * 6 / 10);
        int chartH = h - top - bottom;

        g.setColor(Theme.BORDER);
        g.drawLine(left, h - bottom, w - right, h - bottom);

        for (int i = 0; i < n; i++) {
            int bh = (int) Math.round(chartH * (double) values[i] / max);
            int x = left + i * slot + (slot - barW) / 2;
            int y = h - bottom - bh;

            g.setColor(i == highlight ? Theme.PRIMARY : new Color(0x93C5FD));
            g.fillRoundRect(x, y, barW, Math.max(bh, 2), 6, 6);

            g.setFont(Theme.BOLD);
            g.setColor(Theme.TEXT);
            String v = String.valueOf(values[i]);
            g.drawString(v, x + (barW - g.getFontMetrics().stringWidth(v)) / 2, y - 4);

            g.setFont(Theme.BASE.deriveFont(11f));
            g.setColor(Theme.MUTED);
            String lab = labels[i];
            g.drawString(lab, x + (barW - g.getFontMetrics().stringWidth(lab)) / 2,
                    h - 8);
        }
        g.dispose();
    }
}