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
import pt.up.fe.specs.util.SpecsCheck;

public class BinaryExpression extends AnalysisVisitor {

    private String currentMethod;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.BINARY_EXPR, this::visitBinExp);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        return null;
    }

    private Void visitBinExp(JmmNode binExp, SymbolTable table) {
        SpecsCheck.checkNotNull(currentMethod, () -> "Expected current method to be set");

        Type op = TypeUtils.getExprType(binExp, table);

        Type leftOfOp = TypeUtils.getExprType(binExp.getChild(0), table);
        Type rightOfOp = TypeUtils.getExprType(binExp.getChild(1), table);

        if (leftOfOp == null || rightOfOp == null)
            return null;


        if(!leftOfOp.getName().equals(rightOfOp.getName()) || !rightOfOp.getName().equals(op.getName()) ||
                leftOfOp.isArray() || rightOfOp.isArray() || op.isArray()){
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    NodeUtils.getLine(binExp),
                    NodeUtils.getColumn(binExp),
                    "Error: Incompatible types in " + op.getName() + " operation: " + leftOfOp.getName() + " and " + rightOfOp.getName(),
                    null));
        }

        return null;
    }

}
