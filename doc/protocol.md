# Protocol description

This client-server protocol describes the following scenarios:
- Setting up a connection between client and server.
- Broadcasting a message to all connected clients.
- Periodically sending heartbeat to connected clients.
- Disconnection from the server.
- Handling invalid messages.

In the description below, `C -> S` represents a message from the client `C` is send to server `S`. When applicable, `C` is extended with a number to indicate a specific client, e.g., `C1`, `C2`, etc. The keyword `others` is used to indicate all other clients except for the client who made the request. Messages can contain a JSON body. Text shown between `<` and `>` are placeholders.

The protocol follows the formal JSON specification, RFC 8259, available on https://www.rfc-editor.org/rfc/rfc8259.html

# 1. Establishing a connection

The client first sets up a socket connection to which the server responds with a welcome message. The client supplies a username on which the server responds with an OK if the username is accepted or an ERROR with a number in case of an error.
_Note:_ A username may only consist of characters, numbers, and underscores ('_') and has a length between 3 and 14 characters.

## 1.1 Happy flow

Client sets up the connection with server.
```
S -> C: READY {"version": "<server version number>"}
```
- `<server version number>`: the semantic version number of the server.

After a while when the client logs the user in:
```
C -> S: ENTER {"username":"<username>"}
S -> C: ENTER_RESP {"status":"OK"}
```

- `<username>`: the username of the user that needs to be logged in.
      To other clients (Only applicable when working on Level 2):
```
S -> others: JOINED {"username":"<username>"}
```

## 1.2 Unhappy flow
```
S -> C: ENTER_RESP {"status":"ERROR", "code":<error code>}
```      
Possible `<error code>`:

| Error code | Description                              |
|------------|------------------------------------------|
| 5000       | User with this name already exists       |
| 5001       | Username has an invalid format or length |      
| 5002       | Already logged in                        |

# 2. Broadcast message

Sends a message from a client to all other clients. The sending client does not receive the message itself but gets a confirmation that the message has been sent.

## 2.1 Happy flow

```
C -> S: BROADCAST_REQ {"message":"<message>"}
S -> C: BROADCAST_RESP {"status":"OK"}
```
- `<message>`: the message that must be sent.

Other clients receive the message as follows:
```
S -> others: BROADCAST {"username":"<username>","message":"<message>"}   
```   
- `<username>`: the username of the user that is sending the message.

## 2.2 Unhappy flow

```
S -> C: BROADCAST_RESP {"status": "ERROR", "code": <error code>}
```
Possible `<error code>`:

| Error code | Description            |
|------------|------------------------|
| 6000       | User is not logged in  |

# 3. Heartbeat message

Sends a ping message to the client to check whether the client is still active. The receiving client should respond with a pong message to confirm it is still active. If after 3 seconds no pong message has been received by the server, the connection to the client is closed. Before closing, the client is notified with a HANGUP message, with reason code 7000.

The server sends a ping message to a client every 10 seconds. The first ping message is send to the client 10 seconds after the client is logged in.

When the server receives a PONG message while it is not expecting one, a PONG_ERROR message will be returned.

## 3.1 Happy flow

```
S -> C: PING
C -> S: PONG
```     

## 3.2 Unhappy flow

```
S -> C: HANGUP {"reason": <reason code>}
[Server disconnects the client]
```      
Possible `<reason code>`:

| Reason code | Description      |
|-------------|------------------|
| 7000        | No pong received |    

```
S -> C: PONG_ERROR {"code": <error code>}
```
Possible `<error code>`:

| Error code | Description         |
|------------|---------------------|
| 8000       | Pong without ping   |    

# 4. Termination of the connection

When the connection needs to be terminated, the client sends a bye message. This will be answered (with a BYE_RESP message) after which the server will close the socket connection.

## 4.1 Happy flow
```
C -> S: BYE
S -> C: BYE_RESP {"status":"OK"}
[Server closes the socket connection]
```

Other, still connected clients, clients receive:
```
S -> others: LEFT {"username":"<username>"}
```

## 4.2 Unhappy flow

- None

