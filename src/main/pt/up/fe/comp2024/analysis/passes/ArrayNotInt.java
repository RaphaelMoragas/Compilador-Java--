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


public class ArrayNotInt extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.ARRAY_ACCESS, this::visitArrayAccess);
    }

    private Void visitArrayAccess(JmmNode jmmNode, SymbolTable table) {

        Type arr = TypeUtils.getExprType(jmmNode, table);

        if (arr.isArray()) {
            List<JmmNode> chil = jmmNode.getChildren();

            for(JmmNode i : chil) {
                Type t = TypeUtils.getExprType(i, table);
                if(!t.getName().equals(TypeUtils.getIntTypeName())){
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            NodeUtils.getLine(jmmNode),
                            NodeUtils.getColumn(jmmNode),
                            "Error: Array child is not an integer.",
                            null));

                }
                if (!t.getName().equals("int")) {
                    var message = String.format("Error: Array access index is not an integer in '%s'", jmmNode);
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            NodeUtils.getLine(jmmNode),
                            NodeUtils.getColumn(jmmNode),
                            message,
                            null)
                    );
                }
            }

        }

        if (jmmNode.getKind().equals(Kind.ARRAY_INSTA.toString())) {
            Type expectedType = TypeUtils.getExprType(jmmNode.getParent(), table);
            if (!expectedType.isArray() || !expectedType.getName().equals(TypeUtils.getIntTypeName())) {
                var message = "Error: Array initializer can only be used in contexts accepting arrays of integers";
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        NodeUtils.getLine(jmmNode),
                        NodeUtils.getColumn(jmmNode),
                        message,
                        null)
                );
            }
        }


        return null;
    }


}
