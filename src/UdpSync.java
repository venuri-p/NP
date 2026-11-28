import java.io.*;
import java.net.*;
import java.nio.*;
import java.nio.channels.*;
import java.util.*;

// Member 4: DatagramChannel and periodic UDP snapshots.
final class UdpSync implements AutoCloseable {
    final DatagramChannel channel;
    final Map<Integer,SocketAddress> endpoints=new HashMap<>();
    final ByteBuffer input=ByteBuffer.allocate(Protocol.MAX);
    UdpSync(Selector selector,int port) throws IOException {
        channel=DatagramChannel.open();channel.configureBlocking(false);
        channel.bind(new InetSocketAddress(port));channel.register(selector,SelectionKey.OP_READ,this);
    }
    void receive(GameState game) throws IOException {
        for(int i=0;i<64;i++) {
            input.clear();SocketAddress address=channel.receive(input);if(address==null)return;
            String[] parts=Protocol.datagram(input).split("\\|",-1);
            if(parts.length==2 && parts[0].equals("HELLO"))
                game.players.values().stream().filter(p->p.token.equals(parts[1])).findFirst().ifPresent(p->endpoints.put(p.id,address));
        }
    }
    void broadcast(String state) {
        for(SocketAddress address:endpoints.values()) {
            try {channel.send(Protocol.encode(state),address);}catch(IOException e){System.err.println("UDP send: "+e.getMessage());}
        }
    }
    void remove(int id){endpoints.remove(id);}
    public void close() throws IOException{channel.close();}
}
