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

public class ArrayIndex extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.ARRAY_ACCESS, this::visitArrayAccess);
    }

    private Void visitArrayAccess(JmmNode jmmNode, SymbolTable table) {
        List<JmmNode> chil = jmmNode.getChildren();
        Type type = TypeUtils.getExprType(chil.get(1), table);

        if(type.getName().equals(TypeUtils.getIntTypeName())) {
            return null;
        }else {
        addReport(Report.newError(
                Stage.SEMANTIC,
                NodeUtils.getLine(jmmNode),
                NodeUtils.getColumn(jmmNode),
                "Error: Array access index is an expression of type integer",
                null));
        }
    return null;
    }
}
