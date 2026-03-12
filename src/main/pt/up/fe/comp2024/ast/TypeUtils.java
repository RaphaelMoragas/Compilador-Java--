package pt.up.fe.comp2024.ast;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;

import java.util.Optional;

public class TypeUtils {

    private static final String INT_TYPE_NAME = "int";
    private static final String BOOL_TYPE_NAME = "boolean";
    private static final String IMPORTED_TYPE_NAME = "imported";

    public static String getIntTypeName() {
        return INT_TYPE_NAME;
    }
    public static String getBoolTypeName() {
        return BOOL_TYPE_NAME;
    }
    public static String getImportedTypeName(){return IMPORTED_TYPE_NAME;}

    /**
     * Gets the {@link Type} of an arbitrary expression.
     *
     * @param expr
     * @param table
     * @return
     */
    public static Type getExprType(JmmNode expr, SymbolTable table) {
        // TODO: Simple implementation that needs to be expanded

        var kind = Kind.fromString(expr.getKind());

        return switch (kind) {
            case BINARY_EXPR -> getBinExprType(expr);
            case VAR_REF_EXPR -> getVarExprType(expr, table);
            case ARRAY_ACCESS -> getArrayAccessType(expr, table);
            case INTEGER_LITERAL, ARRAY_LENGTH -> new Type(INT_TYPE_NAME, false);
            case BOOL_LITERAL, NEGATION -> new Type(BOOL_TYPE_NAME, false);
            case CLASS_INSTA -> new Type(expr.get("name"), false);
            case ARRAY_CREATION, ARRAY_INSTA -> new Type(INT_TYPE_NAME, true);
            case METHOD_CALL_EXPR -> getMethodCallType(expr,table);
            case THIS -> new Type(table.getClassName(), false);
            default -> throw new UnsupportedOperationException("Can't compute type for expression kind '" + kind + "'");
        };
    }

    private static Type getArrayAccessType(JmmNode expr, SymbolTable table) {
        JmmNode vNameNode = expr.getChild(0);
        return getExprType(vNameNode, table);
    }

    private static Type getMethodCallType(JmmNode expr, SymbolTable table) {
        Optional<Type> typeOptional = table.getReturnTypeTry(expr.get("name"));
        if(typeOptional.isEmpty()){
            JmmNode classNode = expr.getChild(0);
            if(classNode.hasAttribute("name")){
                Type classT = getExprType(classNode, table);
                if(classT == null) return null;
                String className = classT.getName();
                if(table.getSuper().equals(className))
                    return new Type(table.getClassName(), false);
                else if (table.getImports().contains(className)) {
                    Type type = new Type(className, false);
                    type.putObject("imported", true);
                    return type;
                }
            }
        }else{
            return typeOptional.get();
        }
        return null;
    }

    private static Type getBinExprType(JmmNode binaryExpr) {
        // TODO: Simple implementation that needs to be expanded

        String operator = binaryExpr.get("op");

        return switch (operator) {
            case "+", "*", "-", "/" -> new Type(INT_TYPE_NAME, false);
            case "<", "&&" -> new Type(BOOL_TYPE_NAME, false);
            default ->
                    throw new RuntimeException("Unknown operator '" + operator + "' of expression '" + binaryExpr + "'");
        };
    }


    private static Type getVarExprType(JmmNode varRefExpr, SymbolTable table) {
        String varRefName = varRefExpr.get("name");

        for(Symbol f : table.getFields())
            if(f.getName().equals(varRefName))
                return f.getType();

        JmmNode currentMethodNode = varRefExpr;
        while(!currentMethodNode.getKind().equals("MethodDecl"))
            currentMethodNode = currentMethodNode.getParent();

        String currentMethod = currentMethodNode.get("name");

        for(Symbol p : table.getParameters(currentMethod))
            if(p.getName().equals(varRefName))
                return p.getType();

        for(Symbol l : table.getLocalVariables(currentMethod))
            if(l.getName().equals(varRefName))
                return l.getType();

        for(String l : table.getImports())
            if(l.equals(varRefName)) {
                Type t = new Type(l, false);
                t.putObject("isImported", true);
                return t;
            }
        return null;
    }


    /**
     * @param sourceType
     * @param destinationType
     * @return true if sourceType can be assigned to destinationType
     */
    public static boolean areTypesAssignable(Type sourceType, Type destinationType, SymbolTable table) {
        if(sourceType.hasAttribute("varArg"))
            return destinationType.getName().equals(getIntTypeName());
        if(sourceType.getName().equals(table.getClassName()) && destinationType.getName().equals(table.getSuper()) ||
                destinationType.getName().equals(table.getClassName()) && sourceType.getName().equals(table.getSuper()))
            return true;
        return sourceType.getName().equals(destinationType.getName()) ||
                (sourceType.isArray() == destinationType.isArray());
    }
}
