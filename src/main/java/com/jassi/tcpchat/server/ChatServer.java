package com.jassi.tcpchat.server;

import com.jassi.tcpchat.config.ChatConfig;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;


public class ChatServer {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final int port;
    private final ConcurrentHashMap<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private volatile boolean running;
    private ServerSocket serverSocket;

    public ChatServer(int port) {
        this.port = port;
    }

    public void start() {
        running = true;
        try {
            serverSocket = new ServerSocket(port);
            log("Chat server listening on port " + port);
            while (running) {
                Socket socket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(socket, this);
                Thread thread = new Thread(handler, "ClientHandler");
                thread.start();
            }
        } catch (IOException e) {
            if (running) {
                log("Server error: " + e.getMessage());
            }
        } finally {
            closeServerSocket();
        }
        log("Chat server stopped.");
    }

    public void shutdown() {
        running = false;
        closeServerSocket();
        for (ClientHandler client : clients.values()) {
            client.closeConnection();
        }
    }

    public String validateUsername(String candidate) {
        String name = candidate.trim();
        if (name.isEmpty()) {
            return "Username cannot be empty.";
        }
        if (name.length() > ChatConfig.MAX_USERNAME_LENGTH) {
            return "Username is too long (maximum " + ChatConfig.MAX_USERNAME_LENGTH + " characters).";
        }
        if (name.indexOf('@') >= 0 || name.indexOf(' ') >= 0) {
            return "Username cannot contain '@' or spaces.";
        }
        return null;
    }

    /**
     * Registers a client under a username. The atomic {@code putIfAbsent}
     * guarantees a username can never be taken by two clients.
     *
     * @return {@code true} when registration succeeded, {@code false} when taken
     */
    public boolean registerUsername(ClientHandler handler, String username) {
        return clients.putIfAbsent(username, handler) == null;
    }

    /** Called once a client has logged in: logs it and announces the join. */
    public void onClientJoined(ClientHandler handler) {
        log(handler.getUsername() + " connected. " + clients.size() + " client(s) online.");
        broadcast("*** " + handler.getUsername() + " joined the chat ***");
    }

    public void onClientDisconnected(ClientHandler handler) {
        String username = handler.getUsername();
        if (username == null) {
            return;
        }
        if (clients.remove(username, handler)) {
            log(username + " disconnected. " + clients.size() + " client(s) online.");
            broadcast("*** " + username + " left the chat ***");
        }
    }

    /** Sends a message to every connected client, including the sender. */
    public void broadcast(String message) {
        for (ClientHandler client : clients.values()) {
            if (!client.send(message)) {
                onClientDisconnected(client);
            }
        }
    }

    /** Formats chat message with a timestamp. */
    public void broadcastMessage(String sender, String content) {
        broadcast("[" + timestamp() + "] " + sender + ": " + content);
    }

    /**
     * Sends a private message to a single target user.
     *
     * @return {@code true} when delivered, {@code false} when the target is offline
     */
    public boolean sendPrivateMessage(String sender, String target, String content) {
        ClientHandler recipient = clients.get(target);
        if (recipient == null) {
            return false;
        }
        String line = "[" + timestamp() + "] " + sender + " -> " + target + ": " + content;
        if (!recipient.send(line)) {
            onClientDisconnected(recipient);
            return false;
        }
        return true;
    }

    /** Returns the sorted list of online usernames, one per line. */
    public String onlineUsers() {
        List<String> names = new ArrayList<>(clients.keySet());
        Collections.sort(names);
        StringBuilder sb = new StringBuilder("ONLINE USERS\n");
        sb.append("------------\n");
        for (String name : names) {
            sb.append(name).append('\n');
        }
        return sb.toString().trim();
    }

    private static String timestamp() {
        return LocalTime.now().format(TIME_FORMAT);
    }

    void log(String message) {
        System.out.println("[" + timestamp() + "] [Server] " + message);
    }

    private void closeServerSocket() {
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                log("Error closing server socket: " + e.getMessage());
            }
        }
    }

    /**
     * Entry point. Usage: {@code java com.jassi.tcpchat.server.ChatServer [port]}.
     * Defaults to {@link ChatConfig#DEFAULT_PORT} when no port is given.
     */
    public static void main(String[] args) {
        int port = ChatConfig.DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port number: " + args[0]);
                System.err.println("Usage: java com.jassi.tcpchat.server.ChatServer [port]");
                return;
            }
        }
        if (port < 1 || port > 65535) {
            System.err.println("Port must be between 1 and 65535.");
            return;
        }
        new ChatServer(port).start();
    }
}
