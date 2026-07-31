import java.util.ArrayList;
import java.util.List;

/**
 * Represents the entire puzzle.
 * also contains grid size and all silo programs
 */
public class Puzzle {
    private String title; //title of puzzle
    private int rows;
    private int cols;
    private SiloProgram[][] silos;

    private List<Stream> inputStreams = new ArrayList<>();
    private List<Stream> outputStreams = new ArrayList<>();

    private List<String> description = new ArrayList<>(); //human readable puzzle instructions

    /**
     * sets the puzzle title
     * @param title the puzzle title
     */
    public void setTitle(String title) {
        this.title = title;
    }

    /**
     * gets the puzzle title
     * @return String title
     */
    public String getTitle() {
        return title;
    }

    /**
     * add puzzle instructions
     * @param line a line in the file
     */
    public void addDescription(String line) {
        description.add(line);
    }

    /**
     * get puzzle instructions
     * @return the instructions
     */
    public List<String> getDescription() {
        return description;
    }

    /**
     * creates grid
     * @param rows number of rows
     * @param cols number of columns
     */
    public void setGrid(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        silos = new SiloProgram[rows][cols];
    }

    /**
     * assigns a silo program to a grid position
     * @param row the row position that the program will be in on the grid
     * @param col the column position that the program will be in on the grid
     * @param program the program of a silo
     */
    public void setSilo(int row, int col, SiloProgram program) {
        silos[row][col] = program;
    }

    /**
     * returns all silo programs
     * @return silo programs
     */
    public SiloProgram[][] getSilos() {
        return silos;
    }

    /**
     * get rows
     * @return row
     */
    public int getRows() {
        return rows;
    }

    /**
     * get column
     * @return column
     */
    public int getCols() {
        return cols;
    }

    /**
     * add an input stream
     * @param stream stream
     */
    public void addInputStream(Stream stream) {
        inputStreams.add(stream);
    }

    /**
     * add an output stream
     * @param stream stream
     */
    public void addOutputStream(Stream stream) {
        outputStreams.add(stream);
    }

    /**
     * get the input streams
     * @return input streams
     */
    public List<Stream> getInputStreams() {
        return inputStreams;
    }

    /**
     * get the output streams
     * @return output streams
     */
    public List<Stream> getOutputStreams() {
        return outputStreams;
    }
}