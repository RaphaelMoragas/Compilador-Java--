package pt.up.fe.comp2024.optimization_jasmin;

import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ast2jasmin.AstToJasmin;
import pt.up.fe.comp.jmm.jasmin.JasminResult;

import java.util.Collections;

public class AstToJasminImpl implements AstToJasmin {
    @Override
    public JasminResult toJasmin(JmmSemanticsResult semanticsResult) {

        var generator = new JasminGeneratorVisitor(semanticsResult.getSymbolTable());
        var code = generator.visit(semanticsResult.getRootNode());

        return new JasminResult(semanticsResult, code, Collections.emptyList());
    }

    @Override
    public JmmSemanticsResult optimize(JmmSemanticsResult semanticsResult) {
        // TODO: To implement for CP3
        // The idea here is to create a new visitor (OptimusVisitor) which does some optimizations like:
        // dead code removal, simplify expressions, loop optimization..
        // Following same approach that is used on other visitors.

        var optimusVisitor = new OptimusVisitor();
        var root = semanticsResult.getRootNode();
        optimusVisitor.visit(root);

        return new JmmSemanticsResult(root, semanticsResult.getSymbolTable(), semanticsResult.getReports(), semanticsResult.getConfig());



        //return AstToJasmin.super.optimize(semanticsResult);
    }
}
