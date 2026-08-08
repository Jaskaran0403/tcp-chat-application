package com.jassi.tcpchat.client;

import com.jassi.tcpchat.config.ChatConfig;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;


public class ChatClientGUI extends JFrame {

   
    private static final Color BG        = new Color(0x1E, 0x29, 0x3B);
    private static final Color HEADER_BG = new Color(0x15, 0x1E, 0x2E);
    private static final Color PANEL_BG  = new Color(0x16, 0x23, 0x38);
    private static final Color CHAT_BG   = new Color(0x0F, 0x17, 0x2A);
    private static final Color FIELD_BG  = new Color(0x0E, 0x16, 0x26);
    private static final Color BORDER    = new Color(0x2E, 0x3A, 0x4E);
    private static final Color TEXT      = new Color(0xE2, 0xE8, 0xF0);
    private static final Color MUTED     = new Color(0x9A, 0xA7, 0xB8);
    private static final Color PRIMARY   = new Color(0x3B, 0x82, 0xF6);
    private static final Color SECONDARY = new Color(0x4B, 0x5A, 0x6E);
    private static final Color DANGER    = new Color(0xC4, 0x2B, 0x2B);
    private static final Color SUCCESS   = new Color(0x34, 0xD3, 0x9B);
    private static final Color ERROR     = new Color(0xF8, 0x71, 0x71);

    private static final Font FONT_TITLE  = new Font(Font.DIALOG, Font.BOLD, 20);
    private static final Font FONT_HEADER = new Font(Font.DIALOG, Font.BOLD, 12);
    private static final Font FONT_BODY   = new Font(Font.DIALOG, Font.PLAIN, 12);
    private static final Font FONT_BUTTON = new Font(Font.DIALOG, Font.BOLD, 12);
    private static final Font FONT_CHAT   = new Font(Font.MONOSPACED, Font.PLAIN, 13);
    private static final Font FONT_STATUS = new Font(Font.DIALOG, Font.BOLD, 12);

    private final String host;
    private final int port;
    private ChatClient client;

    private final JTextArea chatArea = new JTextArea();
    private final JTextArea messageArea = new JTextArea();
    private final JButton sendButton = new JButton("Send");
    private final JButton onlineUsersButton = new JButton("Online Users");
    private final JButton logoutButton = new JButton("Logout");
    private final JLabel statusLabel = new JLabel("\u25CF Disconnected");
    private final JLabel userLabel = new JLabel();
    private final DefaultListModel<String> onlineUsersModel = new DefaultListModel<>();
    private final JList<String> onlineUsersList = new JList<>(onlineUsersModel);
    private JSplitPane splitPane;

    private volatile boolean connected;

    public ChatClientGUI(String host, int port, String username) {
        super("TCP Chat Application");
        applyTheme();
        this.host = host;
        this.port = port;
        this.client = createClient(username);
        buildUI();
        userLabel.setText("User: " + username);
        updateConnectionStatus(false);
    }

    private ChatClient createClient(String username) {
        return new ChatClient(host, port, username, new ChatListener() {
            @Override
            public void onServerMessage(String message) {
                handleServerMessage(message);
            }

            @Override
            public void onConnectionClosed(String reason) {
                onDisconnected(reason);
            }
        });
    }


