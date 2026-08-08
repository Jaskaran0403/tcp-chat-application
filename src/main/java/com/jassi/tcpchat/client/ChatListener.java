package com.jassi.tcpchat.client;

public interface ChatListener {

    void onServerMessage(String message);

    void onConnectionClosed(String reason);
}
