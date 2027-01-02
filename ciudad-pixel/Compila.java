import java.io.File;
import java.util.Arrays;
import org.teavm.backend.javascript.JSModuleType;
import org.teavm.tooling.ConsoleTeaVMToolLog;
import org.teavm.tooling.TeaVMTargetType;
import org.teavm.tooling.TeaVMTool;
import org.teavm.vm.TeaVMOptimizationLevel;

/** Pasa el motor de Java a JavaScript. uso: Compila carpeta-de-clases carpeta-de-salida */
public final class Compila {
    public static void main(String[] a) throws Exception {
        TeaVMTool t = new TeaVMTool();
        t.setLog(new ConsoleTeaVMToolLog(false));
        t.setTargetType(TeaVMTargetType.JAVASCRIPT);
        t.setMainClass("com.pixelsociety.fondovivo.Closet");
        t.setTargetDirectory(new File(a[1]));
        t.setTargetFileName("monito.js");
        t.setJsModuleType(JSModuleType.ES2015);
        t.setObfuscated(true);
        t.setOptimizationLevel(TeaVMOptimizationLevel.ADVANCED);
        t.generate();
        t.getProblemProvider().getSevereProblems().forEach(p -> System.out.println(p.getText() + " " + Arrays.toString(p.getParams()) + " " + p.getLocation()));
        if (!t.getProblemProvider().getSevereProblems().isEmpty()) System.exit(1);
    }
}
