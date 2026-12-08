package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.consumer.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class OutboxUsersData {

    private String id;
    private String payload;
    private String status;

    @JsonProperty("user_id")
    private int userId;
}
