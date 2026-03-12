package pt.up.fe.comp2024.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class Method {
    private final Type returnType;
    private final boolean isPublic;

    private final List<Symbol> params;
    private final List<Symbol> locals;
    private Collection<Object> varTable;
    private boolean isStatic;

    public Method(Type returnType, boolean isPublic){
        this.returnType = returnType;
        this.isPublic = isPublic;
        this.params = new ArrayList<>();
        this.locals = new ArrayList<>();

    }

    public void addParameter(String name, Type type){
        this.params.add(new Symbol(type, name));
    }

    public void addLocal(String name, Type type){
        this.locals.add(new Symbol(type, name));
    }

    public List<Symbol> getParams(){
        return params;
    }

    public List<Symbol> getLocals(){
        return locals;
    }

    public Type getReturnType() {
        return returnType;
    }

    public boolean getIsPublic(){
        return this.isPublic;
    }


    // trying to use this methods in calculating limits for jasmin
    public Collection<Object> getVarTable() {
        return this.varTable; 
    }

    public boolean isStaticMethod() {
        return this.isStatic; 
    }
    // --------------------------------------------------------------------
}
