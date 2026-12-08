package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;

@Getter
@ToString
@RequiredArgsConstructor
public enum DebeziumOperationType {
    CREATE("c"),
    READ("r"),
    UPDATE("u"),
    DELETE("d");

    private final String operation;
}
