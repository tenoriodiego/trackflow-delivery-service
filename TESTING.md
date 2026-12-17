# Testing --- TrackFlow Delivery Service

Este documento descreve a estratégia de testes do **TrackFlow Delivery
Service**, os cenários cobertos e os comandos para executar as
validações localmente.

## Objetivos

A estratégia busca verificar:

-   Regras de negócio de entregadores e entregas.
-   Transições permitidas de status.
-   Geração de códigos de rastreamento.
-   Persistência e integridade do modelo relacional.
-   Validação das requisições HTTP.
-   Autenticação JWT e isolamento dos recursos por usuário.
-   Contratos HTTP dos controllers.

## Tecnologias de teste

-   JUnit 5
-   Mockito
-   Spring Boot Test
-   Spring MVC Test / MockMvc
-   Spring Security Test
-   Spring Data JPA Test
-   AssertJ
-   PostgreSQL
-   Maven Wrapper

## Tipos de testes

### 1. Testes unitários

Testam componentes isoladamente, sem iniciar a aplicação completa ou
depender de um banco de dados real.

Principais áreas:

-   `CourierService`: regras de cadastro, atualização, ativação e
    desativação de entregadores.
-   `DeliveryService`: criação de entregas, atribuição de entregadores,
    atualização de status e registro de eventos.
-   `TrackingCodeGenerator`: formato, unicidade e comportamento diante
    de colisões na geração do código.

Os testes de serviço utilizam mocks para isolar dependências e verificar
interações relevantes.

### 2. Testes de domínio e validação

Verificam regras que precisam permanecer válidas independentemente da
camada HTTP:

-   Transições permitidas e proibidas de `DeliveryStatus`.
-   Rejeição de atribuição de entregador inativo.
-   Validação de dados obrigatórios e limites dos DTOs.
-   Formato do código de rastreamento.
-   Regras de encerramento e de nova entrega para um pedido.

### 3. Testes de persistência

Os testes de persistência verificam o mapeamento JPA e o comportamento
dos repositories utilizando PostgreSQL.

Coberturas relevantes:

-   Persistência e recuperação de entregadores.
-   Persistência e recuperação de entregas.
-   Relacionamento entre entrega e entregador.
-   Persistência do histórico de eventos.
-   Restrições de unicidade e integridade.
-   Consultas limitadas ao proprietário (`createdBy`).
-   Regra de uma entrega ativa por pedido e usuário.

Esses testes dependem de um PostgreSQL disponível e configurado para o
ambiente de teste. Não substitua silenciosamente esses testes por um
banco em memória: as migrations e restrições específicas do PostgreSQL
também fazem parte do comportamento validado.

### 4. Testes MVC dos controllers

A classe `DeliveryApiWebMvcTest` utiliza `@WebMvcTest` e `MockMvc` para
testar a camada HTTP sem executar os serviços reais ou depender do
PostgreSQL.

Os serviços são substituídos por mocks com `@MockitoBean`, e a
autenticação é simulada com os recursos do Spring Security Test.

Cenários cobertos:

-   Requisição sem token retorna `401`.
-   Cadastro de entregador retorna `201`.
-   Dados inválidos de entregador retornam `400`.
-   Consulta e listagem de entregadores.
-   Atualização, ativação e desativação de entregadores.
-   Criação de entrega retorna `201`.
-   Ausência de `orderId` retorna `400`.
-   Consulta de entrega por ID e por código de rastreamento.
-   Atribuição de entregador.
-   Atualização de status.
-   Registro de tentativa de entrega sem sucesso.
-   Rejeição de tentativa sem descrição.
-   Listagem de entregas e de eventos.
-   Verificação de que o `userId` do JWT é encaminhado aos serviços.

Os testes MVC validam o contrato da camada web e o encaminhamento da
identidade autenticada. Eles não substituem os testes de serviço ou de
persistência.

## Pré-requisitos

Para executar toda a suíte localmente:

-   JDK 21.
-   PostgreSQL em execução.
-   Banco de dados de teste configurado.
-   Variáveis de ambiente de conexão.
-   Maven Wrapper do projeto.

Crie o banco utilizado no ambiente local, se ainda não existir:

``` sql
CREATE DATABASE trackflow_deliveries;
```

Configure o `.env` local ou as variáveis equivalentes:

``` properties
DB_URL=jdbc:postgresql://localhost:5432/trackflow_deliveries
DB_USERNAME=postgres
DB_PASSWORD=sua_senha_local
JWT_SECRET=um_segredo_de_teste_com_tamanho_suficiente
```

O segredo usado nos testes de MVC é configurado na própria classe de
teste. Nunca reutilize segredos de produção em arquivos de teste ou
exemplos versionados.

## Executar os testes

### Executar todos os testes

Windows PowerShell:

``` powershell
.\mvnw.cmd test
```

Linux/macOS:

``` bash
./mvnw test
```

### Executar somente os testes MVC

``` powershell
.\mvnw.cmd -Dtest=DeliveryApiWebMvcTest test
```

### Executar uma classe específica

Substitua `NomeDaClasseTest` pelo nome da classe:

``` powershell
.\mvnw.cmd -Dtest=NomeDaClasseTest test
```

### Executar a validação completa

``` powershell
.\mvnw.cmd clean verify
```

O comando `clean verify` limpa os artefatos anteriores, compila, executa
os testes e verifica o empacotamento do projeto.

## Ordem recomendada de validação

Antes de enviar alterações para o repositório:

1.  Confira se os arquivos e imports estão corretos.
2.  Execute os testes unitários.
3.  Execute os testes MVC.
4.  Garanta que o PostgreSQL de teste esteja ativo e execute os testes
    de persistência.
5.  Execute `clean verify`.
6.  Analise os relatórios de teste caso ocorra alguma falha.

Exemplo:

``` powershell
.\mvnw.cmd test
.\mvnw.cmd -Dtest=DeliveryApiWebMvcTest test
.\mvnw.cmd clean verify
```

A última execução completa é a validação final. Se os testes de
persistência estiverem configurados para o banco local, mantenha o
PostgreSQL ativo durante essa execução.

## Relatórios

Após a execução, os relatórios do Surefire ficam em:

``` text
target/surefire-reports/
```

Consulte os arquivos `.txt` e `.xml` para identificar testes executados,
falhas e exceções.

## Testes e Docker

O Dockerfile atual executa o empacotamento com `-DskipTests`. Isso evita
que a construção da imagem dependa de um banco PostgreSQL de testes
disponível durante o build da imagem.

Por esse motivo, a suíte deve ser executada explicitamente antes do
build e do deploy:

``` powershell
.\mvnw.cmd clean verify
```

A construção bem-sucedida da imagem, isoladamente, não comprova que os
testes passaram.

## Cuidados com os dados de teste

-   Não utilize credenciais ou dados sensíveis de produção.
-   Não versione `.env`.
-   Não utilize o `JWT_SECRET` real nos testes.
-   Execute testes de persistência em banco isolado, sem dados
    importantes.
-   Não edite migrations que já foram aplicadas em ambientes
    compartilhados; crie uma nova migration para cada alteração de
    schema.

## Evolução da estratégia

A estratégia pode ser ampliada conforme o microsserviço evoluir,
especialmente para:

-   Testes de contrato entre microsserviços.
-   Testes de integração ponta a ponta com banco e aplicação.
-   Testes de concorrência para criação de entregas e geração de
    códigos.
-   Testes de segurança adicionais para isolamento entre usuários.
-   Testes automatizados do processo de deploy e health check.

Essas evoluções não devem ser consideradas implementadas até que existam
testes correspondentes no projeto.
