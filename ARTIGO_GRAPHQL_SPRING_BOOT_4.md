# GraphQL com Spring Boot 4: Revolucionando APIs Modernas com Flexibilidade e Performance

## Introdução

O desenvolvimento de APIs modernas enfrenta desafios crescentes: clientes diversos com necessidades específicas de dados, over-fetching e under-fetching de informações, versionamento complexo e acoplamento entre frontend e backend. O GraphQL surge como uma solução elegante para esses problemas, e quando combinado com o poder do Spring Boot 4, oferece uma plataforma robusta para construção de APIs flexíveis e eficientes.

Este artigo explora a implementação prática de uma API GraphQL usando Spring Boot 4, demonstrando através de um sistema completo de gerenciamento de eventos, reservas e integração com serviços externos como OpenWeather.

## GraphQL: Paradigma de Consulta Flexível

### O Problema das APIs REST Tradicionais

APIs REST, embora amplamente adotadas, apresentam limitações significativas:

- **Over-fetching**: Clientes recebem mais dados que necessitam
- **Under-fetching**: Múltiplas requisições para obter dados relacionados
- **Versionamento complexo**: Mudanças no schema requerem novas versões
- **Acoplamento forte**: Estrutura de dados ditada pelo servidor

### A Solução GraphQL

GraphQL introduz um paradigma revolucionário:

```graphql
# Cliente especifica exatamente o que precisa
query {
  events {
    id
    name
    venue {
      name
      weather {
        temp
        description
      }
    }
    artists {
      name
    }
  }
}
```

**Vantagens fundamentais:**
- **Consulta única**: Uma requisição para dados relacionados
- **Flexibilidade**: Cliente define estrutura de resposta
- **Tipagem forte**: Schema bem definido e validado
- **Introspection**: API autodocumentada
- **Evolução sem breaking changes**: Campos adicionados sem impacto

## Spring Boot 4: Fundação Moderna para GraphQL

### Novidades do Spring Boot 4

O Spring Boot 4 traz melhorias significativas:

- **Java 21 LTS**: Performance aprimorada e recursos modernos
- **Spring Framework 6**: Suporte nativo a Virtual Threads
- **Observabilidade integrada**: Métricas e tracing out-of-the-box
- **GraalVM Native**: Compilação nativa para startup ultra-rápido
- **Spring for GraphQL**: Integração primeira classe com GraphQL Java

### Arquitetura do Projeto

```
┌─────────────────────────────────────────────────────────────┐
│                    Cliente (GraphiQL/Apps)                  │
└─────────────────────┬───────────────────────────────────────┘
                      │ GraphQL Query/Mutation
                      ▼
┌─────────────────────────────────────────────────────────────┐
│                 GraphQL Controller                          │
│  @QueryMapping | @MutationMapping | @SchemaMapping          │
└─────────────────────┬───────────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────────────────┐
│                Services (Domínio)                           │
│  UserService | VenueService | EventService | BookingService │
└─────────────────────┬───────────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────────────────┐
│                 Repositories (JPA)                          │
│     UserRepository | VenueRepository | EventRepository      │
└─────────────────────┬───────────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────────────────┐
│                MySQL Database                               │
│              (Versionado por Liquibase)                     │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│              WeatherService ──────► OpenWeather API         │
└─────────────────────────────────────────────────────────────┘
```

## Implementação Prática: Sistema de Eventos

### 1. Schema GraphQL: Definindo o Contrato

```graphql
type Query {
    events: [Event!]!
    event(id: ID!): Event
    venues: [Venue!]!
    venue(id: ID!): Venue
    bookings(eventId: ID!): [Booking!]!
    weatherByCoordinates(lat: Float!, lon: Float!): Weather
}

type Mutation {
    createUser(userInput: UserInput!): User!
    createVenue(venueInput: VenueInput!): Venue!
    createEvent(eventInput: EventInput!): Event!
    createBooking(bookingInput: BookingInput!): Booking!
}

type Event {
    id: ID!
    name: String!
    description: String
    eventDate: String!
    category: EventCategory!
    imageUrl: String
    venue: Venue!
    artists: [Artist!]!
}

type Venue {
    id: ID!
    name: String!
    address: String!
    location: String!
    capacity: Int!
    events: [Event!]!
    weather: Weather
}

type Weather {
    temp: Float!
    feels_like: Float!
    temp_min: Float!
    temp_max: Float!
    humidity: Int!
    description: String!
}
```

### 2. Controlador GraphQL: Orquestrando Operações

