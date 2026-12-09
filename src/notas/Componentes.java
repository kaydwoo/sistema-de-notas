package notas;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;

final class Componentes {
    static final Color MARINHO = new Color(0x142F44), TEXTO = new Color(0x19344A),
            VERDE = new Color(0x006D62), MENTA = new Color(0xB4F3DE),
            CINZA = new Color(0x526779), LINHA = new Color(0xDCE5EA),
            FUNDO = new Color(0xF1F5F7), GELO = new Color(0xE2F6EF),
            ALERTA = new Color(0xAD342D), BRANCO = Color.WHITE;

    private Componentes() {}

    static Font fonte(int tamanho, boolean negrito) {
        return new Font(Font.SANS_SERIF, negrito ? Font.BOLD : Font.PLAIN, tamanho);
    }

    static EmptyBorder margem(int cima, int esquerda, int baixo, int direita) {
        return new EmptyBorder(cima, esquerda, baixo, direita);
    }

    static JPanel painel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    static JPanel cartao(LayoutManager layout, int v, int h) {
        JPanel p = new JPanel(layout) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D d = grafico(g);
                d.setColor(BRANCO);
                d.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                d.setColor(LINHA);
                d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                d.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(margem(v, h, v, h));
        return p;
    }

    static JLabel texto(String s, int tamanho, boolean negrito, Color cor) {
        JLabel l = new JLabel(s);
        l.putClientProperty("html.disable", Boolean.TRUE);
        l.setFont(fonte(tamanho, negrito));
        l.setForeground(cor);
        return l;
    }

    static JButton botao(String s, boolean principal, Runnable acao) {
        JButton b = new JButton(s) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D d = grafico(g);
                Color fundo = getBackground();
                if (!isEnabled()) fundo = LINHA;
                else if (getModel().isPressed()) fundo = fundo.darker();
                else if (getModel().isRollover()) fundo = fundo.equals(MENTA) ? BRANCO
                        : fundo.equals(FUNDO) ? LINHA : fundo.darker();
                d.setColor(fundo);
                d.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                if (hasFocus()) {
                    d.setColor(getForeground());
                    d.drawRoundRect(3, 3, getWidth() - 7, getHeight() - 7, 10, 10);
                }
                d.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setFont(fonte(14, true));
        b.setBackground(principal ? VERDE : FUNDO);
        b.setForeground(principal ? BRANCO : TEXTO);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(margem(10, 16, 10, 16));
        b.addActionListener(e -> acao.run());
        return b;
    }

    static JTextField campo(int limite) {
        JTextField t = new JTextField();
        t.setFont(fonte(16, false));
        t.setForeground(TEXTO);
        t.setCaretColor(VERDE);
        t.setSelectionColor(MENTA);
        t.setSelectedTextColor(MARINHO);
        t.setBorder(borda(false));
        t.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { t.setBorder(borda(true)); }
            @Override public void focusLost(FocusEvent e) { t.setBorder(borda(false)); }
        });
        limitar(t, limite);
        return t;
    }

    static void limitar(JTextField t, int limite) {
        javax.swing.text.AbstractDocument d = (javax.swing.text.AbstractDocument) t.getDocument();
        d.setDocumentFilter(new javax.swing.text.DocumentFilter() {
            @Override public void replace(FilterBypass b, int i, int n, String s, javax.swing.text.AttributeSet a)
                    throws javax.swing.text.BadLocationException {
                if (b.getDocument().getLength() - n + (s == null ? 0 : s.length()) <= limite)
                    super.replace(b, i, n, s, a);
                else Toolkit.getDefaultToolkit().beep();
            }
            @Override public void insertString(FilterBypass b, int i, String s, javax.swing.text.AttributeSet a)
                    throws javax.swing.text.BadLocationException { replace(b, i, 0, s, a); }
        });
    }

    static Border borda(boolean foco) {
        return BorderFactory.createCompoundBorder(
                new LineBorder(foco ? VERDE : new Color(0xB9C9D4), foco ? 2 : 1, true),
                foco ? margem(3, 7, 3, 7) : margem(4, 8, 4, 8));
    }

    static void focar(JTextField campo) {
        SwingUtilities.invokeLater(() -> { campo.requestFocusInWindow(); campo.selectAll(); });
    }

    static void aoDigitar(JTextField campo, Runnable acao) {
        campo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { acao.run(); }
            public void removeUpdate(DocumentEvent e) { acao.run(); }
            public void changedUpdate(DocumentEvent e) { acao.run(); }
        });
    }

    static Graphics2D grafico(Graphics g) {
        Graphics2D d = (Graphics2D) g.create();
        d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return d;
    }

    static final class Livro implements Icon {
        public int getIconWidth() { return 36; }
        public int getIconHeight() { return 36; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D d = grafico(g);
            d.translate(x, y);
            d.setColor(MENTA);
            d.fillRoundRect(0, 0, 36, 36, 10, 10);
            d.setColor(MARINHO);
            d.setStroke(new BasicStroke(2.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            d.drawRoundRect(9, 7, 18, 22, 4, 4);
            for (int i = 12; i <= 24; i += 6) d.drawLine(7, i, 11, i);
            d.drawLine(15, 18, 18, 21);
            d.drawLine(18, 21, 23, 15);
            d.dispose();
        }
    }

    static Image icone() {
        java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(36, 36, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D d = im.createGraphics();
        new Livro().paintIcon(null, d, 0, 0);
        d.dispose();
        return im;
    }
}
