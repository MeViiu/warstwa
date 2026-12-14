package pl.warstwa.api.infrastructure.model;

import org.springframework.stereotype.Component;
import pl.warstwa.api.application.quote.ModelAnalyzer;
import pl.warstwa.api.domain.quote.InvalidModelException;
import pl.warstwa.api.domain.quote.ModelAnalysis;

/**
 * Rozpoznaje format po zawartości pliku (nie po nazwie): 3MF to archiwum ZIP, wszystko inne czytamy jako STL.
 * Limity rozmiaru są tu, wspólne dla obu formatów.
 */
@Component
public class ModelFileAnalyzer implements ModelAnalyzer {

    static final int MAX_FILE_BYTES = 50 * 1024 * 1024;

    private final StlAnalyzer stl = new StlAnalyzer();
    private final ThreeMfAnalyzer threeMf = new ThreeMfAnalyzer();

    @Override
    public ModelAnalysis analyze(byte[] file) {
        if (file == null || file.length == 0) {
            throw new InvalidModelException("Plik modelu jest pusty");
        }
        if (file.length > MAX_FILE_BYTES) {
            throw new InvalidModelException("Plik modelu może mieć najwyżej 50 MB");
        }
        return ThreeMfAnalyzer.isZip(file) ? threeMf.analyze(file) : ModelAnalysis.single(stl.analyze(file));
    }
}
