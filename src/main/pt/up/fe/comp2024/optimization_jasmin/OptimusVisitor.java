package pt.up.fe.comp2024.optimization_jasmin;

import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;

import java.util.ArrayList;
import java.util.List;

public class OptimusVisitor extends AJmmVisitor<String, JmmNode> {

    private boolean isChanged = false;
    public boolean hasItChanged(){ return isChanged; }

    @Override
    protected void buildVisitor() {
        addVisit("Add", this::simplerAdd);
        addVisit("Sub", this::simplerSub);
        addVisit("Mul", this::simplerMul);
        addVisit("Div", this::simplerDiv);
        addVisit("OptimusLoop", this::optimusForLoop);
        addVisit("BinaryOperation", this::binaryOp);
        addVisit("UnaryOperation", this::unaryOp);
        //  addVisit("deadCode", this::deadCode);
        // I dont know what more visitors to add
        setDefaultVisit(this::defaultVisit);
    }
    // default visitor, guarantees that all nodes are visited at least once
    private JmmNode defaultVisit(JmmNode node, String s) {
        for (var child : node.getChildren()) {
            visit(child, s);
        }
        return node;
     }
    // simplifies an expression, like having 5 instead of 2+3
    private JmmNode simplerAdd(JmmNode node, String s) {
        var left = node.getJmmChild(0);
        var right = node.getJmmChild(1);
        if (isConstant(left) && isConstant(right)) {
            int leftValue = Integer.parseInt(left.get("value"));
            int rightValue = Integer.parseInt(right.get("value"));
            int result = leftValue + rightValue;
            var newNode = new JmmNodeImpl("IntLiteral");
            newNode.put("value", String.valueOf(result));
            replaceNode(node, newNode);
            return newNode;
            }
        return defaultVisit(node, s);
     }
    // simplifies subtraction, like having 3 instead of 5-2
    private JmmNode simplerSub(JmmNode node, String s) {
        var left = node.getJmmChild(0);
        var right = node.getJmmChild(1);
        if (isConstant(left) && isConstant(right)) {
            int leftValue = Integer.parseInt(left.get("value"));
            int rightValue = Integer.parseInt(right.get("value"));
            int result = leftValue - rightValue;

            var newNode = new JmmNodeImpl("IntLiteral");
            newNode.put("value", String.valueOf(result));
            replaceNode(node, newNode);
            return newNode;
        }
        return defaultVisit(node, s);
    }

    private JmmNode simplerMul(JmmNode node, String s) {
        var left = node.getJmmChild(0);
        var right = node.getJmmChild(1);
        if (isConstant(left) && isConstant(right)) {
            int leftValue = Integer.parseInt(left.get("value"));
            int rightValue = Integer.parseInt(right.get("value"));
            int result = leftValue * rightValue;
            var newNode = new JmmNodeImpl("IntLiteral");
            newNode.put("value", String.valueOf(result));
            replaceNode(node, newNode);
            return newNode;
        }
        return defaultVisit(node, s);
    }

    private JmmNode simplerDiv(JmmNode node, String s) {
        var left = node.getJmmChild(0);
        var right = node.getJmmChild(1);
        if (isConstant(left) && isConstant(right)) {
            int leftValue = Integer.parseInt(left.get("value"));
            int rightValue = Integer.parseInt(right.get("value"));
            int result = leftValue / rightValue;
            var newNode = new JmmNodeImpl("IntLiteral");
            newNode.put("value", String.valueOf(result));
            replaceNode(node, newNode);
            return newNode;
        }
        return defaultVisit(node, s);
    }



 // makes sure we are using int literal values (1,2,3999, 10..)
    private boolean isConstant(JmmNode node) {
        return node.getKind().equals("IntLiteral");
    }

    // trying to optimize for loops.
    /* Examples where this would help.
        for (int i = 0; i < 10; i++) {
            int y = a + b; -> this operation will be calculated everytime it enters the for loop. and the value does not change.
            some more code...
        }
    After optimization:
        int y = a+b;
        for (int i = 0; i < 10; i++) {
            some more code...
        }
        Like this it wont consume unnecessary memory or CPU by calculating everytime the value of y.

   */
    private JmmNode optimusForLoop(JmmNode node, String s) {
      // each node represents one loop
        var body = node.getJmmChild(2); // loop body
        List<JmmNode> invariants = new ArrayList<>();

        for (JmmNode child : body.getChildren()) {
            if (isInvariant(child)) { // if we find a invariant, add to the arraylist
                invariants.add(child);
                }
         }
        for (JmmNode invariant : invariants) {
            body.removeJmmChild(invariant);
            node.add(invariant); // move it outside the loop? not sure here
         }
        return defaultVisit(node, s);
     }

// ------------------------------------------------------------------------------------------------------------
// ---------------------------------- Constant Folding optimization --------------------------------------------

    private boolean isInvariant(JmmNode node) {
        // Trying to check if the value of one node does not change during the loop. If it doesnt, it shouldnt be there!
        // We check first for all descendent nodes of the current node, and check if they are a "var" variable.
        // We then see if the variable name is i (which controls the loop)
        // Im not sure if this approach will correctly return invariants, because it may return a variable which is not "i" but is used somehow.
        return node.getDescendants().stream().noneMatch(n -> n.getKind().equals("Var") && n.get("name").equals("i"));
    }

    private JmmNode binaryOp(JmmNode node, String s) {

        switch (node.getKind()) {
            case "Add":
                simplerAdd(node, s);
                break;
            case "Sub":
                simplerSub(node, s);
                break;
            case "Mul":
                simplerMul(node, s);
                break;
            case "Div":
                simplerDiv(node, s);
                break;
            default:
                throw new UnsupportedOperationException("Unsupported binary operator: " + node.getKind());
        }
        isChanged = true;
        return node;
    }

    private JmmNode unaryOp(JmmNode node, String s) {
    var child = node.getJmmChild(0);
    if (isConstant(child)) {
        int value = Integer.parseInt(child.get("value"));
        int result;
        switch (node.getKind()) {
            case "Neg":
                result = -value;
                break;
            case "Not":
                result = value == 0 ? 1 : 0;
                break;
            default:
                throw new UnsupportedOperationException("Unsupported unary operator: " + node.getKind());
        }
        var newNode = new JmmNodeImpl("IntLiteral");
        newNode.put("value", String.valueOf(result));
        replaceNode(node, newNode);
        isChanged = true;

    }
    return node;
}

    private void replaceNode(JmmNode oldNode, JmmNode newNode){
    // first we need to get the parent node and verify if it is not null.
    var parent = oldNode.getParent();
    if (parent != null) {
        int index = parent.getChildren().indexOf(oldNode);
        parent.removeJmmChild(index);
        parent.add(newNode, index);
        newNode.setParent(parent);
    } else {
        return;
    }
}

}






