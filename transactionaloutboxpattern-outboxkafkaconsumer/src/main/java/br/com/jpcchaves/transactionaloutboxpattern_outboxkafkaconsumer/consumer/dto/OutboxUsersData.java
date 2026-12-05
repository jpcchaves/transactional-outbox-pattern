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

    public String id;
    public String payload;
    public String status;

    @JsonProperty("user_id")
    public int userId;
}
