package meddrop.ui;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Palet tema klinis modern & komponen stiker medis berbasis custom painting Java2D
 * (aman di Windows tanpa emoji Unicode mentah).
 */
public final class MedicalStickers {

    private MedicalStickers() {}

    // Palet Tema Klinis Modern & Terkontrol
    public static final Color BG_CANVAS         = new Color(244, 248, 251); // #F4F8FB
    public static final Color BG_CARD           = Color.WHITE;
    public static final Color BG_SUBTLE         = new Color(235, 243, 249); // #EBF3F9
    public static final Color HEADER_NORMAL     = new Color(15, 37, 55);    // #0F2537
    public static final Color HEADER_SOS        = new Color(153, 27, 27);   // #991B1B
    public static final Color SOS_BANNER_BG     = new Color(254, 242, 242); // #FEF2F2
    public static final Color SOS_BANNER_BORDER = new Color(220, 38, 38);   // #DC2626
    public static final Color BORDER_CLINICAL   = new Color(203, 220, 235);
    public static final Color TEXT_PRIMARY      = new Color(15, 37, 55);
    public static final Color TEXT_MUTED        = new Color(71, 85, 105);

    public static final Color ACCENT_BLUE       = new Color(2, 132, 199);   // #0284C7
    public static final Color ACCENT_TEAL       = new Color(13, 148, 136);  // #0D9488
    public static final Color ACCENT_RED        = new Color(220, 38, 38);   // #DC2626
    public static final Color ACCENT_SLATE      = new Color(71, 85, 105);

    public static final Color READY_BG          = new Color(236, 253, 245);
    public static final Color READY_FG          = new Color(6, 95, 70);
    public static final Color READY_BD          = new Color(16, 185, 129);

    public static final Color AMBER_BG          = new Color(255, 251, 235);
    public static final Color AMBER_FG          = new Color(180, 83, 9);
    public static final Color AMBER_BD          = new Color(245, 158, 11);

    public static final Color RED_BG            = new Color(254, 242, 242);
    public static final Color RED_FG            = new Color(185, 28, 28);
    public static final Color RED_BD            = new Color(239, 68, 68);

    public static final Color BLUE_BG           = new Color(239, 246, 255);
    public static final Color BLUE_FG           = new Color(29, 78, 216);
    public static final Color BLUE_BD           = new Color(59, 130, 246);

    public enum IconKind { NONE, CROSS, DROP, COLD, SHIELD, ALERT }

    /**
     * Komponen stiker medis berbentuk pil membulat dengan ikon vektor Java2D.
     */
    public static class StickerBadge extends JComponent {
        private String text;
        private IconKind icon;
        private Color bg;
        private Color fg;
        private Color border;
        private static final Font FONT_BADGE = new Font("Segoe UI", Font.BOLD, 11);

        public StickerBadge(String text, IconKind icon, Color bg, Color fg, Color border) {
            this.text = text;
            this.icon = icon;
            this.bg = bg;
            this.fg = fg;
            this.border = border;
            setOpaque(false);
        }

        public void setStyle(String text, IconKind icon, Color bg, Color fg, Color border) {
            this.text = text;
            this.icon = icon;
            this.bg = bg;
            this.fg = fg;
            this.border = border;
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(FONT_BADGE);
            int iconW = (icon == IconKind.NONE) ? 0 : 14;
            int gap = (icon == IconKind.NONE) ? 0 : 5;
            int w = 10 + iconW + gap + fm.stringWidth(text) + 10;
            return new Dimension(w, 24);
        }

        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth() - 1;
            int h = getHeight() - 1;
            RoundRectangle2D pill = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, 12f, 12f);

            g2.setColor(bg);
            g2.fill(pill);
            g2.setColor(border);
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(pill);

            int x = 9;
            if (icon != IconKind.NONE) {
                drawVectorIcon(g2, icon, x, h / 2, fg);
                x += 17;
            }

