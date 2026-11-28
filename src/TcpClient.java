import java.io.*;
import java.net.*;
import java.nio.*;
import java.nio.channels.*;
import java.util.function.Consumer;

// Member 2: SocketChannel, TCP connection, reliable commands and responses.
final class TcpClient implements AutoCloseable {
    final SocketChannel channel;
    TcpClient(String host)throws IOException {
        channel=SocketChannel.open();channel.configureBlocking(true);
        channel.socket().connect(new InetSocketAddress(host,5000),3000);
    }
    synchronized void send(String message)throws IOException {
        ByteBuffer data=Protocol.encode(message);while(data.hasRemaining())channel.write(data);
    }
    void listen(Consumer<String> receive,Runnable disconnected) {
        Thread t=new Thread(()->{ByteBuffer buffer=ByteBuffer.allocate(Protocol.MAX);try {
            while(channel.read(buffer)>=0)for(String msg:Protocol.decode(buffer))receive.accept(msg);
        }catch(IOException|RuntimeException ignored){}finally{disconnected.run();}},"tcp-client-reader");t.setDaemon(true);t.start();
    }
    public void close()throws IOException{channel.close();}
}