```java
@Controller
public class GraphQLController {

    @Autowired
    private EventService eventService;
    
    @Autowired
    private VenueService venueService;
    
    @Autowired
    private BookingService bookingService;
    
    @Autowired
    private WeatherService weatherService;

    // Queries
    @QueryMapping
    public List<Event> events() {
        return eventService.findAll();
    }

    @QueryMapping
    public Event event(@Argument Long id) {
        return eventService.findById(id);
    }

    // Mutations
    @MutationMapping
    public Event createEvent(@Argument EventInput eventInput) {
        return eventService.createEvent(eventInput);
    }

    @MutationMapping
    public Booking createBooking(@Argument BookingInput bookingInput) {
        return bookingService.createBooking(bookingInput);
    }

    // Schema Mappings - Resolução de campos complexos
    @SchemaMapping
    public Weather weather(Venue venue) {
        return weatherService.getWeatherByLocation(venue.getLocation());
    }

    @SchemaMapping
    public List<Event> events(Venue venue) {
        return eventService.findByVenueId(venue.getId());
    }
}
```

### 3. Serviços de Domínio: Regras de Negócio

```java
@Service
@Transactional
public class BookingService {

    @Autowired
    private BookingRepository bookingRepository;
    
    @Autowired
    private EventService eventService;

    public Booking createBooking(BookingInput input) {
        Event event = eventService.findById(input.eventId());
        
        // Validações de negócio
        validateSeats(input.seats(), event);
        validateAvailability(input.seats(), input.eventId());
        
        Booking booking = new Booking();
        booking.setEvent(event);
        booking.setUserId(input.userId());
        booking.setBookingDate(LocalDateTime.now().toString());
        booking.setPrice(calculatePrice(input.seats()));
        
        Booking savedBooking = bookingRepository.save(booking);
        
        // Criar tickets individuais
        createTickets(savedBooking, input.seats());
        
        return savedBooking;
    }

    private void validateSeats(List<Integer> seats, Event event) {
        // Verificar duplicatas
        if (seats.size() != new HashSet<>(seats).size()) {
            throw new IllegalArgumentException("Assentos duplicados não permitidos");
        }
        
        // Verificar capacidade
        int maxCapacity = event.getVenue().getCapacity();
        if (seats.stream().anyMatch(seat -> seat > maxCapacity)) {
            throw new IllegalArgumentException("Assento fora da capacidade do local");
        }
    }

    private BigDecimal calculatePrice(List<Integer> seats) {
        return BigDecimal.valueOf(seats.size() * 100.00); // R$ 100 por assento
    }
}
```

### 4. Integração Externa: OpenWeather

```java
@Service
public class WeatherService {

    @Autowired
    private OpenWeatherProperties properties;
    
    private final RestTemplate restTemplate;
    private final Map<String, CachedWeather> cache = new ConcurrentHashMap<>();

    public WeatherService() {
        this.restTemplate = new RestTemplate();
        configureTimeouts();
    }

    public Weather getWeatherByLocation(String location) {
        // Verificar cache
        CachedWeather cached = cache.get(location);
        if (cached != null && !cached.isExpired()) {
            return cached.weather();
        }

        try {
            String url = buildWeatherUrl(location);
            WeatherResponse response = restTemplate.getForObject(url, WeatherResponse.class);
            
            Weather weather = mapToWeather(response);
            
            // Atualizar cache
            cache.put(location, new CachedWeather(weather, 
                Instant.now().plusSeconds(properties.getCacheTtlSeconds())));
            
            return weather;
        } catch (Exception e) {
            log.error("Erro ao consultar clima para {}: {}", location, e.getMessage());
            return createDefaultWeather();
        }
    }

    private String buildWeatherUrl(String location) {
        return String.format("%s/data/2.5/weather?q=%s&appid=%s&units=%s&lang=%s",
            properties.getBaseUrl(),
            URLEncoder.encode(location, StandardCharsets.UTF_8),
            properties.getApiKey(),
            properties.getUnits(),
            properties.getLang());
    }
}
```

## Vantagens Arquiteturais Demonstradas

### 1. Flexibilidade de Consulta

**Cenário**: Cliente mobile precisa apenas de informações básicas do evento:

```graphql
query EventsBasic {
  events {
    id
    name
    eventDate
  }
}
```

**Cenário**: Dashboard administrativo precisa de dados completos:

```graphql
query EventsComplete {
  events {
    id
    name
    description
    eventDate
    category
    venue {
      name
      address
      capacity
      weather {
        temp
        description
      }
    }
    artists {
      id
      name
    }
  }
}
```

### 2. Resolução Eficiente de Dados