# 5. Invalid message header

If the client sends an invalid message header (not defined above), the server replies with an unknown command message. The client remains connected.

Example:
```
C -> S: MSG This is an invalid message
S -> C: UNKNOWN_COMMAND
```

# 6. Invalid message body

If the client sends a valid message, but the body is not valid JSON, the server replies with a pars error message. The client remains connected.

Example:
```
C -> S: BROADCAST_REQ {"aaaa}
S -> C: PARSE_ERROR
```

# 7. Send Private Message

Send a message from a client to another specific client. The sending client does not receive the message itself, but get a confirmation that the message was sent. 

## 7.1 Happy flow

```
C -> S: PRIVATE_REQ {"username":<username>, "message":<message>}
S -> C: PRIVATE_RESP {"status":"OK"}
```

- `<username>`: The username of the person to whom the private message is sent
- `<message>`: The message that the user wants to send privately

The recipient should receive the message as following:

```
S -> C: PRIVATE {"username":<username>, "message":<message>}
```

- `<username>`: The user sending the message 
- `<message>`: The message sent by the user

## 7.2 Unhappy flow

```
S -> C: PRIVATE_RESP {"status":"ERROR", "code":<error code>}
```

Possible `<error code`:

| Error code | Description              |
|------------|--------------------------|
| 6000       | User is not logged in    | 
| 6001       | Requested user not found |

# 8. Play Rock Paper Scissors

Play a game of Rock Paper Scissors with another client. The game is played between two clients without other clients being involved in the game communications. The clients send commands while the game logic is handled by the server.

Terminology:
- C1: Client #1
- C2: Client #2

## 8.1 Game start

### 8.1.1 Happy flow


```
C1 -> S GAME_REQ {"username":<client2_username>} 
S -> C1 GAME_RES {"status":"OK"}
```

- `<client2_username>`: Username of the client #2

```
S -> C2 GAME {"username":<client1_username>}
```

- `<client1_username>>`: Username of the client #1


### 8.1.2 Unhappy flow

```
C1 -> S GAME_REQ {"username":<client2_username>} 
S -> C1 GAME_RES {"status":"ERROR", "code":<error_code>}
```

- `<client2_username>`: Username of the client #2

Possible `<error_code>`:

| Code  | Description                                     |
|-------|-------------------------------------------------| 
| 6000  | User is not logged in                           |
| 6001  | Requested user not found                        |  
| 9004  | Current client is in game                       |
| 9005  | Requested client is already busy in with a game |
| 9008  | Cannot play the game with yourself              |

## 8.2 Game Play

### 8.2.1 Happy Flow

```
both clients -> S: GAME_MOVE {"move":<move>}
```
Possible `<move>`: 

| Move     | Description             |
|----------|-------------------------| 
| ROCK     | The user plays rock     |
| PAPER    | The user plays paper    |
| SCISSORS | The user plays scissors |

### 8.2.2 Unhappy flow

```
C -> S: GAME_MOVE {"move":<move>}
S -> C: GAME_MOVE_RES {"status":"ERROR", "code":<error code>}
```

Possible `<move>`:

| Move     | Description             |
|----------|-------------------------| 
| ROCK     | The user plays rock     |
| PAPER    | The user plays paper    |
| SCISSORS | The user plays scissors |

Possible `<error code>`:

| Code  | Description                    |
|-------|--------------------------------|
| 6000  | User is not logged in          |
| 6001  | Requested user not found       |  
| 9006  | Client is not in any game      |
| 9007  | Client has already made a move |
| 9008  | Provided move does not exist   |

## 8.3 Game End

### 8.3.1 Happy Flow

```
S -> both clients: GAME_RESULT {"move":<move>, "username":<username>"
```

- `<username>`: Username of the winner

Possible `<move>`:

| Move     | Description             |
|----------|-------------------------| 
| ROCK     | The user plays rock     |
| PAPER    | The user plays paper    |
| SCISSORS | The user plays scissors |

#### The game is a tie

```
S -> both clients: GAME_RESULT {"move":<move>}
```
Possible `<move>`:

