# TCP Chat Application

A multithreaded TCP client-server chat application written in plain Java.
No external frameworks, no databases and no external tunnel services:
the server and the clients talk to each other over a local TCP socket
(localhost:1500 by default).

## Overview

This is a multithreaded TCP client-server chat application developed in
Java. The server accepts multiple concurrent clients and manages message
broadcasting, private messaging, online users and graceful
disconnections. Each connected client runs on its own server thread, so
one slow or crashing client can never take the whole chat down. The
client is available both as a console program and as a Swing GUI.

## Features

- TCP socket communication
- Client-server architecture
- Multithreaded server
- Multiple simultaneous clients
- Broadcast messaging
- Private messaging (`@username message`)
- Online users (`WHOISIN`)
- Username validation (empty / too long / invalid / duplicate)
- Join/leave notifications
- Message timestamps
- Swing GUI
- Connection status
- Graceful logout (`LOGOUT`)
- Error handling

## Architecture

```
ChatClient
   |
   v
TCP Socket
   |
   v
ChatServer
   |
   +--> ClientHandler Thread ---> Client A
   |
   +--> ClientHandler Thread ---> Client B
   |
   +--> ClientHandler Thread ---> Client C
```

- `ChatServer` opens a `ServerSocket`, accepts incoming connections and
  creates one `ClientHandler` thread per client.
- `ClientHandler` performs the login handshake (username validation) and
  then reads `ChatMessage` objects from its own client. It routes them
  through `ChatServer`: broadcasts, private messages, `WHOISIN` and
  `LOGOUT`. All its I/O is contained locally, so one broken client only
  removes itself.
- Connected users live in a thread-safe
  `ConcurrentHashMap<String, ClientHandler>` keyed by username. The map
  is the single source of truth for "who is online": duplicate usernames
  are rejected with an atomic `putIfAbsent`, and disconnection removes a
  username exactly once with a conditional `remove(key, value)`.
- The client (`ChatClient` + `ChatClientGUI`) does all network work on a
  background thread and hands formatted messages to the UI, which is
  updated on the Swing Event Dispatch Thread via
  `SwingUtilities.invokeLater`.

## Technologies

- Java (requires Java 11 or newer)
- TCP/IP
- Socket programming (`Socket`, `ServerSocket`)
- Multithreading (`Thread`, `Runnable`)
- Thread-safe collections (`ConcurrentHashMap`)
- Java Swing (GUI client)
- Java Object streams (`ObjectInputStream`, `ObjectOutputStream`)

## How to Run

The application is compiled and run with plain `javac`/`java` — there is
no Maven and no build step required. Thanks to Java's single-file source
launch mode you can run it directly from the source tree.

### 1. Start the server

```
java src/main/java/com/jassi/tcpchat/server/ChatServer.java 1500
```

The port is optional and defaults to `1500`:

```
java src/main/java/com/jassi/tcpchat/server/ChatServer.java
```

### 2. Start console clients

```
java src/main/java/com/jassi/tcpchat/client/ChatClient.java localhost 1500 Jaskaran
```

Second client:

```
java src/main/java/com/jassi/tcpchat/client/ChatClient.java localhost 1500 Rahul
```

Arguments are `host port username`; every argument is optional and falls
back to a sensible default (`localhost`, `1500`, prompted username).

### 3. Start the GUI client

```
java src/main/java/com/jassi/tcpchat/client/ChatClientGUI.java localhost 1500 Jaskaran
```

If you prefer to compile to class files first, `-sourcepath` resolves
the dependencies automatically:

```
javac -encoding UTF-8 -d out -sourcepath src/main/java \
    src/main/java/com/jassi/tcpchat/server/ChatServer.java \
    src/main/java/com/jassi/tcpchat/client/ChatClient.java \
    src/main/java/com/jassi/tcpchat/client/ChatClientGUI.java
java -cp out com.jassi.tcpchat.server.ChatServer 1500
java -cp out com.jassi.tcpchat.client.ChatClient localhost 1500 Jaskaran
java -cp out com.jassi.tcpchat.client.ChatClientGUI localhost 1500 Jaskaran
```

### How to test

With the server running and two clients logged in (Jaskaran and Rahul):

1. **Broadcast** — Jaskaran types:
   `Hello everyone`
   Everyone connected, including Jaskaran, receives
   `[12:35:42] Jaskaran: Hello everyone`.

2. **Private message** — Jaskaran types:
   `@Rahul This is just for you`
   Only Rahul receives
   `[12:36:02] Jaskaran -> Rahul: This is just for you`. If Rahul is not
   online, Jaskaran gets `User 'Rahul' is not online.`

3. **Online users** — any client types:
   `WHOISIN`
   The client receives the list of connected users.

4. **Logout** — any client types:
   `LOGOUT`
   The client disconnects and everyone else receives
   `*** Jaskaran left the chat ***`.

5. **Duplicate username** — a third client tries to log in as `Rahul`
   while Rahul is online. The login is rejected with
   `Username already in use. Please choose another username.` and the
   client is asked to pick a different name.

## Screenshots

### Multi-Client Chat And Private Messaging
   <img width="1918" height="1015" alt="Screenshot 2026-08-09 010508" src="https://github.com/user-attachments/assets/e116a726-77d6-4ae8-a456-f7ecf8288162" />


## Concepts Demonstrated

- TCP
- `Socket` / `ServerSocket`
- Client-server architecture
- Multithreading (one thread per client)
- Thread safety (`ConcurrentHashMap`, atomic `putIfAbsent` / conditional
  `remove`)
- I/O streams and Java Object streams
- Concurrent client handling
- Swing Event Dispatch Thread and non-blocking networking

## Project Structure

```
src/main/java/com/jassi/tcpchat/
├── config/
│   └── ChatConfig.java          # central host/port/protocol constants
├── model/
│   └── ChatMessage.java         # client->server message + MessageType enum
├── server/
│   ├── ChatServer.java          # ServerSocket, accept loop, routing
│   └── ClientHandler.java       # one thread per connected client
└── client/
    ├── ChatClient.java          # network client + console entry point
    ├── ChatClientGUI.java       # Swing GUI client
    └── ChatListener.java        # UI callback interface
```

## Future Enhancements

Features that are not implemented yet:

- Persistent message history
- User authentication
- File sharing
- Database-backed chat history
- Encryption
- Cloud deployment
