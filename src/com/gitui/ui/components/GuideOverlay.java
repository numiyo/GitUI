package com.gitui.ui.components;

import com.gitui.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.JFrame;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * 新手引导：截取当前界面，缩放高亮当前步骤对应的控件，右侧浮出说明卡片。
 */
public final class GuideOverlay {

    /** 一步引导：标题、说明、要高亮的控件（可为空表示居中展示）。 */
    public static final class Step {
        final String title;
        final String body;
        final Component target;

        public Step(String title, String body, Component target) {
            this.title = title;
            this.body = body;
            this.target = target;
        }
    }

    private GuideOverlay() {
    }

    public static void show(JFrame owner, List<Step> steps, Runnable onFinish) {
        if (owner == null || steps == null || steps.isEmpty()) {
            if (onFinish != null) {
                onFinish.run();
            }
            return;
        }
        new Tour(owner, steps, onFinish).start();
    }

    private static final class Tour {

        private final JFrame owner;
        private final List<Step> steps;
        private final Runnable onFinish;
        private final BufferedImage shot;
        private final JDialog dialog;
        private final Surface surface;
        private final JPanel card;
        private final JLabel stepLabel = new JLabel();
        private final JLabel titleLabel = new JLabel();
        private final JLabel bodyLabel = new JLabel();
        private final JPanel dots = new JPanel();
        private final PillButton prev = new PillButton("上一步", PillButton.Style.GHOST);
        private final PillButton next = new PillButton("下一步", PillButton.Style.PRIMARY);
        private final PillButton skip = new PillButton("跳过", PillButton.Style.GHOST);

        private int index;
        private float zoom = 0f;
        private float pulse = 0f;
        private long lastStepAt = System.currentTimeMillis();

        Tour(JFrame owner, List<Step> steps, Runnable onFinish) {
            this.owner = owner;
            this.steps = new ArrayList<Step>(steps);
            this.onFinish = onFinish;
            this.shot = capture(owner);
            this.dialog = new JDialog(owner, "使用指南", JDialog.ModalityType.APPLICATION_MODAL);
            this.dialog.setUndecorated(true);
            this.dialog.setBackground(new Color(0, 0, 0, 0));
            try {
                Point p = owner.getLocationOnScreen();
                this.dialog.setBounds(p.x, p.y, owner.getWidth(), owner.getHeight());
            } catch (Exception e) {
                this.dialog.setBounds(0, 0, owner.getWidth(), owner.getHeight());
            }

            this.surface = new Surface();
            this.surface.setLayout(null);
            this.dialog.setContentPane(surface);

            this.card = buildCard();
            this.surface.add(card);

            Timer timer = new Timer(16, e -> {
                pulse += 0.08f;
                long elapsed = System.currentTimeMillis() - lastStepAt;
                zoom = Math.min(1f, elapsed / 260f);
                surface.repaint();
            });
            timer.start();
        }

        void start() {
            render();
            dialog.setVisible(true);
        }

        private JPanel buildCard() {
            JPanel panel = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0x0D, 0x17, 0x11, 246));
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                    g2.setColor(new Color(255, 255, 255, 34));
                    g2.setStroke(new BasicStroke(1f));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            panel.setOpaque(false);
            panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
            panel.setBorder(BorderFactory.createEmptyBorder(22, 24, 18, 24));

            stepLabel.setFont(Theme.bold(11));
            stepLabel.setForeground(Theme.ACCENT);
            stepLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            titleLabel.setFont(Theme.serif(21, true));
            titleLabel.setForeground(Theme.TEXT);
            titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            bodyLabel.setFont(Theme.font(12));
            bodyLabel.setForeground(Theme.SUBTEXT);
            bodyLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            dots.setOpaque(false);
            dots.setLayout(new BoxLayout(dots, BoxLayout.X_AXIS));
            dots.setAlignmentX(Component.LEFT_ALIGNMENT);

            panel.add(stepLabel);
            panel.add(Box.createVerticalStrut(8));
            panel.add(titleLabel);
            panel.add(Box.createVerticalStrut(10));
            panel.add(bodyLabel);
            panel.add(Box.createVerticalStrut(16));
            panel.add(dots);
            panel.add(Box.createVerticalStrut(14));

            JPanel actions = new JPanel();
            actions.setOpaque(false);
            actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
            actions.setAlignmentX(Component.LEFT_ALIGNMENT);
            actions.add(prev);
            actions.add(Box.createHorizontalStrut(8));
            actions.add(next);
            actions.add(Box.createHorizontalGlue());
            actions.add(skip);
            panel.add(actions);

