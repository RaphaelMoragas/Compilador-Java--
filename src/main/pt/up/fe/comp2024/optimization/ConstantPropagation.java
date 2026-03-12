package pt.up.fe.comp2024.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp2024.symboltable.JmmSymbolTable;

import java.util.HashMap;
import java.util.Map;

public class ConstantPropagation extends AJmmVisitor<String, String> {

    SymbolTable table;
    private boolean modified = false;

    static Map<String, String> kind = new HashMap<>(); //VarName:VarKind
    static Map<String, Integer> scope = new HashMap<>(); //VarName:VarScope
    static Map<String, Integer> val = new HashMap<>(); //VarName:VarValue

    @Override
    protected void buildVisitor() {
        addVisit("VarRefExpr", this::dealWithVar);
        addVisit("MethodDecl", this::dealWithMethod);
    }

    private String defaultVisit(JmmNode jmmNode, String s) {
        for (JmmNode child : jmmNode.getChildren()) {
            visit(child, s);
        }
        return null;
    }

    private void replaceNode(JmmNode oldNode, JmmNode newNode) {
        if (oldNode == null || newNode == null) return;
        oldNode.replace(newNode);
        this.modified = true;
    }

    private String dealWithVar(JmmNode node, String s) {
        String var = node.get("name");

        // Verifique se a variável é uma constante conhecida e substitua
        if (val.containsKey(var)) {
            Integer valValue = val.get(var);

            JmmNode newNode = new JmmNodeImpl("IntegerLiteral", node);
            newNode.put("value", valValue.toString());

            replaceNode(node, newNode);
        }

        return null;
    }

    private String dealWithMethod(JmmNode node, String s) {
        // Inicialização do Mapa de Constantes
        Map<String, Integer> constants = new HashMap<>();

        // Função Recursiva para Visitar Nós e Propagar Constantes
        visitAndPropagate(node, constants);

        return null;
    }

    private void visitAndPropagate(JmmNode node, Map<String, Integer> constants) {
        for (JmmNode child : node.getChildren()) {
            visitAndPropagate(child, constants);
        }

        // Se o nó é uma atribuição, atualiza o mapa de constantes
        if (node.getKind().equals("AssignStmt")) {
            String varName = node.getJmmChild(0).get("name");
            JmmNode valueNode = node.getJmmChild(1);
            String value = evaluateExpression(valueNode, constants);

            // Atualiza o mapa de constantes independentemente do valor
            constants.put(varName, Integer.parseInt(value));
        } else if (node.getKind().equals("VarRefExpr")) {
            String varName = node.get("name");
            if (constants.containsKey(varName)) {
                JmmNode newNode = new JmmNodeImpl("IntegerLiteral", node);
                newNode.put("value", constants.get(varName).toString());
                replaceNode(node, newNode);
            }
        } else {
            defaultVisit(node, null);
        }
    }

    private String evaluateExpression(JmmNode node, Map<String, Integer> constants) {
        if (node.getKind().equals("VarRefExpr")) {
            String varName = node.get("name");
            if (constants.containsKey(varName)) {
                return constants.get(varName).toString();
            }
        }
        return node.get("value");
    }
}