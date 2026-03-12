package pt.up.fe.comp2024.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.tree.TreeNode;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.specs.util.classmap.FunctionClassMap;
import pt.up.fe.specs.util.exceptions.NotImplementedException;
import pt.up.fe.specs.util.utilities.StringLines;

import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import static java.lang.Integer.parseInt;


/**
 * Generates Jasmin code from an OllirResult.
 * <p>
 * One JasminGenerator instance per OllirResult.
 */
public class JasminGenerator {

    private static final String NL = "\n";
    private static final String TAB = "   ";
    private final OllirResult ollirResult;
    List<Report> reports;
    StringBuilder code;
    Method currentMethod;
    private final FunctionClassMap<TreeNode, String> generators;
    private static int currentStackDepth;
    private static int maxStackDepth;
    private final ClassUnit classUnit;


    public JasminGenerator(OllirResult ollirResult) {
        this.ollirResult = ollirResult;
        this.classUnit = ollirResult.getOllirClass();
        reports = new ArrayList<>();
        code = null;
        currentMethod = null;



        this.generators = new FunctionClassMap<>();
        this.generators.put(ClassUnit.class, this::generateClassUnit);
        this.generators.put(Method.class, this::generateMethod);
        this.generators.put(AssignInstruction.class, this::generateAssign);
        this.generators.put(SingleOpInstruction.class, this::generateSingleOp);
        this.generators.put(LiteralElement.class, this::generateLiteral);
        this.generators.put(Operand.class, this::generateOperand);
        this.generators.put(BinaryOpInstruction.class, this::generateBinaryOp);
        this.generators.put(ReturnInstruction.class, this::generateReturn);
        this.generators.put(PutFieldInstruction.class, this::genPut);
        this.generators.put(GetFieldInstruction.class, this::genGet);
        this.generators.put(CallInstruction.class, this::genCall);
        this.generators.put(IfElseInstruction.class, this::generateConditionalBranch);

    }

    // ============================================== STACK/AUXILIARY FUNCTIONS ==============================================
/*
TO PASS LIMITS LOCALS NOT 99 TEST
- We check if method is static or not.
- iterate over the instructions to find assign instruction instances.
- for each assignInstruction we check the index of the local variable
- set of maxLocalindex + 1 to compensate 0-based index


 */

    private String generateInstruction(Instruction instruction) {
        return generators.apply(instruction);
    }

    // stack functions for test
    private static void updateStackDepth(int change) {
        currentStackDepth += change;
        if (currentStackDepth > maxStackDepth) {
            maxStackDepth = currentStackDepth;
        }
    }

    private void resetStackDepth() {
        currentStackDepth = 0;
        maxStackDepth = 0;
    }

    private String getNewLabel() {
        return "Label_" + labelCounter++;
    }

    private String toJasminType(Type type) {

        switch (type.getTypeOfElement().toString()) {
            case "VOID" -> {
                return "V";
            }
            case "INT32" -> {
                return "I";
            }
            case "BOOLEAN" -> {
                return "Z";
            }
            case "ARRAYREF" -> {
                return "[I";
            }
            case "OBJECTREF" -> {
                if (type instanceof ClassType classType) return "L" + classType.getName() + ";";
                else if (type instanceof ArrayType arrayType) return "L" + (arrayType).getElementType() + ";";
                return "Ljava/lang/Object;";
            }
            case "STRING" -> {
                return "Ljava/lang/String;";
            }
            default -> {
                return "TypeError(" + type.getTypeOfElement() + ")";
            }
        }
    }

    // ================================================================================================================
    // ============================================= MAIN METHODS (BUILDS) ===============================================================

