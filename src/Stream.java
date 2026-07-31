import java.util.ArrayList;
import java.util.List;
/**
 * represents an input/output stream in the puzzle
 */
public class Stream {
    private final String name; //name of stream
    private final int row; //row of stream
    private final int col; //column of stream
    private final List<Integer> values = new ArrayList<>();

    /**
     * constructor
     * @param name stream name
     * @param row stream row location
     * @param col stream column location
     */
    public Stream(String name, int row, int col) {
        this.name = name;
        this.row = row;
        this.col = col;
    }

    /**
     * add a value to list
     * @param value the value to add
     */
    public void addValue(int value) {
        values.add(value);
    }

    /**
     * returns the stream name
     * @return name
     */
    public String getName() {
        return name;
    }

    /**
     * returns the stream's row
     * @return row
     */
    public int getRow() {
        return row;
    }

    /**
     * returns the stream's column
     * @return column
     */
    public int getCol() {
        return col;
    }

    /**
     * get all the values
     * @return List<Integer> of values
     */
    public List<Integer> getValues() {
        return values;
    }
}