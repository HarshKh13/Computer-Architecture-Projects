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

class AllInstructionStatus{
    Instruction ifUnitWaiting;
    Instruction ifUnitExecuted;
    List<Instruction> preIssueQueueInstruction;
    List<Instruction> preALU1Instruction;
    Instruction preALU2Instruction;
    Instruction preALU3Instruction;
    Instruction preMEMInstruction;
    Instruction postALU2Instruction;
    Instruction postALU3Instruction;
    Instruction postMEMInstruction;

    public AllInstructionStatus(
                                Instruction ifUnitWaiting,
                                Instruction ifUnitExecuted,
                                List<Instruction> preIssueQueueInstruction,
                                List<Instruction> preALU1Instruction,
                                Instruction preALU2Instruction,
                                Instruction preALU3Instruction,
                                Instruction preMEMInstruction,
                                Instruction postALU2Instruction,
                                Instruction postALU3Instruction,
                                Instruction postMEMInstruction
        ){
            
            this.ifUnitWaiting = ifUnitWaiting;
            this.ifUnitExecuted = ifUnitExecuted;
            this.preIssueQueueInstruction = preIssueQueueInstruction;
            this.preALU1Instruction = preALU1Instruction;
            this.preALU2Instruction = preALU2Instruction;
            this.preALU3Instruction = preALU3Instruction;
            this.preMEMInstruction = preMEMInstruction;
            this.postALU2Instruction = postALU2Instruction;
            this.postALU3Instruction = postALU3Instruction;
            this.preMEMInstruction = preMEMInstruction;
    }

}

class Data{
    public static Map<Integer,Map<Integer,Integer>> registerValues = new HashMap<>();
    public static Map<Integer,Map<Integer,Boolean>> registerOccupancy = new HashMap<>();
    public static Map<Integer,Map<Integer,Integer>> memoryValues = new HashMap<>();
    public static Map<Integer, Integer> programCounterValues = new HashMap<>();
    public static Map<Integer, String> riscInstructions = new HashMap<>();
    public static Map<Integer, String> initialMemoryBinaryEncoding = new HashMap<>();
    public static Map<Integer, AllInstructionStatus> instructionStatusAtClockCycle = new HashMap<>();
    public static Map<Integer, Boolean> registerOccupancyForBranchInstructions = new HashMap<>();
    
