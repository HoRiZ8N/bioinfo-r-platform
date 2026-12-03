package by.bsu.bioinfo.executor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class RExecutorApplication {

    public static void main(String[] args) {
        SpringApplication.run(RExecutorApplication.class, args);
    }
}
