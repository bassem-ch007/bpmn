package tn.insat.eservices.tp2.helloworld;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class WeatherServices {
    private final ObjectMapper json;
    private final Environment environment;
    private final boolean live;
    private final String key;

    public WeatherServices(ObjectMapper json, Environment environment, @Value("${tp2.mode}") String mode,
                           @Value("${OPENWEATHER_API_KEY:}") String key) {
        this.json = json;
        this.environment = environment;
        this.live = switch (mode) {
            case "mock" -> false;
            case "live" -> true;
            default -> throw new IllegalArgumentException("TP2_MODE must be mock or live");
        };
        if (live && key.isBlank()) {
            throw new IllegalArgumentException("Live mode requires OPENWEATHER_API_KEY");
        }
        this.key = key;
        LoggerFactory.getLogger(getClass()).info("TP2 REST mode: {}", mode);
    }

    private String mockBase() {
        return "http://127.0.0.1:" + environment.getRequiredProperty("local.server.port") + "/tp2/mock";
    }

    public String weatherUrl(DelegateExecution execution) {
        String city = ProcessRequestDelegate.requiredText(execution, "ville");
        String url = live ? "https://api.openweathermap.org/data/2.5/weather?units=standard&appid="
                + encode(key) + "&q=" : mockBase() + "/weather?q=";
        return url + encode(city);
    }

    public String conversionUrl(DelegateExecution execution) {
        double kelvin = ProcessRequestDelegate.requiredNumber(execution, "WsResponse");
        return live ? "https://api.mathjs.org/v4/?expr=" + encode(kelvin + " - 273.15")
                : mockBase() + "/celsius?kelvin=" + kelvin;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static void checkStatus(String service, int status) {
        if (status < 200 || status >= 300) {
            throw new IllegalStateException(service + " returned HTTP " + status);
        }
    }

    public double kelvin(int status, String body) throws IOException {
        checkStatus("Weather", status);
        JsonNode temp = json.readTree(body).path("main").path("temp");
        if (!temp.isNumber() || !Double.isFinite(temp.doubleValue()) || temp.doubleValue() < 0) {
            throw new IllegalArgumentException("Expected a nonnegative numeric main.temp");
        }
        return temp.doubleValue();
    }

    public double celsius(int status, String body) {
        checkStatus("Conversion", status);
        double value = Double.parseDouble(body.strip());
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Expected a finite Celsius temperature");
        }
        return value;
    }
}
