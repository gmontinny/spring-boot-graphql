# Spring Boot GraphQL – Eventos, Locais, Reservas e Clima (OpenWeather)

Projeto de referência em Spring Boot 4 com Spring for GraphQL, JPA/Hibernate, Liquibase, MySQL e integração real com OpenWeather para consultar clima em `Venue.weather`. Inclui testes automatizados cobrindo as principais regras de negócio de reservas.

## Sumário
- Visão geral
- Modelo arquitetural
- Stack técnica e versões
- Estrutura do projeto
- Banco de dados e versionamento (Liquibase)
- Schema GraphQL e operações
- Execução em desenvolvimento
- Variáveis de ambiente (OpenWeather)
- Testes automatizados
- Exemplos de uso (GraphiQL)
- Boas práticas e decisões de design
- Troubleshooting

## Visão geral
Este serviço expõe uma API GraphQL para gerenciar:
- Usuários (User)
- Artistas (Artist)
- Locais/venues (Venue) e seus eventos (Event)
- Reservas (Booking) e ingressos (Ticket)
- Clima atual do local do evento (Weather) via OpenWeather

Os dados são persistidos em MySQL e versionados com Liquibase. O playground GraphiQL é exposto para facilitar testes locais.

## Modelo arquitetural

Abordagem em camadas simples, limpa e com separação de responsabilidades:

```
[ Client (GraphiQL/Apps) ]
           |
           v
[ GraphQL Controller ]  -> Mapeia Queries/Mutations e SchemaMappings
           |
           v
[ Services (Domínio) ]  -> Regras de negócio (validações, pricing, orquestração)
           |
           v
[ Repositories ]        -> Spring Data JPA sobre MySQL
           |
           v
[ Database (MySQL) ]    -> Versionado por Liquibase

[ WeatherService ] ----> Integração externa com OpenWeather (HTTP/JSON)
```

Perspectiva C4 (resumo):
- Contexto: um sistema backend único consumido por clientes (frontend, GraphiQL, automações) para operações de eventos/reservas.
- Container: aplicação Spring Boot (container de aplicação) + MySQL (banco) + OpenWeather (sistema externo).
- Componentes principais: GraphQLController, Services (User/Venue/Event/Booking/Weather), Repositories (User/Venue/Event/Artist/Booking/Ticket), Liquibase changelogs.

Pontos chave:
- GraphQL Controller atua como orquestrador de entrada/saída do schema.
- Regras de domínio ficam nos Services (ex.: validação de assentos/lotação em BookingService; composição de Evento em EventService; consumo de clima em WeatherService).
- Persistência via Repositories (Spring Data) com entidades JPA mapeadas aderentes ao schema.
- Liquibase garante criação/atualização determinística do banco.

## Stack técnica e versões
- Java 21
- Spring Boot 4.0.0
- Spring for GraphQL
- Spring Data JPA (Hibernate)
- Liquibase
- MySQL 8 (Docker Compose para dev)
- OpenWeather (API REST)
- Testes: Spring Boot Starter Test + H2 (memória)

## Estrutura do projeto

```
.
├─ docker-compose.yml                # MySQL 8 para desenvolvimento
├─ pom.xml
├─ src/main/java/br/com/graphql
│  ├─ GraphqlApplication.java
│  ├─ config/OpenWeatherProperties.java
│  ├─ domain/                        # Entidades JPA (User, Venue, Artist, Event, Booking, Ticket)
│  ├─ dto/                           # Records de entrada (UserInput, VenueInput, EventInput, BookingInput)
│  ├─ graphql/GraphQLController.java # Resolvers (Queries/Mutations/SchemaMapping)
│  ├─ repository/                    # Spring Data JPA
│  ├─ service/                       # Regras de negócio + integração OpenWeather
│  └─ view/WeatherView.java          # DTO de saída para clima
├─ src/main/resources
│  ├─ application.yml                # Config padrão (MySQL, Liquibase, GraphiQL, OpenWeather)
│  ├─ db/changelog/
│  │  ├─ db.changelog-master.yaml
│  │  └─ db.changelog-1.0.yaml       # Tabelas, FKs, índices e seeds
│  └─ graphql/schema.graphqls        # Schema GraphQL
├─ src/test/java/br/com/graphql
│  └─ service/BookingServiceTest.java
└─ src/test/resources/application-test.yml
```

## Banco de dados e versionamento (Liquibase)
- O Master changelog (`db.changelog-master.yaml`) inclui `db.changelog-1.0.yaml`.
- O changeset `1.0` cria as tabelas: `users`, `venues`, `artists`, `events`, `event_artists`, `bookings`, `tickets` com chaves estrangeiras, índices e seed de artistas.
- O Hibernate roda com `ddl-auto: validate` em produção/dev, garantindo que o schema esteja em sincronia com as entidades.

Para subir o MySQL local via Docker:
```
docker compose up -d
```
Parâmetros (docker-compose.yml):
- Banco: mdb
- Usuário: gmontinny
- Senha: Gmontinny2025
- Porta: 3306

