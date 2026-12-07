package tn.insat.eservices.tp2.helloworld;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.camunda.bpm.engine.ProcessEngine;
import org.camunda.bpm.engine.task.Task;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:tp2;DB_CLOSE_DELAY=-1", "tp2.mode=mock"
})
class HelloworldProcessTest {
    @Autowired ProcessEngine engine;
    @MockitoSpyBean WeatherServices services;
    @MockitoSpyBean MockWeatherController mockApi;

    @DynamicPropertySource
    static void credentials(DynamicPropertyRegistry registry) {
        String password = UUID.randomUUID().toString();
        registry.add("TP2_ADMIN_PASSWORD", () -> password);
        registry.add("TP2_JOHN_PASSWORD", () -> password);
    }

    @BeforeEach
    void login() {
        engine.getIdentityService().setAuthentication("john", List.of());
    }

    @AfterEach
    void logout() {
        engine.getIdentityService().clearAuthentication();
    }

    private Task start() {
        var definition = engine.getRepositoryService().createProcessDefinitionQuery()
                .processDefinitionKey("helloworld").singleResult();
        assertThat(definition).isNotNull();
        var instance = engine.getFormService().submitStartForm(definition.getId(), Map.of("nom", "Inès"));
        Task task = engine.getTaskService().createTaskQuery().processInstanceId(instance.getId()).singleResult();
        assertThat(task.getName()).isEqualTo("Ajouter Bonjour");
        assertThat(task.getAssignee()).isEqualTo("john");
        return task;
    }

    @Test
    void johnCompletesBothFormsAndBothConnectorsRun() {
        Task task = start();
        String city = "Sidi Bou Saïd";
        engine.getFormService().submitTaskForm(task.getId(), Map.of("salutation", "Bonjour", "ville", city));
        verify(mockApi).weather(city);
        verify(mockApi).celsius(new java.math.BigDecimal("293.15"));
        logout(); // inspect history as the engine, without granting John Cockpit permissions
        var history = engine.getHistoryService();
        String id = task.getProcessInstanceId();
        var instance = history.createHistoricProcessInstanceQuery().processInstanceId(id).finished().singleResult();
        assertThat(instance.getEndActivityId()).isEqualTo("Event_0x47xd3");
        Map.of("nom", "Inès", "salutation", "Bonjour", "ville", city, "WsResponse", 293.15,
                "TempCelsius", 20.0, "greeting", "Hey! Bonjour Inès!").forEach((name, expected) ->
                assertThat(history.createHistoricVariableInstanceQuery().processInstanceId(id)
                        .variableName(name).singleResult().getValue()).isEqualTo(expected));
        assertThat(history.createHistoricIncidentQuery().processInstanceId(id).count()).isZero();
    }

    @Test
    void unavailableServiceLeavesJohnsTaskOpenForRetry() throws IOException {
        int unusedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            unusedPort = socket.getLocalPort();
        }
        doReturn("http://127.0.0.1:" + unusedPort + "/weather").when(services).weatherUrl(any());
        Task task = start();
        assertThatThrownBy(() -> engine.getFormService().submitTaskForm(task.getId(),
                Map.of("salutation", "Bonjour", "ville", "Tunis"))).hasRootCauseInstanceOf(java.net.ConnectException.class);
        assertThat(engine.getTaskService().createTaskQuery().taskId(task.getId()).count()).isOne();
    }

    @Test
    void missingCityPreventsCompletion() {
        Task task = start();
        assertThatThrownBy(() -> engine.getFormService().submitTaskForm(task.getId(), Map.of("salutation", "Bonjour")))
                .hasStackTraceContaining("Missing text variable ville");
        assertThat(engine.getTaskService().createTaskQuery().taskId(task.getId()).count()).isOne();
    }

    @Test
    void rejectsErrorsAndMalformedPayloads() {
        assertThatThrownBy(() -> services.kelvin(401, "{}")).hasMessageContaining("HTTP 401");
        assertThatThrownBy(() -> services.kelvin(200, "{")).isInstanceOf(IOException.class);
        assertThatThrownBy(() -> services.kelvin(200, "{}")).hasMessageContaining("main.temp");
        assertThatThrownBy(() -> services.celsius(503, "")).hasMessageContaining("HTTP 503");
        assertThatThrownBy(() -> services.celsius(200, "NaN")).hasMessageContaining("finite");
    }
}
