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

public class NotBooleanCondition extends AnalysisVisitor {
    @Override
    protected void buildVisitor() {
        addVisit(Kind.CONDITIONAL, this::visitCondition);
        addVisit(Kind.LOOP, this::visitCondition);
    }

    private Void visitCondition(JmmNode jmmNode, SymbolTable symbolTable) {
        Type expType = TypeUtils.getExprType(jmmNode.getChild(0), symbolTable);
        if(!expType.getName().equals(TypeUtils.getBoolTypeName()))
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    NodeUtils.getLine(jmmNode),
                    NodeUtils.getColumn(jmmNode),
                    "Condition should be a boolean expression",
                    null));
        return null;
    }
}
