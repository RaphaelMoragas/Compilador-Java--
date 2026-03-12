package pt.up.fe.comp2024.optimization;

import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import static pt.up.fe.comp2024.ast.Kind.TYPE;

public class OptUtils {
    private static int tempNumber = -1;
    private static int ifNumber = 0;
    private static int whileNumber = 0;

    public static String getTemp() {
        return getTemp("tmp");
    }

    public static String getTemp(String prefix) {
        return prefix + getNextTempNum();
    }

    public static int getNextTempNum() {
        tempNumber += 1;
        return tempNumber;
    }

    public static String getIf() {
        return getIf("if");
    }

    public static String getIf(String prefix) {
        return prefix + getNextIfNum();
    }

    public static int getNextIfNum() {
        ifNumber += 1;
        return ifNumber;
    }

    public static int getNextWhileNum() {
        whileNumber += 1;
        return whileNumber;
    }

    public static String toOllirType(JmmNode typeNode) {

        TYPE.checkOrThrow(typeNode);

        String typeName = typeNode.get("name");
        boolean intArray = typeNode.hasAttribute("intArray");
        boolean varArgs = typeNode.hasAttribute("varArgs");

        return ((intArray || varArgs)? ".array" : "") + toOllirType(typeName);
    }

    public static String toOllirType(Type type) {
        StringBuilder ot = new StringBuilder();

        if(type.isArray() || type.hasAttribute("varArgs"))
            ot.append(".array");

        ot.append(toOllirType(type.getName()));

        return ot.toString();
    }

    private static String toOllirType(String typeName) {

        return "." + switch (typeName) {
            case "int" -> "i32";
            case "boolean" -> "bool";
            default -> typeName;
        };
    }
}
