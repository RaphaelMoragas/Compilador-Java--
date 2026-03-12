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

public class NotAnArray extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.ARRAY_ACCESS, this::visitArrayAccess);
    }

    private void addError(JmmNode jmmNode){
        addReport(Report.newError(
                Stage.SEMANTIC,
                NodeUtils.getLine(jmmNode),
                NodeUtils.getColumn(jmmNode),
                "Variable is not an array",
                null)
        );
    }

    private Void visitArrayAccess(JmmNode jmmNode, SymbolTable table) {
        Type t = TypeUtils.getExprType(jmmNode, table);
        boolean isVarArg = false;
        if(t.hasAttribute("varArg")){
            isVarArg = (boolean)t.getObject("varArg");
        }
        if(!t.isArray() && !isVarArg)
            addError(jmmNode);
        return null;
    }

}
