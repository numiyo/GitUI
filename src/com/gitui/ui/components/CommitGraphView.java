package com.gitui.ui.components;

import com.gitui.core.CommitGraph;
import com.gitui.ui.Theme;

import javax.swing.JComponent;
import javax.swing.JTable;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * 提交历史左侧的泳道图（作为 JTable 的 row header 使用，随表格同步滚动）。
 */
public class CommitGraphView extends JComponent {

    private static final int LANE_WIDTH = 15;
    private static final int PAD = 12;

    private static final Color[] FIXED = {
            new Color(0xA7, 0x8B, 0xFA), new Color(0x2D, 0xD4, 0xBF),
            new Color(0xFB, 0xBF, 0x24), new Color(0x60, 0xA5, 0xFA),
            new Color(0xFF, 0x6B, 0x81), new Color(0x34, 0xD3, 0x99),
            new Color(0xF4, 0x72, 0xB6)
    };

    private List<CommitGraph.Row> rows = new ArrayList<>();
    private int rowHeight = 40;
    private JTable table;

    public CommitGraphView() {
        setOpaque(true);
        setBackground(Theme.themeIndex == 1 ? new Color(0x0A, 0x0F, 0x17) : Theme.PANEL_DARK);
        setPreferredSize(new Dimension(64, 0));
    }

    public void setTable(JTable table) {
        this.table = table;
    }

    public void setData(List<CommitGraph.Row> rows, int rowHeight) {
        this.rows = rows == null ? new ArrayList<>() : rows;
        this.rowHeight = Math.max(24, rowHeight);
        int maxLanes = 1;
        for (CommitGraph.Row row : this.rows) {
            maxLanes = Math.max(maxLanes, row.laneCount);
        }
        int width = PAD * 2 + maxLanes * LANE_WIDTH + 2;
        setPreferredSize(new Dimension(Math.max(48, width), this.rows.size() * this.rowHeight));
        revalidate();
        repaint();
    }

    private Color laneColor(int lane) {
        if (lane <= 0) {
            return Theme.ACCENT;
        }
        return FIXED[(lane - 1) % FIXED.length];
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Theme.themeIndex == 1 ? new Color(0x0A, 0x0F, 0x17) : Theme.PANEL_DARK);
        g2.fillRect(0, 0, getWidth(), getHeight());

        if (rows.isEmpty()) {
            g2.dispose();
            return;
        }

        if (table != null && table.getSelectedRow() >= 0) {
            int selected = table.getSelectedRow();
            g2.setColor(Theme.alpha(Theme.ACCENT, 40));
            g2.fillRect(0, selected * rowHeight, getWidth(), rowHeight);
        }

        int clipTop = g.getClipBounds() == null ? 0 : g.getClipBounds().y;
        int clipBottom = g.getClipBounds() == null ? getHeight() : g.getClipBounds().y + g.getClipBounds().height;
        int first = Math.max(0, clipTop / rowHeight - 1);
        int last = Math.min(rows.size() - 1, clipBottom / rowHeight + 1);

        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = first; i <= last; i++) {
            paintRow(g2, rows.get(i), i);
        }
        g2.dispose();
    }

    private void paintRow(Graphics2D g2, CommitGraph.Row row, int index) {
        int top = index * rowHeight;
        int mid = top + rowHeight / 2;
        int bottom = top + rowHeight;
        int xLane = PAD + row.lane * LANE_WIDTH;

        for (int k = 0; k < row.laneCount; k++) {
            boolean hasBefore = k < row.lanesBefore.size() && row.lanesBefore.get(k) != null;
            boolean hasAfter = k < row.lanesAfter.size() && row.lanesAfter.get(k) != null;
            int x = PAD + k * LANE_WIDTH;
            Color color = laneColor(k);

            if (k == row.lane) {
                if (hasBefore) {
                    line(g2, x, top, x, mid, color);
                }
                continue;
            }
            if (row.parentLanes.contains(k)) {
                if (hasBefore) {
                    line(g2, x, top, x, mid, color);
                }
                continue;
            }
            if (hasBefore && hasAfter
                    && row.lanesBefore.get(k).equals(row.lanesAfter.get(k))) {
                line(g2, x, top, x, bottom, color);
            } else {
                if (hasBefore) {
                    line(g2, x, top, x, mid, color);
                    g2.setColor(alpha(color, 170));
                    g2.drawOval(x - 3, mid - 3, 6, 6);
                }
                if (hasAfter) {
                    line(g2, x, mid, x, bottom, color);
                }
            }
        }

        Color laneColor = laneColor(row.lane);
        for (int parentLane : row.parentLanes) {
            int x2 = PAD + parentLane * LANE_WIDTH;
            if (x2 == xLane) {
                line(g2, xLane, mid, xLane, bottom, laneColor);
            } else {
                Path2D.Float curve = new Path2D.Float();
                curve.moveTo(xLane, mid);
                curve.curveTo(xLane, mid + rowHeight * 0.38f,
                        x2, mid + rowHeight * 0.16f, x2, bottom);
                g2.setColor(laneColor);
                g2.draw(curve);
            }
        }

        g2.setColor(alpha(laneColor, 44));
        g2.fillOval(xLane - 8, mid - 8, 16, 16);
        g2.setColor(laneColor);
        g2.fillOval(xLane - 4, mid - 4, 9, 9);
        g2.setColor(alpha(Color.WHITE, row.commit.isMerge() ? 180 : 90));
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawOval(xLane - 6, mid - 6, 13, 13);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    }

    private void line(Graphics2D g2, int x1, int y1, int x2, int y2, Color color) {
        g2.setColor(color);
        g2.drawLine(x1, y1, x2, y2);
    }

    private static Color alpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }
}
