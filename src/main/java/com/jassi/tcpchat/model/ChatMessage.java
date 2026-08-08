package com.jassi.tcpchat.model;

import java.io.Serializable;


public class ChatMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum MessageType {

        MESSAGE,
        WHOISIN,
        LOGOUT
    }

    private final MessageType type;
    private final String message;

    public ChatMessage(MessageType type, String message) {
        this.type = type;
        this.message = message;
    }

    public MessageType getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }
}