| Move     | Description             |
|----------|-------------------------| 
| ROCK     | The user plays rock     |
| PAPER    | The user plays paper    |
| SCISSORS | The user plays scissors |

#### Game end after results

At this point the game end and the room is closed automatically on the server.

### 8.3.2 Unhappy flow

```
S -> both clients: GAME_RESULT_RES {"status":"ERROR", "code":<error code>}
```
Possible `<error code>`:

| Code | Description |
|------|-------------|
| 9001 | Timeout     |


# 9. List users

## 9.1 Happy flow

```
C -> S LIST_REQ
S -> C LIST {"usernames": [<username1>, ..., <usernameN>]}
```
- `<username1>`: First username on the list
- `<usernameN>`: Last username on the list

## 9.2 Unhappy flow

```
C -> S LIST_REQ 
S -> C LIST_RESP {"status":"ERROR", "code":<error code>}
```

| Code | Description            |
|------|------------------------|
| 6000 | User is not logged in  |

# 10. File transfer

## 10.1 Initialization

This step shows how two clients agree to do the file transfer.

## 10.1.1 Happy flow
```
C1 -> S: FILE_REQ {"username":"<recipient>", "filename":"<file>", "size":<size>, "checksum":<checksum>,"uuid":<uuid>}
S -> C2: FILE_REQ {"username":<sender>, "filename":<file>, "size":<size>, "checksum":<checksum>,"uuid":<uuid>}
C2 -> S: FILE_RES {"status":"OK"}
S -> C1: FILE_RES {"status":"OK"}
```

- `<reciepient>`: Username of C2 who is the recipient of the request
- `<sender>`: Username of C1 who is the sender of the request
- `<filename>`: Name of the file that the users want to transfer
- `<size>`: Size of the file in question
- `<checksum>`: Checksum of the file that will be used to validate file transfer
- `<uuid>`: UUID for the file transfer

## 10.1.2 Sad flow 
```
C1 -> S: FILE_REQ {"username":"<recipient>", "filename":"<file>", "size":<size>, "checksum":<checksum>,"uuid":<uuid>}
S -> C2: FILE_REQ {"username":<sender>, "filename":<file>, "size":<size>, "checksum":<checksum>,"uuid":<uuid>}
C2 -> S: FILE_RES {"status":"ERROR", "code":<error code>, "username"}
S -> C1: FILE_RES {"status":"ERROR", "code":<error code>}
```
- `<reciepient>`: Username of C2 who is the recipient of the request
- `<sender>`: Username of C1 who is the sender of the request
- `<filename>`: Name of the file that the users want to transfer
- `<size>`: Size of the file in question
- `<checksum>`: Checksum of the file that will be used to validate file transfer
- `<uuid>`: UUID for the file transfer

Possible `<error code>`:

| Error code | Description                        |
|------------|------------------------------------|
| 6000       | User is not logged in              | 
| 6001       | Requested user not found           | 
| 10000      | File transfer request was rejected |

## 10.2 Transfer

The process of transferring the file. From this point on, the clients connect to a completely different server.

### 10.2.1 Happy flow

37 bytes (UUID 36 bytes + s/r byte) of header data is sent first. That that is used to match the sender and the receiver.

Once both connect to the server. The file transfer of the bytes begins. Later those bytes are put back into a file again.

```
CR -> S: <uuid><type>
CS -> S: <uuid><type>
CS -> S: <bytestream>
S -> CR: <bytestream>
```
- `<uuid>`: UUID used to match the sender and the recipient in raw bytes
- `<type>`: A single character byte
- `<bytestream>`: Stream of byte that contain the file

### 10.2.2 Sad flow

Sad flow assumes that a timeout takes place on the connection. Any other exceptions are IO exceptions which are by default handled by Java exceptions.

This is made to avoid a situation where the client is locked from any other file transfer
```
CR -> S: <uuid><type>
(30 seconds pass)
(File transfer server kills connection)
```
- `<uuid>`: UUID used to match the sender and the recipient in raw bytes
- `<type>`: A single character byte
- `<bytestream>`: Stream of byte that contain the file