    private void buildUI() {
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });

        setLayout(new BorderLayout());
        add(createHeader(), BorderLayout.NORTH);

        splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                createChatArea(), createOnlineUsersPanel());
        splitPane.setResizeWeight(1.0);
        splitPane.setContinuousLayout(true);
        splitPane.setDividerSize(6);
        splitPane.setBorder(null);
        splitPane.setBackground(BG);
        add(splitPane, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setBackground(BG);
        south.setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12));
        south.add(createInputPanel(), BorderLayout.CENTER);
        south.add(createButtonPanel(), BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);

        // Disabled until the connection is established
        sendButton.setEnabled(false);
        messageArea.setEditable(false);
        onlineUsersButton.setEnabled(false);
        logoutButton.setEnabled(false);

        setMinimumSize(new Dimension(620, 460));
        setSize(860, 580);
        setLocationRelativeTo(null);
    }

    private JPanel createHeader() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(HEADER_BG);
        bar.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel title = new JLabel("TCP CHAT APPLICATION", SwingConstants.CENTER);
        title.setFont(FONT_TITLE);
        title.setForeground(Color.WHITE);

        JPanel statusArea = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        statusArea.setBackground(HEADER_BG);
        userLabel.setFont(FONT_HEADER);
        userLabel.setForeground(MUTED);
        statusArea.add(userLabel);
        statusLabel.setFont(FONT_STATUS);
        statusArea.add(statusLabel);

        bar.add(title, BorderLayout.CENTER);
        bar.add(statusArea, BorderLayout.EAST);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(HEADER_BG);
        wrapper.add(bar, BorderLayout.CENTER);
        JPanel accent = new JPanel();
        accent.setBackground(PRIMARY);
        accent.setPreferredSize(new Dimension(0, 3));
        wrapper.add(accent, BorderLayout.SOUTH);
        return wrapper;
    }

    private JScrollPane createChatArea() {
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setFont(FONT_CHAT);
        chatArea.setBackground(CHAT_BG);
        chatArea.setForeground(TEXT);
        chatArea.setCaretColor(TEXT);
        chatArea.setMargin(new Insets(12, 12, 12, 12));

        JScrollPane scroll = new JScrollPane(chatArea);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(CHAT_BG);
        return scroll;
    }

    private JPanel createOnlineUsersPanel() {
        JLabel title = new JLabel("ONLINE USERS", SwingConstants.CENTER);
        title.setFont(FONT_HEADER);
        title.setForeground(MUTED);
        title.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));

        onlineUsersList.setBackground(PANEL_BG);
        onlineUsersList.setForeground(TEXT);
        onlineUsersList.setSelectionBackground(PRIMARY);
        onlineUsersList.setSelectionForeground(Color.WHITE);
        onlineUsersList.setFont(FONT_BODY);
        onlineUsersList.setFocusable(false);
        onlineUsersList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        onlineUsersList.setBorder(BorderFactory.createEmptyBorder(4, 14, 8, 8));

        JScrollPane scroll = new JScrollPane(onlineUsersList);
        scroll.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, BORDER));
        scroll.getViewport().setBackground(PANEL_BG);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(PANEL_BG);
        panel.setPreferredSize(new Dimension(210, 0));
        panel.setMinimumSize(new Dimension(160, 0));
        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createInputPanel() {
        messageArea.setRows(2);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setFont(FONT_BODY);
        messageArea.setBackground(FIELD_BG);
        messageArea.setForeground(TEXT);
        messageArea.setCaretColor(TEXT);
        messageArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        // Enter sends the message; Shift+Enter inserts a new line.
        messageArea.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "sendMessage");
        messageArea.getActionMap().put("sendMessage", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sendMessage();
            }
        });

        JScrollPane inputScroll = new JScrollPane(messageArea);
        inputScroll.setBorder(BorderFactory.createEmptyBorder());

        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setBackground(BG);
        panel.add(inputScroll, BorderLayout.CENTER);
        styleButton(sendButton, PRIMARY);
        sendButton.addActionListener(e -> sendMessage());
        panel.add(sendButton, BorderLayout.EAST);
        return panel;
    }

    private JPanel createButtonPanel() {
        styleButton(onlineUsersButton, SECONDARY);
        styleButton(logoutButton, DANGER);

        onlineUsersButton.addActionListener(e -> client.sendMessage("WHOISIN"));
        logoutButton.addActionListener(e -> logout());

        JLabel hint = new JLabel("Enter to send   \u2022   @name for a private message",
                SwingConstants.CENTER);
        hint.setFont(FONT_BODY);
        hint.setForeground(MUTED);

        JPanel panel = new JPanel(new BorderLayout(12, 0));
        panel.setBackground(BG);
        panel.add(onlineUsersButton, BorderLayout.WEST);
        panel.add(hint, BorderLayout.CENTER);
        panel.add(logoutButton, BorderLayout.EAST);
        return panel;
    }

    private JButton styleButton(JButton button, Color background) {
        button.setBackground(background);
        button.setForeground(Color.WHITE);
        button.setFont(FONT_BUTTON);
        button.setFocusPainted(false);
        button.setRolloverEnabled(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(background.darker()),
                BorderFactory.createEmptyBorder(8, 18, 8, 18)));
        return button;
    }

    // ---- connection handling ----

    /** Shows the window and connects to the server in the background. */
    public void start() {
        setVisible(true);
        SwingUtilities.invokeLater(() -> splitPane.setDividerLocation(0.75));
        new Thread(this::connectInBackground, "ConnectThread").start();
    }

    private void connectInBackground() {
        if (!client.connect()) {
            return; 
        }
        while (!client.login()) {
            String newName = askForNewUsername(client.getLastLoginError());
            if (newName == null || newName.trim().isEmpty()) {
                client.disconnect();
                onDisconnected("Login cancelled.");
                return;
            }
            client.setUsername(newName.trim());
        }
        SwingUtilities.invokeLater(() -> {
            connected = true;
            userLabel.setText("User: " + client.getUsername());
            updateConnectionStatus(true);
            sendButton.setEnabled(true);
            messageArea.setEditable(true);
            onlineUsersButton.setEnabled(true);
            logoutButton.setEnabled(true);
            messageArea.requestFocusInWindow();
        });
        client.startListening();
    }

    private void sendMessage() {
        String text = messageArea.getText();
        if (!connected || text.trim().isEmpty()) {
            return;
        }
        client.sendMessage(text);
        messageArea.setText("");
        messageArea.requestFocusInWindow();
    }

    private void logout() {
        if (connected) {
            client.sendMessage("LOGOUT");
        } else {
            client.disconnect();
        }
        connected = false;
        setVisible(false);
        showLoginAndReconnect();
    }

    private void exitApplication() {
        if (connected) {
            client.sendMessage("LOGOUT");
        }
        client.disconnect();
        System.exit(0);
    }

    private void showLoginAndReconnect() {
        String username = askForUsername(client.getUsername());
        if (username == null || username.trim().isEmpty()) {
            dispose();
            return;
        }
        reconnect(username.trim());
    }

    private void reconnect(String username) {
        chatArea.setText("");
        onlineUsersModel.clear();
        updateConnectionStatus(false);
        client.disconnect();
        client = createClient(username);
        userLabel.setText("User: " + username);
        setVisible(true);
        new Thread(this::connectInBackground, "ConnectThread").start();
    }

    // ---- UI updates ----

    private void updateConnectionStatus(boolean connected) {
        if (connected) {
            statusLabel.setForeground(SUCCESS);
            statusLabel.setText("\u25CF Connected to " + host + ":" + port);
        } else {
            statusLabel.setForeground(ERROR);
            statusLabel.setText("\u25CF Disconnected");
        }
    }

    private void handleServerMessage(String message) {
        // The WHOISIN response is shown in the side panel.
        if (message.startsWith("ONLINE USERS")) {
            SwingUtilities.invokeLater(() -> updateOnlineUsers(message));
            return;
        }

        String joined = parseNotification(message, " joined the chat ");
        if (joined != null) {
            final String name = joined;
            SwingUtilities.invokeLater(() -> addOnlineUser(name));
        } else {
            String left = parseNotification(message, " left the chat ");
            if (left != null) {
                final String name = left;
                SwingUtilities.invokeLater(() -> removeOnlineUser(name));
            }
        }
        appendToChat(message);
    }

    private void appendToChat(String message) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(message + "\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }

    private void onDisconnected(String reason) {
        SwingUtilities.invokeLater(() -> {
            connected = false;
            updateConnectionStatus(false);
            sendButton.setEnabled(false);
            messageArea.setEditable(false);
            onlineUsersButton.setEnabled(false);
            logoutButton.setEnabled(false);
            if (reason != null && !reason.isEmpty()) {
                chatArea.append("[System] " + reason + "\n");
                chatArea.setCaretPosition(chatArea.getDocument().getLength());
            }
        });
    }

    private void updateOnlineUsers(String block) {
        onlineUsersModel.clear();
        boolean inList = false;
        for (String line : block.split("\n")) {
            if (line.startsWith("---")) {
                inList = true;
            } else if (inList && !line.trim().isEmpty()) {
                onlineUsersModel.addElement("\u25CF  " + line.trim());
            }
        }
    }

    private void addOnlineUser(String name) {
        String entry = "\u25CF  " + name;
        if (!onlineUsersModel.contains(entry)) {
            onlineUsersModel.addElement(entry);
        }
    }

    private void removeOnlineUser(String name) {
        onlineUsersModel.removeElement("\u25CF  " + name);
    }

    /** Extracts the username from a "*** X joined/left the chat ***" message. */
    private String parseNotification(String message, String token) {
        if (message.startsWith("*** ")) {
            int idx = message.indexOf(token);
            if (idx > 0 && message.endsWith("***")) {
                return message.substring(4, idx);
            }
        }
        return null;
    }

    /** Blocks the background thread until the user picks a new username. */
    private String askForNewUsername(String reason) {
        final String[] result = new String[1];
        try {
            SwingUtilities.invokeAndWait(() ->
                result[0] = JOptionPane.showInputDialog(this,
                        (reason == null ? "Username rejected." : reason)
                                + "\nPlease choose another username:",
                        "Username already in use", JOptionPane.WARNING_MESSAGE));
        } catch (Exception e) {
            return null;
        }
        return result[0];
    }

    /** Prompts the user for a username when logging back in after logout. */
    private String askForUsername(String current) {
        return (String) JOptionPane.showInputDialog(this,
                "You have logged out.\nEnter your username to log back in:",
                "TCP Chat Application - Login", JOptionPane.QUESTION_MESSAGE,
                null, null, current);
    }

    /** Applies the dark palette to the standard Swing components as well. */
    private void applyTheme() {
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.background", BG);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("TextField.background", FIELD_BG);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", TEXT);
        UIManager.put("TextArea.background", FIELD_BG);
        UIManager.put("TextArea.foreground", TEXT);
        UIManager.put("TextArea.caretForeground", TEXT);
        UIManager.put("List.background", PANEL_BG);
        UIManager.put("List.foreground", TEXT);
        UIManager.put("List.selectionBackground", PRIMARY);
        UIManager.put("List.selectionForeground", Color.WHITE);
        UIManager.put("ScrollPane.background", BG);
        UIManager.put("Button.background", SECONDARY);
        UIManager.put("Button.foreground", Color.WHITE);
    }

    /**
     * GUI entry point. Usage:
     * {@code java com.jassi.tcpchat.client.ChatClientGUI [host] [port] [username]}
     * A missing username is asked for in a dialog.
     */
    public static void main(String[] args) {
        String host = ChatConfig.DEFAULT_HOST;
        int port = ChatConfig.DEFAULT_PORT;
        String username = null;

        if (args.length >= 1 && !args[0].isEmpty()) {
            host = args[0];
        }
        if (args.length >= 2) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(null,
                        "Invalid port number: " + args[1],
                        "TCP Chat Application", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }
        if (args.length >= 3) {
            username = args[2];
        }
        if (port < 1 || port > 65535) {
            JOptionPane.showMessageDialog(null,
                    "Port must be between 1 and 65535.",
                    "TCP Chat Application", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (username == null || username.trim().isEmpty()) {
            username = JOptionPane.showInputDialog(null, "Enter your username:",
                    "TCP Chat Application", JOptionPane.QUESTION_MESSAGE);
            if (username == null) {
                return;
            }
        }
        final String finalHost = host;
        final int finalPort = port;
        final String finalUsername = username.trim();
        SwingUtilities.invokeLater(() -> new ChatClientGUI(finalHost, finalPort, finalUsername).start());
    }
}
