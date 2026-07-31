import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class Game {

    private final Puzzle puzzle;
    private Interpreter[][] interpreters;
    private final List<Interpreter> interpreterList = new ArrayList<>();
    private final List<StreamRuntime> streamRuntimes = new ArrayList<>();
    private final List<Thread> allThreads = new ArrayList<>();
    private final AtomicBoolean running = new AtomicBoolean(false);

    //initialize puzzle
    public Game(Puzzle puzzle) {
        this.puzzle = puzzle;
    }

    //make a start
    public void start(){
        if (running.get()) return;
        running.set(true);
        allThreads.clear();

        for (StreamRuntime sr : streamRuntimes) {
            Thread t = new Thread(sr, "Stream-" + sr.getStream().getName());
            //kill threads when they're no longer needed
            t.setDaemon(true);
            allThreads.add(t);
        }

        for (Interpreter inter : interpreterList) {
            Thread t = new Thread(inter, "Silo-" + inter.getRow() + "-" + inter.getCol());
            t.setDaemon(true);
            //add to list of threads
            allThreads.add(t);
        }

        //start on all threads
        for(Thread t : allThreads){
            t.start();
        }
    }

    //make a stop method
    public void stop() {
        running.set(false);
        allThreads.forEach(Thread::interrupt);
        allThreads.clear();
        for(Interpreter inter : interpreterList){
            inter.reset();
        }

        for(StreamRuntime stream : streamRuntimes){
            stream.reset();
        }

    }

    //we have to make a method to assign to each port in Game
    private void assignStreamPort(Stream stream, Port port, int rows, int cols){
        int r = stream.getRow();
        int c = stream.getCol();

        //above the grid connects to UP port
        if (r == -1){
            interpreters[0][c].setUpPort(port);
        }
        //below the grid connects to DOWN port
        else if (r == rows){
            interpreters[rows - 1][c].setDownPort(port);
        }
        //left of the grid connects to LEFT port
        else if (c == -1){
            interpreters[r][0].setLeftPort(port);
        }
        //right of the grid connects to RIGHT port
        else if (c == cols){
            interpreters[r][cols - 1].setRightPort(port);
        }
    }

    /**
     *create interpreters, connect ports, build streams
     */
    public void initialize() {
        int rows = puzzle.getRows();
        int cols = puzzle.getCols();

        //create interpreter grid
        interpreters = new Interpreter[rows][cols];

        interpreterList.clear();
        streamRuntimes.clear();

        //build interpreters
        for(int r = 0; r < rows; r++) {
            for(int c = 0; c < cols; c++) {
                Interpreter interpreter = new Interpreter(r, c, puzzle.getSilos()[r][c]);

                interpreters[r][c] = interpreter;
                interpreterList.add(interpreter);
            }
        }

        for(int r = 0; r < rows; r++) {
            for(int c = 0; c < cols; c++) {
                Interpreter current = interpreters[r][c]; //current interpreter

                //connect right silo if not in the last column
                if(c < cols - 1) {
                    Port port = new Port();

                    current.setRightPort(port);
                    interpreters[r][c + 1].setLeftPort(port);
                }

                //connect down silo if not last row
                if(r < rows - 1) {
                    Port port = new Port();

                    current.setDownPort(port);
                    interpreters[r + 1][c].setUpPort(port);
                }
            }
        }

        //build stream runtimes
        for(Stream stream : puzzle.getInputStreams()) {
            streamRuntimes.add(new StreamRuntime(stream, StreamRuntime.Type.INPUT));
        }

        for(Stream stream : puzzle.getOutputStreams()) {
            streamRuntimes.add(new StreamRuntime(stream, StreamRuntime.Type.OUTPUT));
        }

        //assign ports for streams
        for(StreamRuntime streamRuntime : streamRuntimes) {
            streamRuntime.setPort(new Port());

            Stream stream = streamRuntime.getStream();
            Port port = streamRuntime.getPort();

            assignStreamPort(stream, port, rows, cols);
        }
    }

    //getters for gui
    public Interpreter[][] getInterpreter() {
        return interpreters;
    }

    //get interpreter list
    public List<Interpreter> getInterpreterList() {
        return interpreterList;
    }

    //get stream runtimes list
    public List<StreamRuntime> getStreamRuntimes() {
        return streamRuntimes;
    }

    //get running bool
    public boolean isRunning() {
        return running.get();
    }
}