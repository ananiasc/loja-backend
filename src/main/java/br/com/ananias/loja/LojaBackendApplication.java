package br.com.ananias.loja;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class LojaBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(LojaBackendApplication.class, args);
    }
}
