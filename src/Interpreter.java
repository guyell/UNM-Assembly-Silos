import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class Interpreter implements Runnable {

    private final int row;
    private final int col;

    private final List<InstructionNode> instructions;
    private final Map<String, Integer> labelMap;

    private int acc = 0;
    private int bak = 0;
    private int pc = 0;
    private int lastPc = -1; //previous pc

    //constructor
    public Interpreter(int row, int col, SiloProgram program) {
        this.row          = row;
        this.col          = col;
        this.instructions = program.getInstructions();
        this.labelMap     = program.getLabelMap();
    }

    //set up ports
    private Port upPort;
    private Port downPort;
    private Port leftPort;
    private Port rightPort;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private AtomicInteger currentPc = new AtomicInteger(0);

    //setters for port
    public void setUpPort(Port upPort) {
        this.upPort = upPort;
    }

    public void setDownPort(Port downPort) {
        this.downPort = downPort;
    }

    public void setLeftPort(Port leftPort) {
        this.leftPort = leftPort;
    }

    public void setRightPort(Port rightPort) {
        this.rightPort = rightPort;
    }

    //getters for port
    public Port getUpPort() {
        return upPort;
    }

    public Port getDownPort() {
        return downPort;
    }

    public Port getLeftPort() {
        return leftPort;
    }

    public Port getRightPort() {
        return rightPort;
    }

    //now execute the instructions based off the command
    private void executeIns(InstructionNode ins) throws InterruptedException{
        String cmd = ins.getCommand();
        String src = ins.getSrc();
        String dst = ins.getDst();

        //next is writing EACH command through a switch case
        switch (cmd) {
            case "NOOP" -> advancePc();
            case "MOVE" -> {
                writeDst(dst, readSrc(src));
                advancePc();
            }
            case "ADD" -> {
                acc += readSrc(src);
                advancePc();
            }
            case "SUB" -> {
                acc -= readSrc(src);
                advancePc();
            }
            case "NEGATE" -> {
                acc = -acc;
                advancePc();
            }
            case "SAVE" -> {
                bak = acc;
                advancePc();
            }
            case "SWAP" -> {
                int t = acc;
                acc = bak;
                bak = t;
                advancePc();
            }
            case "JUMP" -> pc = resolveLabel(src);
            case "JEZ" -> {
                if (acc == 0){
                    pc = resolveLabel(src);
                }
                else advancePc();
            }
            case "JNZ" -> {
                if (acc != 0){
                    pc = resolveLabel(src);
                }
                else advancePc();
            }
            case "JGZ" -> {
                if (acc > 0){
                    pc = resolveLabel(src);
                }
                else advancePc();
            }
            case "JLZ" -> {
                if (acc < 0){
                    pc = resolveLabel(src);
                }
                else advancePc();
            }
            case "JRO" -> {
                int newPc = (pc + readSrc(src)) % instructions.size();
                if (newPc < 0){
                    newPc += instructions.size();
                }
                pc = newPc;
            }
            case "SLEEP" -> {
                Thread.sleep(Integer.parseInt(src) * 1000L);
            }
            //if theres no commands then jsut throw an exception
            default -> throw new RuntimeException("Unknown instruction: " + cmd);
        }
    }

    //helper methods for reading source
    private int readSrc(String src) throws InterruptedException {
        return switch (src) {
            case "ACC" -> acc;
            case "BAK" -> bak;
            case "NIL" -> 0;
            case "UP" -> upPort.receive();
            case "DOWN" -> downPort.receive();
            case "LEFT" -> leftPort.receive();
            case "RIGHT" -> rightPort.receive();
            default -> Integer.parseInt(src);
        };
    }

    //helper for writing onto the destination into the port
    private void writeDst(String dst, int val) throws InterruptedException {
        switch (dst) {
            case "ACC" -> acc = val;
            case "NIL" -> {}
            case "UP" -> upPort.send(val);
            case "DOWN" -> downPort.send(val);
            case "LEFT" -> leftPort.send(val);
            case "RIGHT" -> rightPort.send(val);
            default -> throw new RuntimeException("Unknown destination: " + dst);
        }
    }

    private void advancePc() {
        pc = (pc + 1) % instructions.size();
    }

    public void reset() {
        running.set(false);
        stepping = false;
        stepSemaphore.drainPermits(); // clear any leftover permits
        acc = 0;
        bak = 0;
        pc = 0;
        lastPc = -1;
        currentPc.set(0);
    }

    private int resolveLabel(String label) {
        Integer idx = labelMap.get(label);
        if (idx == null){
            throw new RuntimeException("Unknown label: " + label);
        }
        return idx;
    }

    //make getters for all values

    public int getPc() {
        return pc;
    }

    public int getBak() {
        return bak;
    }

    public int getAcc() {
        return acc;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public int getLastPc() {
        return lastPc;
    }

    public AtomicInteger getCurrentPc() {
        return currentPc;
    }

    // step/pause control
    private final Semaphore stepSemaphore = new Semaphore(0);
    private volatile boolean stepping = false; // true = step mode, false = run freely
    private volatile long stepDelayMs = 1000;

    public void setPaused(boolean p) {
        stepping = p;
        if (!p){
            stepSemaphore.release(); // unblock if currently waiting
        }
    }

    public void setStepDelay(long delay) {
        this.stepDelayMs = delay;
    }

    public void step() {
        stepSemaphore.release(1);  // let the run loop see it's unpaused
    }

    @Override
    public void run() {
        if (instructions.isEmpty()){
            return;
        }

        running.set(true);

        try {
            Thread.sleep(stepDelayMs); // initial delay
            while (running.get()) {
                // if in step mode, wait for the GUI to release a permit
                if (stepping) {
                    stepSemaphore.acquire();
                    if (!running.get()) break; // check if stopped while waiting
                }
                // execute one instruction
                int oldPc = pc;
                currentPc.set(pc);
                executeIns(instructions.get(pc));
                lastPc = oldPc;
                // delay only in run mode
                if (!stepping && stepDelayMs > 0) {
                    Thread.sleep(stepDelayMs);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}