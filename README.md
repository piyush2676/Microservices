# Quiz App — Spring Boot Microservices

A quiz platform split into independent Spring Boot services, wired together with
**Netflix Eureka** for service discovery, **Spring Cloud Gateway** for routing, and
**OpenFeign** for service-to-service calls.

The repository also keeps the original **monolithic** version of the same app
(`QuizAppMicro`) so the decomposition into microservices can be compared side by side.

---

## 🏗️ Architecture

```mermaid
flowchart TD
    Client([Client / Postman])
    GW["api-gateway<br/>:8765"]
    EUR["EurekaServer<br/>:8761"]
    QZ["Quiz-Service<br/>:8090"]
    QN["Question_Service<br/>:8080"]
    DB1[("PostgreSQL<br/>Spring")]
    DB2[("PostgreSQL<br/>QuestionDb")]

    Client --> GW
    GW --> QZ
    GW --> QN
    QZ -- "OpenFeign" --> QN
    QZ --> DB1
    QN --> DB2

    GW -.register/discover.-> EUR
    QZ -.register/discover.-> EUR
    QN -.register/discover.-> EUR
```

The gateway uses **discovery locator**, so routes are derived from service names
registered in Eureka — no manual route table.

---

## 📦 Modules

| Module | Port | Role |
|---|---|---|
| `EurekaServer/EurekaServer` | `8761` | Service registry (`@EnableEurekaServer`) |
| `api-gateway` | `8765` | Spring Cloud Gateway, discovery-based routing |
| `Question_Service/Question_Service` | `8080` | Owns the question bank, generates quiz question sets, scores answers |
| `Quiz-Service/Quiz-Service` | `8090` | Creates quizzes, serves quiz questions, submits results. Calls Question_Service over Feign |
| `QuizAppMicro/QuizAppMicro` | `8080` | Standalone monolith version — question + quiz in a single application |

Each module is a self-contained Maven project with its own `pom.xml` and Maven wrapper.

---

## 🧰 Tech Stack

![Java](https://img.shields.io/badge/Java-17-%23ED8B00.svg?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.x-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Spring Cloud](https://img.shields.io/badge/Spring_Cloud-2025.1.x-6DB33F?style=for-the-badge&logo=spring&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-%23316192.svg?style=for-the-badge&logo=postgresql&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-C71A36?style=for-the-badge&logo=Apache%20Maven&logoColor=white)

- **Java 17** (`QuizAppMicro` targets Java 21)
- **Spring Boot 4** — Web MVC, Data JPA
- **Spring Cloud 2025.1.x** — Netflix Eureka, Gateway (WebMVC), OpenFeign
- **Hibernate / JPA** with `ddl-auto=update`
- **PostgreSQL**
- **Lombok**

---

## 🗄️ Data Model

**`Question`** — `id`, `questionTitle`, `option1..option4`, `rightAnswer`, `difficultylevel`, `category`

**`Quiz`** — `id`, `title`, `questionsIds` (`@ElementCollection` of question IDs)

**`QuestionWrapper`** — question without `rightAnswer`, so answers never leak to the client.

**`Response`** — `id`, `response` — one submitted answer.

Random question selection is a native query:

```sql
SELECT q.id FROM question q WHERE q.category = :category ORDER BY RANDOM() LIMIT :numQ
```

---

## 🔌 API

### Question_Service — `/question`

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/question/allQuestions` | All questions |
| `GET` | `/question/category/{category}` | Questions filtered by category |
| `POST` | `/question/add` | Add a question (body: `Question`) |
| `GET` | `/question/generate?categoryName=&numQuestions=` | Random question IDs for a category |
| `POST` | `/question/getQuestions` | Question IDs → questions without answers (body: `List<Integer>`) |
| `POST` | `/question/getScore` | Score a submission (body: `List<Response>`) |

The last three are internal endpoints consumed by Quiz-Service through Feign.

### Quiz-Service — `/quiz`

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/quiz/create` | Create a quiz (body: `QuizDto`) |
| `GET` | `/quiz/get/{id}` | Quiz questions, answers stripped |
| `POST` | `/quiz/submit/{id}` | Submit answers, returns score (body: `List<Response>`) |

### Sample flow

```bash
# 1. Seed a question
curl -X POST http://localhost:8765/question_service/question/add \
  -H "Content-Type: application/json" \
  -d '{
        "questionTitle": "Which keyword prevents inheritance in Java?",
        "option1": "static", "option2": "final",
        "option3": "sealed", "option4": "abstract",
        "rightAnswer": "final",
        "difficultylevel": "Easy",
        "category": "Java"
      }'

# 2. Create a quiz
curl -X POST http://localhost:8765/quiz-service/quiz/create \
  -H "Content-Type: application/json" \
  -d '{ "categoryName": "Java", "numQuestions": 5, "title": "Java Basics" }'

# 3. Fetch its questions
curl http://localhost:8765/quiz-service/quiz/get/1

# 4. Submit answers
curl -X POST http://localhost:8765/quiz-service/quiz/submit/1 \
  -H "Content-Type: application/json" \
  -d '[{ "id": 1, "response": "final" }]'
```

Services can also be hit directly on their own ports, bypassing the gateway.

---

## 🚀 Getting Started

### Prerequisites

- JDK 17+
- PostgreSQL running on `localhost:5432`
- Maven (or use the bundled `mvnw` in each module)

### 1. Create the databases

```sql
CREATE DATABASE "QuestionDb";
CREATE DATABASE "Spring";
```

Tables are generated automatically by Hibernate (`ddl-auto=update`).

### 2. Configure credentials

Each service reads its datasource from `src/main/resources/application.properties`.
Prefer environment variables over hardcoded values:

```properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/QuestionDb}
spring.datasource.username=${DB_USER:postgres}
spring.datasource.password=${DB_PASSWORD}
```

### 3. Start the services — order matters

```bash
# 1. Registry first, so everything else can register
cd EurekaServer/EurekaServer && ./mvnw spring-boot:run

# 2. Question service
cd Question_Service/Question_Service && ./mvnw spring-boot:run

# 3. Quiz service
cd Quiz-Service/Quiz-Service && ./mvnw spring-boot:run

# 4. Gateway last
cd api-gateway && ./mvnw spring-boot:run
```

On Windows use `mvnw.cmd` instead of `./mvnw`.

Eureka dashboard: **http://localhost:8761** — all three clients should appear as `UP`.

### Running the monolith instead

```bash
cd QuizAppMicro/QuizAppMicro && ./mvnw spring-boot:run
```

No registry or gateway needed — it exposes `/question` and `/quiz` on `:8080` directly.

---

## 📚 What This Project Demonstrates

- Decomposing a monolith into bounded services, each owning its data
- Service discovery and client-side registration with Eureka
- Declarative REST clients with OpenFeign instead of hand-written `RestTemplate` calls
- Discovery-driven API gateway routing
- Keeping right answers server-side via a DTO wrapper
- Database-per-service persistence with Spring Data JPA
