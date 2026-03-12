package pt.up.fe.comp2024.optimization;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2024.ast.TypeUtils;

import java.util.List;
import java.util.Optional;

import static pt.up.fe.comp2024.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are expressions.
 */
public class OllirExprGeneratorVisitor extends PreorderJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private final static String TAB = "\t";
    private static final String ASSIGN = ":=";
    private final static String IF = "if";
    private final static String GOTO = "goto";
    private final static String END_JUMP =  ":\n";
    private static final String END_STMT = ";\n";

    private final SymbolTable table;

    public OllirExprGeneratorVisitor(SymbolTable table) {
        this.table = table;
    }

    @Override
    protected void buildVisitor() {
        addVisit(VAR_REF_EXPR, this::visitVarRef);
        addVisit(NEGATION, this::visitNegation);
        addVisit(BINARY_EXPR, this::visitBinExpr);
        addVisit(ARRAY_ACCESS, this::visitArrayAccess);
        addVisit(ARRAY_LENGTH, this::visitArrayLength);
        addVisit(ARRAY_CREATION, this::visitArrayCreation);
        addVisit(INTEGER_LITERAL, this::visitInteger);
        addVisit(BOOL_LITERAL, this::visitBool);
        addVisit(METHOD_CALL_EXPR, this::visitMethodCall);
        addVisit(CLASS_INSTA, this::visitClassInsta);
        addVisit(ARRAY_INSTA, this::visitArrayInsta);
        setDefaultVisit(this::defaultVisit);
    }

    private OllirExprResult visitArrayInsta(JmmNode jmmNode, Void unused) {
        StringBuilder computation = new StringBuilder();

        List<JmmNode> exprNodes = jmmNode.getChildren();

        String temp = OptUtils.getTemp();
        //Create array
        computation.append(temp).append(".array.i32").append(SPACE).append(ASSIGN).append(".array.i32").append(SPACE)
                .append("new(array, ").append(exprNodes.size()).append(".i32").append(").array.i32").append(END_STMT);

        for (int i = 0; i < exprNodes.size(); i++) {
            JmmNode exprNode = exprNodes.get(i);
            OllirExprResult exprResult = visit(exprNode);
            //ASSIGN ARRAY[i] = expression.code()
            computation.append(exprResult.getComputation());
            computation.append(temp).append("[").append(i).append(".i32").append("].i32")
                    .append(SPACE).append(ASSIGN).append(".i32").append(SPACE)
                    .append(exprResult.getCode()).append(END_STMT);
        }

        return new OllirExprResult(temp + ".array.i32", computation.toString());
    }

    private OllirExprResult visitArrayAccess(JmmNode jmmNode, Void unused) {
        OllirExprResult arrayExpr = visit(jmmNode.getJmmChild(0));
        OllirExprResult indexExpr = visit(jmmNode.getJmmChild(1));

        StringBuilder computation = new StringBuilder();

        computation.append(arrayExpr.getComputation());
        computation.append(indexExpr.getComputation());

        StringBuilder code = new StringBuilder();

        String arrayExprCode = arrayExpr.getCode();

        int lastDotIndex = arrayExprCode.lastIndexOf('.');
        int beforeLastDotIndex = arrayExprCode.substring(0, lastDotIndex).lastIndexOf('.');
        boolean beforeLDArray = beforeLastDotIndex >= 0 && arrayExprCode.substring(beforeLastDotIndex, lastDotIndex).equals(".array");

        if(ASSIGN_STMT.check(jmmNode.getParent())) {
            if (beforeLDArray)
                code.append(arrayExprCode, 0, beforeLastDotIndex);
            else
                code.append(arrayExprCode, 0, lastDotIndex);

            code.append("[").append(indexExpr.getCode()).append("]")
                    .append(arrayExprCode, lastDotIndex, arrayExprCode.length());

            return new OllirExprResult(code.toString(), computation.toString());
        }else {
            String intType = OptUtils.toOllirType(new Type(TypeUtils.getIntTypeName(), false));
            String temp = OptUtils.getTemp() + intType;
            computation.append(temp).append(SPACE).append(ASSIGN).append(intType).append(SPACE);

            if (beforeLDArray)
                computation.append(arrayExprCode, 0, beforeLastDotIndex);
            else
                computation.append(arrayExprCode, 0, lastDotIndex);

            computation.append("[").append(indexExpr.getCode()).append("]")
                    .append(arrayExprCode, lastDotIndex, arrayExprCode.length())
                    .append(END_STMT);

            return new OllirExprResult(temp, computation.toString());
        }
    }

    private OllirExprResult visitArrayLength(JmmNode jmmNode, Void unused) {
        OllirExprResult exprResult = visit(jmmNode.getJmmChild(0));
        StringBuilder computation = new StringBuilder();
        computation.append(exprResult.getComputation());

        String intType = OptUtils.toOllirType(new Type(TypeUtils.getIntTypeName(), false));//.i32
        String temp = OptUtils.getTemp() + intType;
        //temp = array length
        computation.append(temp).append(SPACE).append(ASSIGN).append(intType).append(SPACE);
        computation.append("arraylength(").append(exprResult.getCode()).append(")").append(intType).append(END_STMT);

        return new OllirExprResult(temp, computation.toString());
    }

    private OllirExprResult visitNegation(JmmNode jmmNode, Void unused) {
        OllirExprResult exp = visit(jmmNode.getJmmChild(0));

        StringBuilder computation = new StringBuilder();

        // code to compute the children
        computation.append(exp.getComputation());

        // code to compute self
        Type resType = TypeUtils.getExprType(jmmNode, table);
        String resOllirType = OptUtils.toOllirType(resType);
        String code = OptUtils.getTemp() + resOllirType;
        Type type = TypeUtils.getExprType(jmmNode, table);

        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE)
                .append(jmmNode.get("op")).append(OptUtils.toOllirType(type)).append(SPACE)
                .append(exp.getCode()).append(SPACE).append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitArrayCreation(JmmNode jmmNode, Void unused) {
        StringBuilder computation = new StringBuilder();
        StringBuilder code = new StringBuilder();

        OllirExprResult res = visit(jmmNode.getJmmChild(0));
        computation.append(res.getComputation());
        code.append("new(array, ").append(res.getCode()).append(").array.i32");

        return new OllirExprResult(code.toString(), computation.toString());
    }

    private OllirExprResult visitClassInsta(JmmNode jmmNode, Void unused) {
        StringBuilder computation = new StringBuilder();

        String ollirType = "." + jmmNode.get("name");
        String temp = OptUtils.getTemp() + ollirType;
        String newString = "new(" + jmmNode.get("name") + ")." + jmmNode.get("name");

        computation.append(temp).append(SPACE).append(ASSIGN).append(ollirType).append(SPACE).append(newString).append(END_STMT);
        computation.append("invokespecial(").append(temp).append(",\"<init>\")").append(".V").append(END_STMT);

        return new OllirExprResult(temp, computation);
    }

    private OllirExprResult visitBool(JmmNode jmmNode, Void unused) {
        Type boolType = new Type(TypeUtils.getBoolTypeName(), false);
        String ollirBoolType = OptUtils.toOllirType(boolType);
        String code = jmmNode.get("value") + ollirBoolType;
        return new OllirExprResult(code);
    }

    private OllirExprResult visitMethodCall(JmmNode jmmNode, Void unused) {
        JmmNode callerExprNode = jmmNode.getJmmChild(0);
        String functionName = jmmNode.get("name");

        Type methodReturnType = TypeUtils.getExprType(jmmNode,table);
        boolean isImported = methodReturnType.hasAttribute("imported");
        String returnOllirType = OptUtils.toOllirType(methodReturnType);
        String returntypeString = methodReturnType.hasAttribute("imported") ? ".V" : returnOllirType;

        StringBuilder code = new StringBuilder();
        StringBuilder computation = new StringBuilder();

        List<Symbol> parameters = null;
        //START CALLING METHOD
        if(isImported){
            code.append("invokestatic(").append(callerExprNode.get("name")).append(", \"").append(functionName).append("\"");
        }else{
            String varName = (THIS.check(callerExprNode)) ?
                    "this" : callerExprNode.get("name");
            code.append("invokevirtual(").append(varName).append(".")
                    .append(table.getClassName()).append(", \"")
                    .append(functionName).append("\"");
            parameters = table.getParameters(functionName);
        }

        //FILLING ARGS AND ARGS COMPUTATION
        int i = 0;
        boolean varArgParam = false;
        for(JmmNode argExprNode : jmmNode.getChildren().subList(1,jmmNode.getChildren().size())){
            Symbol param;
            if(!isImported){
                param = parameters.get(i);
                if(param.getType().hasAttribute("varArg")){
                    varArgParam = true;
                    break;
                }
            }
            OllirExprResult exprResult = visit(argExprNode);
            code.append(", ").append(exprResult.getCode());
            computation.append(exprResult.getComputation());
            i++;
        }
        if(varArgParam){
            String temp = OptUtils.getTemp();
            computation.append(temp).append(".array.i32").append(SPACE).append(ASSIGN).append(".array.i32").append(SPACE)
                    .append("new(array, ").append(jmmNode.getChildren().size() - i).append(".i32).array.i32").append(END_STMT);
            int j = 0;
            for(JmmNode argExprNode : jmmNode.getChildren().subList(i + 1,jmmNode.getChildren().size())){
                OllirExprResult exprResult = visit(argExprNode);
                computation.append(exprResult.getComputation());
                computation.append(temp).append("[").append(j++).append(".i32").append("].i32")
                        .append(SPACE).append(ASSIGN).append(".i32").append(SPACE)
                        .append(exprResult.getCode()).append(END_STMT);
            }
            code.append(", ").append(temp).append(".array.i32");
        }

        //FINISH CALLING METHOD
        code.append(")").append(returntypeString);

        if(methodReturnType.hasAttribute("imported"))
            return new OllirExprResult(code.toString(), computation.toString());
        else{
            String temp = OptUtils.getTemp();
            return new OllirExprResult(temp + returntypeString,
                    computation.append(temp).append(returntypeString).
                            append(SPACE).append(ASSIGN).append(returntypeString).
                            append(SPACE).append(code).append(END_STMT).toString());
        }
    }


    private OllirExprResult visitInteger(JmmNode node, Void unused) {
        var intType = new Type(TypeUtils.getIntTypeName(), false);
        String ollirIntType = OptUtils.toOllirType(intType);
        String code = node.get("value") + ollirIntType;
        return new OllirExprResult(code);
    }


    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {

        OllirExprResult lhs = visit(node.getJmmChild(0));
        OllirExprResult rhs = visit(node.getJmmChild(1));

        StringBuilder computation = new StringBuilder();

        // code to compute the children
        computation.append(lhs.getComputation());
        computation.append(rhs.getComputation());



        // code to compute self
        Type resType = TypeUtils.getExprType(node, table);
        String resOllirType = OptUtils.toOllirType(resType);
        String code = OptUtils.getTemp() + resOllirType;

        if(node.get("op").equals("&&")){
            computation.append(IF).append(SPACE).append("(")
                    .append(lhs.getCode()).append(")");

            //if condition and jump to if code
            String jump = OptUtils.getIf();
            computation.append(GOTO).append(SPACE).append(jump)
                    .append(END_STMT);

            //else code
            computation.append(TAB).append(code).append(SPACE).append(ASSIGN)
                    .append(resOllirType).append(SPACE).append("0.bool")
                    .append(END_STMT);

            //jump to end
            computation.append(GOTO).append(SPACE).append("end").append(jump).append(END_STMT);

            //Start of if code
            computation.append(TAB).append(jump).append(END_JUMP);

            //IF code
            computation.append(code).append(SPACE)
                    .append(ASSIGN).append(resOllirType)
                    .append(SPACE).append(rhs.getCode()).append(END_STMT);

            //End
            computation.append("end").append(jump).append(END_JUMP);

            return new OllirExprResult(code,computation);
        }

        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE)
                .append(lhs.getCode()).append(SPACE);

        Type type = TypeUtils.getExprType(node, table);
        computation.append(node.get("op")).append(OptUtils.toOllirType(type)).append(SPACE)
                .append(rhs.getCode()).append(END_STMT);

        return new OllirExprResult(code, computation);
    }


    private OllirExprResult visitVarRef(JmmNode node, Void unused) {
        String id = node.get("name");
        StringBuilder code = new StringBuilder();
        Optional<JmmNode> currentMethodOp = node.getAncestor(METHOD_DECL);

        if(currentMethodOp.isPresent()) {
            JmmNode currentMethodNode = currentMethodOp.get();
            String currentMethodName = currentMethodNode.get("name");
            List<Symbol> methodParams = table.getParameters(currentMethodName);
            int i = 1;
            for (Symbol methodParam: methodParams) {
                if(methodParam.getName().equals(id)){
                    code.append("$").append(i).append(".");
                }
                i++;
            }
        }
        Type type = TypeUtils.getExprType(node, table);
        String ollirType = OptUtils.toOllirType(type);

        code.append(id).append(ollirType);

        return new OllirExprResult(code.toString());
    }


    private OllirExprResult defaultVisit(JmmNode node, Void unused) {

        for (var child : node.getChildren()) {
            visit(child);
        }

        return OllirExprResult.EMPTY;
    }

}
