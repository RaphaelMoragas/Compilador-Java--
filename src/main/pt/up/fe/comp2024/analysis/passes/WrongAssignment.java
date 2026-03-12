package pt.up.fe.comp2024.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2024.analysis.AnalysisVisitor;
import pt.up.fe.comp2024.ast.Kind;
import pt.up.fe.comp2024.ast.NodeUtils;
import pt.up.fe.comp2024.ast.TypeUtils;

import java.util.List;
import java.util.Optional;

public class WrongAssignment extends AnalysisVisitor {
    @Override
    protected void buildVisitor() {
        addVisit(Kind.ASSIGN_STMT, this::visitAssignStmt);
        addVisit(Kind.RETURN_STMT, this::visitReturnStmt);
        addVisit(Kind.METHOD_CALL_EXPR, this::visitMethodCallExpr);
    }

    private Void visitMethodCallExpr(JmmNode jmmNode, SymbolTable symbolTable) {
        List<Symbol> params = symbolTable.getParameters(jmmNode.get("name"));
        if(params == null) return null;
        int i = 0;
        if(params.isEmpty() && jmmNode.getChildren().size() > 1) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    NodeUtils.getLine(jmmNode.getChild(i)),
                    NodeUtils.getColumn(jmmNode.getChild(i)),
                    "No arguments expected",
                    null));
            return null;
        }
        for(i = 0; i < params.size(); i ++){
            if(jmmNode.getChild(i + 1) == null) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        NodeUtils.getLine(jmmNode.getChild(i)),
                        NodeUtils.getColumn(jmmNode.getChild(i)),
                        "Missing Arguments",
                        null));
                return null;
            }
            if(!TypeUtils.areTypesAssignable(params.get(i).getType(), TypeUtils.getExprType(jmmNode.getChild(i+1),symbolTable),symbolTable)){
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        NodeUtils.getLine(jmmNode.getChild(i)),
                        NodeUtils.getColumn(jmmNode.getChild(i)),
                        "Wrong Argument type",
                        null));
                return null;
            }
        }
        if(!params.isEmpty() && params.get(params.size() - 1).getType().hasAttribute("varArg")){
            for(int j = i + 1; j < jmmNode.getChildren().size();j++){
                Type exprType = TypeUtils.getExprType(jmmNode.getChild(j),symbolTable);
                if(!exprType.getName().equals(TypeUtils.getIntTypeName()) || exprType.isArray()){
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            NodeUtils.getLine(jmmNode.getChild(j)),
                            NodeUtils.getColumn(jmmNode.getChild(j)),
                            "Wrong Argument type",
                            null));
                    return null;
                }
            }
        }
        return null;
    }

    private Void visitReturnStmt(JmmNode jmmNode, SymbolTable symbolTable) {
        Optional<JmmNode> tempNode = jmmNode.getAncestor(Kind.METHOD_DECL);
        if(tempNode.isPresent()){
            JmmNode methodDeclNode = tempNode.get();
            Type retType = symbolTable.getReturnType(methodDeclNode.get("name"));
            Type exprType = TypeUtils.getExprType(jmmNode.getChild(0),symbolTable);
            if(exprType == null) return null;
            if(!TypeUtils.areTypesAssignable(retType,exprType,symbolTable)){
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        NodeUtils.getLine(jmmNode),
                        NodeUtils.getColumn(jmmNode),
                        "Return type of " + methodDeclNode.get("name") + " should be " + retType.getName() + (retType.isArray()? " Array" : "") + " got " + exprType.getName() + (exprType.isArray()? " Array" : "") + " instead",
                        null));
            }
        }
        return null;
    }

    private Void visitAssignStmt(JmmNode jmmNode, SymbolTable symbolTable) {
        JmmNode left = jmmNode.getChild(0);
        JmmNode right = jmmNode.getChild(1);
        Type t1 = TypeUtils.getExprType(left, symbolTable);
        Type t2 = TypeUtils.getExprType(right, symbolTable);
        if(t1 == null) return null;
        if(t2 == null){
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    NodeUtils.getLine(jmmNode),
                    NodeUtils.getColumn(jmmNode),
                    "Can not verify the type of expression on the right",
                    null));
            return null;
        }
        List<String> imports = symbolTable.getImports();
        if(imports.contains(t1.getName()) && imports.contains(t2.getName())) return null;
        if(!TypeUtils.areTypesAssignable(t1, t2, symbolTable) && !(Kind.METHOD_CALL_EXPR.check(right) && imports.contains(t2.getName()))) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    NodeUtils.getLine(jmmNode),
                    NodeUtils.getColumn(jmmNode),
                    "Wrong Assigment",
                    null));
        }

        return null;
    }
}
