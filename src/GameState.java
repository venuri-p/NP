import java.util.*;

final class GameState {
    static final int WIDTH = 15, HEIGHT = 10, SECONDS = 90;
    record Cell(int x, int y) {}
    static final class Player {
        final int id; final String name, token;
        int x,y,score; long lastMove;
        Player(int id,String name,Cell cell) {
            this.id=id; this.name=name; x=cell.x(); y=cell.y(); token=UUID.randomUUID().toString();
        }
    }
    final Map<Integer,Player> players = new LinkedHashMap<>();
    final Set<Cell> walls = new LinkedHashSet<>(), treasures = new LinkedHashSet<>();
    final Random random = new Random();
    int nextId=1; long end=0, sequence=0; String phase="WAIT";
    GameState() {
        for (int[] p : new int[][]{{3,2},{3,3},{3,4},{7,5},{8,5},{9,5},{11,2},{11,3},{5,7},{6,7},{12,7}}) walls.add(new Cell(p[0],p[1]));
    }
    Cell free() {
        for(int i=0;i<1000;i++) {
            Cell c=new Cell(random.nextInt(WIDTH),random.nextInt(HEIGHT));
            if (!walls.contains(c) && !treasures.contains(c) && players.values().stream().noneMatch(p->p.x==c.x()&&p.y==c.y())) return c;
        }
        throw new IllegalStateException("Map full");
    }
    Player join(String name) {
        if (!phase.equals("WAIT") || players.size()>=5 || players.values().stream().anyMatch(p->p.name.equalsIgnoreCase(name))) return null;
        Player p=new Player(nextId++,name,free()); players.put(p.id,p); return p;
    }
    boolean start(Player p) {
        if (!phase.equals("WAIT") || players.size()<2 || players.values().iterator().next()!=p) return false;
        for(int i=0;i<25;i++) treasures.add(free());
        phase="PLAY"; end=System.nanoTime()+SECONDS*1_000_000_000L; return true;
    }
    void move(Player p,String direction) {
        if (!phase.equals("PLAY") || System.nanoTime()-p.lastMove<100_000_000L) return;
        int x=p.x,y=p.y;
        switch(direction) {case "U"->y--;case "D"->y++;case "L"->x--;case "R"->x++;default->{return;}}
        p.lastMove=System.nanoTime(); Cell c=new Cell(x,y);
        if(x<0||x>=WIDTH||y<0||y>=HEIGHT||walls.contains(c))return;
        p.x=x;p.y=y;if(treasures.remove(c))p.score+=10;
    }
    boolean tick() {
        if(phase.equals("PLAY") && (System.nanoTime()>=end || treasures.isEmpty() || players.isEmpty())) {phase="END";return true;} return false;
    }
    String snapshot() {
        long seconds=phase.equals("WAIT")?SECONDS:phase.equals("END")?0:Math.max(0,(end-System.nanoTime()+999_999_999L)/1_000_000_000L);
        StringJoiner ps=new StringJoiner(";"), ws=new StringJoiner(";"), ts=new StringJoiner(";");
        players.values().forEach(p->ps.add(p.id+","+p.name+","+p.x+","+p.y+","+p.score));
        walls.forEach(c->ws.add(c.x()+","+c.y())); treasures.forEach(c->ts.add(c.x()+","+c.y()));
        return "STATE|"+(++sequence)+"|"+phase+"|"+seconds+"|"+ps+"|"+ws+"|"+ts;
    }
    void leave(Player p) { if(p!=null && !phase.equals("END"))players.remove(p.id); }
}
