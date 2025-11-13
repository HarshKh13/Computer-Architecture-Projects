// On my honor, I have neither given nor received any unauthorized aid on this assignment

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.*;
import java.io.FileWriter;

public class Vsim{
    public static void main(String[] args) throws java.io.IOException{
        String filePath = args[0];
        Simulator simulator = new Simulator();
        simulator.readFile(filePath);
        simulator.executeInstructions();

        GenerateOutputFiles generator = new GenerateOutputFiles();
        generator.generateDisassemblyFile();
        generator.generateSimulationFile();
    }
}


class Data{
    public static Map<Integer,Map<Integer,Integer>> registerValues = new HashMap<>();
    public static Map<Integer,Map<Integer,Integer>> memoryValues = new HashMap<>();
    public static Map<Integer, Integer> programCounterValues = new HashMap<>();
    public static Map<Integer, String> riscInstructions = new HashMap<>();
    public static Map<Integer, String> initialMemoryBinaryEncoding = new HashMap<>();
    
    private static Map<Integer, Integer> initialRegisterValues = new HashMap<>();
    static{
        for(int i=0;i<32;i++){
            initialRegisterValues.put(i,0);
        }
        registerValues.put(0,initialRegisterValues);
    }
}


class InstructionList{
    public static Map<Integer, Instruction> instructions = new HashMap<>();
}


class Instruction{
    Integer category;
    String operation;
    Integer rd;
    Integer immediate;
    Integer rs1;
    Integer rs2;
    Integer lastImmediate;
    String binaryInstruction;

    public Instruction(Integer category, String operation, Integer immediate, Integer rd, Integer rs1, Integer rs2, Integer lastImmediate, String binaryInstruction){
        this.category = category;
        this.operation = operation;
        this.rd = rd;
        this.immediate = immediate;
        this.rs1 = rs1;
        this.rs2 = rs2;
        this.lastImmediate = lastImmediate;
        this.binaryInstruction = binaryInstruction;
    }
}

class Simulator{
    private List<String> lines;
    private Integer programCounter = 256;
    private static boolean breakEncountered = false;
    private static Map<Integer, Integer> initialMemoryValues = new HashMap<>();

    public void readFile(String filePath) throws java.io.IOException{
        lines = Files.readAllLines(Paths.get(filePath));
        InstructionExtraction instructionExtraction = new InstructionExtraction();
        for(String line: lines){
            if(!breakEncountered){
                String categoryEncoding = line.substring(line.length()-2);
                Integer typeCategory = Integer.parseInt(categoryEncoding, 2);
                instructionExtraction.extractInstruction(programCounter, typeCategory+1, line);
            }
            else{
                Integer memoryVal = instructionExtraction.twoscomplement(line);
                initialMemoryValues.put(programCounter, memoryVal);
                Data.initialMemoryBinaryEncoding.put(programCounter, line);
            }
            programCounter += 4;
        }
        Data.memoryValues.put(0,initialMemoryValues);
    }
    public void executeInstructions(){
        ExecuteInstructions executer = new ExecuteInstructions();
        executer.execute();
    }
    public static void checkBreakEncountered(boolean isBreak){
        if(isBreak){
            breakEncountered = true;
        }
    }
}


class InstructionExtraction{
    private static Map<Integer, Map<String,String>> opcodeMapping = new HashMap<>();

    static {
        Map<String,String> opcodeMappingCategory1 = new HashMap<>();
        opcodeMappingCategory1.put("00000", "beq");
        opcodeMappingCategory1.put("00001", "bne");
        opcodeMappingCategory1.put("00010", "blt");
        opcodeMappingCategory1.put("00011", "sw");

        Map<String, String> opcodeMappingCategory2 = new HashMap<>();
        opcodeMappingCategory2.put("00000", "add");
        opcodeMappingCategory2.put("00001", "sub");
        opcodeMappingCategory2.put("00010", "and");
        opcodeMappingCategory2.put("00011", "or");

        Map<String, String> opcodeMappingCategory3 = new HashMap<>();
        opcodeMappingCategory3.put("00000", "addi");
        opcodeMappingCategory3.put("00001", "andi");
        opcodeMappingCategory3.put("00010", "ori");
        opcodeMappingCategory3.put("00011", "slli");
        opcodeMappingCategory3.put("00100", "sra");
        opcodeMappingCategory3.put("00101", "lw");

        Map<String, String> opcodeMappingCategory4 = new HashMap<>();
        opcodeMappingCategory4.put("00000", "jal");
        opcodeMappingCategory4.put("11111", "break");

        opcodeMapping.put(1, opcodeMappingCategory1);
        opcodeMapping.put(2, opcodeMappingCategory2);
        opcodeMapping.put(3, opcodeMappingCategory3);
        opcodeMapping.put(4, opcodeMappingCategory4);
    }

