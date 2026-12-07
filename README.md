# INSAT TP2 · Helloworld

The executable Spring Boot JAR hosts Camunda 7, its webapps and a file-backed H2 database. Use JDK 17 and Maven 3.6.3 or newer. The project uses Spring Boot 3.5.5 and Camunda 7.24.0. [Camunda compatibility table](https://docs.camunda.org/manual/7.24/user-guide/spring-boot-integration/version-compatibility/)

## Build and run

From the repository root, run the following in Bash. Maven downloads dependencies on the first build. The tests start their own HTTP server on a random port and use in-memory H2.

```bash
cd HelloworldCamunda
mvn clean verify
# On first startup choose two local passwords. Keep them for subsequent launches.
read -rsp "Password for demo: " TP2_ADMIN_PASSWORD; echo
read -rsp "Password for john: " TP2_JOHN_PASSWORD; echo
export TP2_ADMIN_PASSWORD TP2_JOHN_PASSWORD
java -jar target/Helloworld-1.0-SNAPSHOT.jar
```

Run the JAR from the same directory each time to reuse the H2 database. The variables initialize the accounts on first creation. Use Admin to change an existing password.

| Application | Local URL | Account |
| --- | --- | --- |
| Tasklist | http://localhost:8090/camunda/app/tasklist/default/ | `john` with the chosen John password |
| Cockpit | http://localhost:8090/camunda/app/cockpit/default/ | `demo` with the chosen administrator password |
| Admin | http://localhost:8090/camunda/app/admin/default/ | `demo` with the chosen administrator password |

In Tasklist, sign in as John, choose **Start process → Helloworld**, enter **Nom**, and start. Open **Ajouter Bonjour**, enter **Salutation** and **Ville**, and choose **Complete**. Both service tasks run synchronously. The delegate logs the greeting and both temperatures and saves the `greeting` variable before **Fin**. If a service fails, completion rolls back and John can retry the task.

## REST modes

- **Mock** is the default. Both Camunda HTTP Connectors call the embedded application's loopback HTTP endpoints. The weather fixture returns 293.15 K for each city. The conversion endpoint subtracts 273.15 and returns 20 °C for that fixture.
- **Live** calls OpenWeatherMap over HTTPS for the supplied city in standard units, then sends the Kelvin subtraction expression to Math.js. Set the following in the same shell before starting the JAR. Look for `TP2 REST mode` in the startup log.

```bash
export TP2_MODE=live
read -rsp "New OpenWeatherMap key: " OPENWEATHER_API_KEY; echo
export OPENWEATHER_API_KEY
```

Revoke the previously published OpenWeatherMap key at the provider and generate a replacement. The old value remains in Git history. Keep the replacement in the environment. Unset `TP2_MODE` to return to mock mode.

The BPMN keeps the original process, forms, delegate and HTTP connectors. Connector expressions use Spring beans for URL encoding, HTTP status checks and numeric parsing. The Java 25 GraalJS overrides and the inline scripts are unnecessary on this Java 17 implementation. [INSAT TP2](https://insatunisia.github.io/TP-eServices/tp2/)
