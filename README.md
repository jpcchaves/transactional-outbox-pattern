# Transactional Outbox Pattern

Projeto de demonstração do **Transactional Outbox Pattern** com Java e Spring Boot. O objetivo é garantir que o registro de um usuário e a publicação do evento correspondente sejam realizados de forma confiável, evitando inconsistências entre o banco de dados e o sistema de mensageria.

## Arquitetura

O repositório contém dois serviços:

- **`transactionaloutboxpattern-userregistry`**: API REST para cadastro de usuários. Salva o usuário e um evento na tabela outbox dentro da mesma transação PostgreSQL. Usa Spring Data JPA, validação, MapStruct, Lombok e BCrypt.
- **`transactionaloutboxpattern-outboxkafkaconsumer`**: aplicação Spring Boot preparada para consumir eventos publicados no Kafka. Atualmente é um projeto inicial, sem listener implementado.

A infraestrutura local utiliza Docker Compose com PostgreSQL, Apache Kafka, ZooKeeper, Debezium Kafka Connect e Kafka UI.

```text
POST /api/v1/users
        |
        v
Usuário + registro outbox
        |
        v
Debezium Connect -> Kafka -> consumidor
```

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

## Modelo do outbox

A tabela `tb_users_outbox` contém:

- identificador UUID;
- payload JSON do evento;
- relação com o usuário criado;
- status (`PENDING` ou `PROCESSED`).

Usuário e evento são persistidos em uma única transação. Assim, o evento não é perdido caso o sistema falhe antes da publicação pelo conector.
