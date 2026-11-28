import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;

public final class GameClient extends JFrame {
    record ViewPlayer(int id,String name,int x,int y,int score){}
    record View(long seq,String phase,int seconds,List<ViewPlayer> players,Set<GameState.Cell> walls,Set<GameState.Cell> treasures){}
    final Color[] colors={new Color(96,165,250),new Color(248,113,113),new Color(192,132,252),new Color(251,146,60),new Color(45,212,191)};
    final JLabel status=new JLabel("Connecting..."), clock=new JLabel("90 s");
    final JTextArea scores=new JTextArea(10,16);
    final JButton start=new JButton("Start game");
    final Board board=new Board();
    final TcpClient tcp;final UdpClient udp;
    final ExecutorService sender=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"client-sender");t.setDaemon(true);return t;});
    View view;int myId=-1;boolean udpStarted=false, closed=false;
    public static void main(String[] args){SwingUtilities.invokeLater(()->{
        JTextField host=new JTextField("localhost"), name=new JTextField("Player"+new Random().nextInt(1000));
        JPanel p=new JPanel(new GridLayout(0,1,4,4));p.add(new JLabel("Server IP address"));p.add(host);p.add(new JLabel("Username"));p.add(name);
        if(JOptionPane.showConfirmDialog(null,p,"Join Treasure Hunt",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION){
            try{new GameClient(host.getText().trim(),name.getText().trim()).setVisible(true);}catch(IOException e){JOptionPane.showMessageDialog(null,e.getMessage(),"Connection failed",JOptionPane.ERROR_MESSAGE);}
        }
    });}
    GameClient(String host,String name)throws IOException {
        super("Treasure Hunt | "+name);tcp=new TcpClient(host);try{udp=new UdpClient(host);}catch(IOException e){tcp.close();throw e;}
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);setLayout(new BorderLayout(10,10));
        JPanel top=new JPanel(new BorderLayout());top.setBorder(BorderFactory.createEmptyBorder(10,12,5,12));JLabel title=new JLabel("TREASURE HUNT");title.setFont(new Font("SansSerif",Font.BOLD,23));top.add(title,BorderLayout.WEST);clock.setFont(new Font("SansSerif",Font.BOLD,20));top.add(clock,BorderLayout.EAST);add(top,BorderLayout.NORTH);
        add(board,BorderLayout.CENTER);JPanel side=new JPanel(new BorderLayout(5,8));side.setBorder(BorderFactory.createEmptyBorder(8,8,8,12));side.add(new JLabel("LEADERBOARD"),BorderLayout.NORTH);scores.setEditable(false);scores.setFont(new Font("Monospaced",Font.PLAIN,13));side.add(new JScrollPane(scores),BorderLayout.CENTER);start.setFocusable(false);start.setEnabled(false);side.add(start,BorderLayout.SOUTH);add(side,BorderLayout.EAST);
        JPanel bottom=new JPanel(new GridLayout(2,1));bottom.setBorder(BorderFactory.createEmptyBorder(5,12,10,12));bottom.add(status);bottom.add(new JLabel("Arrow keys / WASD: move   |   Gold squares: treasure (+10)"));add(bottom,BorderLayout.SOUTH);
        start.addActionListener(e->send("START"));
        bind("UP","U");bind("W","U");bind("DOWN","D");bind("S","D");bind("LEFT","L");bind("A","L");bind("RIGHT","R");bind("D","R");
        addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){shutdown();dispose();}});
        pack();setLocationRelativeTo(null);tcp.listen(this::incoming,()->SwingUtilities.invokeLater(()->{if(!closed){status.setText("Disconnected from server");start.setEnabled(false);shutdown();}}));send("JOIN|"+name);
    }
    void bind(String key,String dir){getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key),key);getRootPane().getActionMap().put(key,new AbstractAction(){public void actionPerformed(ActionEvent e){if(view!=null&&view.phase.equals("PLAY"))send("MOVE|"+dir);}});}
    void send(String msg){if(closed)return;sender.execute(()->{try{tcp.send(msg);}catch(IOException e){SwingUtilities.invokeLater(()->status.setText("Send failed"));}});}
    void incoming(String msg){SwingUtilities.invokeLater(()->{if(closed)return;try{
        String[] p=msg.split("\\|",-1);
        switch(p[0]){
            case "WELCOME"->{myId=Integer.parseInt(p[1]);if(!udpStarted){udpStarted=true;udp.start(p[2],this::incoming);}}
            case "ERROR"->status.setText(p[1]);
            case "STATE"->{long seq=Long.parseLong(p[1]);if(view!=null&&seq<=view.seq)return;List<ViewPlayer> players=new ArrayList<>();if(!p[4].isEmpty())for(String item:p[4].split(";")){String[] a=item.split(",");players.add(new ViewPlayer(Integer.parseInt(a[0]),a[1],Integer.parseInt(a[2]),Integer.parseInt(a[3]),Integer.parseInt(a[4])));}
                view=new View(seq,p[2],Integer.parseInt(p[3]),players,cells(p[5]),cells(p[6]));refresh();}
        }
    }catch(RuntimeException ignored){}});}
    Set<GameState.Cell> cells(String text){Set<GameState.Cell> result=new HashSet<>();if(!text.isEmpty())for(String item:text.split(";")){String[] a=item.split(",");result.add(new GameState.Cell(Integer.parseInt(a[0]),Integer.parseInt(a[1])));}return result;}
    void refresh(){clock.setText(view.seconds+" s");List<ViewPlayer> sorted=new ArrayList<>(view.players);sorted.sort(Comparator.comparingInt(ViewPlayer::score).reversed());StringBuilder b=new StringBuilder();for(ViewPlayer p:sorted)b.append(p.name).append(p.id==myId?" (you)":"").append("\n  ").append(p.score).append(" pts\n\n");scores.setText(b.toString());boolean host=!view.players.isEmpty()&&view.players.get(0).id==myId;start.setEnabled(host&&view.phase.equals("WAIT")&&view.players.size()>=2);
        switch(view.phase){case "WAIT"->status.setText("Waiting lobby: "+view.players.size()+"/5 players. First player starts.");case "PLAY"->status.setText("Collect as many treasures as possible!");case "END"->{StringJoiner winners=new StringJoiner(", ");if(!sorted.isEmpty())for(ViewPlayer p:sorted)if(p.score==sorted.get(0).score)winners.add(p.name);status.setText("Game over! Winner(s): "+winners);}}board.repaint();}
    void shutdown(){if(closed)return;closed=true;sender.shutdownNow();try{tcp.close();}catch(IOException ignored){}try{udp.close();}catch(IOException ignored){}}
    final class Board extends JPanel {
        Board(){setPreferredSize(new Dimension(600,400));setBackground(new Color(23,45,37));}
        protected void paintComponent(Graphics g){super.paintComponent(g);Graphics2D a=(Graphics2D)g.create();a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);int size=Math.min(getWidth()/GameState.WIDTH,getHeight()/GameState.HEIGHT);int ox=(getWidth()-size*GameState.WIDTH)/2,oy=(getHeight()-size*GameState.HEIGHT)/2;
            for(int y=0;y<GameState.HEIGHT;y++)for(int x=0;x<GameState.WIDTH;x++){a.setColor(new Color((x+y)%2==0?0x315a43:0x38654a));a.fillRoundRect(ox+x*size,oy+y*size,size-1,size-1,5,5);}
            if(view!=null){for(GameState.Cell c:view.walls){a.setColor(new Color(107,114,128));a.fillRoundRect(ox+c.x()*size+2,oy+c.y()*size+2,size-4,size-4,5,5);}for(GameState.Cell c:view.treasures){a.setColor(new Color(250,204,21));a.fillRoundRect(ox+c.x()*size+size/4,oy+c.y()*size+size/4,size/2,size/2,5,5);}for(ViewPlayer p:view.players){int x=ox+p.x*size,y=oy+p.y*size;a.setColor(colors[(p.id-1)%colors.length]);a.fillOval(x+3,y+3,size-6,size-6);a.setColor(p.id==myId?Color.WHITE:Color.BLACK);a.drawOval(x+3,y+3,size-6,size-6);a.setFont(new Font("SansSerif",Font.BOLD,12));a.drawString("P"+p.id,x+size/4,y+size/2+4);}}
            a.dispose();}
    }
}
