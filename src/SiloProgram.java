import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * represents a parsed silo program
 */
public class SiloProgram {
    private final List<InstructionNode> instructions = new ArrayList<>(); //instructions
    private final Map<String, Integer> labelMap = new HashMap<>();

    /**
     * add instructions
     * @param instruction opcode src dst
     */
    public void addInstruction(InstructionNode instruction) {
        instructions.add(instruction);
    }

    /**
     * add label
     * @param label the name of the label
     * @param index the index of the instruction that immediately
     *              follows the label in the instruction list.
     *              this is where jumps to this label will go
     */
    public void addLabel(String label, int index) {
        labelMap.put(label, index);
    }


    /**
     * gets instructions
     * @return List<InstructionNode> list of instructions
     */
    public List<InstructionNode> getInstructions() {
        return instructions;
    }

    /**
     * returns the label that are mapping to an index
     * @return Map<String, Integer> map of the labels with index.
     * String is the label
     * Integer is of the instruction that immediately
     * follows the label in the instruction list.
     */
    public Map<String, Integer> getLabelMap() {
        return labelMap;
    }
}