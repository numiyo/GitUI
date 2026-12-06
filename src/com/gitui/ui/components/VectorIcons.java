package com.gitui.ui.components;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * 全部图标均由 Graphics2D 矢量绘制，无需外部图片资源。
 */
public final class VectorIcons {

    public enum Kind {
        DASHBOARD, REPO, HISTORY, WORKTREE, BRANCH, SYNC, LOG, SETTINGS,
        PLUS, REFRESH, UPLOAD, DOWNLOAD, SEARCH, CLOSE, MINIMIZE, MAXIMIZE, RESTORE,
        CHECK, WARNING, INFO, GIT, USER, KEY, FOLDER, TRASH, TAG, MERGE,
        DIFF, COPY, EXPORT, LOGOUT, EYE, LOCK, REMOTE, CHEVRON_DOWN, CHEVRON_RIGHT,
        CLOCK, LINK, FILE, UNDO, STAR, SPARK, ROBOT, SEND
    }

    private VectorIcons() {
    }

    public static Icon icon(Kind kind, int size, Color color) {
        return new VectorIcon(kind, size, color);
    }

    public static void paint(Graphics2D g2, Kind kind, int x, int y, int size, Color color) {
        Graphics2D g = (Graphics2D) g2.create();
        g.translate(x, y);
        float scale = size / 24f;
        g.scale(scale, scale);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(color);
        g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        draw(g, kind);
        g.dispose();
    }

