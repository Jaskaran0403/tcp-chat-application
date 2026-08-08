package com.jassi.tcpchat.config;

public final class ChatConfig {


    public static final String DEFAULT_HOST = "localhost";

    /** Default port used by both the server and the client. */
    public static final int DEFAULT_PORT = 1500;

    public static final int MAX_USERNAME_LENGTH = 20;

    public static final String USERNAME_IN_USE = "Username already in use. Please choose another username.";

    // ---- Login protocol markers (sent as String objects) ----

    /** Sent by the server to ask the client for a username. */
    public static final String LOGIN_REQUEST = "LOGIN_REQUEST";

    /** Sent by the server when the username was accepted. */
    public static final String LOGIN_ACCEPTED = "LOGIN_ACCEPTED";

    /** Prefix of the rejection response; followed by ':' and the reason. */
    public static final String LOGIN_REJECTED = "LOGIN_REJECTED";

    private ChatConfig() {
        
    }
}
