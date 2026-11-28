import java.io.*;
import java.net.*;
import java.nio.*;
import java.nio.channels.*;
import java.util.*;

// Member 1: ServerSocketChannel and incoming connections.
final class ConnectionAcceptor implements AutoCloseable {
    final ServerSocketChannel listener;
    ConnectionAcceptor(Selector selector, int port) throws IOException {
        listener = ServerSocketChannel.open();
        listener.configureBlocking(false);
        listener.bind(new InetSocketAddress(port));
        listener.register(selector, SelectionKey.OP_ACCEPT);
    }
    void accept(Selector selector) throws IOException {
        SocketChannel channel;
        while ((channel = listener.accept()) != null) {
            channel.configureBlocking(false);
            Session session = new Session(channel);
            session.key = channel.register(selector, SelectionKey.OP_READ, session);
            System.out.println("Accepted " + channel.getRemoteAddress());
        }
    }
    public void close() throws IOException { listener.close(); }
}
final class Session {
    final SocketChannel channel;
    final ByteBuffer input = ByteBuffer.allocate(Protocol.MAX);
    final Deque<ByteBuffer> output = new ArrayDeque<>();
    SelectionKey key;
    GameState.Player player;
    Session(SocketChannel channel) { this.channel = channel; }
    void send(String message) {
        if (!key.isValid()) return;
        if (output.size() >= 128) { key.cancel(); try { channel.close(); } catch (IOException ignored) {} return; }
        output.add(Protocol.encode(message));
        key.interestOps(key.interestOps() | SelectionKey.OP_WRITE);
    }
    void write() throws IOException {
        while (!output.isEmpty()) {
            ByteBuffer next = output.peek();
            channel.write(next);
            if (next.hasRemaining()) return;
            output.remove();
        }
        key.interestOps(key.interestOps() & ~SelectionKey.OP_WRITE);
    }
}
