import java.util.List;

/**
 * parses raw silo assembly code into a SiloProgram
 */
public class SiloParser {
    public static SiloProgram parse(List<String> lines) {
        SiloProgram program = new SiloProgram();
        int instructionIndex = 0;

        for(String line : lines) {
            line = line.trim(); //remove whitespace

            //stop at END
            if (line.equals("END")) {
                break;
            }

            //skip empty lines
            if(line.isEmpty()) {
                continue;
            }

            //check if it's a label
            if(line.startsWith(":") && line.endsWith(":")) {
                String label = line.substring(1, line.length() - 1).trim();
                program.addLabel(label, instructionIndex);
                continue;
            }

            //parse instructions
            String[] parts = line.split("\\s+"); //splits on space

            String command = parts[0];

            //default src and dst to null
            String src = null;
            String dst = null;

            //src exists
            if(parts.length == 2) {
                src = parts[1];
            }

            //src and dst exists
            else if(parts.length >= 3) {
                src = parts[1];
                dst = parts[2];
            }

            program.addInstruction(new InstructionNode(command, src, dst));
            instructionIndex++;
        }

        return program;
    }
}