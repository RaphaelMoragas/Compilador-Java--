package pt.up.fe.comp2024.optimization;

import org.specs.comp.ollir.parser.OllirParserTokenManager;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2024.optimization_jasmin.OptimusVisitor;


import java.util.Collections;

public class JmmOptimizationImpl implements JmmOptimization {

    @Override
    public OllirResult toOllir(JmmSemanticsResult semanticsResult) {

        OllirGeneratorVisitor visitor = new OllirGeneratorVisitor(semanticsResult.getSymbolTable());
        String ollirCode = visitor.visit(semanticsResult.getRootNode());
        return new OllirResult(semanticsResult, ollirCode, Collections.emptyList());
    }

    @Override
    public OllirResult optimize(OllirResult ollirResult) {
        // Print initial information
        System.out.println("Optimizing OLLIR code....");
        System.out.println(ollirResult.getOllirClass().getMethods().get(0).getInstructions());

        // We need to create an instance of OptimusVisitor in order to apply constantFolding functions.


        // Print the optimized instructions
        System.out.println("OPTIMIZED OLLIR code:");
        System.out.println(ollirResult.getOllirClass().getMethods().get(0).getInstructions());

        return ollirResult;
    }
}
