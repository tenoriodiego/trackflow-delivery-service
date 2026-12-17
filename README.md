# TrackFlow Delivery Service

Microsserviço responsável pelo gerenciamento de entregas da plataforma
**TrackFlow**. A aplicação mantém o cadastro de entregadores, cria e
acompanha entregas, controla a evolução dos status e registra o
histórico de eventos.

## Visão geral

O Delivery Service é responsável pelo domínio de entregas. Cada entrega
referencia um pedido por meio de seu identificador (`orderId`), sem
manter relacionamento JPA direto com o banco de dados do Order Service.

A aplicação utiliza autenticação JWT compartilhada com o TrackFlow Auth
Service. Os recursos são isolados por usuário: o identificador do
proprietário é obtido do token autenticado, nunca recebido como campo
livre no corpo da requisição.

### Responsabilidades

-   Cadastrar, consultar, atualizar, ativar e desativar entregadores.
-   Criar entregas associadas a pedidos.
-   Gerar códigos únicos de rastreamento.
-   Atribuir entregadores às entregas.
-   Controlar as transições permitidas de status.
-   Registrar tentativas de entrega sem sucesso como eventos.
-   Consultar entregas pelo identificador ou código de rastreamento.
-   Consultar o histórico de eventos de uma entrega.

## Tecnologias

-   Java 21
-   Spring Boot 4.1.1
-   Spring MVC
-   Spring Data JPA
-   Spring Security
-   OAuth2 Resource Server / JWT
-   Jakarta Bean Validation
-   PostgreSQL
-   Flyway
-   Springdoc OpenAPI / Swagger UI
-   Spring Boot Actuator
-   Maven
-   Docker

## Arquitetura e regras de domínio

### Entregadores

O cadastro de entregadores pertence ao Delivery Service. O documento
utilizado é o CPF, armazenado normalizado com 11 dígitos. A
identificação do CPF é única por usuário.

A desativação de um entregador é lógica: o registro e seu histórico são
preservados.

### Entregas

A entrega armazena o `orderId` como identificador externo. Não existe
chave estrangeira ou relacionamento JPA com o Order Service, preservando
o desacoplamento entre os microsserviços.

Cada entrega possui um código de rastreamento no formato:

``` text
TFD-XXXXXXXXXXXX
```

O código é gerado com caracteres alfanuméricos maiúsculos e possui
restrição de unicidade no banco de dados.

A regra de negócio permite somente uma entrega ativa por pedido e
usuário. Entregas canceladas ou devolvidas não impedem uma nova
tentativa de criação.

### Fluxo de status

Fluxo principal:

``` text
PENDING
   |
   v
ASSIGNED
   |
   v
PICKED_UP
   |
   v
IN_TRANSIT
   |
   v
OUT_FOR_DELIVERY
   |
   v
DELIVERED
```

`CANCELLED` e `RETURNED` são estados alternativos de encerramento,
sujeitos às regras de transição implementadas no domínio.

Uma tentativa de entrega sem sucesso não altera o status para um estado
permanente: ela é registrada como evento (`FAILED_ATTEMPT`) no histórico
da entrega.

### Eventos

Os eventos preservam o histórico das operações realizadas sobre a
entrega. O proprietário da entrega e o autor da ação são conceitos
distintos:

-   `createdBy`: usuário proprietário do recurso.
-   `actorUserId`: usuário responsável por uma ação específica; pode ser
    nulo para eventos automáticos.

Os eventos são tratados como registros históricos e não devem ser
editados ou removidos por operações comuns da API.

## Segurança

Os endpoints de negócio exigem autenticação por JWT Bearer, emitido pelo
TrackFlow Auth Service.

O Delivery Service valida tokens assinados com **HS256** usando a
variável `JWT_SECRET`. O segredo deve ser exatamente o mesmo utilizado
pelo Auth Service e pelos demais microsserviços que validam esses
tokens.

O identificador `userId` é extraído do JWT. Não envie `createdBy` ou
`actorUserId` nos corpos das requisições para tentar definir o
proprietário ou o autor da operação.

As consultas são limitadas ao usuário autenticado. Um recurso
pertencente a outro usuário não deve ser exposto.

## Endpoints

Prefixo: `/api/v1`

Todos os endpoints abaixo exigem `Authorization: Bearer <token>`.

