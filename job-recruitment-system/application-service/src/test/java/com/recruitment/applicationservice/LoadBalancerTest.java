package com.recruitment.applicationservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClientConfiguration;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.web.client.RestTemplate;
import reactor.core.publisher.Flux;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:lb_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false",
        "spring.cloud.loadbalancer.cache.enabled=false"
})
@Import(LoadBalancerTest.TestLbConfig.class)
class LoadBalancerTest {

    @Autowired
    private LoadBalancerClient loadBalancerClient;

    @Autowired
    @LoadBalanced
    private RestTemplate restTemplate;

    @TestConfiguration
    static class TestLbConfig {
        @Bean
        public ServiceInstanceListSupplier serviceInstanceListSupplier() {
            return new ServiceInstanceListSupplier() {
                @Override
                public String getServiceId() {
                    return "auth-service";
                }

                @Override
                public Flux<List<ServiceInstance>> get() {
                    return Flux.just(List.of(
                            new DefaultServiceInstance("auth-1", "auth-service", "127.0.0.1", 8084, false),
                            new DefaultServiceInstance("auth-2", "auth-service", "127.0.0.1", 8085, false)
                    ));
                }
            };
        }
    }

    @Test
    void testClientSideLoadBalancerDistributesRequestsAcrossInstances() {
        assertThat(loadBalancerClient).isNotNull();
        assertThat(restTemplate).isNotNull();

        // 1st request chosen by LoadBalancer
        ServiceInstance instance1 = loadBalancerClient.choose("auth-service");
        assertThat(instance1).isNotNull();

        // 2nd request chosen by LoadBalancer
        ServiceInstance instance2 = loadBalancerClient.choose("auth-service");
        assertThat(instance2).isNotNull();

        // Verify round-robin distribution: two different instances were selected across consecutive requests
        assertThat(instance1.getPort()).isNotEqualTo(instance2.getPort());

        // 3rd request should cycle back (Round Robin)
        ServiceInstance instance3 = loadBalancerClient.choose("auth-service");
        assertThat(instance3.getPort()).isEqualTo(instance1.getPort());
    }
}
