public class Port {
    private Integer value = null;
    private Integer lastValue = null;

    public synchronized void send (int val) throws InterruptedException{
        while(value != null) {
            wait();
        }
        value = val;
        lastValue = value;
        notifyAll();
        while (value != null) {
            wait();
        }
    }

    public synchronized int receive() throws InterruptedException{
        while (value == null) {
            wait();
        }
        int result = value;
        value = null;
        notifyAll();
        return result;
    }

    /**
     *lets us see the in-transit value
     * @return value
     */
    public synchronized Integer getValue() {
        return value != null ? value : lastValue;
    }

    /**
     * reset the ports
     */
    public synchronized void reset() {
        value = null;
        lastValue = null;
        notifyAll();
    }
}