### Couriers

  -----------------------------------------------------------------------------
  Método                  Endpoint                      Descrição
  ----------------------- ----------------------------- -----------------------
  `POST`                  `/couriers`                   Cadastrar entregador

  `GET`                   `/couriers`                   Listar entregadores;
                                                        aceita filtro opcional
                                                        `active` e paginação

  `GET`                   `/couriers/{id}`              Buscar entregador por
                                                        ID

  `PUT`                   `/couriers/{id}`              Atualizar nome,
                                                        telefone e e-mail

  `PATCH`                 `/couriers/{id}/activate`     Ativar entregador

  `PATCH`                 `/couriers/{id}/deactivate`   Desativar entregador
  -----------------------------------------------------------------------------

Exemplo de cadastro:

``` http
POST /api/v1/couriers
Content-Type: application/json
Authorization: Bearer <token>
```

``` json
{
  "name": "João Entregador",
  "document": "12345678901",
  "phone": "11999999999",
  "email": "joao@example.com"
}
```

O CPF aceita somente 11 dígitos ou o formato pontuado `000.000.000-00`.
A atualização não altera o CPF.

### Deliveries

  ---------------------------------------------------------------------------------------
  Método                  Endpoint                                Descrição
  ----------------------- --------------------------------------- -----------------------
  `POST`                  `/deliveries`                           Criar entrega para um
                                                                  pedido

  `GET`                   `/deliveries`                           Listar entregas; aceita
                                                                  filtro opcional
                                                                  `status` e paginação

  `GET`                   `/deliveries/{id}`                      Buscar entrega por ID

  `GET`                   `/deliveries/tracking/{trackingCode}`   Consultar entrega pelo
                                                                  código de rastreamento

  `PATCH`                 `/deliveries/{id}/courier`              Atribuir ou reatribuir
                                                                  entregador

  `PATCH`                 `/deliveries/{id}/status`               Atualizar status da
                                                                  entrega

  `POST`                  `/deliveries/{id}/failed-attempts`      Registrar tentativa de
                                                                  entrega sem sucesso
  ---------------------------------------------------------------------------------------

Criar entrega:

``` http
POST /api/v1/deliveries
Content-Type: application/json
Authorization: Bearer <token>
```

``` json
{
  "orderId": "33333333-3333-3333-3333-333333333333"
}
```

Atribuir entregador:

``` json
{
  "courierId": "11111111-1111-1111-1111-111111111111"
}
```

Atualizar status:

``` json
{
  "status": "PICKED_UP",
  "description": "Pedido coletado pelo entregador."
}
```

Registrar tentativa sem sucesso:

``` json
{
  "description": "Destinatário ausente no endereço."
}
```

### Delivery Events

  -----------------------------------------------------------------------------------
  Método                  Endpoint                            Descrição
  ----------------------- ----------------------------------- -----------------------
  `GET`                   `/deliveries/{deliveryId}/events`   Consultar histórico
                                                              paginado de eventos

  -----------------------------------------------------------------------------------

### Paginação

Os endpoints de listagem utilizam paginação do Spring Data. Parâmetros
usuais:

-   `page`: página, iniciando em zero.
-   `size`: quantidade de registros por página.
-   `sort`: campo e direção de ordenação, quando aplicável.

Exemplo:

``` text
GET /api/v1/deliveries?page=0&size=20
```

## Respostas HTTP

Os códigos dependem da operação e das regras de negócio:

  Código   Significado
  -------- ------------------------------------------------------
  `200`    Consulta ou atualização concluída
  `201`    Recurso criado
  `204`    Operação concluída sem corpo de resposta
  `400`    Corpo, parâmetro ou campo inválido
  `401`    Token ausente ou inválido
  `403`    Acesso negado
  `404`    Recurso não encontrado ou não pertencente ao usuário
  `409`    Conflito de negócio ou integridade
  `500`    Erro interno inesperado

Os erros são retornados no formato padronizado `ApiErrorResponse`.

## Swagger / OpenAPI

Com a aplicação em execução:

-   Swagger UI: `http://localhost:8083/swagger-ui.html`
-   OpenAPI JSON: `http://localhost:8083/v3/api-docs`

A documentação organiza as operações em três grupos: **Couriers**,
**Deliveries** e **Delivery Events**. Use o botão **Authorize** para
informar o JWT Bearer.

## Health check

O Spring Boot Actuator disponibiliza:

``` text
GET /actuator/health
```

A resposta não expõe detalhes internos de saúde do sistema.

## Executar localmente

### Pré-requisitos

-   JDK 21
-   PostgreSQL compatível com a versão utilizada no ambiente de
    desenvolvimento