    private StringBuilder getDesc(Type type, String className) {
        var ret = new StringBuilder();
        if (type.getTypeOfElement().equals(ElementType.INT32))
            ret.append("I");
        else if (type.getTypeOfElement().equals(ElementType.BOOLEAN))
            ret.append("Z");
        else if (type.getTypeOfElement().equals(ElementType.VOID))
            ret.append("V");
        else if (type.getTypeOfElement().equals(ElementType.STRING))
            ret.append("Ljava/lang/String;");
        else if (type.getTypeOfElement().equals(ElementType.CLASS))
            ret.append("Ljava/lang/Class;");
        else if (type.getTypeOfElement().equals(ElementType.ARRAYREF)) {
            ArrayType array = (ArrayType) type;
            ret.append("[").append(getDesc(array.getElementType(), className));
        }
        else if (type.getTypeOfElement().equals(ElementType.THIS))
            ret.append("L").append(className).append(";");
        else if (type.getTypeOfElement().equals(ElementType.OBJECTREF)) {
            ClassType classType = (ClassType) type;
            ret.append("L").append(classType.getName()).append(";");
        }
        return ret;
    }

    private String genCall(CallInstruction callInstruction) {
        var code = new StringBuilder();

        if (callInstruction.getInvocationType().equals(CallType.invokespecial)) {
            Operand operand1 = (Operand) callInstruction.getOperands().get(0);
            code.append(generators.apply(operand1));

            if (operand1.getName().equals("this"))
                code.append("invokespecial java/lang/Object/<init>()V").append(NL);
            else {
                ClassType classType = (ClassType) operand1.getType();
                code.append("invokespecial ").append(classType.getName()).append("/<init>()V").append(NL);
                code.append("pop").append(NL);
            }
        } else if (callInstruction.getInvocationType().equals(CallType.invokestatic)) {
            Operand arg1 = (Operand) callInstruction.getOperands().get(0);
            LiteralElement arg2 = (LiteralElement) callInstruction.getOperands().get(1);

            for (Element element : callInstruction.getArguments())
                code.append(generators.apply(element));

            code.append("invokestatic ");
            code.append(arg1.getName()).append("/").append(arg2.getLiteral().replace("\"", ""));
            code.append("(");
            for (Element element : callInstruction.getArguments())
                code.append(getDesc(element.getType(), ollirResult.getOllirClass().getClassName()));
            code.append(")");
            code.append(getDesc(callInstruction.getReturnType(), ollirResult.getOllirClass().getClassName()));
            code.append(NL);
        } else if (callInstruction.getInvocationType().equals(CallType.invokevirtual)) {
            Operand arg1 = (Operand) callInstruction.getOperands().get(0);
            LiteralElement arg2 = (LiteralElement) callInstruction.getOperands().get(1);

            for (Element element : callInstruction.getArguments())
                code.append(generators.apply(element));

            code.append("invokevirtual ");
            code.append(ollirResult.getOllirClass().getClassName()).append("/").append(arg2.getLiteral().replace("\"", ""));
            code.append("(");
            for (Element element : callInstruction.getArguments())
                code.append(getDesc(element.getType(), ollirResult.getOllirClass().getClassName()));
            code.append(")");
            code.append(getDesc(callInstruction.getReturnType(), ollirResult.getOllirClass().getClassName()));
            code.append(NL);
        } else if (callInstruction.getInvocationType().equals(CallType.NEW)) {
            Operand operand1 = (Operand) callInstruction.getOperands().get(0);
            code.append("new ").append(operand1.getName()).append(NL);
            code.append("dup").append(NL);
        }

        return code.toString();
    }

