import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Gives a Stream runtime behavior by running it on its own thread.
 *
 * INPUT sends values one-by-one into its Port (blocks until the silo reads)
 * OUTPUT receives values from its Port and records them for GUI display
 */
public class StreamRuntime implements Runnable {

    public enum Type{
        INPUT,
        OUTPUT
    }

    private final Stream stream;
    private final Type type;

    //input tracks the value to send next
    //
    private final AtomicInteger inputIndex = new AtomicInteger(0);

    //output stores values the silo has written and if its running
    private final List<Integer> received = new ArrayList<>();
    private final AtomicBoolean running = new AtomicBoolean(false);

    private final List<Integer> outputBuffer = new ArrayList<>(); //actual output array

    private int lastPrintedIndex = 0; //last printed index

    //constructor for stream and type
    public StreamRuntime(Stream stream, Type type){
        this.stream = stream;
        this.type = type;
    }

    private Port port;

    //getter and setter for port
    public void setPort(Port port){
        this.port = port;
    }

    public Port getPort(){
        return port;
    }

    //make a reset function for input and output
    public void reset(){
        inputIndex.set(0);
    }

    /**
     * add to output buffer
     * @param value value
     */
    public void addOutput(int value) {
        outputBuffer.add(value);
    }

    /**
     * returns the output array
     * @return output array
     */
    public List<Integer> getOutputBuffer() {
        return outputBuffer;
    }

    //get and set last printed index
    public int getLastPrintedIndex() {
        return lastPrintedIndex;
    }

    public void setLastPrintedIndex(int i) {
        lastPrintedIndex = i;
    }

    //getters for input and received
    public int getInputIndex(){
        return inputIndex.get();
    }
    public List<Integer> getReceived(){
        return new ArrayList<>(received);
    }

    @Override
    public void run() {
        received.clear();
        outputBuffer.clear();
        running.set(true);
        try {
            if (type == Type.INPUT) {
                for (int val : stream.getValues()) {
                    port.send(val);
                    inputIndex.incrementAndGet();
                }
                while (running.get()) Thread.sleep(100); // exhausted, idle
            } else {
                while (running.get()) {
                    int value = port.receive();
                    received.add(value);
                    addOutput(value);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    //getters for stream and type

    public Stream getStream() {
        return stream;
    }

    public Type getType() {
        return type;
    }
}