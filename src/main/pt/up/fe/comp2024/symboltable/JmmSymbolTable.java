package pt.up.fe.comp2024.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;

import java.util.*;

public class JmmSymbolTable implements SymbolTable {

    protected String className;
    protected  String sup;
    protected final List<String> imports;
    protected final List<Symbol> fields;
    protected final Map<String, Method> methods;

    public JmmSymbolTable() {
        this.className = "";
        this.sup = "";
        this.imports = new ArrayList<>();
        this.fields = new ArrayList<>();
        this.methods = new HashMap<>();
    }

    public void addField(String name, Type type){
        this.fields.add(new Symbol(type, name));
    }

    public void addMethod(String name, Type returnType, boolean isPublic){
        this.methods.put(name, new Method(returnType, isPublic));
    }

    @Override
    public List<String> getImports() {
        return this.imports;
    }

    @Override
    public String getClassName() {
        return className;
    }

    @Override
    public String getSuper() {
        return this.sup;
    }

    @Override
    public List<Symbol> getFields() {
        return this.fields;
    }

    @Override
    public List<String> getMethods() {
        return new ArrayList<>(this.methods.keySet());//return Collections.unmodifiableList(methods);
    }

    @Override
    public Type getReturnType(String methodSignature) {
        if (methods.containsKey(methodSignature)) {
            return methods.get(methodSignature).getReturnType();
        } else {
            return null;
        }
    }

    @Override
    public List<Symbol> getParameters(String methodSignature) {
        if (methods.containsKey(methodSignature)) {
            return methods.get(methodSignature).getParams();
        } else {
            return null;
        }
    }

    @Override
    public List<Symbol> getLocalVariables(String methodSignature) {
        if (methods.containsKey(methodSignature)) {
            return methods.get(methodSignature).getLocals();
        } else {
            throw new RuntimeException("Method signature not found: " + methodSignature);
        }
    }

}
