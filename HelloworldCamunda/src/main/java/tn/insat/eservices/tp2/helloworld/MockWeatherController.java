package tn.insat.eservices.tp2.helloworld;

import java.math.BigDecimal;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/tp2/mock")
@ConditionalOnProperty(name = "tp2.mode", havingValue = "mock")
public class MockWeatherController {
    @GetMapping("/weather")
    public Map<String, Object> weather(@RequestParam String q) {
        return Map.of("name", q, "main", Map.of("temp", 293.15));
    }

    @GetMapping("/celsius")
    public String celsius(@RequestParam BigDecimal kelvin) {
        return kelvin.subtract(new BigDecimal("273.15")).toPlainString();
    }
}