    public void extractInstruction(Integer programCounter, Integer category, String binaryInstruction){
        Simulator inputFileIterator = new Simulator();

        String operation;
        Integer immediate; 
        Integer rd;
        Integer rs1;
        Integer rs2;
        Integer lastImmediate;

        String binaryOpcode = binaryInstruction.substring(25,30);
        operation = opcodeMapping.get(category).get(binaryOpcode);

        if(category == 1){
            String binaryImmediate = binaryInstruction.substring(20,25);
            immediate = Integer.parseInt(binaryImmediate, 2);
            rd = null;
        }
        else{
            String binaryrd = binaryInstruction.substring(20,25);
            rd = Integer.parseInt(binaryrd,2);
            immediate = null;
        }

        if(category == 1 || category == 2 || category == 3){
            String binaryrs1 = binaryInstruction.substring(12,17);
            rs1 = Integer.parseInt(binaryrs1,2);
        }
        else{
            rs1 = null;
        }

        if(category == 1 || category == 2){
            String binaryrs2 = binaryInstruction.substring(7,12);
            rs2 = Integer.parseInt(binaryrs2,2);
        }
        else{
            rs2 = null;
        }

        if(category == 1){
            String binaryLastImmediate = binaryInstruction.substring(0,7);
            lastImmediate = twoscomplement(binaryLastImmediate);
        }
        else if(category == 3){
            String binaryLastImmediate = binaryInstruction.substring(0,12);
            lastImmediate = twoscomplement(binaryLastImmediate);
        }
        else if(category == 4){
            String binaryLastImmediate = binaryInstruction.substring(0,20);
            lastImmediate = twoscomplement(binaryLastImmediate);
        }
        else{
            lastImmediate = null;
        }

        InstructionList.instructions.put(programCounter, new Instruction(category, operation, immediate, rd, rs1, rs2, lastImmediate, binaryInstruction));
        if(operation == "break"){
            inputFileIterator.checkBreakEncountered(true);
        }

    }

    public Integer twoscomplement(String binaryVal){
        if (binaryVal.charAt(0) == '0') {
            return Integer.parseInt(binaryVal, 2);
        }
        else {
            StringBuilder inverted = new StringBuilder();
            for (char c : binaryVal.toCharArray()) {
                inverted.append(c == '0' ? '1' : '0');
            }
            int magnitude = Integer.parseInt(inverted.toString(), 2) + 1;
            return -magnitude;
        }
    }
}

class ExecuteInstructions{
    private static Integer programCounter = 256;
    private static Integer currentCycle = 1;

