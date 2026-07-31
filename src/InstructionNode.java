/**
 * represents a single instruction in a silo program. e.g. MOVE [SRC] [DST]
 */
public class InstructionNode {
    private final String command;
    private final String src;
    private final String dst;

    /**
     * constructor
     * @param command instruction command (e.g MOVE, ADD, etc)
     * @param src source to read it from
     * @param dst destination to output
     */
    public InstructionNode(String command, String src, String dst) {
        this.command = command;
        this.src = src;
        this.dst = dst;
    }

    /**
     * gets the opcode
     * @return String opcode
     */
    public String getCommand() {
        return command;
    }

    /**
     * gets the src
     * @return String src
     */
    public String getSrc() {
        return src;
    }

    /**
     * gets the dst
     * @return String dst
     */
    public String getDst() {
        return dst;
    }

    /**
     * returns a readable representation of the instruction
     * @return String instruction
     */
    @Override
    public String toString() {
        //return just the opcode if src and dst are null
        if(src == null && dst == null) {
            return command;
        }

        //return the opcode and the src if only the dst is null
        else if (dst == null) {
            return command + " " + src;
        }

        //return full instruction
        else {
            return command + " " + src + " " + dst;
        }
    }


}