## Schema GraphQL e operações
Principais tipos/entradas (resumo):
- Query: `events`, `event(id)`, `venues`, `venue(id)`, `bookings(eventId)`
- Mutation: `createUser(userInput)`, `createVenue(venueInput)`, `createEvent(eventInput)`, `createBooking(bookingInput)`
- Tipos: `User`, `Venue`, `Event`, `Artist`, `Booking`, `Ticket`, `Weather`
- Inputs: `UserInput`, `VenueInput`, `EventInput`, `BookingInput`

O campo `Venue.weather` é resolvido via `WeatherService` consultando OpenWeather.

O schema completo está em `src/main/resources/graphql/schema.graphqls`.

## Execução em desenvolvimento
1) Subir MySQL:
```
docker compose up -d
```

2) Build do projeto:
```
./mvnw clean package
```

3) Configurar a chave do OpenWeather e subir a aplicação:
- Windows (PowerShell):
```
$env:OPENWEATHER_API_KEY="SUA_CHAVE_AQUI"; ./mvnw spring-boot:run
```
- Linux/macOS:
```
OPENWEATHER_API_KEY="SUA_CHAVE_AQUI" ./mvnw spring-boot:run
```

4) Acessar GraphiQL:
- URL: http://localhost:8081/graphiql
- Endpoint GraphQL: `/graphql`

Configurações relevantes (application.yml):
```
spring.jpa.hibernate.ddl-auto: validate
spring.liquibase.change-log: classpath:db/changelog/db.changelog-master.yaml
graphql.graphiql.enabled: true
openweather.apiKey: ${OPENWEATHER_API_KEY:}
openweather.baseUrl: https://api.openweathermap.org
openweather.units: metric
openweather.lang: pt_br
```

Observação: sobreponha a API key via variável de ambiente. Evite manter chaves sensíveis no arquivo.

## Variáveis de ambiente (OpenWeather)
- `OPENWEATHER_API_KEY` (obrigatória em runtime): chave de acesso à API.
- Opcionalmente: `openweather.baseUrl`, `openweather.units`, `openweather.lang` via application.yml.

Exemplo de chamada realizada pelo serviço:
```
GET {baseUrl}/data/2.5/weather?q={location}&appid={apiKey}&units={units}&lang={lang}
```

`location` vem de `Venue.location` (nome da cidade, ex.: "São Paulo").

Formatos aceitos pela API (desambiguando cidades):
- `city` simples (ex.: `São Paulo`).
- `city,state,country` quando aplicável (ex.: `Portland,OR,US`).
- Alternativas suportadas no projeto:
  - `lat,lon` via query GraphQL `weatherByCoordinates(lat: Float!, lon: Float!)`.
  - Outras alternativas da API (não expostas no schema atual): `id` (City ID) e `zip,country` — podem ser adicionadas futuramente se necessário.

Propriedades adicionais de resiliência (application.yml):
- `openweather.connectTimeoutMs` (padrão 2000) — timeout de conexão HTTP em milissegundos.
- `openweather.readTimeoutMs` (padrão 5000) — timeout de leitura HTTP.
- `openweather.cacheTtlSeconds` (padrão 60) — cache curto em memória por `location` para reduzir chamadas e respeitar rate limit.
- `openweather.retryMaxAttempts` (padrão 2) — tentativas adicionais em erros 5xx/timeout.
- `openweather.retryBackoffMs` (padrão 300) — backoff incremental entre tentativas.

Segurança: nenhuma API key default é embarcada. Defina `OPENWEATHER_API_KEY` no ambiente antes de executar a aplicação.

## Testes automatizados
Rodar os testes (perfil `test` habilita H2 e desabilita Liquibase):
```
./mvnw -q -Dspring.profiles.active=test test
```
Cobertura principal:
- BookingServiceTest
  - Rejeita assentos duplicados no input
  - Rejeita assento já reservado
  - Rejeita quando assento solicitado está fora da capacidade do local
  - Cenário feliz (preço 100,00 por assento)

## Exemplos de uso (GraphiQL)
- Criar usuário
```
mutation {
  createUser(userInput: {name: "João", email: "joao@example.com"}) {
    id name email
  }
}
```

- Criar venue
```
mutation {
  createVenue(venueInput: {name: "Arena Central", address: "Rua A, 123", location: "São Paulo", capacity: 1000}) {
    id name capacity
  }
}
```

- Criar evento (ajuste IDs válidos)
```
mutation {
  createEvent(eventInput: {
    name: "Show de Rock",
    description: "Melhor show",
    eventDate: "2026-01-10T20:00:00Z",
    category: "MUSIC",
    imageUrl: "https://exemplo.com/img.png",
    venueId: 1,
    artistIds: [1, 2]
  }) {
    id name eventDate category venueId artists { id name }
  }
}
```

- Criar reserva
```
mutation {
  createBooking(bookingInput: { eventId: 1, userId: 1, seats: [10, 11, 12] }) {
    id bookingDate price tickets { id seatNo }
  }
}
```