    public void execute(){
        Instruction currentInstruction = InstructionList.instructions.get(programCounter);
        String operation = currentInstruction.operation;

        Map<Integer, Integer> previousRegisterValuesList = Data.registerValues.get(currentCycle - 1);
        Map<Integer, Integer> newRegisterValues = new HashMap<>(previousRegisterValuesList);
        Map<Integer, Integer> previousMemoryValuesList = Data.memoryValues.get(currentCycle - 1);
        Map<Integer, Integer> newMemoryValues = new HashMap<>(previousMemoryValuesList);

        Data.registerValues.put(currentCycle, newRegisterValues);
        Data.memoryValues.put(currentCycle, newMemoryValues);

        Integer category = currentInstruction.category;
        Integer rd = currentInstruction.rd;
        Integer rs1 = currentInstruction.rs1;
        Integer rs2 = currentInstruction.rs2;
        Integer immediate = currentInstruction.immediate;
        Integer lastImmediate = currentInstruction.lastImmediate;
        String binaryInstruction = currentInstruction.binaryInstruction;

        Data.programCounterValues.put(currentCycle,programCounter);

        if(category == 2 || category == 3){
            if(operation == "add"){
                Integer rs1Value = Data.registerValues.get(currentCycle).get(rs1);
                Integer rs2Value = Data.registerValues.get(currentCycle).get(rs2);

                Data.registerValues.get(currentCycle).put(rd,rs1Value+rs2Value);
            }
            else if(operation == "sub"){
                Integer rs1Value = Data.registerValues.get(currentCycle).get(rs1);
                Integer rs2Value = Data.registerValues.get(currentCycle).get(rs2);

                Data.registerValues.get(currentCycle).put(rd,rs1Value-rs2Value);
            }
            else if(operation == "and"){
                Integer rs1Value = Data.registerValues.get(currentCycle).get(rs1);
                Integer rs2Value = Data.registerValues.get(currentCycle).get(rs2);

                Data.registerValues.get(currentCycle).put(rd,rs1Value & rs2Value);
            }
            else if(operation == "or"){
                Integer rs1Value = Data.registerValues.get(currentCycle).get(rs1);
                Integer rs2Value = Data.registerValues.get(currentCycle).get(rs2);

                Data.registerValues.get(currentCycle).put(rd,rs1Value | rs2Value);
            }
            else if(operation == "addi"){
                Integer rs1Value = Data.registerValues.get(currentCycle).get(rs1);
                Data.registerValues.get(currentCycle).put(rd,rs1Value + lastImmediate);
            }
            else if(operation == "andi"){
                Integer rs1Value = Data.registerValues.get(currentCycle).get(rs1);
                Data.registerValues.get(currentCycle).put(rd,rs1Value & lastImmediate);
            }
            else if(operation == "ori"){
                Integer rs1Value = Data.registerValues.get(currentCycle).get(rs1);
                Data.registerValues.get(currentCycle).put(rd,rs1Value | lastImmediate);
            }
            else if(operation == "slli"){
                Integer rs1Value = Data.registerValues.get(currentCycle).get(rs1);
                Data.registerValues.get(currentCycle).put(rd,rs1Value << lastImmediate);
            }
            else if(operation == "sra"){
                Integer rs1Value = Data.registerValues.get(currentCycle).get(rs1);
                Data.registerValues.get(currentCycle).put(rd,rs1Value >> lastImmediate);
            }
            else{
                Integer rs1Value = Data.registerValues.get(currentCycle).get(rs1);
                Integer memoryAddress = rs1Value + lastImmediate;
                Integer memoryValue = Data.memoryValues.get(currentCycle).get(memoryAddress);
                Data.registerValues.get(currentCycle).put(rd,memoryValue);
            }
            programCounter = programCounter + 4;
            currentCycle = currentCycle + 1;
            execute();
        }
        else if(category == 1){
            String offsetString = binaryInstruction.substring(0,7) + binaryInstruction.substring(20,25);
            Integer offsetInteger = Integer.parseInt(offsetString,2);
            Integer offsetIntegerFinal = offsetInteger << 1;
            
            Integer rs1Value = Data.registerValues.get(currentCycle).get(rs1);
            Integer rs2Value = Data.registerValues.get(currentCycle).get(rs2);

            if(operation == "beq"){
                if(rs1Value == rs2Value){
                    programCounter = programCounter + offsetIntegerFinal;
                }
                else{
                    programCounter = programCounter + 4;
                }
            }
            else if(operation == "bne"){
                if(rs1Value != rs2Value){
                    programCounter = programCounter + offsetIntegerFinal;
                }
                else{
                    programCounter = programCounter + 4;
                }
            }
            else if(operation == "blt"){
                if(rs1Value < rs2Value){
                    programCounter = programCounter + offsetIntegerFinal;
                }
                else{
                    programCounter = programCounter + 4;
                }
            }
            else{
                Integer memoryAddress = rs2Value + offsetInteger;
                Data.memoryValues.get(currentCycle).put(memoryAddress, rs1Value);
                programCounter = programCounter + 4;
            }
            currentCycle = currentCycle + 1;
            execute();
        }
        else{
            if(operation == "jal"){
                Data.registerValues.get(currentCycle).put(rd,programCounter+4);
                lastImmediate = lastImmediate << 1;
                programCounter = programCounter + lastImmediate;
                currentCycle = currentCycle + 1;
                execute();
            }
            else{
                return;
            }
        }
    }
}


