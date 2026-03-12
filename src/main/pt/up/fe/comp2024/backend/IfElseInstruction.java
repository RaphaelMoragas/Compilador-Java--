package pt.up.fe.comp2024.backend;

import org.specs.comp.ollir.BinaryOpInstruction;
import org.specs.comp.ollir.Instruction;
import org.specs.comp.ollir.InstructionType;

import java.util.List;

public class IfElseInstruction extends Instruction {
    private final BinaryOpInstruction condition;
    private final List<Instruction> thenInstructions;
    private final List<Instruction> elseInstructions;

    public IfElseInstruction(BinaryOpInstruction condition, List<Instruction> thenInstructions, List<Instruction> elseInstructions) {
        super(InstructionType.BRANCH);
        this.condition = condition;
        this.thenInstructions = thenInstructions;
        this.elseInstructions = elseInstructions;
    }
    public BinaryOpInstruction getCondition() {
        return condition;
    }

    public List<Instruction> getThenInstructions() {
        return thenInstructions;
    }

    public List<Instruction> getElseInstructions() {
        return elseInstructions;
    }


}