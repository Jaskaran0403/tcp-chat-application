package com.jassi.tcpchat.server;

import com.jassi.tcpchat.config.ChatConfig;
import com.jassi.tcpchat.model.ChatMessage;
import com.jassi.tcpchat.model.ChatMessage.MessageType;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/**
 * Handles one connected client on its own thread.
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ChatServer server;

    private ObjectInputStream input;
    private ObjectOutputStream output;

    private volatile String username;

    public ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
    }

    public String getUsername() {
        return username;
    }

    @Override
    public void run() {
        try {
            createStreams();
            if (!login()) {
                return;
            }
            server.onClientJoined(this);
            while (true) {
                Object received = input.readObject();
                if (received instanceof ChatMessage) {
                    if (!handleMessage((ChatMessage) received)) {
                        break;
                    }
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            if (username != null) {
                server.log(username + " disconnected unexpectedly: " + e.getMessage());
            }
        } finally {
            server.onClientDisconnected(this);
            closeConnection();
        }
    }

    /**
     * Performs the username handshake.
     */
    private boolean login() {
        try {
            send(ChatConfig.LOGIN_REQUEST);
            while (true) {
                Object received = input.readObject();
                if (!(received instanceof String)) {
                    return false;
                }
                String candidate = ((String) received).trim();
                String validationError = server.validateUsername(candidate);
                if (validationError == null) {
                    username = candidate;
                    if (server.registerUsername(this, candidate)) {
                        send(ChatConfig.LOGIN_ACCEPTED);
                        return true;
                    }
                    validationError = ChatConfig.USERNAME_IN_USE;
                }
                send(ChatConfig.LOGIN_REJECTED + ":" + validationError);
            }
        } catch (IOException | ClassNotFoundException e) {
            return false;
        }
    }

    private boolean handleMessage(ChatMessage message) {
        switch (message.getType()) {
            case MESSAGE:
                handleTextMessage(message.getMessage());
                return true;
            case WHOISIN:
                send(server.onlineUsers());
                return true;
            case LOGOUT:
                server.log(username + " sent LOGOUT.");
                return false;
            default:
                return true;
        }
    }


    private void handleTextMessage(String text) {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return;
        }
        int space = trimmed.indexOf(' ');
        if (trimmed.startsWith("@") && space > 1 && !trimmed.substring(space + 1).trim().isEmpty()) {
            String recipient = trimmed.substring(1, space);
            String content = trimmed.substring(space + 1).trim();
            if (!server.sendPrivateMessage(username, recipient, content)) {
                send("User '" + recipient + "' is not online.");
            }
        } else {
            server.broadcastMessage(username, trimmed);
        }
    }

    private void createStreams() throws IOException {
        output = new ObjectOutputStream(socket.getOutputStream());
        input = new ObjectInputStream(socket.getInputStream());
    }


    public boolean send(String message) {
        try {
            output.writeObject(message);
            output.flush();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Closes the streams and the socket. */
    public void closeConnection() {
        try {
            if (output != null) {
                output.close();
            }
        } catch (IOException e) {
        }
        try {
            if (input != null) {
                input.close();
            }
        } catch (IOException e) {
        }
        try {
            socket.close();
        } catch (IOException e) {
        }
    }
}
