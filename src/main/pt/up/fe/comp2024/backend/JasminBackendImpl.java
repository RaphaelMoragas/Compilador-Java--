package pt.up.fe.comp2024.backend;
import org.specs.comp.ollir.*;
import pt.up.fe.comp.jmm.jasmin.JasminBackend;
import pt.up.fe.comp.jmm.jasmin.JasminResult;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;


public class JasminBackendImpl implements JasminBackend {

    private ClassUnit classUnit;



        @Override
        public JasminResult toJasmin(OllirResult ollirResult) {

            this.classUnit = ollirResult.getOllirClass();

            var jasminGenerator = new JasminGenerator(ollirResult);
            var jasminCode = jasminGenerator.build();


            // Return the correctly generated Jasmin code
            return new JasminResult(ollirResult, jasminCode.toString(), jasminGenerator.getReports());
        }
}





