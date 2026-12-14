package ma.ensa.notes.resultats.web;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Client REST inter-services : resolution des noms via Eureka (lb://)
 * et propagation de l'identite de l'appelant (en-tetes X-User-*).
 * Le builder @Primary (non load-balance) reste celui utilise par le client Eureka lui-meme :
 * sinon Eureka tenterait de resoudre son propre serveur via le load balancer.
 */
@Configuration
public class RestClientConfig {

    private static final String[] PROPAGATED = {"X-User-Id", "X-User-Name", "X-User-Role", "X-Etudiant-Id"};

    @Bean
    @Primary
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder().requestInterceptor((request, body, execution) -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                HttpServletRequest incoming = attrs.getRequest();
                for (String header : PROPAGATED) {
                    String value = incoming.getHeader(header);
                    if (value != null) {
                        request.getHeaders().set(header, value);
                    }
                }
            }
            return execution.execute(request, body);
        });
    }
}
