# MCPulsor

Учебный проект по Model Context Protocol (MCP) на Java 25. В нём прошли путь от первого инструмента на Java SDK до связки **Spring AI + Ollama**, в которой локальная модель вызывает инструменты отдельного MCP-сервера.

| Модуль | Что делает |
| --- | --- |
| [mcpulsor-server](mcpulsor-server/) | Публикует инструменты через Streamable HTTP на `/mcpulsor`. |
| [mcpulsor-client](mcpulsor-client/) | Показывает прямую работу с Java SDK: инициализацию сессии, получение списка инструментов и вызов инструмента. |
| [mcpulsor-host](mcpulsor-host/) | Передаёт вопрос в Ollama через Spring AI, подключает MCP-инструменты к `ChatClient` и обрабатывает запросы sampling от сервера. |

Сервер и хост используют Spring Boot 3.5.16, Spring AI 1.1.2 и MCP Java SDK 0.17.0.

## Как проходит запрос

```mermaid
sequenceDiagram
    participant H as Хост Spring AI
    participant O as Ollama
    participant S as MCP-сервер
    H->>O: Вопрос и описания инструментов
    O-->>H: Запрос на вызов инструмента
    H->>S: tools/call
    opt Вызван diagnostator
        S->>H: sampling/createMessage
        H->>O: Запрос с тестовым профилем и пульсом
        O-->>H: Ответ модели
        H-->>S: Результат sampling
    end
    S-->>H: Результат инструмента
    H->>O: Вопрос и результат инструмента
    O-->>H: Итоговый ответ
```

- **`bioSensor`** принимает `numberOfDays` и возвращает демонстрационные данные о пульсе и состоянии.
- **`diagnostator`** принимает `name`, собирает тестовый профиль и пульс, затем запрашивает генерацию у модели через MCP sampling. Для вызова нужен клиент с поддержкой sampling, например `mcpulsor-host`.
- **`Allergator`** показывает регистрацию инструмента Spring AI через `@Tool` и `ToolCallbacks` наряду с инструментами на `@McpTool`.

## Запуск

### Проверить сервер в MCP Inspector

Нужен Docker с Compose. Из корня проекта запусти сервер и Inspector:

```bash
docker compose up -d --build server-http inspector-http
docker compose logs inspector-http
```

Открой [Inspector](http://localhost:6274) по ссылке из лога. Выбери **Streamable HTTP** и введи `http://server-http:8091/mcpulsor`. После подключения открой **Tools → List Tools** и вызови `bioSensor` с аргументами:

```json
{"numberOfDays": 5}
```

`server-http` — имя сервиса внутри сети Compose. Для приложений, запущенных на компьютере, адрес сервера — `http://localhost:8091/mcpulsor`.

### Запустить хост с Ollama

Нужны JDK 25, Maven, запущенный MCP-сервер и Ollama на порту `11434`. Для сервиса `ollama` в Compose настроен GPU NVIDIA.

```bash
docker compose up -d ollama
docker compose exec ollama ollama list
```

Когда в списке появится модель `PetrosStav/gemma3-tools:4b`, собери и запусти хост:

```bash
mvn -pl mcpulsor-host package
java -jar mcpulsor-host/target/mcpulsor-host-0.0.1-SNAPSHOT.jar
```

Хост отправит демонстрационный вопрос из [McpulsorHostApplication.java](mcpulsor-host/src/main/java/ru/t1/mcpulsor/McpulsorHostApplication.java) и выведет ответ в консоль. Адрес MCP-сервера, адрес Ollama и имя модели заданы в [application.yml хоста](mcpulsor-host/src/main/resources/application.yml).

## Что сделали по ходу курса

1. Собрали MCP-сервер и первый инструмент вручную, разобрали stdio и Streamable HTTP.
2. Написали Java-клиент для получения списка инструментов и вызова по JSON-RPC.
3. Подключили Ollama к хосту, разобрали выбор инструментов моделью, схемы аргументов и логирование MCP.
4. Реализовали sampling, чтобы инструмент на сервере мог запросить генерацию у модели через хост.
5. Перенесли сервер и хост на Spring AI, вынесли настройку транспорта в YAML и подключили аннотации для инструментов, логирования и sampling.

## Схемы по темам

<details>
<summary>Архитектура и транспорт</summary>

![Кто участвует в запросе](images/architecture.svg)

![Как доставить сообщение](images/transport.svg)

</details>

<details>
<summary>Настройка и возможности сервера</summary>

![Как настроен сервер](images/server-config.svg)

![Что сервер сообщает клиенту](images/capabilities.svg)

</details>

<details>
<summary>Контракт и обработчик bioSensor</summary>

![Как описать инструмент](images/tool-schema.svg)

![Что делает обработчик](images/handler.svg)

</details>

<details>
<summary>Java-клиент и возможности MCP</summary>

![Как клиент начинает работу](images/client.svg)

![Кто запрашивает операцию](images/client-capabilities.svg)

</details>

<details>
<summary>Хост и Ollama</summary>

![Как хост обращается к модели](images/ollama.svg)

</details>

<details>
<summary>diagnostator и обратный вызов sampling</summary>

![Что получает diagnostator](images/diagnostator.svg)

![Как сервер запрашивает генерацию](images/sampling.svg)

</details>

<details>
<summary>Переход на Spring AI</summary>

![Что взял на себя Spring AI](images/spring-ai.svg)

</details>
