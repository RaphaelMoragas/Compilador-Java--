package pt.up.fe.comp2024.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2024.analysis.AnalysisVisitor;
import pt.up.fe.comp2024.ast.Kind;
import pt.up.fe.comp2024.ast.NodeUtils;


public class ThisInStatic extends AnalysisVisitor {


    private String currentMethod;
    @Override
    protected void buildVisitor() {
        addVisit(Kind.THIS, this::visitThis);
        addVisit(Kind.METHOD_DECL, this::visitMethod);
    }

    private Void visitMethod(JmmNode jmmNode, SymbolTable symbolTable) {
        currentMethod = jmmNode.get("name");
        return null;
    }

    private Void visitThis(JmmNode jmmNode, SymbolTable symbolTable) {
        if(currentMethod.equals("main")){
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    NodeUtils.getLine(jmmNode),
                    NodeUtils.getColumn(jmmNode),
                    "'This' Called inside an static method",
                    null));
        }

        return null;
    }
}
