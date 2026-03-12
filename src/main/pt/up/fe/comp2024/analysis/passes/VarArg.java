package pt.up.fe.comp2024.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2024.analysis.AnalysisVisitor;
import pt.up.fe.comp2024.ast.Kind;
import pt.up.fe.comp2024.ast.NodeUtils;
import java.util.List;


public class VarArg extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.VAR_DECL, this::visitVarDecl);
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
    }

    private Void visitMethodDecl(JmmNode methodDecl, SymbolTable table) {
        String methodDeclName = methodDecl.get("name");
        if(methodDecl.get("isMain").equals("true")){
            return null;
        }
        // Checking return type should not be vararg
        JmmNode ret = methodDecl.getChild(0);
        if (ret.hasAttribute("varArg")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    NodeUtils.getLine(methodDecl),
                    NodeUtils.getColumn(methodDecl),
                    String.format("Erro: Method " + methodDeclName + " return type cannot be vararg"),
                    null)
            );
        }

        List<Symbol> params = table.getParameters(methodDeclName);
        boolean lastParamIsVarArg = false;
        int varArgCount = 0;
        int lastIndex = params.size() - 1;
        List<Symbol> param = table.getParameters(methodDeclName);

        for (int i = 0; i < param.size(); i++) {
            if (param.get(i).getType().hasAttribute("varArg")) {
                varArgCount++;
                if (i == lastIndex) {
                    lastParamIsVarArg = true;
                }
            }
        }

        if (varArgCount > 1) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    NodeUtils.getLine(methodDecl),
                    NodeUtils.getColumn(methodDecl),
                    String.format("Erro: Only one parameter can be vararg in the method declaration" + methodDeclName),
                    null)
            );
        }

        if (varArgCount == 1 && !lastParamIsVarArg) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    NodeUtils.getLine(methodDecl),
                    NodeUtils.getColumn(methodDecl),
                    String.format("Erro: A vararg type must always be the type of the last parameter in the method declaration " + methodDeclName),
                    null)
            );
        }

        return null;
    }

    private Void visitVarDecl(JmmNode varDecl, SymbolTable table) {
        String varName = varDecl.get("name");
        JmmNode var = varDecl.getChild(0);

        if (var.hasAttribute("varArg") || varDecl.getKind().equals("varArg")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    NodeUtils.getLine(varDecl),
                    NodeUtils.getColumn(varDecl),
                    String.format("Erro: Variable declaration or field declaration" + varName + "cannot be vararg"),
                    null)
            );
        }

        return null;
    }

}