            g2.setFont(FONT_BADGE);
            g2.setColor(fg);
            FontMetrics fm = g2.getFontMetrics();
            int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(text, x, y);
            g2.dispose();
        }
    }

    private static void drawVectorIcon(Graphics2D g2, IconKind kind, int x, int cy, Color c) {
        g2.setColor(c);
        switch (kind) {
            case CROSS -> {
                g2.fillRoundRect(x + 4, cy - 5, 3, 10, 1, 1);
                g2.fillRoundRect(x, cy - 1, 11, 3, 1, 1);
            }
            case DROP -> {
                Path2D drop = new Path2D.Float();
                drop.moveTo(x + 5.5, cy - 5.5);
                drop.curveTo(x + 10, cy, x + 10, cy + 5.5, x + 5.5, cy + 5.5);
                drop.curveTo(x + 1, cy + 5.5, x + 1, cy, x + 5.5, cy - 5.5);
                drop.closePath();
                g2.fill(drop);
            }
            case COLD -> {
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawLine(x + 5, cy - 5, x + 5, cy + 5);
                g2.drawLine(x, cy, x + 10, cy);
                g2.drawLine(x + 2, cy - 3, x + 8, cy + 3);
                g2.drawLine(x + 8, cy - 3, x + 2, cy + 3);
            }
            case SHIELD -> {
                Path2D shield = new Path2D.Float();
                shield.moveTo(x + 5.5, cy - 5);
                shield.lineTo(x + 10, cy - 3);
                shield.lineTo(x + 9, cy + 2);
                shield.lineTo(x + 5.5, cy + 5.5);
                shield.lineTo(x + 2, cy + 2);
                shield.lineTo(x + 1, cy - 3);
                shield.closePath();
                g2.draw(shield);
            }
            case ALERT -> {
                Path2D tri = new Path2D.Float();
                tri.moveTo(x + 5.5, cy - 5);
                tri.lineTo(x + 11, cy + 4.5);
                tri.lineTo(x, cy + 4.5);
                tri.closePath();
                g2.fill(tri);
                g2.setColor(Color.WHITE);
                g2.fillRect(x + 5, cy - 2, 1, 4);
                g2.fillRect(x + 5, cy + 3, 1, 1);
            }
            case NONE -> {}
        }
    }

    /**
     * Emblem palang medis bulat untuk header aplikasi.
     */
    public static JComponent buatLogoMedis() {
        JComponent logo = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(40, 40);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ACCENT_TEAL);
                g2.fillRoundRect(2, 2, 36, 36, 12, 12);
                g2.setColor(new Color(255, 255, 255, 90));
                g2.setStroke(new BasicStroke(1.3f));
                g2.drawRoundRect(2, 2, 36, 36, 12, 12);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(17, 9, 6, 22, 2, 2);
                g2.fillRoundRect(9, 17, 22, 6, 2, 2);
                g2.dispose();
            }
        };
        logo.setOpaque(false);
        return logo;
    }

    /**
     * Renderer kolom tabel dengan tampilan stiker medis rapi pada kolom status.
     */
    public static class StickerTableRenderer extends DefaultTableCellRenderer {
        private boolean isBadgeCol;
        private String pillText = "";
        private IconKind pillIcon = IconKind.NONE;
        private Color pillBg = READY_BG;
        private Color pillFg = READY_FG;
        private Color pillBd = READY_BD;
        private static final Font FONT_CELL_BADGE = new Font("Segoe UI", Font.BOLD, 10);

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String teks = value == null ? "" : value.toString();
            Color rowBg = isSelected ? new Color(219, 234, 254)
                    : (row % 2 == 0 ? BG_CARD : new Color(248, 251, 254));

            isBadgeCol = (column == 4 || column == 5);
            if (isBadgeCol) {
                super.getTableCellRendererComponent(table, "", isSelected, false, row, column);
                setBackground(rowBg);
                setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(230, 238, 246)));
                setToolTipText(teks);
                if (teks.contains("AMAN")) {
                    setBadge("AMAN 1-8°C", IconKind.COLD, READY_BG, READY_FG, READY_BD);
                } else if (teks.contains("RUSAK")) {
                    setBadge("SUHU RUSAK", IconKind.ALERT, RED_BG, RED_FG, RED_BD);
                } else if (teks.contains("PENGIRIMAN")) {
                    setBadge("DALAM KIRIM", IconKind.SHIELD, AMBER_BG, AMBER_FG, AMBER_BD);
                } else if (teks.contains("DITERIMA")) {
                    setBadge("DITERIMA IGD", IconKind.CROSS, BLUE_BG, BLUE_FG, BLUE_BD);
                } else {
                    setBadge("TERSEDIA", IconKind.CROSS, READY_BG, READY_FG, READY_BD);
                }
                return this;
            }

            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, teks, isSelected, false, row, column);
            lbl.setBackground(rowBg);
            lbl.setForeground(TEXT_PRIMARY);
            lbl.setFont(new Font("Segoe UI", column == 0 ? Font.BOLD : Font.PLAIN, 12));
            lbl.setHorizontalAlignment(column == 0 || column == 3 ? SwingConstants.CENTER : SwingConstants.LEFT);
            lbl.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(230, 238, 246)),
                    new EmptyBorder(0, 8, 0, 8)));
            lbl.setToolTipText(teks);
            return lbl;
        }

        private void setBadge(String text, IconKind icon, Color bg, Color fg, Color bd) {
            this.pillText = text;
            this.pillIcon = icon;
            this.pillBg = bg;
            this.pillFg = fg;
            this.pillBd = bd;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (!isBadgeCol) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g2.setFont(FONT_CELL_BADGE);
            FontMetrics fm = g2.getFontMetrics();
            int iconW = (pillIcon == IconKind.NONE) ? 0 : 12;
            int gap = (pillIcon == IconKind.NONE) ? 0 : 4;
            int pillW = Math.min(getWidth() - 8, 16 + iconW + gap + fm.stringWidth(pillText));
            int pillH = 22;
            int px = (getWidth() - pillW) / 2;
            int py = (getHeight() - pillH) / 2;

            RoundRectangle2D pill = new RoundRectangle2D.Float(px, py, pillW, pillH, 11f, 11f);
            g2.setColor(pillBg);
            g2.fill(pill);
            g2.setColor(pillBd);
            g2.setStroke(new BasicStroke(1.1f));
            g2.draw(pill);

            int cx = px + 7;
            if (pillIcon != IconKind.NONE) {
                drawVectorIcon(g2, pillIcon, cx, py + pillH / 2, pillFg);
                cx += 15;
            }
            g2.setColor(pillFg);
            int ty = py + (pillH + fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(pillText, cx, ty);
            g2.dispose();
        }
    }

    /**
     * Helper tombol modern agar warna selalu konsisten pada Look & Feel Windows.
     */
    public static JButton buatTombol(String teks, Color bg, Color fg) {
        JButton btn = new JButton(teks);
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(9, 14, 9, 14));

        Color hoverBg = bg.darker();
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(hoverBg);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(bg);
                }
            }
        });
        return btn;
    }
}