-   Git

Crie um banco local, por exemplo:

``` sql
CREATE DATABASE trackflow_deliveries;
```

Copie `.env.example` para `.env` e configure os valores locais:

``` properties
SPRING_PROFILES_ACTIVE=default
PORT=8083

DB_URL=jdbc:postgresql://localhost:5432/trackflow_deliveries
DB_USERNAME=postgres
DB_PASSWORD=sua_senha_local

JWT_SECRET=use_o_mesmo_segredo_configurado_no_auth_service
```

Não utilize o segredo de exemplo em ambientes reais. O valor de
`JWT_SECRET` deve corresponder ao segredo compartilhado pelos serviços
TrackFlow.

A aplicação importa opcionalmente o arquivo `.env` por meio de
`spring.config.import`. O arquivo `.env` não deve ser versionado.

### Iniciar a aplicação

Windows PowerShell:

``` powershell
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

``` bash
./mvnw spring-boot:run
```

As migrations do Flyway são executadas na inicialização. O Hibernate
utiliza `ddl-auto=validate`, portanto o schema precisa estar compatível
com as entidades e migrations.

## Configuração de produção

O perfil de produção utiliza `application-prod.properties`. Ative-o por
variável de ambiente:

``` text
SPRING_PROFILES_ACTIVE=prod
```

Configure também as variáveis:

  Variável                   Finalidade
  -------------------------- ---------------------------------------------------
  `PORT`                     Porta disponibilizada pelo ambiente de hospedagem
  `DB_URL`                   JDBC URL do PostgreSQL de produção
  `DB_USERNAME`              Usuário do banco
  `DB_PASSWORD`              Senha do banco
  `JWT_SECRET`               Segredo HS256 compartilhado com o Auth Service
  `SPRING_PROFILES_ACTIVE`   Perfil Spring ativo (`prod` em produção)

Para banco hospedado que exige SSL, utilize a JDBC URL fornecida pelo
provedor, incluindo os parâmetros SSL exigidos por ele.

Nunca publique `.env`, senhas, tokens ou o segredo JWT no Git.

## Docker

O repositório possui um Dockerfile multi-stage:

1.  A etapa de build utiliza Maven e JDK 21 para empacotar a aplicação.
2.  A etapa de runtime utiliza uma imagem JRE 21 mais enxuta.

Construir a imagem:

``` bash
docker build -t trackflow-delivery-service .
```

Executar o container:

``` bash
docker run --rm -p 8083:8083 \
  -e PORT=8083 \
  -e DB_URL="jdbc:postgresql://host.docker.internal:5432/trackflow_deliveries" \
  -e DB_USERNAME="postgres" \
  -e DB_PASSWORD="sua_senha" \
  -e JWT_SECRET="seu_segredo_compartilhado" \
  trackflow-delivery-service
```

Ajuste o endereço do banco conforme a rede e o ambiente em que o
container estiver executando.

**Importante:** o Dockerfile atual executa o empacotamento Maven com
`-DskipTests`. Portanto, execute a suíte de testes separadamente antes
de gerar ou publicar uma imagem de produção.

## Banco de dados e migrations

O schema é gerenciado pelo Flyway em `src/main/resources/db/migration`.
As migrations aplicadas não devem ser editadas retroativamente;
alterações de schema devem ser feitas por novas migrations versionadas.

O Hibernate valida o schema durante a inicialização
(`ddl-auto=validate`), sem criar ou atualizar tabelas automaticamente.

## Estrutura de pacotes

A aplicação utiliza a raiz:

``` text
br.com.trackflow.delivery.service
```

Os principais módulos são organizados por domínio:

-   `courier`: cadastro, DTOs, controller, entidade, repository e
    service de entregadores.
-   `delivery`: entregas, DTOs, controller, entidade, repository,
    service e status.
-   `event`: histórico e tipos de eventos.
-   `config`: configurações de segurança e OpenAPI.
-   `shared`: componentes compartilhados, tratamento de exceções e
    identificação do usuário autenticado.

## Documentação de testes

Consulte [`TESTING.md`](TESTING.md) para conhecer a estratégia de
testes, os pré-requisitos e os comandos de execução.

## Escopo atual

A primeira versão mantém o gerenciamento de entregas dentro do próprio
microsserviço. Integração assíncrona com RabbitMQ, comunicação direta
com outros microsserviços, geolocalização e notificações não fazem parte
do escopo inicial.
