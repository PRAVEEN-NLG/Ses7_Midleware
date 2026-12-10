package demo;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Component;

@SpringBootApplication
public class PortalApplication {
    public static void main(String[] args) {
        SpringApplication.run(PortalApplication.class, args);
    }
}

@Component
class PortalRoutes extends RouteBuilder {
    @Value("${app.replica:A}")
    private String replica;

    @Override
    public void configure() {
        onException(IllegalStateException.class)
            .maximumRedeliveries(1)
            .redeliveryDelay(1000);

        from("platform-http:/registration?httpMethodRestrict=GET")
            .routeId("registration-status")
            .setHeader("Content-Type", constant("text/plain"))
            .setBody(constant("Registration 101: CONFIRMED | Camel " + replica + "\n"));

        from("platform-http:/retry-demo?httpMethodRestrict=GET")
            .routeId("recovery-demo")
            .process(exchange -> {
                Integer previous = exchange.getProperty("demo.attempt", Integer.class);
                int attempt = previous == null ? 1 : previous + 1;
                exchange.setProperty("demo.attempt", attempt);

                if (attempt == 1) {
                    throw new IllegalStateException("Simulated temporary failure");
                }

                exchange.getMessage().setHeader("Content-Type", "text/plain");
                exchange.getMessage().setBody(
                    "Camel " + replica + " recovered on attempt " + attempt + "\n");
            });
    }
}
