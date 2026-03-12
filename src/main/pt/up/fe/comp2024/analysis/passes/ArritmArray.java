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

public class ArritmArray extends AnalysisVisitor{

    @Override
    public void buildVisitor() {
        addVisit(Kind.BINARY_EXPR, this::visitArritmArray);
    }

    private Void visitArritmArray(JmmNode arritimArray, SymbolTable table) {

        Type leftOfOp = TypeUtils.getExprType(arritimArray.getChild(0), table);
        Type rightOfOp = TypeUtils.getExprType(arritimArray.getChild(1), table);


        if(leftOfOp == null || rightOfOp == null) return null;

        if((leftOfOp.isArray()) || (rightOfOp.isArray())) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    NodeUtils.getLine(arritimArray),
                    NodeUtils.getColumn(arritimArray),
                    "Error: Array cannot be used in arithmetic operations",
                    null));
        }

        return null;
    }
}
