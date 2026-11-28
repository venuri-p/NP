import java.io.*;
import java.nio.channels.*;
import java.util.*;

// Member 3: Selector event loop, non-blocking I/O and game-state ownership.
public final class GameServer {
    final GameState game=new GameState();
    final Set<Session> sessions=new HashSet<>();
    UdpSync udp;
    public static void main(String[] args)throws IOException {new GameServer().run();}
    void run()throws IOException {
        try(Selector selector=Selector.open();ConnectionAcceptor acceptor=new ConnectionAcceptor(selector,5000);UdpSync sync=new UdpSync(selector,5001)) {
            udp=sync;long last=0;
            System.out.println("Treasure Hunt server: TCP 5000, UDP 5001");
            while(true) {
                selector.select(50);
                Iterator<SelectionKey> it=selector.selectedKeys().iterator();
                while(it.hasNext()) {
                    SelectionKey key=it.next();it.remove();if(!key.isValid())continue;
                    if(key.isAcceptable()){acceptor.accept(selector);continue;}
                    if(key.attachment()==udp){udp.receive(game);continue;}
                    Session s=(Session)key.attachment();sessions.add(s);
                    try {
                        if(key.isReadable()) {
                            int n=s.channel.read(s.input);
                            if(n<0){disconnect(s);continue;}
                            if(n>0)for(String msg:Protocol.decode(s.input)) {command(s,msg);if(!key.isValid())break;}
                        }
                        if(key.isValid()&&key.isWritable())s.write();
                    }catch(IOException|RuntimeException ex){disconnect(s);}
                }
                for(Session s:new ArrayList<>(sessions))if(!s.key.isValid())disconnect(s);
                boolean ended=game.tick();long now=System.nanoTime();
                if(ended){String state=game.snapshot();broadcast(state);udp.broadcast(state);}
                if(now-last>=100_000_000L){udp.broadcast(game.snapshot());last=now;}
            }
        }
    }
    void command(Session s,String msg) {
        String[] p=msg.split("\\|",-1);
        if(p.length==2&&p[0].equals("JOIN")&&s.player==null) {
            if(!p[1].matches("[A-Za-z0-9_]{1,16}")){s.send("ERROR|Use 1-16 letters, digits or underscores");return;}
            s.player=game.join(p[1]);
            if(s.player==null){s.send("ERROR|Game full, already started, or name taken");return;}
            s.send("WELCOME|"+s.player.id+"|"+s.player.token);broadcast(game.snapshot());
        }else if(s.player!=null) {
            if(p.length==1&&p[0].equals("START")) {
                if(game.start(s.player))broadcast(game.snapshot());else s.send("ERROR|Only first player can start with at least two players");
            }else if(p.length==2&&p[0].equals("MOVE"))game.move(s.player,p[1]);
            else if(p.length==1&&p[0].equals("QUIT"))disconnect(s);
        }
    }
    void broadcast(String msg){for(Session s:sessions)if(s.player!=null)s.send(msg);}
    void disconnect(Session s){sessions.remove(s);if(s.player!=null){udp.remove(s.player.id);game.leave(s.player);s.player=null;broadcast(game.snapshot());}s.key.cancel();try{s.channel.close();}catch(IOException ignored){}}
}
