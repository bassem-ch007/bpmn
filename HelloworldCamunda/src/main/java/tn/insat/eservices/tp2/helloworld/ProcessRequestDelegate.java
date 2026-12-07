package tn.insat.eservices.tp2.helloworld;

import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProcessRequestDelegate implements JavaDelegate {
    private static final Logger LOG = LoggerFactory.getLogger(ProcessRequestDelegate.class);

    static String requiredText(DelegateExecution execution, String name) {
        if (execution.getVariable(name) instanceof String value && !value.isBlank()) {
            return value.strip();
        }
        throw new IllegalArgumentException("Missing text variable " + name);
    }

    static double requiredNumber(DelegateExecution execution, String name) {
        if (execution.getVariable(name) instanceof Number number && Double.isFinite(number.doubleValue())) {
            return number.doubleValue();
        }
        throw new IllegalArgumentException("Missing numeric variable " + name);
    }

    @Override
    public void execute(DelegateExecution execution) {
        String greeting = "Hey! " + requiredText(execution, "salutation") + " "
                + requiredText(execution, "nom") + "!";
        execution.setVariable("greeting", greeting);
        LOG.info("{} {}: {} K, {} °C", greeting, requiredText(execution, "ville"),
                requiredNumber(execution, "WsResponse"), requiredNumber(execution, "TempCelsius"));
    }
}
