# Treasure Hunt — Java NIO group assignment

Requires JDK 17 or newer (compiled/tested with JDK 21). No external dependencies. Swing desktop UI.

## Run in IntelliJ IDEA
1. Extract the ZIP. Open the TreasureHunt directory in IntelliJ IDEA.
2. Set Project SDK to JDK 17+ in File > Project Structure > Project. Mark `src` as Sources Root (right-click > Mark Directory as > Sources Root) if necessary. If IntelliJ has no module, create a Java module using existing sources.
3. Open `src/GameServer.java` and run its main method.
4. Open `src/GameClient.java` and run its main method. Enter localhost and a username.
5. Enable Allow multiple instances for GameClient in Run > Edit Configurations (Modify options), then run again with a different username. Alternatively start each client in a separate terminal using the commands below.
6. The first player can start once at least two players have joined. Up to five players. Arrow keys/WASD to move. Gold squares are visible treasures worth 10 points. The match lasts 90 seconds or until all treasures are collected. Restart server for another match.

## Command line (from project directory)
```
javac -d out src/*.java
java -cp out GameServer
```
In each separate terminal:
```
java -cp out GameClient
```
On Windows PowerShell, if javac does not expand the wildcard, use `javac -d out (Get-ChildItem src/*.java | ForEach-Object { $_.FullName })`.

## LAN demonstration
Use one laptop as server, connect all laptops to same trusted Wi-Fi, and enter the server's LAN IPv4 address (Windows: ipconfig) in each client. Allow inbound TCP 5000 and UDP 5001 on the server's private-network firewall. No internet or database is required. Some campus Wi-Fi blocks peer-to-peer traffic; use a trusted hotspot if necessary. Do not expose this classroom prototype to the internet.

## Individual ownership
1. ConnectionAcceptor.java: ServerSocketChannel, bind, accept, OP_ACCEPT and per-client Session output queues.
2. TcpClient.java: SocketChannel, reliable TCP commands, reading/writing and client reader thread.
3. GameServer.java: Selector event loop, SelectionKey, OP_READ/OP_WRITE, non-blocking I/O and disconnection.
4. UdpSync.java and UdpClient.java: DatagramChannel, registration with token, periodic snapshots, UDP receiving.
5. Protocol.java: ByteBuffer, UTF-8 encoding, flip/compact and TCP message framing; demonstrate partial and combined messages.
Shared: GameState.java (rules), GameClient.java (Swing UI). Each member should implement/adapt and be able to explain their own networking module.

## Protocol
TCP newline-delimited UTF-8: JOIN|name, START, MOVE|U (or D/L/R), QUIT. Server: WELCOME|id|token, ERROR|message, STATE|sequence|phase|seconds|players|walls|treasures. Players: id,name,x,y,score separated by semicolons. Cells: x,y separated by semicolons. UDP: HELLO|token registration repeated every second; STATE snapshots every 100 ms. Clients discard stale snapshots using sequence numbers. TCP delivers join/start/end and disconnect state reliably. Game server owns scores and positions. Clients do not choose their scores.

## Scope and limitations
One lobby and match per server run, 2–5 players, visible treasures, no chat, traps, persistent scores, encryption, or reconnect support. Live rendering requires working UDP. Server uses a single selector thread, clients use blocking channels on background reader/sender threads. The client connection dialog briefly waits for TCP connection (up to 3 s). Classroom prototype, not production-ready. GUI has not been manually tested in a graphical desktop environment.

## Verification
Compiled all Java sources with JDK 21. Automated local socket test verified two joins, fragmented TCP JOIN, UDP registration/snapshot delivery, start broadcast, movement and scoring, and disconnect notification. Test the Swing UI and five-player LAN setup before submitting.
