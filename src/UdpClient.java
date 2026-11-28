import java.io.*;
import java.net.*;
import java.nio.*;
import java.nio.channels.*;
import java.util.function.Consumer;

final class UdpClient implements AutoCloseable {
    final DatagramChannel channel;
    UdpClient(String host)throws IOException {
        channel=DatagramChannel.open();channel.bind(new InetSocketAddress(0));channel.connect(new InetSocketAddress(host,5001));
    }
    void start(String token,Consumer<String> receive) {
        Thread reader=new Thread(()->{ByteBuffer b=ByteBuffer.allocate(Protocol.MAX);try{while(channel.isOpen()){b.clear();channel.read(b);receive.accept(Protocol.datagram(b));}}catch(IOException ignored){}},"udp-client-reader");reader.setDaemon(true);reader.start();
        Thread hello=new Thread(()->{try{while(channel.isOpen()){channel.write(Protocol.encode("HELLO|"+token));Thread.sleep(1000);}}catch(IOException|InterruptedException ignored){}},"udp-registration");hello.setDaemon(true);hello.start();
    }
    public void close()throws IOException{channel.close();}
}
