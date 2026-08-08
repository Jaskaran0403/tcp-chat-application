package com.jassi.tcpchat.client;

import com.jassi.tcpchat.config.ChatConfig;
import com.jassi.tcpchat.model.ChatMessage;
import com.jassi.tcpchat.model.ChatMessage.MessageType;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ChatClient {

    private final String host;
    private final int port;
    private final ChatListener listener;

    private String username;

    private Socket socket;
    private ObjectInputStream input;
    private ObjectOutputStream output;

    private volatile boolean connected;
    private volatile boolean logoutRequested;
    private String lastLoginError;
    private Thread listenerThread;

    public ChatClient(String host, int port, String username, ChatListener listener) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.listener = listener;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public boolean isConnected() {
        return connected;
    }

    public String getLastLoginError() {
        return lastLoginError;
    }

    public boolean connect() {
        try {
            socket = new Socket(host, port);
            input = new ObjectInputStream(socket.getInputStream());
            output = new ObjectOutputStream(socket.getOutputStream());

            Object greeting = input.readObject();
            if (!(greeting instanceof String)
                    || !((String) greeting).startsWith(ChatConfig.LOGIN_REQUEST)) {
                throw new IOException("Unexpected server response during login.");
            }
            connected = true;
            return true;
        } catch (IOException | ClassNotFoundException e) {
            connected = false;
            closeStreams();
            listener.onConnectionClosed(
                    "Could not connect to " + host + ":" + port + ". " + e.getMessage());
            return false;
        }
    }

    /**
     * One login attempt: sends the username and reads the server's
     * answer. Returns {@code true} when accepted.
     */
    public boolean login() {
        lastLoginError = null;
        try {
            output.writeObject(username);
            output.flush();
            Object received = input.readObject();
            if (received instanceof String) {
                String response = (String) received;
                if (response.startsWith(ChatConfig.LOGIN_ACCEPTED)) {
                    return true;
                }
                String prefix = ChatConfig.LOGIN_REJECTED + ":";
                if (response.startsWith(prefix)) {
                    lastLoginError = response.substring(prefix.length());
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            lastLoginError = "Login failed: " + e.getMessage();
        }
        return false;
    }

    /** Starts the background thread that listens for server messages. */
    public void startListening() {
        listenerThread = new Thread(() -> {
            try {
                while (connected) {
                    Object received = input.readObject();
                    if (received instanceof String) {
                        listener.onServerMessage((String) received);
                    }
                }
            } catch (IOException | ClassNotFoundException e) {
                if (connected) {
                    connected = false;
                   
                    if (!logoutRequested) {
                        listener.onConnectionClosed("Connection to server lost: " + e.getMessage());
                    }
                }
            }
        }, "ServerListener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    public void awaitListener(long timeoutMillis) {
        if (listenerThread != null && listenerThread.isAlive()) {
            try {
                listenerThread.join(timeoutMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * Interprets a line of user input: WHOISIN and LOGOUT are commands,
     * text starting with {@code @name } is a private message
     */
    public void sendMessage(String text) {
        if (!connected || text == null) {
            return;
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return;
        }
        if (trimmed.equalsIgnoreCase("WHOISIN")) {
            send(new ChatMessage(MessageType.WHOISIN, ""));
        } else if (trimmed.equalsIgnoreCase("LOGOUT")) {
            logoutRequested = true;
            send(new ChatMessage(MessageType.LOGOUT, ""));
        } else {
            send(new ChatMessage(MessageType.MESSAGE, trimmed));
        }
    }

    private void send(ChatMessage message) {
        try {
            output.writeObject(message);
            output.flush();
        } catch (IOException e) {
            listener.onConnectionClosed("Failed to send message: " + e.getMessage());
            disconnect();
        }
    }

    /** Closes the socket and streams.*/
    public void disconnect() {
        connected = false;
        closeStreams();
    }

    private void closeStreams() {
        try {
            if (output != null) {
                output.close();
            }
        } catch (IOException e) {
            // already closed
        }
        try {
            if (input != null) {
                input.close();
            }
        } catch (IOException e) {
            // already closed
        }
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
        }
    }

    /**
     * Console entry point. Usage:
     * {@code java com.jassi.tcpchat.client.ChatClient [host] [port] [username]}
     * Missing arguments fall back to sensible defaults; the username is
     * prompted for when not supplied.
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
                System.err.println("Invalid port number: " + args[1]);
                System.err.println("Usage: java com.jassi.tcpchat.client.ChatClient [host] [port] [username]");
                return;
            }
        }
        if (args.length >= 3) {
            username = args[2];
        }
        if (port < 1 || port > 65535) {
            System.err.println("Port must be between 1 and 65535.");
            return;
        }

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        if (username == null || username.trim().isEmpty()) {
            System.out.print("Enter username: ");
            username = scanner.nextLine().trim();
        }

        ChatClient client = new ChatClient(host, port, username, new ChatListener() {
            @Override
            public void onServerMessage(String message) {
                System.out.println(message);
                System.out.print("> ");
            }

            @Override
            public void onConnectionClosed(String reason) {
                System.out.println(reason);
            }
        });

        if (!client.connect()) {
            scanner.close();
            return;
        }
        System.out.println("Connected to " + host + ":" + port + ".");

        while (!client.login()) {
            System.out.println("Login rejected: " + client.getLastLoginError());
            System.out.print("Choose another username: ");
            String newName = scanner.nextLine().trim();
            if (newName.isEmpty()) {
                client.disconnect();
                scanner.close();
                return;
            }
            client.setUsername(newName);
        }

        System.out.println("Logged in as " + client.getUsername() + ".");
        System.out.println("Commands: WHOISIN, LOGOUT, @username message, or just type to broadcast.");
        client.startListening();

        while (true) {
            System.out.print("> ");
            String line;
            try {
                line = scanner.nextLine();
            } catch (java.util.NoSuchElementException e) {
                break; // console input closed
            }
            client.sendMessage(line);
            if (line != null && line.trim().equalsIgnoreCase("LOGOUT")) {
                break;
            }
        }

        client.awaitListener(3000);
        client.disconnect();
        scanner.close();
    }
}
