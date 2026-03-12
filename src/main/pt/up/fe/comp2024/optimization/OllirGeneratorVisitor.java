package pt.up.fe.comp2024.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2024.ast.NodeUtils;
import pt.up.fe.comp2024.ast.TypeUtils;

import java.util.List;

import static pt.up.fe.comp2024.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are not expressions.
 */
public class OllirGeneratorVisitor extends AJmmVisitor<Void, String> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final static String END_STMT = ";\n";
    private final static String END_JUMP =  ":\n";
    private final static String IMPORT_STMT = "import ";
    private final static String NL = "\n";
    private final static String TAB = "\t";
    private final static String IF = "if";
    private final static String WHILE = "while";
    private final static String GOTO = "goto";
    private final static String L_BRACKET = " {\n";
    private final static String R_BRACKET = "}\n";


    private final SymbolTable table;

    private final OllirExprGeneratorVisitor exprVisitor;

    public OllirGeneratorVisitor(SymbolTable table) {
        this.table = table;
        exprVisitor = new OllirExprGeneratorVisitor(table);
    }


    @Override
    protected void buildVisitor() {

        addVisit(PROGRAM, this::visitProgram);
        addVisit(IMPORT_DECL, this::visitImportDecl);
        addVisit(CLASS_DECL, this::visitClass);
        addVisit(METHOD_DECL, this::visitMethodDecl);
        addVisit(PARAM, this::visitParam);
        addVisit(VAR_DECL, this::visitVarDecl);
        addVisit(RETURN_STMT, this::visitReturn);
        addVisit(ASSIGN_STMT, this::visitAssignStmt);
        addVisit(BRACKETS_CODE, this::visitBracketsCode);
        addVisit(CONDITIONAL, this::visitConditional);
        addVisit(LOOP, this::visitLoop);
        addVisit(EXPRESSION, this::visiteExpressionStmt);

        setDefaultVisit(this::defaultVisit);
    }

    private String visitLoop(JmmNode jmmNode, Void unused) {
        StringBuilder code = new StringBuilder();

        int whileNum = OptUtils.getNextWhileNum();

        //While cond jump
        code.append(WHILE).append("Cond").append(whileNum).append(END_JUMP);

        //While cond setup
        OllirExprResult exprResult = exprVisitor.visit(jmmNode.getJmmChild(0));
        String exprComp = exprResult.getComputation();
        String[] compStatements = exprComp.split(NL);
        for (String compStatement: compStatements) {
            code.append(TAB).append(compStatement).append(NL);
        }
        String boolType = OptUtils.toOllirType(new Type(TypeUtils.getBoolTypeName(), false));
        String temp = OptUtils.getTemp() + boolType;
        code.append(TAB).append(temp).append(SPACE).append(ASSIGN).append(boolType)
                .append(SPACE).append(exprResult.getCode()).append(END_STMT);

        //Evaluate while cond
        code.append(IF).append(SPACE).append("(").append(temp).append(")").append(SPACE);

        //Jump to while code
        code.append(GOTO).append(SPACE).append(WHILE).append("Loop").append(whileNum).append(END_STMT);

        //Jump to end of while code
        code.append(GOTO).append(SPACE).append(WHILE).append("End").append(whileNum).append(END_STMT);

        //Start of while code
        code.append(WHILE).append("Loop").append(whileNum).append(END_JUMP);

        //While code
        if(!BRACKETS_CODE.check(jmmNode.getJmmChild(1)))
            code.append(TAB);
        code.append(visit(jmmNode.getJmmChild(1)));

        //Jump to while cond
        code.append(GOTO).append(SPACE).append(WHILE).append("Cond").append(whileNum).append(END_STMT);

        //End of while
        code.append(WHILE).append("End").append(whileNum).append(END_JUMP);

        return code.toString();
    }

    private String visitBracketsCode(JmmNode jmmNode, Void unused) {
        StringBuilder code = new StringBuilder();

        List<JmmNode> statements = jmmNode.getChildren();
        for (JmmNode statement: statements) {
            code.append(TAB).append(visit(statement));
        }
        return code.toString();
    }


    private String visitConditional(JmmNode jmmNode, Void unused) {
        StringBuilder code = new StringBuilder();

        OllirExprResult exprResult = exprVisitor.visit(jmmNode.getJmmChild(0));

        code.append(exprResult.getComputation());

        //IF statement
        code.append(IF).append(SPACE).append("(");
        code.append(exprResult.getCode()).append(")").append(SPACE);

        //Jump to if code if condition is true
        String jump = OptUtils.getIf();
        code.append(GOTO).append(SPACE).append(jump).append(END_STMT);

        //Else code
        code.append(visit(jmmNode.getJmmChild(2)));

        //Jump to end of if
        code.append(GOTO).append(SPACE).append("end").append(jump).append(END_STMT);

        //Start of IF code
        code.append(jump).append(END_JUMP);

        //IF code
        code.append(visit(jmmNode.getJmmChild(1)));

        //End of else
        code.append("end").append(jump).append(END_JUMP);

        return code.toString();
    }

    private String visiteExpressionStmt(JmmNode jmmNode, Void unused) {
        StringBuilder code = new StringBuilder();

        OllirExprResult exprResult = exprVisitor.visit(jmmNode.getJmmChild(0));

        code.append(exprResult.getComputation());
        if(exprResult.getCode().contains("(") || exprResult.getCode().contains("[") ||
                exprResult.getCode().contains(":") || exprResult.getCode().contains("+") ||
                exprResult.getCode().contains("-") || exprResult.getCode().contains("*") ||
                exprResult.getCode().contains("/"))
            code.append(exprResult.getCode()).append(END_STMT);

        return code.toString();
    }

    private String visitVarDecl(JmmNode jmmNode, Void unused) {
        JmmNode parent = jmmNode.getParent();
        StringBuilder code = new StringBuilder();
        if(CLASS_DECL.check(parent)){
            code.append(".field public ").append(jmmNode.get("name"));
            code.append(OptUtils.toOllirType(jmmNode.getJmmChild(0)));
            code.append(END_STMT);
        }
        return code.toString();
    }

    private String visitImportDecl(JmmNode jmmNode, Void unused) {
        StringBuilder importCode = new StringBuilder();
        List<Object> importPath = jmmNode.getObjectAsList("value");
        for(Object path : importPath){
            importCode.append((String)path).append(".");
        }
        importCode.deleteCharAt(importCode.length() - 1);
        return IMPORT_STMT + importCode + END_STMT;
    }


    private String visitAssignStmt(JmmNode node, Void unused) {

        OllirExprResult lhs = exprVisitor.visit(node.getJmmChild(0));
        OllirExprResult rhs = exprVisitor.visit(node.getJmmChild(1));

        StringBuilder code = new StringBuilder();

        // code to compute the children
        code.append(lhs.getComputation());
        code.append(rhs.getComputation());

        // code to compute self
        // statement has type of lhs
        Type thisType = TypeUtils.getExprType(node.getJmmChild(1), table);
        String typeString = OptUtils.toOllirType(thisType);


        code.append(lhs.getCode());
        code.append(SPACE);

        code.append(ASSIGN);
        code.append(typeString);
        code.append(SPACE);

        code.append(rhs.getCode());

        code.append(END_STMT);

        return code.toString();
    }


    private String visitReturn(JmmNode node, Void unused) {

        String methodName = node.getAncestor(METHOD_DECL).map(method -> method.get("name")).orElseThrow();
        Type retType = table.getReturnType(methodName);

        StringBuilder code = new StringBuilder();

        var expr = OllirExprResult.EMPTY;

        if (node.getNumChildren() > 0) {
            expr = exprVisitor.visit(node.getJmmChild(0));
        }

        code.append(expr.getComputation());
        code.append("ret");
        code.append(OptUtils.toOllirType(retType));
        code.append(SPACE);

        code.append(expr.getCode());

        code.append(END_STMT);

        return code.toString();
    }


    private String visitParam(JmmNode node, Void unused) {

        var typeCode = OptUtils.toOllirType(node.getJmmChild(0));
        var id = node.get("name");

        return id + typeCode;
    }


    private String visitMethodDecl(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder(".method ");

        boolean isPublic = NodeUtils.getBooleanAttribute(node, "isPublic", "false");

        if (isPublic) {
            code.append("public ");
        }

        boolean isMain = NodeUtils.getBooleanAttribute(node, "isMain", "false");

        int lastParam = 0;
        if(isMain){
            code.append("static main(args.array.String).V");
        }else {
            // name
            var name = node.get("name");
            code.append(name);

            // param
            var paramCode = new StringBuilder();
            List<JmmNode> params = node.getChildren(PARAM);
            for(JmmNode param : params){
                paramCode.append(visit(param)).append(", ");
                lastParam = param.getIndexOfSelf();
            }
            if(paramCode.length() > 2)
                paramCode.delete(paramCode.length() - 2, paramCode.length());
            code.append("(").append(paramCode).append(")");

            // type
            var retType = OptUtils.toOllirType(node.getJmmChild(0));
            code.append(retType);
        }
        code.append(L_BRACKET);

        // rest of its children stmts
        int afterParam = lastParam + (isMain ? 0 : 1);
        for (int i = afterParam; i < node.getNumChildren(); i++) {
            var child = node.getJmmChild(i);
            var childCode = visit(child);
            code.append(childCode);
        }
        List<JmmNode> descendants = node.getDescendants(RETURN_STMT);
        if(isMain && descendants.isEmpty()){
            code.append("ret.V").append(END_STMT);
        }
        code.append(R_BRACKET);
        code.append(NL);

        return code.toString();
    }


    private String visitClass(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        code.append(table.getClassName());
        if(NodeUtils.getBooleanAttribute(node, "hasParent", "false"))
            code.append(" extends ").append(table.getSuper());
        else
            code.append(" extends Object");
        code.append(L_BRACKET);

        code.append(NL);
        var needNl = true;

        for (var child : node.getChildren()) {
            var result = visit(child);

            if (METHOD_DECL.check(child) && needNl) {
                code.append(NL);
                needNl = false;
            }

            code.append(result);
        }

        code.append(buildConstructor());
        code.append(R_BRACKET);

        return code.toString();
    }

    private String buildConstructor() {

        return ".construct " + table.getClassName() + "().V {\n" +
                "invokespecial(this, \"<init>\").V;\n" +
                "}\n";
    }


    private String visitProgram(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        node.getChildren().stream()
                .map(this::visit)
                .forEach(code::append);

        return code.toString();
    }

    private String defaultVisit(JmmNode node, Void unused) {

        for (var child : node.getChildren()) {
            visit(child);
        }

        return "";
    }
}