    private String genPut(PutFieldInstruction putFieldInstruction) {
        Operand operand1 = (Operand) putFieldInstruction.getOperands().get(0);
        Operand operand2 = (Operand) putFieldInstruction.getOperands().get(1);
        Element element3 = putFieldInstruction.getOperands().get(2);

        StringBuilder code = new StringBuilder();
        code.append(generators.apply(operand1));
        code.append(generators.apply(element3));

        ClassType classType = (ClassType) operand1.getType();
        String fieldName = operand2.getName();
        Type fieldType = element3.getType(); // Corrected type here

        var ollirClassName = ollirResult.getOllirClass().getClassName();
        code.append("putfield ").append(classType.getName()).append("/").append(fieldName).append(" ");
        code.append(getDesc(fieldType, ollirClassName)).append(NL); // Corrected argument here

        return code.toString();
    }
    private String genGet(GetFieldInstruction getFieldInstruction) {
        var code = new StringBuilder();

        Operand operand1 = (Operand) getFieldInstruction.getOperands().get(0);
        Operand operand2 = (Operand) getFieldInstruction.getOperands().get(1);

        ClassType classType = (ClassType) operand1.getType();
        String className = classType.getName();

        code.append(generators.apply(operand1));
        code.append("getfield ").append(className).append("/").append(operand2.getName()).append(" ");
        code.append(getDesc(operand2.getType(), ollirResult.getOllirClass().getClassName())).append(NL);

        return code.toString();
    }

    public List<Report> getReports() {
        return reports;
    }

    public StringBuilder build() {

        // This way, build is idempotent
        if (code == null) {
            code = new StringBuilder(generators.apply(ollirResult.getOllirClass()));
        }
        return code;
    }

    private String getPrefix(Type type) {
        return switch (type.getTypeOfElement()) {
            case INT32, BOOLEAN -> "i";
            default -> "a";
        };
    }
    private String generateClassUnit(ClassUnit classUnit) {
        StringBuilder code = new StringBuilder();

        // Generate class declaration
        String className = ollirResult.getOllirClass().getClassName();
        ClassUnit ollirClass = ollirResult.getOllirClass();
        code.append(".class public ").append(className).append(NL); // make sure newline after .class directive

        // Generate superclass declaration
        if (ollirClass.getSuperClass() != null && !ollirClass.getSuperClass().equals("Object")) {
            code.append(".super ").append(ollirClass.getSuperClass()).append(NL); // make sure a newline after .super directive
        } else {
            // If superclass is not specified, fallback to java/lang/Object
            code.append(".super java/lang/Object").append(NL);
        }

        // Generate fields for ollir Class
        code.append(NL);
        for (Field field : ollirClass.getFields()) {
            String modifier = field.getFieldAccessModifier().name().equals("DEFAULT") ? "" : field.getFieldAccessModifier().name().toLowerCase() + " ";
            code.append(".field ").append(modifier).append(field.getFieldName());
            code.append(" ").append(getDesc(field.getFieldType(), ollirClass.getClassName())).append(NL);
        }
        code.append(NL);

        // Generate a single constructor method
        var defaultConstructor = """
            ;default constructor
            .method public <init>()V
                aload_0
                invokespecial java/lang/Object/<init>()V
                return
            .end method
            """;
        if (ollirClass.getSuperClass() == null || ollirClass.getSuperClass().equals("Object")) {
            code.append(defaultConstructor);
        }

        // Generate code for all other methods
        for (var method : ollirResult.getOllirClass().getMethods()) {
            // Ignore constructor
            if (method.isConstructMethod()) {
                continue;
            }
            code.append(generators.apply(method));
        }

        return code.toString();
    }


