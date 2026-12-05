package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;

@EnableKafka
@SpringBootApplication
public class TransactionaloutboxpatternOutboxkafkaconsumerApplication {

    public static void main(String[] args) {
        SpringApplication.run(TransactionaloutboxpatternOutboxkafkaconsumerApplication.class, args);
    }

}
