# Transactional Outbox Pattern

Projeto de demonstração do **Transactional Outbox Pattern** com Java e Spring Boot. O objetivo é garantir que o registro de um usuário e a publicação do evento correspondente sejam realizados de forma confiável, evitando inconsistências entre o banco de dados e o sistema de mensageria.

## O que é o Transactional Outbox Pattern

O **Transactional Outbox Pattern** é um padrão arquitetural usado quando uma aplicação precisa atualizar dados em seu banco e publicar eventos em um sistema externo, como Apache Kafka, RabbitMQ ou um barramento de eventos. Em vez de enviar o evento imediatamente após salvar no banco, a aplicação grava o evento em uma tabela *outbox* dentro da **mesma transação** utilizada para alterar os dados.

Esse desenho resolve o problema clássico da **transação distribuída** ou da dupla escrita. Por exemplo, sem o padrão, uma aplicação poderia salvar o usuário no PostgreSQL e falhar antes de publicar o evento no Kafka. Nesse caso, o usuário existiria no banco, mas nenhum serviço seria informado. Por outro lado, o sistema poderia publicar o evento e falhar ao salvar o usuário. O padrão evita esse descompasso porque banco de dados e outbox são confirmados juntos: ou ambos são registrados, ou ambos são cancelados.

A tabela outbox funciona como uma caixa de saída: ela contém o conteúdo do evento, seu estado e, normalmente, metadados como chave, tipo e identificador. Um processo separado — um *message relay*, um conector CDC como o Debezium ou um trabalhador agendado — lê esses registros e os publica na infraestrutura de mensageria. Após a confirmação da publicação, o registro pode ser removido ou marcado como `PROCESSED`.

Não existe um único “inventor” oficial do padrão. O conceito surgiu da necessidade recorrente de integrar bancos de dados transacionais com sistemas assíncronos e foi popularizado na arquitetura de microsserviços. **Chris Richardson** o descreveu como padrão em _Microservices Patterns_, e abordagens semelhantes são amplamente usadas em sistemas orientados a eventos e Change Data Capture (CDC). Neste projeto, o Debezium implementa a etapa de publicação observando as alterações da tabela PostgreSQL.

O padrão é indicado quando há necessidade de:

- publicar eventos somente após alterações confirmadas no banco;
- evitar perda de eventos durante falhas temporárias;
- desacoplar o domínio da infraestrutura de mensageria;
- escalar produtores e consumidores de maneira assíncrona;
- construir pipelines de integração, auditoria ou sincronização;
- garantir uma entrega típica **at least once**.

Entrega *at least once* significa que uma falha ou uma repetição do relay pode levar o mesmo evento a ser publicado mais de uma vez. Por isso, consumidores devem ser **idempotentes**: eles precisam identificar eventos já processados, registrar o identificador da operação ou verificar o estado atual antes de executar uma ação com efeito externo. Neste projeto, `payload.after.id` identifica o registro outbox e pode ser usado pelo consumidor para evitar o envio duplicado do e-mail.

### Exemplos de aplicação

- Cadastro de usuário: criar a conta e publicar `UserCreated` para enviar e-mail de boas-vindas, atualizar outros sistemas ou iniciar fluxos de onboarding.
- Pedido de compra: registrar o pedido e publicar `OrderPlaced` para estoque, cobrança e logística.
- Transferência bancária: confirmar a movimentação no banco e enviar `TransferCompleted` para notificações ou conciliação.
- Atualização de endereço: persistir o novo endereço e sincronizá-lo com uma plataforma de CRM.
- Auditoria: registrar alterações de dados e publicar eventos usados por um histórico de auditoria.

Neste repositório, ao criar um usuário, a API persiste o usuário e um registro outbox na tabela `tb_users_outbox`. O Debezium captura essa inserção e publica o evento no tópico `outbox.public.tb_users_outbox`. O consumidor verifica `payload.op = "c"`, identifica os dados em `payload.after.payload` e envia o e-mail. Apenas após o sucesso do envio o status é alterado para `PROCESSED`.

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

## Observabilidade (OpenTelemetry + New Relic)

O projeto utiliza o **OpenTelemetry Java Agent** para enviar traces, métricas e logs para o **New Relic** via protocolo OTLP (`http/protobuf`).

### 1. Plugin Maven (`pom.xml`)

O `maven-dependency-plugin` copia automaticamente o JAR do agente para `target/otel/opentelemetry-javaagent.jar` na fase `generate-resources`:

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-dependency-plugin</artifactId>
    <executions>
        <execution>
            <id>copy-opentelemetry-agent</id>
            <phase>generate-resources</phase>
            <goals>
                <goal>copy</goal>
            </goals>
            <configuration>
                <artifactItems>
                    <artifactItem>
                        <groupId>io.opentelemetry.javaagent</groupId>
                        <artifactId>opentelemetry-javaagent</artifactId>
                        <version>2.10.0</version>
                        <type>jar</type>
                        <overWrite>true</overWrite>
                        <outputDirectory>${project.build.directory}/otel</outputDirectory>
                        <destFileName>opentelemetry-javaagent.jar</destFileName>
                    </artifactItem>
                </artifactItems>
            </configuration>
        </execution>
    </executions>
</plugin>
```

Antes de executar a aplicação localmente, garanta que o agente foi copiado:

```bash
mvn generate-resources
```

### 2. VM Options

Adicione o agente nas **VM options** da execução:

```text
-javaagent:$ModuleFileDir$/target/otel/opentelemetry-javaagent.jar -Dnet.bytebuddy.experimental=true
```

> **Nota (Java 25):** A flag `-Dnet.bytebuddy.experimental=true` é necessária caso a versão atual do Byte Buddy embutida no `opentelemetry-javaagent` ainda não possua suporte oficial à versão do Java utilizada.

### 3. Variáveis de Ambiente

Configure as seguintes variáveis de ambiente para envio dos dados ao New Relic:

```env
OTEL_SERVICE_NAME=top-userregistry
OTEL_EXPORTER_OTLP_PROTOCOL=http/protobuf
OTEL_EXPORTER_OTLP_ENDPOINT=https://otlp.nr-data.net
OTEL_EXPORTER_OTLP_HEADERS=api-key=<SUA_INGEST_KEY_NEW_RELIC>
OTEL_RESOURCE_ATTRIBUTES=deployment.environment=local
OTEL_LOGS_EXPORTER=otlp
OTEL_TRACES_SAMPLER=always_on
```

* **Região UE:** caso a conta do New Relic seja europeia, altere o endpoint para `https://otlp.eu01.nr-data.net`.
* **Atributos de recurso:** `OTEL_RESOURCE_ATTRIBUTES` deve seguir sempre o formato `chave=valor`.

### 4. Troubleshooting (Debug)

Caso traces ou logs não apareçam no New Relic, adicione temporariamente às **VM options** para inspecionar o envio:

```text
-Dotel.javaagent.debug=true
```
