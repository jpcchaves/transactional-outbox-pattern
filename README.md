# Transactional Outbox Pattern

Projeto de demonstração do **Transactional Outbox Pattern** com Java e Spring Boot. O objetivo é garantir que o registro de um usuário e a publicação do evento correspondente sejam realizados de forma confiável, evitando inconsistências entre o banco de dados e o sistema de mensageria.

## Arquitetura

O repositório contém dois serviços:

- **`transactionaloutboxpattern-userregistry`**: API REST para cadastro de usuários. Salva o usuário e um evento na tabela outbox dentro da mesma transação PostgreSQL. Usa Spring Data JPA, validação, MapStruct, Lombok e BCrypt.
- **`transactionaloutboxpattern-outboxkafkaconsumer`**: aplicação Spring Boot destinada a consumir eventos publicados no Kafka, validar `op = c`, enviar o e-mail de boas-vindas e marcar o registro como processado. Atualmente é um projeto inicial, sem listener ou integração com provedor de e-mail implementados.

A infraestrutura local utiliza Docker Compose com PostgreSQL, Apache Kafka, ZooKeeper, Debezium Kafka Connect e Kafka UI.

### Fluxo da integração

1. A API recebe `POST /api/v1/users` e salva o usuário na tabela `tb_users`.
2. Na mesma transação, a API cria um registro em `tb_users_outbox` com `status = PENDING` e um JSON contendo os dados do usuário.
3. O Debezium detecta a inserção no PostgreSQL e publica o evento no tópico `outbox.public.tb_users_outbox`.
4. A mensagem contém o envelope do Debezium. O campo `payload.op` identifica a operação: `c` representa a criação da linha outbox (`Created`).
5. O consumidor atualiza o registro identificado por `payload.after.id`, lê `payload.after.payload` e envia o e-mail de boas-vindas ao endereço recebido no JSON.
6. Quando o provedor de e-mail confirma o envio, o consumidor atualiza o status da tabela outbox para `PROCESSED`.

Exemplo resumido do evento publicado pelo Debezium:

```json
{
  "payload": {
    "before": null,
    "after": {
      "id": "a47bc93e-fac4-41ab-ab89-ada5c71dce47",
      "payload": "{\"cpf\":\"09075681496\",\"email\":\"Curtis.Nader@hotmail.com\",\"lastName\":\"Daniel\",\"firstName\":\"Hilton\"}",
      "status": "PENDING",
      "user_id": 1
    },
    "source": {
      "connector": "postgresql",
      "table": "tb_users_outbox",
      "db": "transactionaloutboxdb"
    },
    "op": "c",
    "ts_ms": 1795986593513,
    "transaction": null
  }
}
```

```text
POST /api/v1/users
        |
        v
Usuário + registro outbox (mesma transação)
        |
        v
Debezium CDC -> tópico outbox.public.tb_users_outbox
        |
        v
Consumidor: valida op = c -> lê after.payload
        |
        v
SendGrid -> atualiza outbox status = PROCESSED
```

O ponto central é ler o identificador `payload.after.id` para localizar o registro em `tb_users_outbox`. O campo `payload.after.payload` é uma string contendo outro JSON; esse JSON deve ser deserializado para obter nome, sobrenome, e-mail e CPF.

## Tecnologias

- Java 25
- Spring Boot 4.2
- Spring Web, Validation e Data JPA
- PostgreSQL 15
- Apache Kafka e Debezium
- Docker Compose
- Maven
- MapStruct e Lombok

## Executando a infraestrutura

Na raiz do repositório:

```bash
cd docker
docker compose up -d
```

Serviços disponíveis:

| Serviço | Endereço |
|---|---|
| PostgreSQL | `localhost:5432` |
| Kafka | `localhost:9092` |
| Kafka Connect | `http://localhost:8083` |
| Kafka UI | `http://localhost:8080` |

Crie previamente o banco `transactionaloutboxdb` no PostgreSQL. Os valores padrão da aplicação podem ser sobrescritos com `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`.

## Executando os serviços

### API de usuários

```bash
cd transactionaloutboxpattern-userregistry
./mvnw spring-boot:run
```

A API inicia na porta `8081`.

Exemplo de cadastro:

```bash
curl -X POST http://localhost:8081/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{
    "firstName": "João",
    "lastName": "Silva",
    "email": "joao@email.com",
    "password": "123456",
    "cpf": "12345678901"
  }'
```

### Consumidor Kafka

```bash
cd transactionaloutboxpattern-outboxkafkaconsumer
./mvnw spring-boot:run
```

> Estado atual: o consumidor ainda não possui listener, nem integração com SendGrid. Os próximos passos são adicionar o listener do tópico `outbox.public.tb_users_outbox`, deserializar o envelope do Debezium e processar somente eventos com `payload.op = "c"`. Se o envio for confirmado, o projeto deverá atualizar o registro correspondente a `payload.after.id` para `PROCESSED`.

## Modelo do outbox

A tabela `tb_users_outbox` contém:

- identificador UUID;
- payload JSON do evento;
- relação com o usuário criado;
- status (`PENDING` ou `PROCESSED`).

Usuário e evento são persistidos em uma única transação. Assim, o evento não é perdido caso o sistema falhe antes da publicação pelo conector.
