# ChatApp

ChatApp is a small desktop chat application written in Java. It uses a client-server architecture to allow several users to connect to the same server and exchange messages in real time.

The project is focused on understanding how network communication works in Java, especially TCP sockets, threads and the connection between a graphical interface and a server. The application is intentionally kept simple, without external frameworks.

This version is a reconstruction of an earlier project whose available archive no longer contained source files.

## Features

- Connect several clients to a central chat server.
- Choose a username before joining the chat.
- Send and receive messages through a Java Swing interface.
- Display notifications when users join or leave.
- Reject invalid usernames and usernames already in use (including different capitalization).
- Limit messages to 500 characters and concurrent connections to 32.
- Handle disconnections and display connection errors.

## Technologies used

| Technology | Role |
| --- | --- |
| Java 11+ | Application logic |
| Java Swing | Desktop graphical interface |
| TCP sockets | Communication between the clients and the server |
| Java threads and synchronization | Managing simultaneous connections and shared data |
| Python 3 (`unittest`) | Automated server integration tests |

The application uses the Java standard library, so there are no external Java dependencies. Python is only needed to run the tests.

## How it works

The server listens for incoming TCP connections on `127.0.0.1:5000` by default. Each connection is handled in a separate thread, which allows several users to participate in the chat at the same time.

```mermaid
flowchart LR
    A[Client 1] <-->|TCP| S[ChatServer]
    B[Client 2] <-->|TCP| S
    C[Client 3] <-->|TCP| S
```

When a client connects, it sends its username to the server. The server checks whether the username is valid and available. Once accepted, the client can send messages. The server adds the sender's username and broadcasts each message to all registered clients, including the sender.

The graphical interface uses background tasks for network operations so that waiting for messages does not block the Swing interface. Shared server operations are synchronized to avoid concurrent changes to the list of connected users.

## Project structure

```text
ChatApp/
├── src/
│   ├── ChatServer.java
│   ├── ClientHandler.java
│   └── ChatClient.java
├── tests/
│   └── test_chat.py
├── screenshots/
├── .gitignore
└── README.md
```

- `ChatServer.java`: accepts connections, manages registered users and broadcasts messages.
- `ClientHandler.java`: handles an individual connection, validates input and removes disconnected users.
- `ChatClient.java`: creates the Swing interface and manages communication with the server.
- `test_chat.py`: checks server behavior using local TCP connections.

The `bin/` directory is created during compilation and is excluded from Git along with compiled `.class` files.

## Getting started

### Requirements

- JDK 11 or later
- A graphical desktop environment
- Python 3 (optional, for tests)

Open a terminal in the project directory and check that Java is installed:

```bash
java -version
javac -version
```

### 1. Compile the application

```bash
mkdir bin
javac -encoding UTF-8 --release 11 -d bin src/*.java
```

Skip `mkdir bin` if the directory already exists.

### 2. Start the server

```bash
java -cp bin ChatServer
```

The terminal should display:

```text
Chat server listening on 127.0.0.1:5000
```

Keep this terminal open while using the chat.

### 3. Start a client

Open another terminal in the same project directory:

```bash
java -cp bin ChatClient
```

Choose a username containing 1 to 20 letters (A–Z), numbers or underscores. Once connected, type a message and press Enter or click **Send**.

### 4. Connect more users

Open another terminal and run the same client command. Choose a different username and exchange messages between the two windows. Close a client window to disconnect. To reconnect, launch the client again.

## Screenshots

These screenshots were taken while running the application locally on Windows.

### Server running

The server has been compiled and started on the local address `127.0.0.1`, using port `5000`.

![Java server running in a terminal](screenshots/01-server-running.png)

### Username selection

Before connecting, each user chooses a username through a Swing dialog.

![Username selection dialog](screenshots/02-username-selection.png)

### Connected client

After a successful connection, the chat window displays the server address and a join notification.

![Connected client window](screenshots/03-client-connected.png)

### Chat between two users

Two clients, `maellemd` and `Alice`, are connected to the same server. Alice's message appears in both windows, showing how the server broadcasts messages. Messages sent before Alice joined are not replayed because there is no stored chat history.

![Two connected chat clients exchanging messages](screenshots/04-multi-client-chat.png)

### Duplicate username

Trying to connect with a username that is already being used results in an error. The client is disconnected and the Send button is disabled.

![Duplicate username rejected by the server](screenshots/05-duplicate-username.png)

## Testing

The server is tested with Python's built-in `unittest` module. The tests launch their own Java server on a temporary local port and use TCP sockets to simulate clients.

Compile the Java code first, then run:

```bash
python -m unittest discover -s tests -v
```

On Windows, `py -m unittest discover -s tests -v` is also an option if the Python launcher is installed. On Linux or macOS, use `python3` if necessary.

| Test | Result |
| --- | --- |
| Unexpected client disconnection | Passed |
| Duplicate username rejection | Passed |
| Invalid username rejection | Passed |
| Message broadcasting, UTF-8 text and departure notifications | Passed |
| Oversized message handling | Passed |

All five integration tests passed on my Windows computer. I also manually checked the graphical interface, client connections, message broadcasting and duplicate username rejection. The automated tests cover the server rather than the Swing interface itself.

![Five automated integration tests passing](screenshots/06-automated-tests.png)

## Learning objectives

The main learning objectives of this project are:

- The difference between a client and a server, and how TCP sockets connect them.
- How threads allow multiple clients to communicate at the same time.
- Why shared data needs synchronization when several threads access it.
- How to connect a Swing interface to network operations without blocking the interface.
- Why input validation, error handling and automated tests matter even in a small application.

## Limitations 

ChatApp is an educational project designed for local use, not a secure messaging service. Messages are sent as plain text over TCP, usernames are not protected by passwords, and messages are not saved after disconnection. A slow client can also delay broadcasting because the server sends messages while holding a shared lock.

