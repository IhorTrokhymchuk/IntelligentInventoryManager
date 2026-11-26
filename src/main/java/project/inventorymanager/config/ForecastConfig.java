package project.inventorymanager.config;

import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import project.inventorymanager.forecasting.DemandClassifier;
import project.inventorymanager.forecasting.ForecastEvaluator;
import project.inventorymanager.forecasting.ModelSelector;
import project.inventorymanager.forecasting.ReplenishmentCalculator;

@Configuration
public class ForecastConfig {
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public DemandClassifier demandClassifier() {
        return new DemandClassifier();
    }

    @Bean
    public ModelSelector modelSelector(
            DemandClassifier demandClassifier,
            @Value("${forecast.validation-periods:12}") int validationPeriods) {
        return new ModelSelector(demandClassifier, validationPeriods);
    }

    @Bean
    public ForecastEvaluator forecastEvaluator(
            ModelSelector modelSelector, DemandClassifier demandClassifier) {
        return new ForecastEvaluator(modelSelector, demandClassifier);
    }

    @Bean
    public ReplenishmentCalculator replenishmentCalculator(
            @Value("${forecast.lead-time-months:0.5}") double leadTimeMonths,
            @Value("${forecast.review-period-months:1}") double reviewPeriodMonths,
            @Value("${forecast.service-level:0.95}") double serviceLevel) {
        return new ReplenishmentCalculator(leadTimeMonths, reviewPeriodMonths, serviceLevel);
    }
}
