package pl.warstwa.api.application.quote;

import pl.warstwa.api.domain.quote.ModelAnalysis;

/**
 * Odczytuje wymiary i objętość z pliku modelu 3D (całość i osobne płyty projektu Bambu Studio).
 * Odrzuca pliki, których nie da się bezpiecznie przeliczyć.
 */
public interface ModelAnalyzer {

    ModelAnalysis analyze(byte[] file);
}