    private static void draw(Graphics2D g, Kind kind) {
        switch (kind) {
            case DASHBOARD:
                g.draw(new RoundRectangle2D.Float(3.5f, 3.5f, 7, 7, 2.4f, 2.4f));
                g.draw(new RoundRectangle2D.Float(13.5f, 3.5f, 7, 7, 2.4f, 2.4f));
                g.draw(new RoundRectangle2D.Float(3.5f, 13.5f, 7, 7, 2.4f, 2.4f));
                g.draw(new RoundRectangle2D.Float(13.5f, 13.5f, 7, 7, 2.4f, 2.4f));
                break;
            case REPO:
            case FOLDER:
                g.draw(new Path2D.Float() {{
                    moveTo(3.5f, 7.5f);
                    lineTo(3.5f, 18.5f);
                    quadTo(3.5f, 20.5f, 5.5f, 20.5f);
                    lineTo(18.5f, 20.5f);
                    quadTo(20.5f, 20.5f, 20.5f, 18.5f);
                    lineTo(20.5f, 9f);
                    quadTo(20.5f, 7f, 18.5f, 7f);
                    lineTo(12.8f, 7f);
                    lineTo(10.6f, 4.8f);
                    lineTo(5.5f, 4.8f);
                    quadTo(3.5f, 4.8f, 3.5f, 6.8f);
                    closePath();
                }});
                break;
            case HISTORY:
            case CLOCK:
                g.draw(new Ellipse2D.Float(3.5f, 3.5f, 17, 17));
                g.draw(new Line2D.Float(12f, 7.5f, 12f, 12f));
                g.draw(new Line2D.Float(12f, 12f, 15.2f, 13.8f));
                break;
            case WORKTREE:
            case FILE:
                g.draw(new Path2D.Float() {{
                    moveTo(6f, 3.5f);
                    lineTo(14.5f, 3.5f);
                    lineTo(19f, 8f);
                    lineTo(19f, 20.5f);
                    lineTo(6f, 20.5f);
                    closePath();
                }});
                g.draw(new Line2D.Float(14.5f, 3.5f, 14.5f, 8f));
                g.draw(new Line2D.Float(14.5f, 8f, 19f, 8f));
                g.draw(new Line2D.Float(9f, 12.5f, 16f, 12.5f));
                g.draw(new Line2D.Float(9f, 16f, 14f, 16f));
                break;
            case BRANCH:
                g.draw(new Ellipse2D.Float(5f, 3f, 4.6f, 4.6f));
                g.draw(new Ellipse2D.Float(14.4f, 3f, 4.6f, 4.6f));
                g.draw(new Ellipse2D.Float(5f, 16.4f, 4.6f, 4.6f));
                g.draw(new Line2D.Float(7.3f, 7.6f, 7.3f, 16.4f));
                g.draw(new Path2D.Float() {{
                    moveTo(16.7f, 7.6f);
                    lineTo(16.7f, 11.2f);
                    quadTo(16.7f, 13.7f, 13.6f, 13.7f);
                    lineTo(10.2f, 13.7f);
                    quadTo(7.3f, 13.7f, 7.3f, 16.2f);
                }});
                break;
            case SYNC:
                g.draw(new Arc2D.Float(4f, 4f, 16f, 16f, 45f, 210f, Arc2D.OPEN));
                g.draw(new Arc2D.Float(4f, 4f, 16f, 16f, 225f, 210f, Arc2D.OPEN));
                g.draw(new Path2D.Float() {{
                    moveTo(17.2f, 3.2f);
                    lineTo(20.6f, 6.1f);
                    lineTo(17.2f, 8.6f);
                }});
                g.draw(new Path2D.Float() {{
                    moveTo(6.8f, 20.8f);
                    lineTo(3.4f, 17.9f);
                    lineTo(6.8f, 15.4f);
                }});
                break;
            case LOG:
                g.draw(new Line2D.Float(8.5f, 6f, 20f, 6f));
                g.draw(new Line2D.Float(8.5f, 12f, 20f, 12f));
                g.draw(new Line2D.Float(8.5f, 18f, 20f, 18f));
                g.fill(new Ellipse2D.Float(4f, 4.7f, 2.6f, 2.6f));
                g.fill(new Ellipse2D.Float(4f, 10.7f, 2.6f, 2.6f));
                g.fill(new Ellipse2D.Float(4f, 16.7f, 2.6f, 2.6f));
                break;
            case SETTINGS:
                g.draw(new Ellipse2D.Float(9f, 9f, 6f, 6f));
                g.draw(new Ellipse2D.Float(7.2f, 7.2f, 9.6f, 9.6f));
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * i / 4.0;
                    float x1 = (float) (12 + Math.cos(a) * 6.1);
                    float y1 = (float) (12 + Math.sin(a) * 6.1);
                    float x2 = (float) (12 + Math.cos(a) * 8.2);
                    float y2 = (float) (12 + Math.sin(a) * 8.2);
                    g.draw(new Line2D.Float(x1, y1, x2, y2));
                }
                break;
            case PLUS:
                g.draw(new Line2D.Float(12f, 5f, 12f, 19f));
                g.draw(new Line2D.Float(5f, 12f, 19f, 12f));
                break;
            case REFRESH:
                g.draw(new Arc2D.Float(4f, 4f, 16f, 16f, 30f, 300f, Arc2D.OPEN));
                g.draw(new Path2D.Float() {{
                    moveTo(18.6f, 2.8f);
                    lineTo(19.6f, 7.2f);
                    lineTo(15.2f, 8f);
                }});
                break;
            case UPLOAD:
                g.draw(new Line2D.Float(12f, 15.5f, 12f, 4.5f));
                g.draw(new Path2D.Float() {{
                    moveTo(7.6f, 8.8f);
                    lineTo(12f, 4.4f);
                    lineTo(16.4f, 8.8f);
                }});
                g.draw(new Path2D.Float() {{
                    moveTo(4f, 15.5f);
                    lineTo(4f, 18.5f);
                    quadTo(4f, 20.5f, 6f, 20.5f);
                    lineTo(18f, 20.5f);
                    quadTo(20f, 20.5f, 20f, 18.5f);
                    lineTo(20f, 15.5f);
                }});
                break;
            case DOWNLOAD:
                g.draw(new Line2D.Float(12f, 4.5f, 12f, 15.5f));
                g.draw(new Path2D.Float() {{
                    moveTo(7.6f, 11.2f);
                    lineTo(12f, 15.6f);
                    lineTo(16.4f, 11.2f);
                }});
                g.draw(new Path2D.Float() {{
                    moveTo(4f, 15.5f);
                    lineTo(4f, 18.5f);
                    quadTo(4f, 20.5f, 6f, 20.5f);
                    lineTo(18f, 20.5f);
                    quadTo(20f, 20.5f, 20f, 18.5f);
                    lineTo(20f, 15.5f);
                }});
                break;
            case SEARCH:
                g.draw(new Ellipse2D.Float(4f, 4f, 12f, 12f));
                g.draw(new Line2D.Float(15f, 15f, 20.2f, 20.2f));
                break;
            case CLOSE:
                g.draw(new Line2D.Float(6f, 6f, 18f, 18f));
                g.draw(new Line2D.Float(18f, 6f, 6f, 18f));
                break;
            case MINIMIZE:
                g.draw(new Line2D.Float(5f, 12f, 19f, 12f));
                break;
            case MAXIMIZE:
                g.draw(new RoundRectangle2D.Float(5.5f, 5.5f, 13f, 13f, 1.6f, 1.6f));
                break;
            case RESTORE:
                g.draw(new RoundRectangle2D.Float(5.5f, 8.5f, 10f, 10f, 1.6f, 1.6f));
                g.draw(new Path2D.Float() {{
                    moveTo(8.5f, 5.5f);
                    lineTo(18.5f, 5.5f);
                    lineTo(18.5f, 15.5f);
                }});
                break;
            case CHECK:
                g.draw(new Path2D.Float() {{
                    moveTo(5f, 12.4f);
                    lineTo(9.8f, 17.2f);
                    lineTo(19f, 7f);
                }});
                break;
            case WARNING:
                g.draw(new Path2D.Float() {{
                    moveTo(12f, 3.6f);
                    lineTo(21.2f, 20.2f);
                    lineTo(2.8f, 20.2f);
                    closePath();
                }});
                g.draw(new Line2D.Float(12f, 9.5f, 12f, 14f));
                g.fill(new Ellipse2D.Float(11.1f, 16.2f, 1.8f, 1.8f));
                break;
            case INFO:
                g.draw(new Ellipse2D.Float(3.5f, 3.5f, 17f, 17f));
                g.draw(new Line2D.Float(12f, 11f, 12f, 16.5f));
                g.fill(new Ellipse2D.Float(11.1f, 7f, 1.8f, 1.8f));
                break;
            case GIT:
                g.draw(new Ellipse2D.Float(5.5f, 3.5f, 5f, 5f));
                g.draw(new Ellipse2D.Float(5.5f, 15.5f, 5f, 5f));
                g.draw(new Ellipse2D.Float(14f, 9.5f, 5f, 5f));
                g.draw(new Line2D.Float(8f, 8.5f, 8f, 15.5f));
                g.draw(new Path2D.Float() {{
                    moveTo(8f, 10.5f);
                    lineTo(8f, 11f);
                    quadTo(8f, 12f, 9f, 12f);
                    lineTo(14f, 12f);
                }});
                break;
            case USER:
                g.draw(new Ellipse2D.Float(8f, 4f, 8f, 8f));
                g.draw(new Path2D.Float() {{
                    moveTo(4.5f, 20f);
                    quadTo(4.5f, 14.5f, 12f, 14.5f);
                    quadTo(19.5f, 14.5f, 19.5f, 20f);
                }});
                break;
            case KEY:
                g.draw(new Ellipse2D.Float(3.5f, 3.5f, 9f, 9f));
                g.draw(new Line2D.Float(10.4f, 10.4f, 20f, 20f));
                g.draw(new Line2D.Float(16f, 16f, 18f, 14f));
                g.draw(new Line2D.Float(18.4f, 18.4f, 20.4f, 16.4f));
                break;
            case TRASH:
                g.draw(new Line2D.Float(4f, 6.5f, 20f, 6.5f));
                g.draw(new Path2D.Float() {{
                    moveTo(6.4f, 6.5f);
                    lineTo(7.2f, 19.3f);
                    quadTo(7.3f, 20.5f, 8.6f, 20.5f);
                    lineTo(15.4f, 20.5f);
                    quadTo(16.7f, 20.5f, 16.8f, 19.3f);
                    lineTo(17.6f, 6.5f);
                }});
                g.draw(new Path2D.Float() {{
                    moveTo(9f, 6.5f);
                    lineTo(9.6f, 3.8f);
                    lineTo(14.4f, 3.8f);
                    lineTo(15f, 6.5f);
                }});
                g.draw(new Line2D.Float(10.4f, 10.5f, 10.7f, 16.5f));
                g.draw(new Line2D.Float(13.6f, 10.5f, 13.3f, 16.5f));
                break;
            case TAG:
                g.draw(new Path2D.Float() {{
                    moveTo(4f, 4f);
                    lineTo(11.5f, 4f);
                    lineTo(20f, 12.5f);
                    lineTo(12.5f, 20f);
                    lineTo(4f, 11.5f);
                    closePath();
                }});
                g.fill(new Ellipse2D.Float(7.2f, 7.2f, 3f, 3f));
                break;
            case MERGE:
                g.draw(new Ellipse2D.Float(4f, 15f, 5f, 5f));
                g.draw(new Ellipse2D.Float(15f, 3.5f, 5f, 5f));
                g.draw(new Ellipse2D.Float(15f, 15f, 5f, 5f));
                g.draw(new Path2D.Float() {{
                    moveTo(6.5f, 15f);
                    lineTo(6.5f, 12.5f);
                    quadTo(6.5f, 9f, 10f, 9f);
                    lineTo(15f, 9f);
                    quadTo(17.5f, 9f, 17.5f, 11.5f);
                    lineTo(17.5f, 15f);
                }});
                break;
            case DIFF:
                g.draw(new Line2D.Float(4.5f, 7f, 9f, 7f));
                g.draw(new Line2D.Float(6.75f, 4.75f, 6.75f, 9.25f));
                g.draw(new Line2D.Float(15f, 7f, 19.5f, 7f));
                g.draw(new Line2D.Float(4.5f, 17f, 9f, 17f));
                g.draw(new Line2D.Float(15f, 17f, 19.5f, 17f));
                g.draw(new Line2D.Float(15f, 14.75f, 15f, 19.25f));
                break;
            case COPY:
                g.draw(new RoundRectangle2D.Float(8f, 8f, 12f, 12f, 2.4f, 2.4f));
                g.draw(new Path2D.Float() {{
                    moveTo(16f, 8f);
                    lineTo(16f, 5.5f);
                    quadTo(16f, 4f, 14.5f, 4f);
                    lineTo(5.5f, 4f);
                    quadTo(4f, 4f, 4f, 5.5f);
                    lineTo(4f, 14.5f);
                    quadTo(4f, 16f, 5.5f, 16f);
                    lineTo(8f, 16f);
                }});
                break;
            case EXPORT:
                g.draw(new Path2D.Float() {{
                    moveTo(6f, 4f);
                    lineTo(14f, 4f);
                    lineTo(18.5f, 8.5f);
                    lineTo(18.5f, 20f);
                    lineTo(6f, 20f);
                    closePath();
                }});
                g.draw(new Line2D.Float(14f, 4f, 14f, 8.5f));
                g.draw(new Line2D.Float(14f, 8.5f, 18.5f, 8.5f));
                g.draw(new Line2D.Float(11.5f, 16.5f, 15.5f, 13.5f));
                g.draw(new Line2D.Float(15.5f, 13.5f, 15.5f, 16.8f));
                break;
            case LOGOUT:
                g.draw(new Path2D.Float() {{
                    moveTo(13f, 4f);
                    lineTo(6f, 4f);
                    quadTo(4.5f, 4f, 4.5f, 5.5f);
                    lineTo(4.5f, 18.5f);
                    quadTo(4.5f, 20f, 6f, 20f);
                    lineTo(13f, 20f);
                }});
                g.draw(new Line2D.Float(10f, 12f, 20f, 12f));
                g.draw(new Path2D.Float() {{
                    moveTo(16.4f, 8.4f);
                    lineTo(20f, 12f);
                    lineTo(16.4f, 15.6f);
                }});
                break;
            case EYE:
                g.draw(new Path2D.Float() {{
                    moveTo(2.8f, 12f);
                    quadTo(7f, 5.5f, 12f, 5.5f);
                    quadTo(17f, 5.5f, 21.2f, 12f);
                    quadTo(17f, 18.5f, 12f, 18.5f);
                    quadTo(7f, 18.5f, 2.8f, 12f);
                    closePath();
                }});
                g.draw(new Ellipse2D.Float(9f, 9f, 6f, 6f));
                break;
            case LOCK:
                g.draw(new RoundRectangle2D.Float(5f, 10.5f, 14f, 10f, 3f, 3f));
                g.draw(new Arc2D.Float(8f, 3.5f, 8f, 10f, 0f, 180f, Arc2D.OPEN));
                g.fill(new Ellipse2D.Float(11.1f, 14.5f, 1.8f, 1.8f));
                break;
            case REMOTE:
                g.draw(new Path2D.Float() {{
                    moveTo(7f, 19f);
                    quadTo(3.5f, 19f, 3.5f, 15.8f);
                    quadTo(3.5f, 12.9f, 6.4f, 12.4f);
                    quadTo(6.6f, 7.5f, 11.7f, 7.5f);
                    quadTo(16.2f, 7.5f, 17.1f, 11.6f);
                    quadTo(20.5f, 11.9f, 20.5f, 15.2f);
                    quadTo(20.5f, 19f, 17f, 19f);
                    closePath();
                }});
                break;
            case CHEVRON_DOWN:
                g.draw(new Path2D.Float() {{
                    moveTo(6.5f, 9.5f);
                    lineTo(12f, 15f);
                    lineTo(17.5f, 9.5f);
                }});
                break;
            case CHEVRON_RIGHT:
                g.draw(new Path2D.Float() {{
                    moveTo(9.5f, 6.5f);
                    lineTo(15f, 12f);
                    lineTo(9.5f, 17.5f);
                }});
                break;
            case LINK:
                g.draw(new Path2D.Float() {{
                    moveTo(9.5f, 14.5f);
                    quadTo(7f, 12f, 9.5f, 9.5f);
                    lineTo(12.5f, 6.5f);
                    quadTo(15f, 4f, 17.5f, 6.5f);
                    quadTo(20f, 9f, 17.5f, 11.5f);
                    lineTo(16f, 13f);
                }});
                g.draw(new Path2D.Float() {{
                    moveTo(14.5f, 9.5f);
                    quadTo(17f, 12f, 14.5f, 14.5f);
                    lineTo(11.5f, 17.5f);
                    quadTo(9f, 20f, 6.5f, 17.5f);
                    quadTo(4f, 15f, 6.5f, 12.5f);
                    lineTo(8f, 11f);
                }});
                break;
            case UNDO:
                g.draw(new Arc2D.Float(4f, 5f, 15f, 15f, 30f, 240f, Arc2D.OPEN));
                g.draw(new Path2D.Float() {{
                    moveTo(4.8f, 3.2f);
                    lineTo(4.2f, 7.8f);
                    lineTo(8.6f, 9f);
                }});
                break;
            case STAR:
                GeneralPath p = new GeneralPath(Path2D.WIND_NON_ZERO);
                p.moveTo(12f, 3.2f);
                p.lineTo(14.7f, 9f);
                p.lineTo(21f, 9.8f);
                p.lineTo(16.4f, 14.1f);
                p.lineTo(17.6f, 20.4f);
                p.lineTo(12f, 17.3f);
                p.lineTo(6.4f, 20.4f);
                p.lineTo(7.6f, 14.1f);
                p.lineTo(3f, 9.8f);
                p.lineTo(9.3f, 9f);
                p.closePath();
                g.draw(p);
                break;
            case SPARK:
                g.draw(new Path2D.Float() {{
                    moveTo(12f, 2.8f);
                    lineTo(13.7f, 9.1f);
                    lineTo(20f, 10.8f);
                    lineTo(13.7f, 12.5f);
                    lineTo(12f, 18.8f);
                    lineTo(10.3f, 12.5f);
                    lineTo(4f, 10.8f);
                    lineTo(10.3f, 9.1f);
                    closePath();
                }});
                g.fill(new Ellipse2D.Float(18.4f, 16.6f, 2.6f, 2.6f));
                g.fill(new Ellipse2D.Float(20.6f, 19.6f, 1.4f, 1.4f));
                break;
            case ROBOT:
                g.draw(new RoundRectangle2D.Float(4.5f, 8.4f, 15f, 11.6f, 3.4f, 3.4f));
                g.draw(new Line2D.Float(12f, 4.6f, 12f, 8.4f));
                g.fill(new Ellipse2D.Float(10.9f, 2.6f, 2.2f, 2.2f));
                g.fill(new Ellipse2D.Float(8.4f, 12.2f, 2.3f, 2.3f));
                g.fill(new Ellipse2D.Float(13.3f, 12.2f, 2.3f, 2.3f));
                g.draw(new Line2D.Float(9.6f, 17f, 14.4f, 17f));
                break;
            case SEND:
                g.draw(new Path2D.Float() {{
                    moveTo(3.6f, 11.4f);
                    lineTo(20.4f, 4.2f);
                    lineTo(14.4f, 20.4f);
                    lineTo(11.2f, 13.4f);
                    closePath();
                }});
                g.draw(new Line2D.Float(11.2f, 13.4f, 20.4f, 4.2f));
                break;
            default:
                break;
        }
    }

    private static final class VectorIcon implements Icon {
        private final Kind kind;
        private final int size;
        private final Color color;

        VectorIcon(Kind kind, int size, Color color) {
            this.kind = kind;
            this.size = size;
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            paint(g2, kind, x, y, size, color);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }
}