    private String generateMethod(Method method) {
        // set method
        currentMethod = method;
        resetStackDepth();

        var code = new StringBuilder();

        // calculate modifier
        var modifier = method.getMethodAccessModifier() != AccessModifier.DEFAULT ?
                method.getMethodAccessModifier().name().toLowerCase() + " " :
                "";

        var methodName = method.getMethodName();
        var temp = new StringBuilder();
        if (method.isFinalMethod()) {
            temp.append("final ");
        }
        temp.append(modifier);
        if (method.isStaticMethod()) {
            temp.append("static ");
        }

        code.append("\n.method ").append(temp).append(methodName).append("(");

        // Gets the descriptor of each parameter type

        int localVarCount = method.isStaticMethod() ? 0 : 1; // if not static, 'this' counts as a local variable
        for (Element param : method.getParams()) {
            temp = getDesc(param.getType(), ollirResult.getOllirClass().getClassName());
            code.append(temp);
            localVarCount++;
        }

        code.append(")").append(getDesc(method.getReturnType(), ollirResult.getOllirClass().getClassName())).append(NL);

        // Calculate the number of local variables used
        int maxIndex = localVarCount - 1; // already counted method parameters
        for (var inst : method.getInstructions()) {
            updateStackDepthForInstruction(inst);
            if (inst instanceof AssignInstruction) {
                var assign = (AssignInstruction) inst;
                var lefths = assign.getDest();
                if (lefths instanceof Operand) {
                    var operand = (Operand) lefths;
                    var reg = currentMethod.getVarTable().get(operand.getName()).getVirtualReg();
                    if (reg > maxIndex) {
                        maxIndex = reg;
                    }
                }
            }
        }

        // Set the correct limits
        // hardcoded value for limiting stack to 5.

        code.append(TAB).append(".limit stack ").append(5).append(NL);
        code.append(TAB).append(".limit locals ").append(maxIndex + 1).append(NL);

            // For other methods, generate instructions as per your existing logic
            for (var inst : method.getInstructions()) {
                var instCode = StringLines.getLines(generators.apply(inst)).stream()
                        .collect(Collectors.joining(NL + TAB, TAB, NL));
                code.append(instCode);
            }

        code.append(".end method\n");

        // unset method
        currentMethod = null;

        return code.toString();
    }


    private void updateStackDepthForInstruction(Instruction instruction) {
        // If it is a single op instruction
        if (instruction instanceof SingleOpInstruction) {
            updateStackDepth(1); // push 1 item into stack
        } else if (instruction instanceof BinaryOpInstruction) {
            updateStackDepth(-1); // pops two items and pushes one item - because on 1+1 we pop 2 values and return 2 (1 value)
        } else if (instruction instanceof CallInstruction) {
            CallInstruction callInst = (CallInstruction) instruction;
            int argsCount = callInst.getOperands().size();
            updateStackDepth(-argsCount); // Pops arguments from stack
            if (callInst.getInvocationType() != CallType.invokestatic) {
                updateStackDepth(-1); // Pops the object reference for non-static calls
            }
            // Check if return type is void
            if (callInst.getReturnType().getTypeOfElement() == ElementType.VOID) {
                // Do nothing, void return type doesn't push anything onto the stack
            } else {
                updateStackDepth(1); // Pushes return value
            }
        }
        // if i remember more cases to add, ill add here
    }

    private String generateAssign(AssignInstruction assign) {
        var code = new StringBuilder();

        // generate code for loading what's on the right
        code.append(generators.apply(assign.getRhs()));

        // store value in the stack in destination
        var lhs = assign.getDest();

        if (!(lhs instanceof Operand)) {
            throw new NotImplementedException(lhs.getClass());
        }

        var operand = (Operand) lhs;


        // get register
        var reg = currentMethod.getVarTable().get(operand.getName()).getVirtualReg();


        if (assign.getTypeOfAssign().getTypeOfElement() == ElementType.INT32 || assign.getTypeOfAssign().getTypeOfElement() == ElementType.BOOLEAN) {
            if (reg >= 4){
                code.append(getPrefix(operand.getType())).append("store ").append(reg).append(NL);
            }else{
                code.append(getPrefix(operand.getType())).append("store_").append(reg).append(NL);
            }
        }
        else {
            if (reg >= 4){
                code.append(getPrefix(operand.getType())).append("store ").append(reg).append(NL);
                code.append("aload ").append(reg).append(NL);
            }else{
                code.append(getPrefix(operand.getType())).append("store_").append(reg).append(NL);
                code.append("aload ").append(reg).append(NL);
            }
        }
        return code.toString();
    }

    private String generateSingleOp(SingleOpInstruction singleOp) {
        return generators.apply(singleOp.getSingleOperand());
    }