class GenerateOutputFiles{
    public void generateDisassemblyFile() throws java.io.IOException{
        FileWriter writer = new FileWriter("disassembly.txt");
        Integer programCounter = 256;
        Integer instructionListSize = InstructionList.instructions.size();
        for(int i=0;i<instructionListSize;i++){
            Instruction currentInstruction = InstructionList.instructions.get(programCounter);
            String operation = currentInstruction.operation;
            Integer category = currentInstruction.category;
            Integer rd = currentInstruction.rd;
            Integer rs1 = currentInstruction.rs1;
            Integer rs2 = currentInstruction.rs2;
            Integer immediate = currentInstruction.immediate;
            Integer lastImmediate = currentInstruction.lastImmediate;
            String binaryInstruction = currentInstruction.binaryInstruction;

            String riscInstruction;

            if(category == 1){
                if(operation == "beq" || operation == "bne" || operation == "blt"){
                    riscInstruction = operation + " x" + rs1 + ", x" + rs2 + ", #" + immediate;
                }
                else{
                    String offsetString = binaryInstruction.substring(0,7) + binaryInstruction.substring(20,25);
                    Integer offsetInteger = Integer.parseInt(offsetString,2);
                    riscInstruction = operation + " x" + rs1 + ", " + offsetInteger + "(x" + rs2 + ")";
                }
            }
            else if(category == 2){
                riscInstruction = operation + " x" + rd + ", x" + rs1 + ", x" + rs2;
            }
            else if(category == 3){
                if(operation != "lw"){
                    riscInstruction = operation + " x" + rd + ", x" + rs1 + ", #" + lastImmediate;
                }
                else{
                    riscInstruction = operation + " x" + rd + ", " + lastImmediate + "(x" + rs1 + ")";
                }
            }
            else{
                if(operation == "jal"){
                    riscInstruction = operation + " x" + rd + ", #" + lastImmediate;
                }
                else{
                    riscInstruction = operation;
                }
            }
            writer.write(binaryInstruction + "\t" + programCounter + "\t" + riscInstruction + "\n");
            Data.riscInstructions.put(programCounter,riscInstruction);
            programCounter = programCounter + 4;
        }

        Integer totalMemorySize = Data.initialMemoryBinaryEncoding.size();
        for(int i=0;i<totalMemorySize;i++){
            String binaryInstruction = Data.initialMemoryBinaryEncoding.get(programCounter);
            Integer memoryVal = Data.memoryValues.get(0).get(programCounter);
            writer.write(binaryInstruction + "\t" + programCounter + "\t" + memoryVal + "\n");
            programCounter = programCounter + 4;
        }
        writer.close();
    }

    public void generateSimulationFile() throws java.io.IOException{
        FileWriter writer = new FileWriter("simulation.txt");
        Integer numCycles = Data.programCounterValues.size();
        for(int i=1;i<=numCycles;i++){
            writer.write("--------------------\n");
            Integer programCounter = Data.programCounterValues.get(i);
            String riscInstruction = Data.riscInstructions.get(programCounter);
            writer.write("Cycle " + i + ":" + "\t" + programCounter + "\t" + riscInstruction + "\n");
            writer.write("Registers\n");
            String registerLine = "x00:" + "\t";
            for(int j=0;j<32;j++){
                if(j==8){
                    registerLine = registerLine.trim();
                    writer.write(registerLine + "\n");
                    registerLine = "x08:" + "\t";
                }
                else if(j==16){
                    registerLine = registerLine.trim();
                    writer.write(registerLine + "\n");
                    registerLine = "x16:" + "\t";
                }
                else if(j==24){
                    registerLine = registerLine.trim();
                    writer.write(registerLine + "\n");
                    registerLine = "x24:" + "\t";
                }
                registerLine = registerLine + Data.registerValues.get(i).get(j) + "\t";
            }
            registerLine = registerLine.trim();
            writer.write(registerLine + "\n");
            writer.write("Data\n");

            Integer currentMemoryAddress = 256 + 4*InstructionList.instructions.size();
            Integer numMemoryAddress = Data.memoryValues.get(i).size();
            String memoryLine = currentMemoryAddress + ":" + "\t";
            for(int j=0;j<numMemoryAddress;j++){
                if(j%8==0 && j!=0){
                    memoryLine = memoryLine.trim();
                    writer.write(memoryLine + "\n");
                    memoryLine = currentMemoryAddress + ":" + "\t";
                }
                memoryLine += Data.memoryValues.get(i).get(currentMemoryAddress) + "\t";
                currentMemoryAddress = currentMemoryAddress + 4;
            }
            memoryLine = memoryLine.trim();
            if (i != numCycles) writer.write(memoryLine + "\n");
            else writer.write(memoryLine);
        }
        writer.close();
    }
}