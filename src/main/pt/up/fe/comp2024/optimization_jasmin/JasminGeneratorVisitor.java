package pt.up.fe.comp2024.optimization_jasmin;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.utilities.StringLines;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class JasminGeneratorVisitor extends AJmmVisitor<Void, String> {

    private static final String NL = "\n";
    private static final String TAB = "   ";

    private final SymbolTable table;

    private JasminExprGeneratorVisitor exprGenerator;

    private String currentMethod;
    private int nextRegister;

    private Map<String, Integer> currentRegisters;

    public JasminGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.exprGenerator = null;
        currentMethod = null;
        nextRegister = -1;
        currentRegisters = null;
    }


    @Override
    protected void buildVisitor() {
        // Using strings to avoid compilation problems in projects that
        // might no longer have the equivalent enums in Kind class.
        addVisit("Program", this::visitProgram);
        addVisit("ClassDecl", this::visitClassDecl);
        addVisit("MethodDecl", this::visitMethodDecl);
        addVisit("AssignStmt", this::visitAssignStmt);
        addVisit("ReturnStmt", this::visitReturnStmt);
    }


    private String visitProgram(JmmNode program, Void unused) {

        // Get class decl node
        var classDecl = program.getChild(0);
        SpecsCheck.checkArgument(classDecl.isInstance("ClassDecl"), () -> "Expected a node of type 'ClassDecl', but instead got '" + classDecl.getKind() + "'");

        return visit(classDecl);
    }

    private String visitClassDecl(JmmNode classDecl, Void unused) {
        var code = new StringBuilder();

        // generate class name
        var className = table.getClassName();
        code.append(".class ").append(className).append(NL).append(NL);

        // DONE: Hardcoded to Object, needs to be expanded
        //code.append(".super java/lang/Object").append(NL);

        // Generate field declarations, just to make sure that the generated code includes all the declaracions
        for (var field : classDecl.getChildren("FieldDeclaration")) {
            code.append(visitFieldDecl(field)).append(NL);
        }

        // generate a single constructor method
        var defaultConstructor = """
                ;default constructor
                .method public <init>()V
                    aload_0
                    invokespecial java/lang/Object/<init>()V
                    return
                .end method
                """;
        code.append(defaultConstructor);

        // generate code for all other methods
        for (var method : classDecl.getChildren("MethodDecl")) {
            code.append(visit(method));
        }

        return code.toString();
    }

    // we are trying togenerate the appropriate .field
    // private int count; -> .field private count I
    // name = count
    // type = int

    private String visitFieldDecl(JmmNode fieldDecl) {
        var fieldName = fieldDecl.get("name");
        var fieldType = fieldDecl.get("type"); // Assuming the field type is stored in the node
        return ".field private " + fieldName + " " + convertTypes(fieldType);
    }
    //converts the field type into compatible type-descriptor
   /*   .field private myIntField I         ; private int field named myIntField
        .field protected myFloatField F     ; protected float field named myFloatField
        .field public myBooleanField Z       ; public boolean field named myBooleanField
        .field static myObjectField Ljava/lang/Object;  ; static reference field named myObjectField
*/

    // trying to convert java types into jasmin types. I think im not forgetting any
    private String convertTypes(String fieldType) {
        return switch (fieldType) {
            case "int" -> "I";
            case "float" -> "F";
            case "boolean" -> "Z";
            case "void" -> "V";
            case "char" -> "C";
            case "byte" -> "B";
            case "short" -> "S";
            case "long" -> "J";
            case "double" -> "D";
            case "reference" -> "Ljava/lang/Object;";
            // Handle other cases
            default -> throw new IllegalArgumentException("Unsupported field type: " + fieldType);
        };
    }

    private String visitMethodDecl(JmmNode methodDecl, Void unused) {
        var methodName = methodDecl.get("name");


        // set method
        currentMethod = methodName;

        // set next register that can be used
        // if method is static, then can start at 0
        // if method is not static, 0 contains 'this', and must start at 1
        // for the initial language, there are no static methods
        nextRegister = 1;

        // initialize register map and set parameters
        // iterate over each parameter that we specify on method declaration (param nodes)
        // and for each node we get the paramType and add to string Builder
        currentRegisters = new HashMap<>();
        StringBuilder paramTypes = new StringBuilder();
        for (var param : methodDecl.getChildren("Param")) {
            currentRegisters.put(param.get("name"), nextRegister);
            String paramType = param.get("type");
            paramTypes.append(convertTypes(paramType));
            nextRegister++;
        }

        exprGenerator = new JasminExprGeneratorVisitor(currentRegisters);

        var code = new StringBuilder();

        // calculate modifier
        var modifier = methodDecl.getObject("isPublic", Boolean.class) ? "public " : "";


        // DONE: Hardcoded param types and return type, needs to be expanded
        //code.append("\n.method ").append(modifier).append(methodName).append("(I)I").append(NL); -> just hardcoded for int parameter and int return type
        // Get return type, and convert it using the function convertTypes
        var returnType = methodDecl.get("returnType");
        var jasminReturnType = convertTypes(returnType);

        code.append("\n.method ").append(modifier).append(methodName).append("(").append(paramTypes).append(")").append(jasminReturnType).append(NL);

        // Add limits
        code.append(TAB).append(".limit stack 99").append(NL);
        code.append(TAB).append(".limit locals 99").append(NL);

        for (var stmt : methodDecl.getChildren("Stmt")) {
            // Get code for statement, split into lines and insert the necessary indentation
            var instCode = StringLines.getLines(visit(stmt)).stream()
                    .collect(Collectors.joining(NL + TAB, TAB, NL));
            code.append(instCode);
        }
        code.append(".end method\n");

        // reset information
        exprGenerator = null;
        nextRegister = -1;
        currentRegisters = null;
        currentMethod = null;

        return code.toString();
    }


    private String visitAssignStmt(JmmNode assignStmt, Void unused) {
        var code = new StringBuilder();

        // generate code that will put the value on the right on top of the stack
        exprGenerator.visit(assignStmt.getChild(1), code);

        // store value in top of the stack in destination
        var lhs = assignStmt.getChild(0);
        SpecsCheck.checkArgument(lhs.isInstance("VarRefExpr"), () -> "Expected a node of type 'VarRefExpr', but instead got '" + lhs.getKind() + "'");

        var destName = lhs.get("name");

        // get register
        var reg = currentRegisters.get(destName);

        // If no mapping, variable has not been assigned yet, create mapping
        if (reg == null) {
            reg = nextRegister;
            currentRegisters.put(destName, reg);
            nextRegister++;
        }
        //------------------------------------------------------------------------------
        // DONE: Hardcoded for int type, needs to be expanded
       /*
        // istore = int type, we need at least fstore and astore? float and assignment

         astore: String[] array = new String[3]; // reference type variable assignment
                 array[0] = "Hello";             // assignment statement
        */
        var varType = lhs.get("type");
        switch(varType) {
            case "int":
                code.append("istore");
                break;
            case "float":
                code.append("fstore");
                break;
            case "reference":
                code.append("astore");
                break;
            default:
                throw new IllegalArgumentException("Unsupported variable type: " + varType);
        }
        code.append(reg).append(NL);
        //------------------------------------------------------------------------------

        return code.toString();
    }

    private String visitReturnStmt(JmmNode returnStmt, Void unused) {

        var code = new StringBuilder();

        // DONE: Hardcoded to always return an int type, needs to be expanded
        // Types of returns needed, int, bool, float, long, double, void?
        // generate code that will put the value of the return on the top of the stack
        exprGenerator.visit(returnStmt.getChild(0), code);

        // Determine the return type
        var returnType = returnStmt.get("type"); // Assuming the type information is stored in the node

        // if we have for example boolean, it will be "Zreturn\n"
        code.append(convertTypes(returnType)).append("return").append(NL);

        return code.toString();
    }
}