            prev.addActionListener(e -> go(index - 1));
            next.addActionListener(e -> go(index + 1));
            skip.addActionListener(e -> finish());
            return panel;
        }

        private void go(int target) {
            if (target < 0) {
                return;
            }
            if (target >= steps.size()) {
                finish();
                return;
            }
            index = target;
            lastStepAt = System.currentTimeMillis();
            zoom = 0f;
            render();
        }

        private void finish() {
            dialog.dispose();
            if (onFinish != null) {
                onFinish.run();
            }
        }

        private void render() {
            Step step = steps.get(index);
            stepLabel.setText("第 " + (index + 1) + " / " + steps.size() + " 步");
            titleLabel.setText(step.title);
            bodyLabel.setText("<html><div style='width:330px;line-height:1.75'>" + step.body + "</div></html>");
            prev.setEnabled(index > 0);
            next.setText(index == steps.size() - 1 ? "开始使用" : "下一步");

            dots.removeAll();
            for (int i = 0; i < steps.size(); i++) {
                dots.add(new Dot(i == index));
                dots.add(Box.createHorizontalStrut(6));
            }

            card.setSize(382, 0);
            Dimension preferred = card.getPreferredSize();
            card.setSize(382, preferred.height);

            Rectangle focus = focusRect(step);
            Point location = cardLocation(focus);
            card.setLocation(location);
            card.setVisible(true);
            card.revalidate();
            surface.repaint();
        }

        private Rectangle focusRect(Step step) {
            if (step.target == null || !step.target.isShowing()) {
                return null;
            }
            try {
                Point p = javax.swing.SwingUtilities.convertPoint(step.target, 0, 0,
                        owner.getContentPane());
                Rectangle rect = new Rectangle(p.x, p.y, step.target.getWidth(), step.target.getHeight());
                return rect.intersection(new Rectangle(0, 0, dialog.getWidth(), dialog.getHeight()));
            } catch (Exception e) {
                return null;
            }
        }

        private Point cardLocation(Rectangle focus) {
            int margin = 28;
            int width = 382;
            int height = card.getHeight();
            int x;
            int y;
            if (focus == null) {
                x = (dialog.getWidth() - width) / 2;
                y = (dialog.getHeight() - height) / 2;
            } else {
                x = focus.x + focus.width + margin;
                y = focus.y + focus.height / 2 - height / 2;
                if (x + width > dialog.getWidth() - 24) {
                    x = Math.max(24, focus.x - width - margin);
                }
            }
            x = Math.max(24, Math.min(x, dialog.getWidth() - width - 24));
            y = Math.max(24, Math.min(y, dialog.getHeight() - height - 24));
            return new Point(x, y);
        }

        private final class Surface extends JPanel {

            Surface() {
                setOpaque(false);
            }

            @Override
            protected void paintComponent(Graphics g) {
                int w = getWidth();
                int h = getHeight();
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                // 底图：当前界面的截图，压暗
                if (shot != null) {
                    g2.drawImage(shot, 0, 0, w, h, null);
                } else {
                    g2.setColor(new Color(0x09, 0x0E, 0x12));
                    g2.fillRect(0, 0, w, h);
                }
                g2.setColor(new Color(4, 7, 9, 176));
                g2.fillRect(0, 0, w, h);

                Step step = steps.get(index);
                Rectangle focus = focusRect(step);
                if (focus != null) {
                    float ease = 0.85f + 0.15f * zoom * zoom;
                    int pad = 10;
                    Rectangle area = new Rectangle(focus.x - pad, focus.y - pad,
                            focus.width + pad * 2, focus.height + pad * 2);
                    float scale = 1.14f * ease;

                    java.awt.Shape oldClip = g2.getClip();
                    g2.setClip(new java.awt.geom.RoundRectangle2D.Float(
                            area.x, area.y, area.width, area.height, 14, 14));
                    int cx = area.x + area.width / 2;
                    int cy = area.y + area.height / 2;
                    int dw = (int) (w * scale);
                    int dh = (int) (h * scale);
                    int dx = cx - (int) (w * scale * (cx / (double) w));
                    int dy = cy - (int) (h * scale * (cy / (double) h));
                    if (shot != null) {
                        g2.drawImage(shot, dx, dy, dw, dh, null);
                    }
                    g2.setClip(oldClip);

                    float glow = 0.45f + 0.35f * (float) Math.sin(pulse);
                    g2.setPaint(new RadialGradientPaint(new Point(cx, cy),
                            Math.max(area.width, area.height) * 0.9f,
                            new float[]{0.6f, 1f},
                            new Color[]{new Color(0, 0, 0, 0), Theme.alpha(Theme.ACCENT, (int) (70 * glow))},
                            java.awt.MultipleGradientPaint.CycleMethod.NO_CYCLE));
                    g2.setClip(new java.awt.geom.RoundRectangle2D.Float(
                            area.x - 24, area.y - 24, area.width + 48, area.height + 48, 26, 26));
                    g2.fillRect(area.x - 24, area.y - 24, area.width + 48, area.height + 48);
                    g2.setClip(oldClip);

                    g2.setStroke(new BasicStroke(1.6f));
                    g2.setColor(Theme.alpha(Theme.ACCENT, (int) (150 + 80 * glow)));
                    g2.drawRoundRect(area.x, area.y, area.width, area.height, 14, 14);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        }

        private BufferedImage capture(JFrame frame) {
            try {
                int w = frame.getWidth();
                int h = frame.getHeight();
                BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                frame.paint(g);
                g.dispose();
                return image;
            } catch (Exception e) {
                return null;
            }
        }
    }

    private static final class Dot extends JComponent {
        private final boolean active;

        Dot(boolean active) {
            this.active = active;
            setPreferredSize(new Dimension(active ? 18 : 6, 6));
            setMaximumSize(new Dimension(active ? 18 : 6, 6));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(active ? Theme.ACCENT : Theme.alpha(Theme.TEXT, 60));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
        }
    }

    private static final class PillButton extends javax.swing.JButton {
        enum Style { PRIMARY, GHOST }

        PillButton(String text, Style style) {
            super(text);
            setFont(Theme.font(12));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
            setForeground(style == Style.PRIMARY ? new Color(0x0A, 0x11, 0x0D) : Theme.SUBTEXT);
            putClientProperty("style", style);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean primary = getClientProperty("style") == Style.PRIMARY;
            if (primary) {
                g2.setColor(Theme.ACCENT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 9, 9);
            } else {
                g2.setColor(new Color(255, 255, 255, getModel().isRollover() ? 30 : 14));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 9, 9);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
