package pt.up.fe.comp2024.symboltable;

import pt.up.fe.comp.jmm.ast.JmmNode;

public class JmmSymbolTableBuilder{

    public static JmmSymbolTable build(JmmNode root) {
        JmmSymbolVisitor vis = new JmmSymbolVisitor();
        vis.visit(root);
        return vis.getTable();
    }
}
