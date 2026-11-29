package kz.agromarket.weather;

import java.time.Clock;
import kz.agromarket.config.AgroMarketProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Сыртқы API баптаулары application.yml-дан (agromarket.weather.*) */
@Configuration
public class WeatherConfig {

    @Bean
    public WeatherProvider weatherProvider(AgroMarketProperties properties) {
        AgroMarketProperties.Weather w = properties.weather();
        return new OpenMeteoAdapter(w.baseUrl(), w.timeoutMs());
    }

    @Bean
    public WeatherService weatherService(WeatherProvider provider) {
        return new WeatherService(provider, Clock.systemUTC());
    }
}
