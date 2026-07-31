[![Review Assignment Due Date](https://classroom.github.com/assets/deadline-readme-button-22041afd0340ce965d47ae6ef1cefeee28c7c493a6346c4f15d667ab976d596c.svg)](https://classroom.github.com/a/jOvyF_ER)
# TIS-100 style Project

## Each silo has the following visible components:  
- ACC: Accumulator  
- BAK: Backup Storage  
- Program Area: A text display to show that silo's program. The current instruction is also highlighted.  
- Four-directional ports: UP, DOWN, LEFT, RIGHT. If a silo is at the edge and there are no streams connected to it, that port is null.  

On the right side, you can find the side bar.

## The sidebar shows:  
- The puzzle title  
- The puzzle instructions of what to do to solve the puzzle  
- Input streams and its values. The current (next value to be read) is highlighted.  
- Output streams and its value, along with another box next to it for the actual output. If the actual output matches the expected output, the number is green. Otherwise, it is red.  

## At the bottom of the streams, you can find the control panel:  
- STOP: Stops execution and resets all silos to their initial state  
- STEP/PAUSE: Step executes one instruction per silo. Pause pauses the execution after the current instruction is complete, but it doesn't reset anything.  
- START: starts execution  
- DELAY: allows the user to set the delay in milliseconds between instruction steps. Default: 1 second (1000 ms)  

## Supported Instructions:  
- NOOP: does nothing  
- MOVE [SRC] [DST]: reads the value of SRC and writes to DST  
- SWAP: swaps the values of ACC and BAK  
- SAVE: copies the value of ACC into BAK  
- ADD [SRC]: adds the value of SRC to ACC  
- SUB [SRC]: subtracts the value of SRC from ACC  
- NEGATE: negates ACC  
- JUMP [LABEL]: Jumps to the instruction immediately following LABEL  
- JEZ [LABEL]: jumps to LABEL if ACC = 0  
- JNZ [LABEL]: jumps to LABEL if acc not equal to 0  
- JGZ [LABEL]: jumps to LABEL if acc greater than 0  
- JLZ [LABEL]: jumps to LABEL if acc less than 0  
- JRO [SRC]: performs a relative jump by the offset given SRC  
- SLEEP [INT]: pauses all silos for [INT] amount of seconds  

## How to start and run:  
- Start entering in this command: [java -jar AssemblySilos.jar] and click enter
- From there, the program expects the entire puzzle from standard input. You can either type is manually, or copy and paste the puzzle. 
- make sure there are the correct number of ENDS  
- The GUI will open when the complete puzzle is entered. (When it sees an output stream and there are two ENDs in a row (first end is end output, second end is end file)  
- Once the GUI opens, click start to begin execution. Once the GUI opens, click start to begin execution.

## Which classes run on threads
The main threaded classes in this project are:
- `Interpreter` - each silo runs its own interpreter on a separate thread and executes instructions independently
- `StreamRuntime` - input and output stream handlers run on a separate thread to constantly read and write the stream data without blocking the execution.
- `Main` - this class handles the GUI. It is run on the JavaFX Application Thread, but has background threads to prevent UI from freezing.

## How silos are synchronized
Silos are synchronized using:
- A shared `running` AtomicBoolean flag that controls the global execution state
- A `Semaphore` inside each `Interpreter` that controls the step-by-step execution
- A stepping mode where each interpreter waits for a permit before executing the next instruction

When in RUN mode, interpreters execute continuously with delays.
When in STEPPING mode, interpreters block on the semaphore and only proceed when the UI gives a permit

## How transfer between silos work
Silos communicate through `port` objects that connect neighboring interpreters in the grid

- Each `port` acts as a shared communication channel between two silos
- when a silo executes a `MOVE` or read/writes a direction (UP, DOWN, LEFT, RIGHT), it interacts with the corresponding port
- A write operation sends a value into the port
- A read operation blocks until a value is available and then consumes it

Ports are physically shared between neighboring silos, which means that the right port of one silo is the same object as the left port of another silo. This allows for direct data transfer. 
