# Transactional Outbox Pattern

Projeto de demonstração do **Transactional Outbox Pattern** com Java e Spring Boot. O objetivo é garantir que o registro de um usuário e a publicação do evento correspondente sejam realizados de forma confiável, evitando inconsistências entre o banco de dados e o sistema de mensageria. É uma prova de conceito (POC) que exemplifica o padrão e a **consistência eventual** entre serviços, usando o envio de um e-mail de boas-vindas como efeito assíncrono.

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

Entrega *at least once* significa que uma falha ou uma repetição do relay pode levar o mesmo evento a ser publicado mais de uma vez. Por isso, consumidores devem ser **idempotentes**: eles precisam identificar eventos já processados, registrar o identificador da operação ou verificar o estado atual antes de executar uma ação com efeito externo. Neste projeto, o UUID do registro outbox (`payload.after.id`) é usado como identificador do evento pelos dois consumidores, conforme descrito em [Idempotência](#idempotência).

### Consistência eventual

Com o padrão, apenas a escrita no banco de origem é atômica. Os demais efeitos (publicar no Kafka, enviar o e-mail) acontecem depois, de forma assíncrona. A API responde `201 Created` assim que a transação é confirmada, mesmo que o e-mail ainda não tenha sido enviado, ou que o Kafka esteja indisponível naquele momento. O sistema fica temporariamente inconsistente e **converge** quando o evento é processado.

Nesta POC é possível observar isso parando o serviço de e-mail, cadastrando um usuário e subindo o serviço novamente: a mensagem permanece no tópico e é consumida quando ele volta.

### Exemplos de aplicação

- Cadastro de usuário: criar a conta e publicar `UserCreated` para enviar e-mail de boas-vindas, atualizar outros sistemas ou iniciar fluxos de onboarding.
- Pedido de compra: registrar o pedido e publicar `OrderPlaced` para estoque, cobrança e logística.
- Transferência bancária: confirmar a movimentação no banco e enviar `TransferCompleted` para notificações ou conciliação.
- Atualização de endereço: persistir o novo endereço e sincronizá-lo com uma plataforma de CRM.
- Auditoria: registrar alterações de dados e publicar eventos usados por um histórico de auditoria.

## Arquitetura

O repositório contém três serviços Spring Boot:

| Serviço | Porta | Responsabilidade |
|---|---|---|
| `transactionaloutboxpattern-userregistry` | `8081` | API REST de cadastro. Grava o usuário e o evento outbox na mesma transação. |
| `transactionaloutboxpattern-outboxkafkaconsumer` | `8082` | Consome o tópico CDC, encaminha o evento para o tópico de e-mail e marca o outbox como `PROCESSED`. |
| `transactionaloutboxpattern-emailservice` | `8091` | Consome o tópico de e-mail e envia o e-mail de boas-vindas pelo Mailtrap, com idempotência, retentativas e DLQ. |

A infraestrutura local usa Docker Compose com PostgreSQL, Apache Kafka, ZooKeeper, Debezium Kafka Connect e Kafka UI.

Para simplificar a POC, os três serviços compartilham o mesmo banco (`transactionaloutboxdb`).

### Fluxo da integração

```mermaid
flowchart TD
    C[Cliente] -->|POST /api/v1/users| UR[userregistry]
    UR -->|mesma transação| DB[(PostgreSQL<br/>tb_users + tb_users_outbox)]
    DB -->|WAL / CDC| DBZ[Debezium]
    DBZ --> T1[[outbox.public.tb_users_outbox]]
    T1 --> OC[outboxkafkaconsumer]
    OC --> T2[[send-welcome-email-topic]]
    OC -->|status = PROCESSED| DB
    T2 --> ES[emailservice]
    ES -->|idempotência:<br/>tb_welcome_email_outbox| DB
    ES --> MT[Mailtrap]
    ES -.falha.-> RT[[retry-0 / retry-1]]
    RT -.esgotou.-> DLQ[[dlq]]
```

1. A API recebe `POST /api/v1/users` e salva o usuário em `tb_users`, com a senha em hash BCrypt.
2. Na mesma transação, salva em `tb_users_outbox` um registro `PENDING` com o JSON do evento.
3. O Debezium lê o WAL do PostgreSQL e publica a mudança em `outbox.public.tb_users_outbox`.
4. O `outboxkafkaconsumer` processa somente `payload.op = "c"` (criação). As demais operações, como o `u` gerado pela própria mudança de status, são ignoradas.
5. Se o registro ainda não está `PROCESSED`, ele publica o conteúdo de `payload.after` em `send-welcome-email-topic`, aguarda a confirmação do broker e só então marca o registro como `PROCESSED`.
6. O `emailservice` consome a mensagem, envia o e-mail e registra o resultado em `tb_welcome_email_outbox`.

> `PROCESSED` significa que o evento foi **entregue ao tópico de e-mail**, não que o e-mail foi enviado. O resultado do envio está em `tb_welcome_email_outbox`.

### Formato das mensagens

Evento publicado pelo Debezium em `outbox.public.tb_users_outbox` (resumido):

```json
{
  "payload": {
    "before": null,
    "after": {
      "id": "a47bc93e-fac4-41ab-ab89-ada5c71dce47",
      "payload": "{\"cpf\":\"52998224725\",\"email\":\"joao@email.com\",\"lastName\":\"Silva\",\"firstName\":\"João\"}",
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

A mensagem em `send-welcome-email-topic` é o objeto `after`, sem o envelope do Debezium:

```json
{
  "id": "a47bc93e-fac4-41ab-ab89-ada5c71dce47",
  "payload": "{\"cpf\":\"52998224725\",\"email\":\"joao@email.com\",\"lastName\":\"Silva\",\"firstName\":\"João\"}",
  "status": "PENDING",
  "user_id": 1
}
```

Nos dois casos, o campo `payload` interno é uma **string** contendo outro JSON, que precisa ser deserializada separadamente.

## Idempotência

| Onde | Como | O que evita |
|---|---|---|
| `outboxkafkaconsumer` | Verifica o `status` em `tb_users_outbox` antes de publicar | Republicar um evento já `PROCESSED` |
| `emailservice` | Busca o `eventId` (índice único) em `tb_welcome_email_outbox` | Reenviar um e-mail já marcado como `SENT_SUCCESSFULLY` |
| Producer Kafka | `enable.idempotence=true` e `acks=all` | Duplicidade causada por retentativas internas do producer |

A verificação não elimina todas as duplicidades: se um serviço cair **depois** do efeito externo e **antes** de gravar o status, o evento será processado novamente. É a semântica *at least once*.

## Retentativas e DLQ

O `emailservice` usa `@RetryableTopic` (retentativas não bloqueantes, em tópicos separados):

| Tentativa | Tópico | Espera antes da tentativa |
|---|---|---|
| 1 | `send-welcome-email-topic` | — |
| 2 | `send-welcome-email-topic-retry-0` | ~1 min |
| 3 | `send-welcome-email-topic-retry-1` | ~3 min |
| Esgotadas | `send-welcome-email-topic-dlq` | O `@DltHandler` registra o erro em log |

Mensagens que nunca poderão ser processadas (JSON inválido) geram `NonRetryableEventException` e vão direto para a DLQ. Não há reprocessamento automático da DLQ.

Status possíveis em `tb_welcome_email_outbox`: `PENDING_TO_SEND`, `SENT_SUCCESSFULLY` e `FAILED_TO_SEND`.

## Tecnologias

- Java 25
- Spring Boot 4.2 (Web MVC, Validation, Data JPA e Kafka)
- PostgreSQL 15
- Apache Kafka, ZooKeeper e Debezium 2.1
- Mailtrap (envio de e-mail por template)
- OpenTelemetry Java Agent 2.10.0 e New Relic (opcional)
- MapStruct, Lombok e Maven
- Docker Compose

## Como executar

### Pré-requisitos

- JDK 25
- Docker e Docker Compose
- Conta no [Mailtrap](https://mailtrap.io) com token de API e um template (apenas para envio real de e-mail)

### 1. Subir a infraestrutura

```bash
cd docker
docker compose up -d
```

| Serviço | Endereço |
|---|---|
| PostgreSQL | `localhost:5432` |
| Kafka | `localhost:9092` |
| Kafka Connect | `http://localhost:8083` |
| Kafka UI | `http://localhost:8080` |

> **Rede do Kafka:** o broker anuncia o IP do contêiner, pois a imagem `debezium/kafka` não usa as variáveis `LISTENERS` e `ADVERTISED_LISTENERS` definidas no compose. No Linux o host alcança esse IP. No Docker Desktop (macOS/Windows), é preciso ajustar os listeners para que os serviços no host consigam conectar.

### 2. Criar o banco

```bash
docker exec postgres createdb -U postgres transactionaloutboxdb
```

As tabelas são criadas pelo Hibernate (`ddl-auto: update`) quando os serviços sobem. Os valores de conexão podem ser sobrescritos com `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`. O PostgreSQL do compose usa autenticação `trust`, apenas para uso local.

### 3. Registrar o connector do Debezium

Na raiz do repositório:

```bash
curl -X PUT http://localhost:8083/connectors/transactional-outbox-connector/config \
  -H 'Content-Type: application/json' \
  -d @config/debezium/transactional-outbox-connector-config
```

Confira se o connector e a task estão `RUNNING`:

```bash
curl http://localhost:8083/connectors/transactional-outbox-connector/status
```

Registre o connector **antes** de cadastrar usuários. Registros que já existirem entram no snapshot inicial com `op = "r"`, que o consumidor ignora.

### 4. Configurar o envio de e-mail

No terminal do `emailservice`:

| Variável | Descrição | Padrão |
|---|---|---|
| `EMAIL_PROVIDER_KEY` | Token de API do Mailtrap | vazio |
| `WELCOME_EMAIL_TEMPLATE_UUID` | UUID do template de boas-vindas | definido no `application.yaml` |
| `SENDER_EMAIL` | Remetente | definido no `application.yaml` |
| `ENABLE_EMAIL_SERVICE` | Feature flag do envio | `true` |
| `KAFKA_RETRY_ATTEMPTS` | Total de tentativas | `3` |
| `KAFKA_RETRY_INITIAL_DELAY_MS` | Espera inicial | `60000` |
| `KAFKA_RETRY_MULTIPLIER` | Multiplicador do backoff | `3.0` |
| `KAFKA_RETRY_MAX_DELAY_MS` | Espera máxima | `180000` |

O template recebe as variáveis `name` e `companyName`.

Com `ENABLE_EMAIL_SERVICE=false`, a mensagem é consumida, o envio é ignorado e nada é gravado em `tb_welcome_email_outbox`. Ela não será reenviada quando a flag voltar a ser ligada.

> **Destinatário fixo:** nesta POC, o `SendWelcomeEmailConsumer` envia para um endereço definido no código, e não para o e-mail do usuário cadastrado. Altere `recipientEmail` para o seu endereço antes de testar.

### 5. Iniciar os serviços

Cada um em um terminal, a partir da raiz:

```bash
cd transactionaloutboxpattern-userregistry && ./mvnw spring-boot:run
```

```bash
cd transactionaloutboxpattern-outboxkafkaconsumer && ./mvnw spring-boot:run
```

```bash
cd transactionaloutboxpattern-emailservice && ./mvnw spring-boot:run
```

### 6. Testar o fluxo

```bash
curl -i -X POST http://localhost:8081/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{
    "firstName": "João",
    "lastName": "Silva",
    "email": "joao@email.com",
    "password": "123456",
    "cpf": "52998224725"
  }'
```

Resposta esperada: `201 Created`.

```json
{ "message": "User created successfully" }
```

Todos os campos são obrigatórios. A senha precisa de ao menos 6 caracteres e o CPF deve ser válido, com 11 dígitos sem pontuação. E-mail e CPF são únicos.

Acompanhe as mensagens na Kafka UI (`http://localhost:8080`) e o estado no banco:

```bash
docker exec postgres psql -U postgres -d transactionaloutboxdb \
  -c 'SELECT id, status, user_id FROM tb_users_outbox;' \
  -c 'SELECT event_id, status, updated_at FROM tb_welcome_email_outbox;'
```

## Testes

O teste de retentativas e DLQ usa um Kafka embarcado:

```bash
cd transactionaloutboxpattern-emailservice
./mvnw test -Dtest=SendWelcomeEmailConsumerRetryTest
```

Ele cobre três cenários: payload inválido direto para a DLQ, falha persistente que esgota as tentativas e falha transitória recuperada na retentativa. Os demais testes (`contextLoads`) sobem a aplicação completa e dependem da infraestrutura local.

## Modelo de dados

| Tabela | Conteúdo |
|---|---|
| `tb_users` | Dados do usuário e hash da senha |
| `tb_users_outbox` | UUID, payload `jsonb`, usuário, status (`PENDING` ou `PROCESSED`) e datas de criação e atualização |
| `tb_welcome_email_outbox` | `event_id` único, status do envio e datas de criação e atualização |

## Limitações da POC

- No `outboxkafkaconsumer` não há retry topic nem DLQ configurados. Após as retentativas padrão do Spring Kafka, a mensagem é descartada e o registro permanece `PENDING`.
- Não há rotina de limpeza da tabela outbox nem reprocessamento da DLQ.
- O evento inclui o CPF, e os logs dos consumidores registram o payload completo. Em um sistema real, minimize e mascare dados pessoais.
- Os serviços compartilham o mesmo banco.

## Observabilidade (OpenTelemetry + New Relic)

Os três serviços podem usar o **OpenTelemetry Java Agent** para enviar traces, métricas e logs para o **New Relic** via protocolo OTLP (`http/protobuf`). O agente é opcional e não é anexado por padrão no `spring-boot:run`.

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
                        <version>${opentelemetry-javaagent.version}</version> <!-- 2.10.0 -->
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
./mvnw generate-resources
```

### 2. VM Options

Adicione o agente nas **VM options** da execução:

```text
-javaagent:$ModuleFileDir$/target/otel/opentelemetry-javaagent.jar -Dnet.bytebuddy.experimental=true
```

> **Nota (Java 25):** A flag `-Dnet.bytebuddy.experimental=true` é necessária caso a versão atual do Byte Buddy embutida no `opentelemetry-javaagent` ainda não possua suporte oficial à versão do Java utilizada.

Pela linha de comando:

```bash
./mvnw spring-boot:run \
  -Dspring-boot.run.jvmArguments="-javaagent:$PWD/target/otel/opentelemetry-javaagent.jar -Dnet.bytebuddy.experimental=true"
```

### 3. Variáveis de Ambiente

Configure as seguintes variáveis de ambiente para envio dos dados ao New Relic:

```env
# use um nome distinto por serviço, ex.: top-outboxkafkaconsumer, top-emailservice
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
