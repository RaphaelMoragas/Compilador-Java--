package pt.up.fe.comp2024.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2024.ast.Kind;

public class JmmSymbolVisitor extends AJmmVisitor <String, String> {

    private final JmmSymbolTable table;


    JmmSymbolVisitor(){
        super();
        table = new JmmSymbolTable();
        this.buildVisitor();
    }

    public JmmSymbolTable getTable() {
        return this.table;
    }

    @Override
    protected void buildVisitor() {
        addVisit("Program", this::dealWithProgram);
        addVisit("ImportDecl", this::dealWithImportDeclaration);
        addVisit("ClassDecl", this::dealWithClassDeclaration);
        addVisit("VarDecl", this::dealWithVariableDeclaration);
        addVisit("MethodDecl", this::dealWithMethod);
        addVisit("Param", this::dealWithParameterNode);
        setDefaultVisit(this::defaultVisitor);
    }

    private String defaultVisitor(JmmNode jmmNode, String s) {
        for (JmmNode child : jmmNode.getChildren()) { visit(child, "last"); }
        return s;
    }

    private String dealWithProgram(JmmNode node, String s){
        for(JmmNode child : node.getChildren()) visit(child);
        return s;
   }

    private String dealWithImportDeclaration(JmmNode node, String s){
        String imports = node.get("value").substring(1, node.get("value").length()-1);
        String import_ = String.join(".", imports.split(", "));

        this.table.imports.add(import_);

        return s;
    }


    private String dealWithClassDeclaration(JmmNode node, String s){
        this.table.className = node.get("name");
        if (node.get("hasParent").equals("true")) { this.table.sup = node.get("parent"); }
        for (JmmNode child : node.getChildren()) { visit(child, "last"); }
        return s;
    }


    private String dealWithVariableDeclaration(JmmNode node, String s) {
        JmmNode typeNode = node.getChildren().get(0);
        String typeName = typeNode.get("name");
        String varName = node.get("name");
        JmmNode parent = node.getParent();
        boolean isArray = typeNode.hasAttribute("intArray");
        if (parent.getKind().equals(Kind.METHOD_DECL.toString())) {
            table.methods.get(parent.get("name")).addLocal(varName, new Type(typeName, isArray));
        } else if (parent.getKind().equals(Kind.CLASS_DECL.toString())) {
            table.addField(varName, new Type(typeName, isArray));
        }
        return s;
    }

    private String dealWithMethod(JmmNode node, String s){
        if(node.get("isMain").equals("true")){
            this.table.addMethod("main", new Type("void", false), node.get("isPublic").equals("true"));
        }else {
            JmmNode typeNode = node.getJmmChild(0);
            boolean isArray = typeNode.hasAttribute("intArray");
            this.table.methods.put(node.get("name"), new Method(new Type(typeNode.get("name"), isArray), node.get("isPublic").equals("true")));
        }
        for (JmmNode child : node.getChildren()) { visit(child, "last"); }
        return s;
    }

    private String dealWithParameterNode(JmmNode node, String s){
        JmmNode methodNode = node.getParent();
        JmmNode typeNode = node.getJmmChild(0);
        boolean isArray = typeNode.hasAttribute("IntArray");
        boolean isVarArgs = typeNode.hasAttribute("varArgs");
        Type type = new Type(typeNode.get("name"),isArray);
        if(isVarArgs)
            type.putObject("varArg", true);
        this.table.methods.get(methodNode.get("name")).addParameter(node.get("name"),type);


        return s;
    }
}
