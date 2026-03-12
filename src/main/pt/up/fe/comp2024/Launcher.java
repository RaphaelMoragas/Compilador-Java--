package pt.up.fe.comp2024;

import org.specs.comp.ollir.*;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.jasmin.JasminResult;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.parser.JmmParserResult;
import pt.up.fe.comp2024.analysis.JmmAnalysisImpl;
import pt.up.fe.comp2024.backend.IfElseInstruction;
import pt.up.fe.comp2024.backend.JasminBackendImpl;
import pt.up.fe.comp2024.backend.JasminGenerator;
import pt.up.fe.comp2024.optimization.JmmOptimizationImpl;
import pt.up.fe.comp2024.parser.JmmParserImpl;
import pt.up.fe.specs.util.SpecsIo;
import pt.up.fe.specs.util.SpecsSystem;

import java.util.List;
import java.util.Map;

public class Launcher {

    public static void main(String[] args) {
        SpecsSystem.programStandardInit();

        Map<String, String> config = CompilerConfig.parseArgs(args);

        var inputFile = CompilerConfig.getInputFile(config).orElseThrow();
        if (!inputFile.isFile()) {
            throw new RuntimeException("Option '-i' expects a path to an existing input file, got '" + args[0] + "'.");
        }
        String code = SpecsIo.read(inputFile);

        // Parsing stage
        JmmParserImpl parser = new JmmParserImpl();
        JmmParserResult parserResult = parser.parse(code, config);
        TestUtils.noErrors(parserResult.getReports());

        // Print AST
        System.out.println(parserResult.getRootNode().toTree());

        // Semantic Analysis stage
        JmmAnalysisImpl sema = new JmmAnalysisImpl();
        JmmSemanticsResult semanticsResult = sema.semanticAnalysis(parserResult);
        TestUtils.noErrors(semanticsResult.getReports());

        // Optimization stage
        JmmOptimizationImpl ollirGen = new JmmOptimizationImpl();
        OllirResult ollirResult = ollirGen.toOllir(semanticsResult);
        TestUtils.noErrors(ollirResult.getReports());

        // Print OLLIR code
        System.out.println(ollirResult.getOllirCode());

        // Code generation stage
        JasminBackendImpl jasminGen = new JasminBackendImpl();
        JasminResult jasminResult = jasminGen.toJasmin(ollirResult);
        TestUtils.noErrors(jasminResult.getReports());

        // Print Jasmin code
        BinaryOpInstruction condition = new BinaryOpInstruction(
                new LiteralElement("10", new Type(ElementType.INT32)),
                new Operation(OperationType.LTH, new Type(ElementType.INT32)), // Use the correct enum type
                new LiteralElement("20", new Type(ElementType.INT32))
        );

        List<Instruction> thenInstructions = List.of(
                new SingleOpInstruction(new LiteralElement("10", new Type(ElementType.INT32)))
        );
        List<Instruction> elseInstructions = List.of(
                new SingleOpInstruction(new LiteralElement("20", new Type(ElementType.INT32)))
        );

        IfElseInstruction ifElseInstruction = new IfElseInstruction(condition, thenInstructions, elseInstructions);

        // Generate Jasmin code
        JasminGenerator generator = new JasminGenerator(ollirResult);
        String jasminCode = generator.generateConditionalBranch(ifElseInstruction);
        System.out.println(jasminCode);

        System.out.println(jasminResult.getJasminCode());
    }

}
