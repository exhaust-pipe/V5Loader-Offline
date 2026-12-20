package com.chattriggers.ctjs.internal.console;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultCaret;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyleContext;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.FutureTask;

public final class ConsoleWindow {
    public static final int INFO = 0, WARN = 1, ERROR = 2, SHOW = 3, OPEN = 4, CLEAR = 5, SETTINGS = 6;
    public static final int REPEAT = 7, COLOR = 8;
    public static final int MAX_BYTES = 256 * 1024;
    private static final int MAX_CHARS = 512 * 1024;

    private final JFrame frame = new JFrame("V5 Offline JS Console");
    private final JTextPane text = new JTextPane();
    private final JScrollPane scroll = new JScrollPane(text);
    private final Style[] styles = new Style[3];
    private final Font fira = loadFira();
    private int lastError = -1;
    private String lastErrorText;
    private int repeatLength;

    public static void main(String[] args) throws Exception {
        var create = new FutureTask<>(ConsoleWindow::new);
        SwingUtilities.invokeAndWait(create);
        var window = create.get();
        try (var input = new DataInputStream(new BufferedInputStream(System.in))) {
            // Backpressure belongs on the pipe reader, never in the Swing event queue.
            for (int type; (type = input.read()) != -1; )
                SwingUtilities.invokeAndWait(window.readCommand(type, input));
        } finally {
            SwingUtilities.invokeAndWait(window.frame::dispose);
        }
    }

    private ConsoleWindow() {
        text.setEditable(false);
        text.putClientProperty(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        text.setMargin(new Insets(8, 10, 8, 10));
        ((DefaultCaret) text.getCaret()).setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
        for (int i = 0; i < styles.length; i++)
            styles[i] = text.addStyle("level" + i, text.getStyle(StyleContext.DEFAULT_STYLE));

        var copy = new JButton("Copy");
        copy.setToolTipText("Copy the selection or all output");
        copy.addActionListener(event -> {
            boolean all = text.getSelectionStart() == text.getSelectionEnd();
            if (all) text.selectAll();
            text.copy();
            if (all) text.setCaretPosition(text.getDocument().getLength());
        });
        var clear = new JButton("Clear");
        clear.addActionListener(event -> clear());
        var actions = new JPanel(new FlowLayout(FlowLayout.TRAILING));
        actions.add(copy);
        actions.add(clear);
        frame.add(scroll);
        frame.add(actions, BorderLayout.SOUTH);
        frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        frame.setSize(840, 540);
        frame.setLocationByPlatform(true);
    }

    private Runnable readCommand(int type, DataInputStream input) throws IOException {
        return switch (type) {
            case INFO, WARN, ERROR, COLOR -> {
                Color color = type == COLOR ? new Color(input.readInt(), true) : null;
                int size = input.readInt();
                if (size < 0 || size > MAX_BYTES) throw new IOException("Invalid console message size");
                byte[] bytes = new byte[size];
                input.readFully(bytes);
                String message = new String(bytes, StandardCharsets.UTF_8);
                yield () -> append(type, message, color);
            }
            case REPEAT -> {
                int count = input.readInt();
                yield () -> append(REPEAT, "×" + count + "  ", null);
            }
            case SHOW, OPEN -> () -> {
                frame.setAutoRequestFocus(type == OPEN);
                if (!frame.isVisible()) {
                    frame.setVisible(true);
                    text.setCaretPosition(type == SHOW && lastError >= 0 ? lastError : text.getDocument().getLength());
                }
                if (type == OPEN) {
                    frame.setExtendedState(frame.getExtendedState() & ~Frame.ICONIFIED);
                    frame.toFront();
                }
            };
            case CLEAR -> this::clear;
            case SETTINGS -> {
                int size = Math.clamp(input.readInt(), 6, 32);
                boolean useFira = input.readBoolean();
                Color foreground = new Color(input.readInt(), true);
                Color background = new Color(input.readInt(), true);
                Color warning = new Color(input.readInt(), true);
                Color error = new Color(input.readInt(), true);
                yield () -> {
                    text.setFont(useFira && fira != null
                            ? fira.deriveFont((float) size) : new Font(Font.MONOSPACED, Font.PLAIN, size));
                    text.setForeground(foreground);
                    text.setBackground(background);
                    StyleConstants.setForeground(styles[INFO], foreground);
                    StyleConstants.setForeground(styles[WARN], warning);
                    StyleConstants.setForeground(styles[ERROR], error);
                };
            }
            default -> throw new IOException("Invalid console command");
        };
    }

    private void clear() {
        text.setText("");
        lastError = -1;
    }

    private void append(int type, String message, Color color) {
        // A local Clear is invisible to the writer, which may still send counts for this error.
        if (type == REPEAT && lastError < 0) {
            if (lastErrorText == null) return;
            append(ERROR, lastErrorText, null);
        }
        var bar = scroll.getVerticalScrollBar();
        boolean follow = bar.getValue() + bar.getVisibleAmount() >= bar.getMaximum() - 1
                && text.getSelectionStart() == text.getSelectionEnd();
        var doc = text.getStyledDocument();
        var attributes = new SimpleAttributeSet();
        if (color != null) StyleConstants.setForeground(attributes, color);
        else attributes.setResolveParent(styles[type == REPEAT ? ERROR : type]);
        if (fira != null && message.codePoints().anyMatch(c -> c >= 128 && !fira.canDisplay(c)))
            StyleConstants.setFontFamily(attributes, Font.MONOSPACED);
        try {
            if (type == REPEAT) {
                doc.remove(lastError, repeatLength);
                doc.insertString(lastError, message, attributes);
                repeatLength = message.length();
            } else {
                doc.insertString(doc.getLength(), message, attributes);
                int excess = doc.getLength() - MAX_CHARS;
                if (excess > 0) {
                    int end = doc.getParagraphElement(excess + MAX_CHARS / 8).getEndOffset();
                    doc.remove(0, Math.min(end, excess + MAX_CHARS / 4));
                }
                lastError = type == ERROR ? doc.getLength() - message.length() : -1;
                lastErrorText = type == ERROR ? message : null;
                repeatLength = 0;
            }
            if (follow) text.setCaretPosition(doc.getLength());
        } catch (BadLocationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Font loadFira() {
        try (var stream = ConsoleWindow.class.getResourceAsStream("/assets/ctjs/FiraCode-Regular.otf")) {
            if (stream == null) return null;
            Font font = Font.createFont(Font.TRUETYPE_FONT, stream);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
            return font;
        } catch (IOException | FontFormatException e) {
            return null;
        }
    }
}
