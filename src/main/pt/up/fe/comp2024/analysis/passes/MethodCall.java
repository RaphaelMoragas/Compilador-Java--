package pt.up.fe.comp2024.analysis.passes;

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

public class MethodCall extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_CALL_EXPR, this::visitMethodCall);
    }

    private Void visitMethodCall(JmmNode jmmNode, SymbolTable symbolTable) {

        String methodCall = jmmNode.get("name");

        JmmNode leftChildNode = jmmNode.getChild(0);
        Type leftchildType = TypeUtils.getExprType(leftChildNode, symbolTable);

        if(symbolTable.getMethods().contains(methodCall)) return null;

        boolean leftChildIsImported = false;
        boolean leftChildIsSuper = false;
        if(leftchildType != null) {
            leftChildIsImported = (symbolTable.getImports().contains(leftchildType.getName()));
            leftChildIsSuper = (symbolTable.getSuper().equals(leftchildType.getName()));
        }else{

        }
        if(!leftChildIsImported && !leftChildIsSuper && symbolTable.getSuper().isEmpty()){
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    NodeUtils.getLine(jmmNode),
                    NodeUtils.getColumn(jmmNode),
                    "Error: Method used does not exists and its not imported nor extended.",
                    null));
        }
        return null;
    }
}