    private static Map<Integer, Integer> initialRegisterValues = new HashMap<>();
    private static Map<Integer, Boolean> initialRegisterOccupancy = new HashMap<>();
    static{
        for(int i=0;i<32;i++){
            initialRegisterValues.put(i,0);
            initialRegisterOccupancy.put(i,false);
            registerOccupancyForBranchInstructions.put(i, false);
        }
        registerValues.put(1,initialRegisterValues);
        registerOccupancy.put(1,initialRegisterOccupancy);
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
        opcodeMappingCategory3.put("00011", "sll");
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

/////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

class PreIssueAndPreALUStructure{
    Instruction instruction;
    Integer clockCycle;

    public PreIssueAndPreALUStructure(Instruction instruction, Integer clockCycle){
        this.instruction = instruction;
        this.clockCycle = clockCycle;
    }
}

class PreIssueStructure extends PreIssueAndPreALUStructure{
    public PreIssueStructure(Instruction instruction, Integer clockCycle){
        super(instruction, clockCycle);
    }
}

class PreALU1Structure extends PreIssueAndPreALUStructure{
    public PreALU1Structure(Instruction instruction, Integer clockCycle){
        super(instruction, clockCycle);
    }
}

class PreALU2Structure extends PreIssueAndPreALUStructure{
    public PreALU2Structure(Instruction instruction, Integer clockCycle){
        super(instruction, clockCycle);
    }
}

class PreALU3Structure extends PreIssueAndPreALUStructure{
    public PreALU3Structure(Instruction instruction, Integer clockCycle){
        super(instruction, clockCycle);
    }
}

/////////////////////////////////////////////////////////////////////////////////////////////////////////////////////


class PostALUStructure{
    Integer result;
    Instruction instruction;
    Integer clockCycle;

    public PostALUStructure(Instruction instruction, Integer result, Integer clockCycle){
        this.result = result;
        this.instruction = instruction;
        this.clockCycle = clockCycle;
    }
}

class PreMEMQueueStructure{
    Integer memoryAddress;
    Instruction instruction;
    Integer clockCycle;

    public PreMEMQueueStructure(Instruction instruction, Integer memoryAddress, Integer clockCycle) {
        this.memoryAddress = memoryAddress;
        this.instruction = instruction;
        this.clockCycle = clockCycle;
    }
}

class PostALU2QueueStructure extends PostALUStructure {
    public PostALU2QueueStructure(Instruction instruction, Integer result, Integer clockCycle) {
        super(instruction, result, clockCycle);
    }
}

class PostALU3QueueStructure extends PostALUStructure{
    public PostALU3QueueStructure(Instruction instruction, Integer result, Integer clockCycle) {
        super(instruction, result, clockCycle);
    }
}


/////////////////////////////////////////////////////////////////////////////////////////////////////////////////////


class PostMEMStructure{
    Instruction instruction;
    Integer destinationRegisterId;
    Integer memoryValue;
    Integer clockCycle;

    public PostMEMStructure(Instruction instruction, Integer destinationRegisterId, Integer memoryValue, Integer clockCycle){
        this.instruction = instruction;
        this.destinationRegisterId = destinationRegisterId;
        this.memoryValue = memoryValue;
        this.clockCycle = clockCycle;
    }
}



class InstructionExecution{

    public static Integer branchEqualInstruction(Integer rs1Value, Integer rs2Value, Integer programCounter, Integer offsetInteger){
        Integer nextProgramCounter = null;
        if(rs1Value == rs2Value){nextProgramCounter = programCounter + offsetInteger;}
        else{nextProgramCounter = programCounter + 4;}
        return nextProgramCounter;
    }

    public static Integer branchNotEqualInstruction(Integer rs1Value, Integer rs2Value, Integer programCounter, Integer offsetInteger){
        Integer nextProgramCounter = null;
        if(rs1Value != rs2Value){nextProgramCounter = programCounter + offsetInteger;}
        else{nextProgramCounter = programCounter + 4;}
        return nextProgramCounter;
    }

    public static Integer branchLessThanInstruction(Integer rs1Value, Integer rs2Value, Integer programCounter, Integer offsetInteger){
        Integer nextProgramCounter = null;
        if(rs1Value < rs2Value){nextProgramCounter = programCounter + offsetInteger;}
        else{nextProgramCounter = programCounter + 4;}
        return nextProgramCounter;
    }

    public static Integer jalInstruction(Integer clockCycle, Integer rd, Integer programCounter, Integer lastImmediate){
        Data.registerValues.get(clockCycle).put(rd,programCounter+4);
        lastImmediate = lastImmediate << 1;
        Integer nextProgramCounter = programCounter + lastImmediate;
        return nextProgramCounter;
    }

    public static boolean areRegistersAvailable(Integer clockCycle, Integer... registers){
        Map<Integer, Boolean> currentOccupancy = Data.registerOccupancy.get(clockCycle);
        for (Integer reg : registers) {
            if (currentOccupancy.get(reg)) {
                return false; 
            }
        }
        return true;
    }

}



class Pipeline{
    ArrayDeque<PreIssueStructure> preIssueQueue = new ArrayDeque<>();
    private Integer maxPreIssueQueueEntries = 4;
    public Integer currentProgramCounter = 256;
    private List<String> branchInstructions = Arrays.asList("jal","beq","bne","blt");
    public Integer currentClockCycle = 1;
    public boolean isBreakInstructionEncountered = false;
    public boolean fetchSecondInstruction = true;

    Queue<PreALU1Structure> preALU1Queue = new LinkedList<>();
    Queue<PreALU2Structure> preALU2Queue = new LinkedList<>();
    Queue<PreALU3Structure> preALU3Queue = new LinkedList<>();

    private Integer maxPreALU1QueueEntries = 2;
    private Integer maxPreALU2QueueEntries = 1;
    private Integer maxPreALU3QueueEntries = 1;

    private List<String> alu1Instructions = Arrays.asList("lw", "sw");
    private List<String> alu2Instructions = Arrays.asList("add", "sub", "addi");
    private List<String> alu3Instructions = Arrays.asList("and", "or", "andi", "ori", "sll", "sra");
 
    Queue<PreMEMQueueStructure> preMEMQueue = new LinkedList<>();
    Queue<PostALU2QueueStructure> postALU2Queue = new LinkedList<>();
    Queue<PostALU3QueueStructure> postALU3Queue = new LinkedList<>();

    public Queue<PostMEMStructure> postMEMQueue = new LinkedList<>();

    public void incrementClockClycle(){
        currentClockCycle += 1;
    }

    public void initialiseInstructionStatusAtClockCycle(){
        List<Instruction> preIssueQueueInstruction = new ArrayList<>();
        for(int i=0;i<maxPreIssueQueueEntries;i++){
            preIssueQueueInstruction.add(null);
        }
        List<Instruction> preALU1Instruction = new ArrayList<>();
        for(int i=0;i<maxPreALU1QueueEntries;i++){
            preALU1Instruction.add(null);
        }
        AllInstructionStatus allInstructionStatus = new AllInstructionStatus(null, null, preIssueQueueInstruction, preALU1Instruction,
                                                                            null, null, null, null, null, null);
        Data.instructionStatusAtClockCycle.put(currentClockCycle,allInstructionStatus);
    }

    public void updateInstructionStatusAtClockCycle(){
        AllInstructionStatus allInstructionStatus = Data.instructionStatusAtClockCycle.get(currentClockCycle);

        Iterator<PreIssueStructure> preIssueIterator = preIssueQueue.iterator();
        Integer index = 0;
        while(preIssueIterator.hasNext()){
            allInstructionStatus.preIssueQueueInstruction.set(index, preIssueIterator.next().instruction);
            index += 1;
        }  

        index=0;
        Iterator<PreALU1Structure> preALUIterator =  preALU1Queue.iterator();
        while(preALUIterator.hasNext()){
            allInstructionStatus.preALU1Instruction.set(index, preALUIterator.next().instruction);
            index += 1;
        } 

        if(preALU2Queue.peek()!=null){allInstructionStatus.preALU2Instruction = preALU2Queue.peek().instruction;}
        if(preALU3Queue.peek()!=null){allInstructionStatus.preALU3Instruction = preALU3Queue.peek().instruction;}
        if(preMEMQueue.peek()!=null){allInstructionStatus.preMEMInstruction = preMEMQueue.peek().instruction;}
        if(postALU2Queue.peek()!=null){allInstructionStatus.postALU2Instruction = postALU2Queue.peek().instruction;}
        if(postALU3Queue.peek()!=null){allInstructionStatus.postALU3Instruction = postALU3Queue.peek().instruction;}
        if(postMEMQueue.peek()!=null){allInstructionStatus.postMEMInstruction = postMEMQueue.peek().instruction;}

        Data.instructionStatusAtClockCycle.put(currentClockCycle, allInstructionStatus);
    }

    class FetchDecodeFunctionalUnit{

        public void insertInstructionInPreIssueQueue(){
            if(InstructionList.instructions.get(currentProgramCounter).operation == "break"){isBreakInstructionEncountered = true;}
            if(preIssueQueue.size()<maxPreIssueQueueEntries){
                PreIssueStructure preIssueStructure = new PreIssueStructure(InstructionList.instructions.get(currentProgramCounter), currentClockCycle);
                preIssueQueue.add(preIssueStructure);
                calculateNextProgramCounter();
            }
            if(fetchSecondInstruction){
                if(preIssueQueue.size()<maxPreIssueQueueEntries){
                    PreIssueStructure preIssueStructure = new PreIssueStructure(InstructionList.instructions.get(currentProgramCounter), currentClockCycle);
                    preIssueQueue.add(preIssueStructure);
                    calculateNextProgramCounter();
                }
            }
        }

        public void calculateNextProgramCounter(){
            PreIssueStructure preIssueStructure = preIssueQueue.peekLast();
            Instruction instruction = preIssueStructure.instruction;
            String operation = instruction.operation;

            if(operation == "break"){
                preIssueQueue.removeLast();
                AllInstructionStatus allInstructionStatus = Data.instructionStatusAtClockCycle.get(currentClockCycle);
                allInstructionStatus.ifUnitExecuted = instruction;
                Data.instructionStatusAtClockCycle.put(currentClockCycle, allInstructionStatus);
                fetchSecondInstruction = false;
            }
            else{
                if(branchInstructions.contains(operation)){
                    preIssueQueue.removeLast();
                    String offsetString = instruction.binaryInstruction.substring(0,7) + instruction.binaryInstruction.substring(20,25);
                    Integer offsetInteger = Integer.parseInt(offsetString,2);
                    offsetInteger = offsetInteger << 1;

                    Integer rs1Value = Data.registerValues.get(currentClockCycle).get(instruction.rs1);
                    Integer rs2Value = Data.registerValues.get(currentClockCycle).get(instruction.rs2);

                    Boolean rs1Occupancy = Data.registerOccupancy.get(currentClockCycle).get(instruction.rs1);
                    Boolean rs2Occupancy = Data.registerOccupancy.get(currentClockCycle).get(instruction.rs2);

                    Boolean rs1OccupancyBranchInstruction = Data.registerOccupancyForBranchInstructions.get(instruction.rs1);
                    Boolean rs2OccupancyBranchInstruction = Data.registerOccupancyForBranchInstructions.get(instruction.rs2);

                    
                    if(operation == "jal"){
                        if(!Data.registerOccupancy.get(currentClockCycle).get(instruction.rd)){
                            currentProgramCounter = InstructionExecution.jalInstruction(currentClockCycle, instruction.rd, currentProgramCounter, instruction.lastImmediate);
                            AllInstructionStatus allInstructionStatus = Data.instructionStatusAtClockCycle.get(currentClockCycle);
                            allInstructionStatus.ifUnitExecuted = instruction;
                            Data.instructionStatusAtClockCycle.put(currentClockCycle, allInstructionStatus);
                            fetchSecondInstruction = false;
                        }
                    }
                    else{
                        if(!rs1Occupancy && !rs2Occupancy && !rs1OccupancyBranchInstruction && !rs2OccupancyBranchInstruction){
                            if(operation == "beq"){
                                currentProgramCounter = InstructionExecution.branchEqualInstruction(rs1Value, rs2Value, currentProgramCounter, offsetInteger);}
                            else if(operation == "bne"){
                                currentProgramCounter = InstructionExecution.branchNotEqualInstruction(rs1Value, rs2Value, currentProgramCounter, offsetInteger);
                            }
                            else{
                                currentProgramCounter = InstructionExecution.branchLessThanInstruction(rs1Value, rs2Value, currentProgramCounter, offsetInteger);
                            }
                            AllInstructionStatus allInstructionStatus = Data.instructionStatusAtClockCycle.get(currentClockCycle);
                            allInstructionStatus.ifUnitExecuted = instruction;
                            Data.instructionStatusAtClockCycle.put(currentClockCycle, allInstructionStatus);
                            fetchSecondInstruction = false;
                        }
                        else{
                            AllInstructionStatus allInstructionStatus = Data.instructionStatusAtClockCycle.get(currentClockCycle);
                            allInstructionStatus.ifUnitWaiting = instruction;
                            Data.instructionStatusAtClockCycle.put(currentClockCycle, allInstructionStatus);
                        }
                    }
                }
                else{
                    if(instruction.rd != instruction.rs1 && instruction.rd != instruction.rs2 && instruction.rd != null){
                        Data.registerOccupancy.get(currentClockCycle).put(instruction.rd,true);
                    }
                    if(instruction.rd != null){Data.registerOccupancyForBranchInstructions.put(instruction.rd, true);}
                    currentProgramCounter = currentProgramCounter + 4;
                }
            }
        }
    }


    class IssueFunctionalUnit{
        public void issueInstructionInPreALU1Queue(){
            Iterator<PreIssueStructure> iterator = preIssueQueue.iterator();
            
            while(iterator.hasNext()){
                if(preALU1Queue.size()<maxPreALU1QueueEntries){
                    PreIssueStructure preIssueStructure = iterator.next();
                    Instruction instruction = preIssueStructure.instruction;
                    Integer clockCycle = preIssueStructure.clockCycle;

                    if(clockCycle != currentClockCycle && alu1Instructions.contains(instruction.operation)){
                        if(instruction.operation == "lw"){
                            Integer rs1 = instruction.rs1;
                            Integer rd = instruction.rd;
                            boolean isRegisterAvailable = InstructionExecution.areRegistersAvailable(currentClockCycle, rs1);

                            if(isRegisterAvailable){
                                PreALU1Structure preALU1Value = new PreALU1Structure(instruction, currentClockCycle);
                                preALU1Queue.add(preALU1Value);
                                iterator.remove();
                                if(instruction.rd != null){Data.registerOccupancy.get(currentClockCycle).put(instruction.rd,true);}
                                break;
                            }
                            else{continue;}
                        }
                        else{
                            Integer rs1 = instruction.rs1;
                            Integer rs2 = instruction.rs2;
                            boolean isRegisterAvailable = InstructionExecution.areRegistersAvailable(currentClockCycle, rs1, rs2);

                            if(isRegisterAvailable){
                                PreALU1Structure preALU1Value = new PreALU1Structure(instruction, currentClockCycle);
                                preALU1Queue.add(preALU1Value);
                                iterator.remove();
                                if(instruction.rd != null){Data.registerOccupancy.get(currentClockCycle).put(instruction.rd,true);}
                                break;
                            }
                            else{continue;}
                        }
                    }
                }
                else{break;}
            }
        }

        public void issueInstructionInPreALU2Queue(){
            Iterator<PreIssueStructure> iterator = preIssueQueue.iterator();

            while(iterator.hasNext()){
                if(preALU2Queue.size()<maxPreALU2QueueEntries){
                    PreIssueStructure preIssueStructure = iterator.next();
                    Instruction instruction = preIssueStructure.instruction;
                    Integer clockCycle = preIssueStructure.clockCycle;

                    if(clockCycle != currentClockCycle && alu2Instructions.contains(instruction.operation)){
                        if(instruction.operation == "add" || instruction.operation == "sub"){
                            Integer rs1 = instruction.rs1;
                            Integer rs2 = instruction.rs2;
                            boolean isRegisterAvailable = InstructionExecution.areRegistersAvailable(currentClockCycle, rs1, rs2);

                            if(isRegisterAvailable){
                                PreALU2Structure preALU2Value = new PreALU2Structure(instruction, currentClockCycle);
                                preALU2Queue.add(preALU2Value);
                                iterator.remove();
                                if(instruction.rd !=null){Data.registerOccupancy.get(currentClockCycle).put(instruction.rd,true);}
                                break;
                            }
                            else{continue;}
                        }
                        else{
                            Integer rs1 = instruction.rs1;
                            boolean isRegisterAvailable = InstructionExecution.areRegistersAvailable(currentClockCycle, rs1);

                            if(isRegisterAvailable){
                                PreALU2Structure preALU2Value = new PreALU2Structure(instruction, currentClockCycle);
                                preALU2Queue.add(preALU2Value);
                                iterator.remove();
                                if(instruction.rd !=null){Data.registerOccupancy.get(currentClockCycle).put(instruction.rd,true);}
                                break;
                            }
                            else{continue;}
                        }
                    }
                }
                else{break;}
            }
        }

        public void issueInstructionInPreALU3Queue(){
            Iterator<PreIssueStructure> iterator = preIssueQueue.iterator();

            while(iterator.hasNext()){
                if(preALU3Queue.size()<maxPreALU3QueueEntries){
                    PreIssueStructure preIssueStructure = iterator.next();
                    Instruction instruction = preIssueStructure.instruction;
                    Integer clockCycle = preIssueStructure.clockCycle;

                    if(clockCycle != currentClockCycle && alu3Instructions.contains(instruction.operation)){
                        if(instruction.operation == "and" || instruction.operation == "or"){
                            Integer rs1 = instruction.rs1;
                            Integer rs2 = instruction.rs2;
                            boolean isRegisterAvailable = InstructionExecution.areRegistersAvailable(currentClockCycle, rs1, rs2);

                            if(isRegisterAvailable){
                                PreALU3Structure preALU3Value = new PreALU3Structure(instruction, currentClockCycle);
                                preALU3Queue.add(preALU3Value);
                                iterator.remove();
                                if(instruction.rd !=null){Data.registerOccupancy.get(currentClockCycle).put(instruction.rd,true);}
                                break;
                            }
                            else{continue;}
                        }
                        else{
                            Integer rs1 = instruction.rs1;
                            boolean isRegisterAvailable = InstructionExecution.areRegistersAvailable(currentClockCycle, rs1);

                            if(isRegisterAvailable){
                                PreALU3Structure preALU3Value = new PreALU3Structure(instruction, currentClockCycle);
                                preALU3Queue.add(preALU3Value);
                                iterator.remove();
                                if(instruction.rd !=null){Data.registerOccupancy.get(currentClockCycle).put(instruction.rd,true);}
                                break;
                            }
                            else{continue;}
                        }
                    }
                }
                else{break;}
            }
        }
    }


    class ALUFunctionalUnit{
        
        public void alu1(){
            if(!preALU1Queue.isEmpty()){
                PreALU1Structure preALU1Value = preALU1Queue.peek();
                Instruction instruction = preALU1Value.instruction;
                Integer clockCycle = preALU1Value.clockCycle;

                if(clockCycle != currentClockCycle){
                    preALU1Queue.remove();

                    Integer memoryAddress = null;
                    
                    if(instruction.operation == "lw"){
                        Integer rs1 = instruction.rs1;
                        Integer lastImmediate = instruction.lastImmediate;

                        Integer rs1Value = Data.registerValues.get(currentClockCycle).get(rs1);
                        memoryAddress = rs1Value + lastImmediate;
                    }
                    else{
                        String offsetString = instruction.binaryInstruction.substring(0,7) + instruction.binaryInstruction.substring(20,25);
                        Integer offsetInteger = Integer.parseInt(offsetString,2);

                        Integer rs2 = instruction.rs2;
                        Integer rs2Value = Data.registerValues.get(currentClockCycle).get(rs2);

                        memoryAddress = rs2Value + offsetInteger;
                    }

                    PreMEMQueueStructure preMEMQueueValue = new PreMEMQueueStructure(instruction, memoryAddress, currentClockCycle);
                    preMEMQueue.add(preMEMQueueValue);
                }
            }
        }

        public void alu2(){
            if(!preALU2Queue.isEmpty()){
                PreALU2Structure preALU2Value = preALU2Queue.peek();
                Instruction instruction = preALU2Value.instruction;
                Integer clockCycle = preALU2Value.clockCycle;

                if(clockCycle != currentClockCycle){
                    preALU2Queue.remove();

                    Integer rs1 = instruction.rs1;
                    Integer rs2 = instruction.rs2;
                    Integer lastImmediate = instruction.lastImmediate;

                    Integer rs1Value = Data.registerValues.get(currentClockCycle).get(rs1);
                    Integer rs2Value = Data.registerValues.get(currentClockCycle).get(rs2);

                    Integer operationResult = null;

                    if(instruction.operation == "add"){operationResult = rs1Value + rs2Value;}
                    else if(instruction.operation == "sub"){operationResult = rs1Value - rs2Value;}
                    else{operationResult = rs1Value + lastImmediate;}

                    PostALU2QueueStructure postALU2Value = new PostALU2QueueStructure(instruction, operationResult, currentClockCycle);
                    postALU2Queue.add(postALU2Value);
                }
            }
        }

        public void alu3(){
            if(!preALU3Queue.isEmpty()){
                PreALU3Structure preALU3Value = preALU3Queue.peek();
                Instruction instruction = preALU3Value.instruction;
                Integer clockCycle = preALU3Value.clockCycle;

                if(clockCycle != currentClockCycle){
                    preALU3Queue.remove();

                    Integer rs1 = instruction.rs1;
                    Integer rs2 = instruction.rs2;
                    Integer lastImmediate = instruction.lastImmediate;

                    Integer rs1Value = Data.registerValues.get(currentClockCycle).get(rs1);
                    Integer rs2Value = Data.registerValues.get(currentClockCycle).get(rs2);

                    Integer operationResult = null;

                    if(instruction.operation == "and"){operationResult = rs1Value & rs2Value;}
                    else if(instruction.operation == "or"){operationResult = rs1Value | rs2Value;}
                    else if(instruction.operation == "andi"){operationResult = rs1Value & lastImmediate;}
                    else if(instruction.operation == "ori"){operationResult = rs1Value | lastImmediate;}
                    else if(instruction.operation == "sll"){operationResult = rs1Value << lastImmediate;}
                    else{operationResult = rs1Value >> lastImmediate;}

                    PostALU3QueueStructure postALU3Value = new PostALU3QueueStructure(instruction, operationResult, currentClockCycle);
                    postALU3Queue.add(postALU3Value);
                }
            }
        }
    }   

    class MEMFunctionalUnit{
        public void mem(){
            if(!preMEMQueue.isEmpty()){
                PreMEMQueueStructure preMEMQueueValue = preMEMQueue.peek();
                Integer memoryAddress = preMEMQueueValue.memoryAddress;
                Instruction instruction = preMEMQueueValue.instruction;
                Integer clockCycle = preMEMQueueValue.clockCycle;
                
                if(clockCycle != currentClockCycle){
                    preMEMQueue.remove();

                    if(instruction.operation == "lw"){
                        Integer memoryValue = Data.memoryValues.get(currentClockCycle).get(memoryAddress);
                        PostMEMStructure postMEMValue = new PostMEMStructure(instruction, instruction.rd, memoryValue, currentClockCycle);
                        postMEMQueue.add(postMEMValue);
                    }
                    else{
                        Integer rs1Value = Data.registerValues.get(currentClockCycle).get(instruction.rs1);
                        Data.memoryValues.get(currentClockCycle).put(memoryAddress, rs1Value);
                    }
                }
            }
        }
    }

    class WriteBackFunctionalUnit{
        public void writeBack(){
            if(!postMEMQueue.isEmpty()){
                PostMEMStructure postMEMValue = postMEMQueue.peek();

                Integer rd = postMEMValue.destinationRegisterId;
                Integer memoryValue = postMEMValue.memoryValue;
                Integer clockCycle = postMEMValue.clockCycle;

                if(clockCycle != currentClockCycle){
                    postMEMQueue.remove();
                    Data.registerValues.get(currentClockCycle).put(rd,memoryValue);
                    Data.registerOccupancy.get(currentClockCycle).put(rd,false);
                    Data.registerOccupancyForBranchInstructions.put(rd,false);
                }
            }
            if(!postALU2Queue.isEmpty()){
                PostALU2QueueStructure postALU2Value = postALU2Queue.peek();

                Instruction instruction = postALU2Value.instruction;
                Integer operationResult = postALU2Value.result;
                Integer clockCycle = postALU2Value.clockCycle;

                if(clockCycle != currentClockCycle){
                    postALU2Queue.remove();
                    Integer rd = instruction.rd;
                    Data.registerValues.get(currentClockCycle).put(rd,operationResult);
                    Data.registerOccupancy.get(currentClockCycle).put(rd,false);
                    Data.registerOccupancyForBranchInstructions.put(rd,false);
                }
            }
            if(!postALU3Queue.isEmpty()){
                PostALU3QueueStructure postALU3Value = postALU3Queue.peek();

                Instruction instruction = postALU3Value.instruction;
                Integer operationResult = postALU3Value.result;
                Integer clockCycle = postALU3Value.clockCycle;

                if(clockCycle != currentClockCycle){
                    postALU3Queue.remove();
                    Integer rd = instruction.rd;
                    Data.registerValues.get(currentClockCycle).put(rd,operationResult);
                    Data.registerOccupancy.get(currentClockCycle).put(rd,false);
                    Data.registerOccupancyForBranchInstructions.put(rd,false);
                }
            }
            updateRegisterAndMemoryValues();
        }
    }

    public void updateRegisterAndMemoryValues(){
        Map<Integer, Integer> previousRegisterValuesList = Data.registerValues.get(currentClockCycle);
        Map<Integer, Integer> newRegisterValues = new HashMap<>(previousRegisterValuesList);

        Map<Integer, Boolean> previousRegisterOccupancy = Data.registerOccupancy.get(currentClockCycle);
        Map<Integer, Boolean> newRegisterOccupancy = new HashMap<>(previousRegisterOccupancy);

        Map<Integer, Integer> previousMemoryValuesList = Data.memoryValues.get(currentClockCycle);
        Map<Integer, Integer> newMemoryValues = new HashMap<>(previousMemoryValuesList);

        Data.registerValues.put(currentClockCycle+1, newRegisterValues);
        Data.registerOccupancy.put(currentClockCycle+1, newRegisterOccupancy);
        Data.memoryValues.put(currentClockCycle+1, newMemoryValues);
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
        Data.memoryValues.put(1,initialMemoryValues);
    }

    public static void checkBreakEncountered(boolean isBreak){
        if(isBreak){
            breakEncountered = true;
        }
    }

    public void executeInstructions(){
        Pipeline pipeline = new Pipeline();

        Pipeline.FetchDecodeFunctionalUnit fetchDecodeUnit = pipeline.new FetchDecodeFunctionalUnit();
        Pipeline.IssueFunctionalUnit issueUnit = pipeline.new IssueFunctionalUnit();
        Pipeline.ALUFunctionalUnit aluUnit = pipeline.new ALUFunctionalUnit();
        Pipeline.MEMFunctionalUnit memUnit = pipeline.new MEMFunctionalUnit();
        Pipeline.WriteBackFunctionalUnit writeBackUnit = pipeline.new WriteBackFunctionalUnit();

        while(!pipeline.isBreakInstructionEncountered){
            pipeline.initialiseInstructionStatusAtClockCycle();
            fetchDecodeUnit.insertInstructionInPreIssueQueue();

            issueUnit.issueInstructionInPreALU1Queue();
            issueUnit.issueInstructionInPreALU2Queue();
            issueUnit.issueInstructionInPreALU3Queue();

            aluUnit.alu1();
            aluUnit.alu2();
            aluUnit.alu3();

            memUnit.mem();

            writeBackUnit.writeBack();

            pipeline.updateInstructionStatusAtClockCycle();
            pipeline.incrementClockClycle();
            pipeline.fetchSecondInstruction = true;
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
            Integer memoryVal = Data.memoryValues.get(1).get(programCounter);
            writer.write(binaryInstruction + "\t" + programCounter + "\t" + memoryVal + "\n");
            programCounter = programCounter + 4;
        }
        writer.close();
    }

    public void generateSimulationFile() throws java.io.IOException{
        FileWriter writer = new FileWriter("simulation.txt");
        Integer numCycles = Data.instructionStatusAtClockCycle.size();
        for(int i=1;i<=numCycles;i++){
            AllInstructionStatus allInstructionStatus = Data.instructionStatusAtClockCycle.get(i);
            writer.write("--------------------\n");
            writer.write("Cycle " + i + ":\n");
            writer.write("\n");
            writer.write("IF Unit:\n");
            writer.write("\t" + "Waiting:");
            if(allInstructionStatus.ifUnitWaiting != null){writer.write(" " + getRiscInstruction(allInstructionStatus.ifUnitWaiting) + "\n");}
            else{writer.write("\n");}
            writer.write("\t" + "Executed:");
            if(allInstructionStatus.ifUnitExecuted != null){writer.write(" " + getRiscInstruction(allInstructionStatus.ifUnitExecuted) + "\n");}
            else{writer.write("\n");}

            writer.write("Pre-Issue Queue:\n");
            for(int j=0;j<4;j++){
                writer.write("\t" + "Entry " + j + ":");
                if(allInstructionStatus.preIssueQueueInstruction.get(j) != null){
                    writer.write(" " + getRiscInstruction(allInstructionStatus.preIssueQueueInstruction.get(j)) + "\n");
                }
                else{writer.write("\n");}
            }

            writer.write("Pre-ALU1 Queue:\n");
            for(int j=0;j<2;j++){
                writer.write("\t" + "Entry " + j + ":");
                if(allInstructionStatus.preALU1Instruction.get(j) != null){
                    writer.write(" " + getRiscInstruction(allInstructionStatus.preALU1Instruction.get(j)) + "\n");
                }
                else{writer.write("\n");}
            }
            writer.write("Pre-MEM Queue:");
            if(allInstructionStatus.preMEMInstruction != null){writer.write(" " + getRiscInstruction(allInstructionStatus.preMEMInstruction) + "\n");}
            else{writer.write("\n");}
            writer.write("Post-MEM Queue:");
            if(allInstructionStatus.postMEMInstruction != null){writer.write(" " + getRiscInstruction(allInstructionStatus.postMEMInstruction) + "\n");}
            else{writer.write("\n");}
            writer.write("Pre-ALU2 Queue:");
            if(allInstructionStatus.preALU2Instruction != null){writer.write(" " + getRiscInstruction(allInstructionStatus.preALU2Instruction) + "\n");}
            else{writer.write("\n");}
            writer.write("Post-ALU2 Queue:");
            if(allInstructionStatus.postALU2Instruction != null){writer.write(" " + getRiscInstruction(allInstructionStatus.postALU2Instruction) + "\n");}
            else{writer.write("\n");}
            writer.write("Pre-ALU3 Queue:");
            if(allInstructionStatus.preALU3Instruction != null){writer.write(" " + getRiscInstruction(allInstructionStatus.preALU3Instruction) + "\n");}
            else{writer.write("\n");}
            writer.write("Post-ALU3 Queue:");
            if(allInstructionStatus.postALU3Instruction != null){writer.write(" " + getRiscInstruction(allInstructionStatus.postALU3Instruction) + "\n");}
            else{writer.write("\n");}

            writer.write("\n");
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

    public String getRiscInstruction(Instruction instruction){
        String operation = instruction.operation;
        Integer category = instruction.category;
        Integer rd = instruction.rd;
        Integer rs1 = instruction.rs1;
        Integer rs2 = instruction.rs2;
        Integer immediate = instruction.immediate;
        Integer lastImmediate = instruction.lastImmediate;
        String binaryInstruction = instruction.binaryInstruction;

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
        riscInstruction = "[" + riscInstruction + "]";
        return riscInstruction;
    }
}