O padrão N+1 é evitado através de DataLoader (implementação futura) e resolução inteligente:

```java
@SchemaMapping
public CompletableFuture<List<Artist>> artists(Event event) {
    return artistDataLoader.load(event.getId());
}
```

### 3. Composição de Dados Heterogêneos

```graphql
query VenueWithWeather {
  venue(id: 1) {
    name
    location
    weather {  # Dados externos (OpenWeather)
      temp
      description
    }
    events {   # Dados internos (MySQL)
      name
      eventDate
    }
  }
}
```

## Tecnologias Empregadas e Benefícios

### Stack Técnica Completa

| Tecnologia | Versão | Propósito | Benefício |
|------------|--------|-----------|-----------|
| Java | 21 LTS | Runtime | Performance, Virtual Threads, Records |
| Spring Boot | 4.0.0 | Framework | Auto-configuração, Observabilidade |
| Spring for GraphQL | Latest | GraphQL Integration | Anotações declarativas, Type-safe |
| Spring Data JPA | Latest | Persistência | Repositories automáticos, Queries derivadas |
| Liquibase | Latest | Versionamento DB | Migrations determinísticas, Rollback |
| MySQL | 8.0 | Banco de Dados | Performance, JSON support, Replicação |
| H2 | Latest | Testes | In-memory, Setup rápido |

### Configuração Moderna

```yaml
# application.yml
spring:
  application:
    name: graphql-events-api
  
  jpa:
    hibernate:
      ddl-auto: validate  # Produção segura
    show-sql: false
    properties:
      hibernate:
        format_sql: true
        use_sql_comments: true
  
  liquibase:
    change-log: classpath:db/changelog/db.changelog-master.yaml
  
  graphql:
    graphiql:
      enabled: true
      path: /graphiql
    
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  endpoint:
    health:
      show-details: always

openweather:
  baseUrl: https://api.openweathermap.org
  apiKey: ${OPENWEATHER_API_KEY:}
  units: metric
  lang: pt_br
  connectTimeoutMs: 2000
  readTimeoutMs: 5000
  cacheTtlSeconds: 60
```

## Exemplos Práticos do Domínio

### Cenário 1: Criação Completa de Evento

```graphql
# 1. Criar usuário organizador
mutation CreateUser {
  createUser(userInput: {
    name: "Maria Silva"
    email: "maria@eventos.com"
  }) {
    id
    name
    email
  }
}

# 2. Criar local do evento
mutation CreateVenue {
  createVenue(venueInput: {
    name: "Teatro Municipal"
    address: "Praça Ramos de Azevedo, s/n"
    location: "São Paulo"
    capacity: 1500
  }) {
    id
    name
    capacity
    weather {
      temp
      description
    }
  }
}

# 3. Criar evento com artistas
mutation CreateEvent {
  createEvent(eventInput: {
    name: "Concerto de Música Clássica"
    description: "Orquestra Sinfônica apresenta obras de Beethoven"
    eventDate: "2024-12-15T20:00:00Z"
    category: MUSIC
    imageUrl: "https://exemplo.com/concerto.jpg"
    venueId: 1
    artistIds: [1, 2, 3]
  }) {
    id
    name
    eventDate
    venue {
      name
      location
    }
    artists {
      name
    }
  }
}
```

### Cenário 2: Sistema de Reservas com Validações

```graphql
# Reserva com validação de assentos
mutation CreateBooking {
  createBooking(bookingInput: {
    eventId: 1
    userId: 1
    seats: [150, 151, 152]  # Assentos consecutivos
  }) {
    id
    bookingDate
    price
    tickets {
      id
      seatNo
    }
  }
}

# Consulta de reservas por evento
query BookingsByEvent {
  bookings(eventId: 1) {
    id
    bookingDate
    price
    tickets {
      seatNo
    }
  }
}
```

### Cenário 3: Dashboard com Dados Agregados

```graphql
query EventDashboard {
  events {
    id
    name
    eventDate
    category
    venue {
      name
      capacity
      weather {
        temp
        feels_like
        description
      }
    }
    artists {
      name
    }
  }
}

# Resposta otimizada - apenas dados necessários
{
  "data": {
    "events": [
      {
        "id": "1",
        "name": "Concerto de Música Clássica",
        "eventDate": "2024-12-15T20:00:00Z",
        "category": "MUSIC",
        "venue": {
          "name": "Teatro Municipal",
          "capacity": 1500,
          "weather": {
            "temp": 22.5,
            "feels_like": 24.1,
            "description": "céu limpo"
          }
        },
        "artists": [
          {"name": "Orquestra Sinfônica"},
          {"name": "Maestro João Santos"}
        ]
      }
    ]
  }
}
```