- Consultas
```
query {
  events { id name description eventDate category imageUrl venueId artists { id name } }
  venues { id name address location capacity weather { temp description } }
  event(id: 1) { id name venue { id name } artists { id name } }
  venue(id: 1) { id name events { id name } }
  bookings(eventId: 1) { id bookingDate userId price tickets { seatNo } }
}
```

### Exemplo: consultando clima (OpenWeather)

Pré‑requisitos:
- A aplicação em execução e acessível em http://localhost:8081/graphiql.
- Variável de ambiente `OPENWEATHER_API_KEY` configurada (veja a seção de Execução em desenvolvimento).

Passo a passo (via GraphiQL):
1) Crie um Venue com uma cidade válida para `location` (ex.: "São Paulo"):
```
mutation {
  createVenue(venueInput: {
    name: "Arena Central",
    address: "Rua A, 123",
    location: "São Paulo",
    capacity: 1000
  }) {
    id name location
  }
}
```

2) Consulte o clima resolvido pelo campo `Venue.weather`:
```
query {
  venues {
    id name location
    weather {
      temp
      feels_like
      temp_min
      temp_max
      humidity
      description
    }
  }
}
```

Exemplo via curl (chamada GraphQL HTTP):
```
curl -X POST "http://localhost:8081/graphql" \
  -H "Content-Type: application/json" \
  -d '{
    "query": "query { venues { id name location weather { temp feels_like temp_min temp_max humidity description } } }"
  }'
```

Observações:
- `Venue.weather` usa `Venue.location` para buscar o clima atual no OpenWeather.
- As unidades retornadas seguem `openweather.units` (padrão: `metric` → Celsius).
- Erros comuns: API key ausente/ inválida, nome de cidade não reconhecido, limites de cota da API.
 - Dica: desambigue cidades usando `city,state,country` (ex.: `Portland,OR,US`).

### Exemplo: clima por coordenadas (lat/lon)

Também é possível consultar diretamente por coordenadas geográficas usando a query `weatherByCoordinates`.

Via GraphiQL:
```
query {
  weatherByCoordinates(lat: -15.60, lon: -56.10) {
    temp
    feels_like
    temp_min
    temp_max
    humidity
    description
  }
}
```

Via curl:
```
curl -X POST "http://localhost:8081/graphql" \
  -H "Content-Type: application/json" \
  -d '{
    "query": "query { weatherByCoordinates(lat: -15.60, lon: -56.10) { temp feels_like temp_min temp_max humidity description } }"
  }'
```

Notas:
- Validação: `lat` deve estar em [-90, 90] e `lon` em [-180, 180].
- O serviço sempre envia `units=metric` para a OpenWeather, retornando valores em Celsius. Sem `units`, a OpenWeather responde em Kelvin por padrão (como no exemplo bruto do Postman).

## Boas práticas e decisões de design
- Schema GraphQL dirigido pelo domínio; resolvers com `@QueryMapping`, `@MutationMapping` e `@SchemaMapping`.
- Entidades JPA seguem convenção snake_case no banco e relações explícitas (FKs, índices) via Liquibase.
- `eventDate` e `bookingDate` armazenados como ISO-8601 em `VARCHAR(40)` por simplicidade de interoperabilidade (podendo evoluir para tipos temporais).
- Regras de negócio em `BookingService` validam: duplicidade de assentos, assentos já vendidos, limites de capacidade e preço simples (R$ 100/assento).
- Integração OpenWeather isolada em `WeatherService` com propriedades externas (`OpenWeatherProperties`).
- Testes com H2 e `ddl-auto: create-drop` para ciclo rápido.

## Troubleshooting
- Erro ao resolver `Venue.weather`: verifique `OPENWEATHER_API_KEY` e conectividade HTTP.
- Erro de validação do Hibernate ao subir: execute `docker compose up -d` para garantir o MySQL e aplique Liquibase; confirme credenciais em `application.yml`.
- `java.net.ConnectException` ao chamar banco: assegure que a porta 3306 não está ocupada por outro serviço.
- Testes falhando por chave única de usuário: o teste limpa tabelas no `@BeforeEach`; ao testar manualmente, evite e-mails repetidos.

Erros OpenWeather mais comuns e ações:
- 401 Unauthorized: API key inválida/ausente. Defina `OPENWEATHER_API_KEY` corretamente e reinicie a aplicação.
- 404 Not Found: cidade não encontrada. Verifique a ortografia e, se necessário, use `city,state,country`.
- 429 Too Many Requests: limite de cota excedido. Aguarde alguns instantes ou reduza a frequência de chamadas; o serviço possui cache curto (TTL configurável).
- 5xx Server Error: indisponibilidade temporária do provedor; o cliente faz retry com backoff limitado automaticamente.

---

Sinta-se à vontade para abrir issues/sugestões para evoluir: cache de clima, busca por lat/lon, paginação, filtros em queries e autenticação.
