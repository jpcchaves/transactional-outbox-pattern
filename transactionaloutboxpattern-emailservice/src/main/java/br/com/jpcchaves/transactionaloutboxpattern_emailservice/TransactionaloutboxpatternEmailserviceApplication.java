package br.com.jpcchaves.transactionaloutboxpattern_emailservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;

@EnableKafka
@SpringBootApplication
public class TransactionaloutboxpatternEmailserviceApplication {

    public static void main(String[] args) {
        SpringApplication.run(TransactionaloutboxpatternEmailserviceApplication.class, args);
    }

}