    private String generateLiteral(LiteralElement literal) {
        int val = Integer.parseInt(literal.getLiteral());
        if (val >= -1 && val <= 5) {
            return "iconst_" + val + NL;
        } else if (val >= -128 && val <= 127) {
            return "bipush " + val + NL;
        } else if (val >= -32768 && val <= 32767) {
            return "sipush " + val + NL;
        } else {
            return "ldc " + val + NL;
        }
    }

    private String generateOperand(Operand operand) {
        int reg = currentMethod.getVarTable().get(operand.getName()).getVirtualReg();
        return getPrefix(operand.getType()) + "load" + (reg < 4 ? "_" : " ") + reg + NL;
    }

    private String generateBinaryOp(BinaryOpInstruction binaryOp) {
        var code = new StringBuilder();

        // load values on the left and on the right
        code.append(generators.apply(binaryOp.getLeftOperand()));
        code.append(generators.apply(binaryOp.getRightOperand()));

        // apply operation
        var op = switch (binaryOp.getOperation().getOpType()) {
            case ADD -> "iadd";
            case SUB -> "isub";
            case MUL -> "imul";
            case DIV -> "idiv";
            case LTH -> "if_icmplt"; // less than operation
            default -> throw new NotImplementedException(binaryOp.getOperation().getOpType());
        };
        if (binaryOp.getOperation().getOpType() == OperationType.LTH) {
            // Generate code for less-than comparison
            String trueLabel = getNewLabel();
            String endLabel = getNewLabel();

            code.append(op).append(" ").append(trueLabel).append(NL); // Conditional branch
            code.append("iconst_0").append(NL); // Load false (0) if comparison fails
            code.append("goto ").append(endLabel).append(NL); // Jump to end
            code.append(trueLabel).append(":").append(NL); // True branch label
            code.append("iconst_1").append(NL); // Load true (1) if comparison succeeds
            code.append(endLabel).append(":").append(NL); // End label
        } else {
            code.append(op).append(NL);
        }
        return code.toString();

    }

    private int labelCounter;
    public int nextLabel() {
        return this.labelCounter++;
    }
    private String generateReturn(ReturnInstruction returnInst) {
        var code = new StringBuilder();

        if (returnInst.hasReturnValue()) {
            code.append(generators.apply(returnInst.getOperand()));
        } else {
            code.append("return").append(NL);
            return code.toString();
        }

        var returnType = returnInst.getReturnType().getTypeOfElement();
        switch (returnType) {
            case INT32:
            case BOOLEAN:
                code.append("ireturn").append(NL);
                break;
            case VOID:
                code.append("return").append(NL);
                break;
            default:
                // Default case to handle other supported types, if any
                code.append("areturn").append(NL);
                break;
        }

        return code.toString();
    }
    // ----------------------------------------------------------------------------------------------------------------------------------------
    // ------------------------------------------------jasmin instructions  ----------------------------------------------------------------------




    // ----------------------------------------------------------------------------------------------------------------------------------------
    // ------------------------------------------------conditional branch ----------------------------------------------------------------------

    public String generateConditionalBranch(IfElseInstruction ifElseInstruction) {
        StringBuilder code = new StringBuilder();
        String labelElse = getNewLabel();
        String labelEnd = getNewLabel();

        // Generate the condition
        code.append(generateBinaryOp(ifElseInstruction.getCondition()));
        System.out.println("Condition code: " + code.toString()); // Debugging output
        code.append("iflt ").append(labelElse).append("\n"); // Adjust based on actual condition

        // Generate the then instructions
        for (Instruction inst : ifElseInstruction.getThenInstructions()) {
            code.append(generators.apply(inst));
        }
        code.append("goto ").append(labelEnd).append("\n");

        // Generate the else label
        code.append(labelElse).append(":").append("\n");

        // Generate the else instructions
        for (Instruction inst : ifElseInstruction.getElseInstructions()) {
            code.append(generators.apply(inst));
        }

        // Generate the end label
        code.append(labelEnd).append(":").append("\n");

        System.out.println("Generated Jasmin code: " + code.toString()); // Debugging output
        return code.toString();
    }
    // Assuming you have a method to generate binary operations

}


