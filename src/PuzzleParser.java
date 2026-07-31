import java.util.ArrayList;
import java.util.List;

/**
 * parses the entire input file into a puzzle object
 */
public class PuzzleParser {
    /**
     * parses the full puzzle file
     * @param lines each line in the file
     * @return Puzzle object
     */
    public static Puzzle parse(List<String> lines) {
        Puzzle puzzle = new Puzzle();
        int i = 0; //current index of file

        //read title
        puzzle.setTitle(lines.get(i++).trim());

        //get the instructions until GRID
        while(i < lines.size() && !lines.get(i).trim().equals("GRID")) {
            String line = lines.get(i).trim();

            puzzle.addDescription(line);
            i++;
        }

        //check if grid exists
        if(i >= lines.size()) {
            throw new RuntimeException("GRID not found");
        }

        //skip GRID
        i++;

        //read in the grid dimensions
        String[] dimensions = lines.get(i++).trim().split("\\s+");
        int rows = Integer.parseInt(dimensions[0]);
        int cols = Integer.parseInt(dimensions[1]);

        puzzle.setGrid(rows, cols);

        //parse silos
        for(int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                List<String> siloLines = new ArrayList<>();

                //get lines until END
                while (i < lines.size() && !lines.get(i).trim().equals("END")) {
                    siloLines.add(lines.get(i));
                    i++;
                }

                //check if an END is missing
                if (i >= lines.size()) {
                    throw new RuntimeException("Missing END for silo at (" + row + "," + col + ")");
                }

                //skip END
                i++;

                //parse silo
                SiloProgram silo = SiloParser.parse(siloLines);
                puzzle.setSilo(row, col, silo);
            }
        }

        //parse input/output streams
        while(i < lines.size()) {
            String line = lines.get(i).trim();

            //end of file
            if(line.equals("END")) {
                i++;
                continue;
            }

            //skip empty lines
            if(line.isEmpty()){
                i++;
                continue;
            }

            //input/output name
            boolean isInput = line.startsWith("INPUT"); //check if it's an input or output stream

            i++; //next line

            //stream position
            String[] position = lines.get(i++).trim().split("\\s+");
            int row = Integer.parseInt(position[0]);
            int col = Integer.parseInt(position[1]);

            Stream stream = new Stream(line, row, col);

            //add values
            while(i < lines.size() && !lines.get(i).trim().equals("END")) {
                stream.addValue(Integer.parseInt(lines.get(i).trim()));
                i++;
            }

            i++; //skip END

            //add to puzzle
            if(isInput) {
                puzzle.addInputStream(stream);
            }

            else {
                puzzle.addOutputStream(stream);
            }
        }

        return puzzle;
    }
}