## Testes e Qualidade

### Testes de Integração GraphQL

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = "spring.profiles.active=test")
class GraphQLIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void shouldCreateAndQueryEvent() {
        // Criar evento via GraphQL
        String mutation = """
            mutation {
              createEvent(eventInput: {
                name: "Test Event"
                eventDate: "2024-12-01T20:00:00Z"
                category: MUSIC
                venueId: 1
                artistIds: [1]
              }) {
                id
                name
              }
            }
            """;

        GraphQLResponse response = executeGraphQL(mutation);
        assertThat(response.getData().get("createEvent.name")).isEqualTo("Test Event");

        // Consultar evento criado
        String query = """
            query {
              events {
                id
                name
                venue { name }
                artists { name }
              }
            }
            """;

        GraphQLResponse queryResponse = executeGraphQL(query);
        assertThat(queryResponse.getData().get("events")).isNotEmpty();
    }
}
```

### Testes de Regras de Negócio

```java
@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;
    
    @Mock
    private EventService eventService;
    
    @InjectMocks
    private BookingService bookingService;

    @Test
    void shouldRejectDuplicateSeats() {
        BookingInput input = new BookingInput(1L, 1L, List.of(10, 10, 11));
        
        assertThatThrownBy(() -> bookingService.createBooking(input))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Assentos duplicados não permitidos");
    }

    @Test
    void shouldCalculateCorrectPrice() {
        // Setup
        Event event = createTestEvent();
        when(eventService.findById(1L)).thenReturn(event);
        when(bookingRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        BookingInput input = new BookingInput(1L, 1L, List.of(10, 11, 12));
        
        Booking result = bookingService.createBooking(input);
        
        assertThat(result.getPrice()).isEqualTo(new BigDecimal("300.00"));
    }
}
```

## Performance e Observabilidade

### Métricas Automáticas

```yaml
management:
  metrics:
    export:
      prometheus:
        enabled: true
    tags:
      application: graphql-events-api
      environment: ${ENVIRONMENT:dev}
```

### Logging Estruturado

```java
@Component
public class GraphQLLoggingInstrumentation implements Instrumentation {
    
    private static final Logger log = LoggerFactory.getLogger(GraphQLLoggingInstrumentation.class);

    @Override
    public InstrumentationContext<ExecutionResult> beginExecution(
            InstrumentationExecutionParameters parameters) {
        
        String query = parameters.getQuery();
        String operationName = parameters.getOperation();
        
        log.info("GraphQL execution started: operation={}, query={}", 
                operationName, query.replaceAll("\\s+", " "));
        
        long startTime = System.currentTimeMillis();
        
        return new SimpleInstrumentationContext<ExecutionResult>() {
            @Override
            public void onCompleted(ExecutionResult result, Throwable t) {
                long duration = System.currentTimeMillis() - startTime;
                
                if (t != null) {
                    log.error("GraphQL execution failed: operation={}, duration={}ms, error={}", 
                            operationName, duration, t.getMessage());
                } else {
                    log.info("GraphQL execution completed: operation={}, duration={}ms, errors={}", 
                            operationName, duration, result.getErrors().size());
                }
            }
        };
    }
}
```

## Conclusão

A combinação de GraphQL com Spring Boot 4 representa um avanço significativo no desenvolvimento de APIs modernas. O projeto demonstrado ilustra como essa stack oferece:

**Flexibilidade sem precedentes**: Clientes definem exatamente os dados necessários, eliminando over-fetching e under-fetching.

**Arquitetura limpa**: Separação clara entre resolução GraphQL, regras de negócio e persistência de dados.

**Integração simplificada**: Composição transparente de dados internos (MySQL) e externos (OpenWeather).

**Observabilidade nativa**: Métricas, logging e tracing integrados ao framework.

**Testabilidade aprimorada**: Testes unitários e de integração com setup simplificado.

**Performance otimizada**: Java 21, Virtual Threads e cache inteligente para operações custosas.

O GraphQL não substitui completamente REST, mas oferece uma alternativa poderosa para cenários que demandam flexibilidade, eficiência e evolução contínua da API. Combinado com a maturidade e robustez do Spring Boot 4, forma uma base sólida para aplicações modernas que precisam atender clientes diversos com necessidades específicas de dados.

A implementação apresentada serve como referência prática, demonstrando padrões, boas práticas e soluções para desafios reais do desenvolvimento de APIs GraphQL em ambiente corporativo.