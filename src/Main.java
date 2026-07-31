import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import javafx.scene.control.Label;
import javafx.util.Duration;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.*;

/**
 * class to display GUI
 */

public class Main extends Application {
    /**
     * running state of the program
     */
    private enum RunState {
        STOPPED,
        RUNNING,
        PAUSED
    }

    private RunState currentState = RunState.STOPPED;

    private Timeline updateUILoop;

    private Game game;
    private BorderPane[][] siloUIs; //silo references
    private TextArea[][] instructionAreas; //instructions area references

    private final Map<String, TextArea> outputAreas = new HashMap<>(); //reference to output areas
    private final Map<String, TextArea> inputAreas = new HashMap<>(); //reference to input areas

    @Override
    public void start(Stage stage) throws IOException {

        //use buffer reader to read input
        List<String> lines = new ArrayList<>();
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));

        String previous = "";
        String inputLine;

        boolean inOutput = false;

        while ((inputLine = reader.readLine()) != null) {
            lines.add(inputLine);

            //if we're in an output stream
            if(inputLine.trim().startsWith("OUTPUT")) {
                inOutput = true;
            }

            //if we have two ENDs in a row
            if(inOutput && inputLine.trim().equals("END") && previous.equals("END")) {
                break;
            }

            previous = inputLine.trim();
        }

        Puzzle puzzle = PuzzleParser.parse(lines); //puzzle
        game = new Game(puzzle);
        game.initialize(); //initializes game

        List<String> description = puzzle.getDescription(); //puzzle description

        //size of grid
        int rows = puzzle.getRows();
        int cols = puzzle.getCols();

        //root
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: black;");

        //sidebar (displays, controls)
        BorderPane sidebar = new BorderPane();
        sidebar.setStyle("-fx-background-color: black;");
        root.setLeft(sidebar);

        //title label
        Label title = new Label(puzzle.getTitle());
        title.setStyle(
                "-fx-text-fill: white;" +
                        "-fx-font-size: 16;" +
                        "-fx-font-family: monospace;"
        );
        title.setAlignment(Pos.CENTER);

        //text box area for instructions
        TextArea displayBox = new TextArea();
        displayBox.setEditable(false);
        displayBox.setPrefHeight(150);
        displayBox.setStyle(
                "-fx-control-inner-background: black;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-family: monospace;" +
                        "-fx-border-color: white;"
        );

        //add description to the display box
        StringBuilder sb = new StringBuilder();

        for(String line : description) {
            sb.append("> ").append(line).append("\n");
        }

        displayBox.setText(sb.toString());

        //input box
        HBox inputBox = new HBox(5);
        inputBox.setStyle(
                "-fx-border-color: black;" +
                        "-fx-padding: 10;" +
                        "-fx-background-color: black;"
        );
        inputBox.setAlignment(Pos.CENTER_LEFT);

        //output box
        HBox outputBox = new HBox(5);
        outputBox.setStyle(
                "-fx-border-color: black;" +
                        "-fx-padding: 10;" +
                        "-fx-background-color: black;"
        );
        outputBox.setAlignment(Pos.CENTER_RIGHT);

        //build input streams
        for(Stream input : puzzle.getInputStreams()) {
            inputBox.getChildren().add(buildStreamBox(input));
        }

        //build output streams
        for(Stream output : puzzle.getOutputStreams()) {
            outputBox.getChildren().add(buildStreamBox(output));
        }

        //container to put label and box on top of the sidebar
        VBox topContainer = new VBox(10, title, displayBox);
        topContainer.setPadding(new Insets(10));
        topContainer.setAlignment(Pos.TOP_CENTER);

        //puts the stream boxes in its own VBox
        VBox left = new VBox(10, inputBox);
        VBox right = new VBox(10, outputBox);

        left.setAlignment(Pos.TOP_CENTER);
        right.setAlignment(Pos.TOP_CENTER);

        //container for stream VBoxes
        HBox streamContainer = new HBox(30, left, right);
        streamContainer.setAlignment(Pos.CENTER);

        sidebar.setTop(topContainer);
        sidebar.setCenter(streamContainer);
        sidebar.setBottom(createControls());

        //Grid layout for silos
        GridPane grid = new GridPane();
        grid.setHgap(30);
        grid.setVgap(30);
        grid.setAlignment(Pos.CENTER);

        Interpreter[][] interpreters = game.getInterpreter();
        siloUIs = new BorderPane[rows][cols];
        instructionAreas = new TextArea[rows][cols];

        //silos
        for(int row = 0; row < rows; row++) {
            for(int col = 0; col < cols; col++) {
                SiloProgram program = puzzle.getSilos()[row][col]; //each silo's program
                Interpreter interpreter = interpreters[row][col]; //interpreter

                StringBuilder stringBuilder = new StringBuilder();

                //shows the program in each silo
                for(InstructionNode instruction : program.getInstructions()) {
                    stringBuilder.append(instruction.toString()).append("\n");
                }

                BorderPane silo = createSilo(stringBuilder.toString(), interpreter.getAcc(), interpreter.getBak(), row, col);

                siloUIs[row][col] = silo; //reference to each silo
                grid.add(silo, col, row);
            }
        }

        StackPane center = new StackPane(grid);

        root.setCenter(center);

        stage.setOnCloseRequest(event -> {

            //stop simulation
            game.stop();

            //ends the program
            System.exit(0);
        });

        Scene scene = new Scene(root);
        stage.setTitle("Assembly Silos");
        stage.setMaximized(true);
        stage.setScene(scene);
        stage.show();
    }

    /**
     * build a stream box
     * @param stream a stream
     * @return a VBox
     */
    private VBox buildStreamBox(Stream stream) {
        String fullName = stream.getName(); //name of stream
        String formattedName; //shortened name

        if(fullName.startsWith("INPUT.")) {
            formattedName = "IN." + fullName.substring(6);
        }

        else if(fullName.startsWith("OUTPUT.")) {
            formattedName = "OUT." + fullName.substring(7);
        }

        else {
            formattedName = fullName;
        }

        Label name = new Label(formattedName);
        name.setStyle("-fx-text-fill: white; -fx-font-family: monospace;");

        //value area
        TextArea textArea = new TextArea(); //area to display the streams
        textArea.setPrefHeight(500);

        StringBuilder sb = new StringBuilder();

        //convert values to a string
        for(int value : stream.getValues()) {
            sb.append(value).append("\n");
        }

        textArea.setText(sb.toString());
        textArea.setEditable(false);

        //allows number highlighting in the future
        textArea.setStyle(
                "-fx-control-inner-background: black;" +
                        "-fx-text-fill: white;" +
                        "-fx-highlight-fill: yellow;" +
                        "-fx-highlight-text-fill: black;" +
                        "-fx-font-family: monospace;"
        );

        //wrap everything in an HBox to make it go vertical
        HBox row = new HBox(11, textArea);
        row.setAlignment(Pos.CENTER);

        //actual output area
        if(fullName.startsWith("OUTPUT")) {
            TextArea actualOutputArea = new TextArea();
            actualOutputArea.setEditable(false);
            actualOutputArea.setPrefHeight(500);

            actualOutputArea.setStyle(
                    "-fx-control-inner-background: black;" +
                            "-fx-text-fill: white;" +
                            "-fx-font-family: monospace;"
            );

            outputAreas.put(fullName, actualOutputArea); //store references

            row.getChildren().add(actualOutputArea);
        }

        //store input area references
        if(fullName.startsWith("INPUT")) {
            inputAreas.put(fullName, textArea);
        }

        VBox box = new VBox(5, name, row);
        box.setStyle("-fx-border-color: black; -fx-padding: 8;");

        box.setMaxWidth(50);

        return box;
    }

    /**
     * creates GUI for each silo
     * @param instruction program for each silo
     * @param accValue acc value for each silo
     * @param bakValue bak value for each silo
     * @param row row
     * @param col column
     * @return BorderPane
     */
    private BorderPane createSilo(String instruction, int accValue, int bakValue, int row, int col) {
        BorderPane root = new BorderPane(); //root for all silo ui elements

        //main silo area
        TextArea mainArea = new TextArea(instruction);
        mainArea.setEditable(false);
        mainArea.setPrefSize(170, 170);
        mainArea.setStyle(
                "-fx-control-inner-background: black;" +
                        "-fx-text-fill: white;" +
                        "-fx-highlight-fill: #444444;" +
                        "-fx-highlight-text-fill: white;" +
                        "-fx-font-family: monospace;" +
                        "-fx-border-color: white;"
        );

        instructionAreas[row][col] = mainArea;

        //acc area
        Label accLabel = new Label("ACC");
        accLabel.setStyle("-fx-text-fill: gray; -fx-font-family: monospace;");

        TextArea accArea = new TextArea(String.valueOf(accValue));
        accArea.setEditable(false);
        accArea.setPrefSize(40, 40);
        accArea.setStyle(
                "-fx-control-inner-background: black;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-family: monospace;" +
                        "-fx-border-color: white;"
        );

        //VBox that contains the textarea and label
        VBox accBox = new VBox(5, accLabel, accArea);
        accBox.setAlignment(Pos.CENTER);

        //bak area
        Label bakLabel = new Label("BAK");
        bakLabel.setStyle("-fx-text-fill: gray; -fx-font-family: monospace;");

        TextArea bakArea = new TextArea(String.valueOf(bakValue));
        bakArea.setEditable(false);
        bakArea.setPrefSize(40, 40);
        bakArea.setStyle(
                "-fx-control-inner-background: black;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-family: monospace;" +
                        "-fx-border-color: white;"
        );

        VBox bakBox = new VBox(5, bakLabel, bakArea);
        bakBox.setAlignment(Pos.CENTER);

        //container for acc and bak
        VBox container = new VBox(15, accBox, bakBox);
        container.setAlignment(Pos.CENTER);

        //full silo
        HBox silo = new HBox(15, mainArea, container);
        silo.setAlignment(Pos.CENTER);

        root.setCenter(silo);

        //port visuals UI
        TextArea up = new TextArea("-");
        TextArea down = new TextArea("-");
        TextArea right = new TextArea("-");
        TextArea left = new TextArea("-");

        int x = 35;
        int y = 20;

        String style = "-fx-font-size: 10px;" +
                "-fx-text-alignment: center;" +
                "-fx-alignment: center;" +
                "-fx-control-inner-background: black;" +
                "-fx-text-fill: lime;" +
                "-fx-border-color: gray;" +
                "-fx-border-width: 1;";

        //style
        up.setPrefSize(x, y);
        up.setMaxSize(x, y);
        up.setEditable(false);
        up.setWrapText(false);
        up.setStyle(style);

        down.setPrefSize(x, y);
        down.setMaxSize(x, y);
        down.setEditable(false);
        down.setWrapText(false);
        down.setStyle(style);

        left.setPrefSize(x, y);
        left.setMaxSize(x, y);
        left.setEditable(false);
        left.setWrapText(false);
        left.setStyle(style);

        right.setPrefSize(x, y);
        right.setMaxSize(x, y);
        right.setEditable(false);
        right.setWrapText(false);
        right.setStyle(style);

        //place port UI with silo
        root.setTop(up);
        root.setBottom(down);
        root.setLeft(left);
        root.setRight(right);

        //store ports to update values later
        root.setUserData(new TextArea[] {up, down, left, right});

        return root;
    }

    /**
     * updates all UI elements with its current state
     */
    private void updateUI() {
        List<Interpreter> interpreterList = game.getInterpreterList();

        for(Interpreter interpreter : interpreterList) {
            int row = interpreter.getRow();
            int col = interpreter.getCol();

            BorderPane root = siloUIs[row][col];

            HBox silo = (HBox) root.getCenter();

            VBox container = (VBox) silo.getChildren().get(1);

            VBox accBox = (VBox) container.getChildren().get(0);
            VBox bakBox = (VBox) container.getChildren().get(1);

            TextArea accArea = (TextArea) accBox.getChildren().get(1);
            TextArea bakArea = (TextArea) bakBox.getChildren().get(1);

            accArea.setText(String.valueOf(interpreter.getAcc()));
            bakArea.setText(String.valueOf(interpreter.getBak()));

            //set port UI with current port values
            TextArea[] ports = (TextArea[]) root.getUserData();

            TextArea upArea = ports[0];
            TextArea downArea = ports[1];
            TextArea leftArea = ports[2];
            TextArea rightArea = ports[3];

            upArea.setText(getPortValue(interpreter.getUpPort()));
            downArea.setText(getPortValue(interpreter.getDownPort()));
            leftArea.setText(getPortValue(interpreter.getLeftPort()));
            rightArea.setText(getPortValue(interpreter.getRightPort()));

            //highlight instructions
            TextArea instructionArea = instructionAreas[row][col];

            int pc = interpreter.getPc();
            int lastPc = interpreter.getLastPc();

            String text = instructionArea.getText(); //program

            //I don't know why this works, it just does
            //highlight the program line
            highlightProgramLine(instructionArea, text, pc, true);
            highlightProgramLine(instructionArea, text, lastPc, false);

        }

        //highlights the current (next value to be read)
        for (StreamRuntime streamRuntime : game.getStreamRuntimes()) {

            //only care about the inputs
            if (streamRuntime.getType() == StreamRuntime.Type.INPUT) {

                String name = streamRuntime.getStream().getName(); //stream name
                TextArea area = inputAreas.get(name); //input text areas

                //null check
                if (area == null) {
                    continue;
                }

                //input index
                int index = streamRuntime.getInputIndex();

                String text = area.getText(); //values

                int start = 0; //index to start

                //walks through the text line by line and moves start to the beginning of the target line
                for (int i = 0; i < index; i++) {
                    start = text.indexOf("\n", start) + 1;
                    if (start == 0) {
                        return;
                    }
                }

                //finds where the line ends
                int end = text.indexOf("\n", start);
                if (end == -1) {
                    end = text.length();
                }

                //don't highlight if the program isn't running
                if(currentState != RunState.RUNNING) {
                    continue;
                }

                //style
                area.setStyle(
                        "-fx-highlight-fill: white;" +
                                "-fx-highlight-text-fill: black;" +
                                "-fx-control-inner-background: black;" +
                                "-fx-text-fill: white;" +
                                "-fx-font-family: monospace;" +
                                "-fx-border-color: white;"
                );

                //highlights the value
                area.selectRange(start, end);
            }
        }

        //turns output text green if correct, red if incorrect
        for (StreamRuntime streamRuntime : game.getStreamRuntimes()) {

            //only care about outputs
            if (streamRuntime.getType() != StreamRuntime.Type.OUTPUT) {
                continue;
            }

            String name = streamRuntime.getStream().getName(); //stream name

            TextArea actualArea = outputAreas.get(name);
            if (actualArea == null) {
                continue;
            }

            //expected output values
            List<Integer> expected = streamRuntime.getStream().getValues();

            //actual output values
            List<Integer> actual = streamRuntime.getOutputBuffer();

            boolean match = true; //boolean to check if actual matches expected

            int min = Math.min(expected.size(), actual.size()); //minimum of both lists

            //only compare and check the part that exists in both list
            for (int i = 0; i < min; i++) {
                //if not equal, set match to false
                if (!expected.get(i).equals(actual.get(i))) {
                    match = false;
                    break;
                }
            }

            //size has to be the same
            if (actual.size() > expected.size()) {
                match = false;
            }

            //red if it doesn't match
            if (!match) {
                actualArea.setStyle(
                        "-fx-control-inner-background: black;" +
                                "-fx-text-fill: red;" +
                                "-fx-font-family: monospace;"
                );
            }

            //green if it matches
            else {
                actualArea.setStyle(
                        "-fx-control-inner-background: black;" +
                                "-fx-text-fill: lime;" +
                                "-fx-font-family: monospace;"
                );
            }
        }
    }

    /**
     * highlights the current program text in a silo
     * @param area the program area
     * @param text the text to highlight
     * @param lineIndex the line index
     * @param current the current instruction
     */
    private void highlightProgramLine(TextArea area, String text, int lineIndex, boolean current) {

        //if the index is negative somehow, return
        if (lineIndex < 0) {
            return;
        }

        int start = 0; //start of the line

        //walks through the text line by line and moves start to the beginning of the target line
        for (int i = 0; i < lineIndex; i++) {
            start = text.indexOf("\n", start) + 1;

            //if it's 0, return
            if (start == 0) {
                return;
            }
        }

        //finds where the line ends
        int end = text.indexOf("\n", start);
        if (end == -1) {
            end = text.length();
        }

        //highlights this range
        area.selectRange(start, end);

        //sets the text style
        if (current) {
            area.setStyle(
                    "-fx-highlight-fill: rgba(255,255,255,0.25);" +
                            "-fx-highlight-text-fill: white;" +
                            "-fx-control-inner-background: black;" +
                            "-fx-text-fill: white;" +
                            "-fx-font-family: monospace;" +
                            "-fx-border-color: white;"
            );
        }

        else {
            area.setStyle(
                    "-fx-highlight-fill: rgba(255,255,255,0.25);" +
                            "-fx-highlight-text-fill: white;" +
                            "-fx-control-inner-background: black;" +
                            "-fx-text-fill: white;" +
                            "-fx-font-family: monospace;" +
                            "-fx-border-color: white;"
            );
        }
    }

    /**
     * gets the current value in the port
     * @param p port
     * @return value
     */
    private String getPortValue(Port p) {
        if (p == null) return "X";

        Integer v = p.getValue();
        return (v == null) ? "-" : String.valueOf(v);
    }

    /**
     * create controls like start, stop, step, pause
     * @return controls as an HBox
     */
    private HBox createControls() {
        //buttons
        Button stopButton = new Button("STOP");
        Button stepPauseButton = new Button("STEP");
        Button startButton = new Button("START");
        Button delayButton = new Button("DELAY");

        //styling
        String style =
                "-fx-background-color: black;" +
                        "-fx-text-fill: white;" +
                        "-fx-border-color: white;" +
                        "-fx-font-family: monospace;";

        stopButton.setStyle(style);
        stepPauseButton.setStyle(style);
        startButton.setStyle(style);
        delayButton.setStyle(style);

        //size
        int buttonSize = 70;
        stopButton.setPrefSize(buttonSize, buttonSize);
        stepPauseButton.setPrefSize(buttonSize, buttonSize);
        startButton.setPrefSize(buttonSize, buttonSize);
        delayButton.setPrefSize(buttonSize, buttonSize);

        stopButton.setDisable(true); //can't stop the program when it haven't even started yet

        //start button
        startButton.setOnAction(event -> {
            //if current state is stopped or is paused
            if (currentState == RunState.STOPPED || currentState == RunState.PAUSED) {
                currentState = RunState.RUNNING;

                game.start(); //start
                for (Interpreter interp : game.getInterpreterList()) {
                    interp.setPaused(false);
                }

                //new thread so the loop can run in the background without freezing the UI
                new Thread(() -> {
                    //while the game is running
                    while (game.isRunning()) {
                        outputArea();
                        try {
                            Thread.sleep(500);
                        } catch (InterruptedException ignored) {
                        }
                    }
                }).start();

                //update ui every 50 ms
                updateUILoop = new Timeline(new KeyFrame(Duration.millis(50), _ -> updateUI()));
                updateUILoop.setCycleCount(Animation.INDEFINITE);
                updateUILoop.play();

                stepPauseButton.setText("PAUSE"); //change into a pause button
                stopButton.setDisable(false); //allow user to stop
                startButton.setDisable(true); //can't click run again
            }
        });

        //step/pause button
        stepPauseButton.setOnAction(event -> {
            //check if running first
            if (currentState == RunState.RUNNING) {
                //pause it
                currentState = RunState.PAUSED;
                for (Interpreter interp : game.getInterpreterList()) {
                    interp.setPaused(true);
                }
                stepPauseButton.setText("STEP");
                startButton.setDisable(false);
            } else if (currentState == RunState.PAUSED || currentState == RunState.STOPPED) {
                game.start();

                currentState = RunState.PAUSED;
                //make a step for each interpreter
                for (Interpreter interp : game.getInterpreterList()) {
                    interp.step();
                }

                outputArea();
                //create a new thread
                new Thread(() -> {
                    try {
                        Thread.sleep(50);
                    } catch (InterruptedException ignored) {
                    }
                    Platform.runLater(this::updateUI);
                }).start();
                stopButton.setDisable(false);
            }
        });

        //stop button
        stopButton.setOnAction(event -> {
            if(currentState != RunState.STOPPED) {
                currentState = RunState.STOPPED;

                game.stop();

                //clear output buffer
                for (StreamRuntime streamRuntime : game.getStreamRuntimes()) {
                    if (streamRuntime.getType() == StreamRuntime.Type.OUTPUT) {
                        streamRuntime.getOutputBuffer().clear();
                    }
                }

                //deselect current value
                for(TextArea area : inputAreas.values()) {
                    if(area != null) {
                        area.deselect();
                    }
                }

                //reset stream ports
                for (StreamRuntime streamRuntime : game.getStreamRuntimes()) {
                    Port p = streamRuntime.getPort();
                    if (p != null) {
                        p.reset();
                    }
                }

                //reset interpreters and silo ports
                for (Interpreter interpreter : game.getInterpreterList()) {
                    interpreter.reset();

                    if (interpreter.getUpPort() != null) {
                        interpreter.getUpPort().reset();
                    }

                    if (interpreter.getDownPort() != null) {
                        interpreter.getDownPort().reset();
                    }

                    if (interpreter.getLeftPort() != null) {
                        interpreter.getLeftPort().reset();
                    }

                    if (interpreter.getRightPort() != null) {
                        interpreter.getRightPort().reset();
                    }
                }

                //clear actual output area
                for(TextArea area : outputAreas.values()) {
                    if(area != null) {
                        area.clear();
                    }
                }

                //reset port UI
                for (int r = 0; r < siloUIs.length; r++) {
                    for (int c = 0; c < siloUIs[r].length; c++) {

                        BorderPane root = siloUIs[r][c];
                        if (root == null) {
                            continue;
                        }

                        int row = r;
                        int col = c;

                        Platform.runLater(() -> {

                            TextArea[] ports = (TextArea[]) root.getUserData();

                            //change port text to "-"
                            if (ports != null) {
                                ports[0].setText("-");
                                ports[1].setText("-");
                                ports[2].setText("-");
                                ports[3].setText("-");
                            }

                            //deselect program highlights
                            TextArea programArea = instructionAreas[row][col];
                            if (programArea != null) {
                                programArea.deselect();

                                programArea.setStyle(
                                        "-fx-control-inner-background: black;" +
                                                "-fx-text-fill: white;" +
                                                "-fx-highlight-fill: #444444;" +
                                                "-fx-highlight-text-fill: white;" +
                                                "-fx-font-family: monospace;" +
                                                "-fx-border-color: white;"
                                );
                            }
                        });
                    }
                }

                //stop ui loop
                if(updateUILoop != null) {
                    updateUILoop.stop();
                }

                //update UI a final time
                updateUI();

                stepPauseButton.setText("STEP");
                stopButton.setDisable(true);
                startButton.setDisable(false);

            }
        });

        //delay button
        delayButton.setOnAction(event -> {
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Set Delay");
            dialog.setHeaderText("Execution Delay (ms)");
            dialog.setContentText("Enter delay in milliseconds:");

            dialog.showAndWait().ifPresent(input -> {
                try {
                    long delay = Long.parseLong(input);

                    if (delay < 0) {
                        System.out.println("Delay must be >= 0");
                        return;
                    }

                    for(Interpreter interpreter : game.getInterpreterList()) {
                        interpreter.setStepDelay(delay);
                    }

                    System.out.println("Delay set to: " + delay + " ms");

                } catch (NumberFormatException e) {
                    System.out.println("Invalid number");
                }
            });
        });

        //putting the controls in an HBox
        HBox controls = new HBox(10, stopButton, stepPauseButton, startButton, delayButton);
        controls.setAlignment(Pos.CENTER);
        controls.setPadding(new Insets(10));

        return controls;
    }

    /**
     * output values to the output area
     */
    private void outputArea() {
        for (StreamRuntime streamRuntime : game.getStreamRuntimes()) {

            //only care about the output
            if (streamRuntime.getType() == StreamRuntime.Type.OUTPUT) {
                String name = streamRuntime.getStream().getName(); //stream name
                TextArea area = outputAreas.get(name); //area to display actual output

                if (area != null) {
                    List<Integer> buffer = streamRuntime.getOutputBuffer(); //output list
                    int start = streamRuntime.getLastPrintedIndex(); //index to start

                    //add the actual output to the text area
                    for (int i = start; i < buffer.size(); i++) {
                        area.appendText(buffer.get(i) + "\n");
                    }
                    streamRuntime.setLastPrintedIndex(buffer.size()); //set last printed index
                }
            }
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}