# 🏦 Bank Account Service

**Bank Account Service** es un microservicio backend desarrollado en **Spring Boot 3.5**, diseñado para gestionar cuentas bancarias con operaciones de depósito, retiro, transferencia y control de estados.  
Aplica **arquitectura hexagonal (ports & adapters)**, buenas prácticas de validación, manejo de errores, resiliencia, logging estructurado y testing.

---

## 🚀 Objetivo del proyecto

El objetivo es simular un **sistema bancario real** enfocado en:
- Manejo seguro de cuentas (saldo, tipo, estado).
- Reglas de negocio típicas (límites, saldos mínimos, operaciones válidas).
- Ejemplo de arquitectura moderna con separación clara entre **dominio**, **aplicación** e **infraestructura**.
- Exposición de una API RESTful completa para operaciones CRUD y transaccionales.

---

## 🧠 Arquitectura

El proyecto sigue el patrón **Arquitectura Hexagonal (Ports & Adapters)**, lo que facilita la independencia entre dominio, infraestructura y tecnología.

### 🧩 Capas principales

- **Domain (`domain/`)**
    - Contiene el núcleo del negocio.
    - Modelos: `BankAccount`, `AccountType`, `AccountStatus`.
    - Excepciones (`BankAccountException`) y códigos de error (`BankAccountErrorCode`).
    - Puerto: `BankAccountRepositoryPort` (interfaz genérica para persistencia).

- **Application (`application/`)**
    - Implementa la lógica de negocio en `BankAccountServiceImpl`.
    - Gestiona transacciones, validaciones y reglas:
        - Límite diario de extracción.
        - Monto mínimo de apertura.
        - Restricciones de estado (bloqueada/cerrada).
        - Transferencias seguras con verificación de saldo.

- **Infrastructure (`infrastructure/`)**
    - **Adapter In:** Controladores REST, DTOs, mapeadores (MapStruct).
    - **Adapter Out:** Implementación del repositorio JPA y especificaciones dinámicas (`BankAccountRepositoryAdapter` + `BankAccountSpecs`).
    - **Config:** Beans de `RestTemplate`, `ExceptionHandler` con `ProblemDetail`, `IdempotencyFilter`, `CorrelationIdFilter`.

---

## ⚙️ Stack Tecnológico

| Tecnología                    | Propósito                                                  |
|-------------------------------|------------------------------------------------------------|
| **Spring Boot 3.5**           | Framework principal                                        |
| **Spring Data JPA**           | Persistencia y abstracción ORM                             |
| **H2 Database (in-memory)**   | Base de datos relacional para desarrollo/test              |
| **MapStruct**                 | Mapeo entre entidades y DTOs                               |
| **Resilience4j**              | Circuit breaker y retry en endpoint proxy                  |
| **Jakarta Validation**        | Validaciones (`@NotNull`, `@Pattern`, `@DecimalMin`, etc.) |
| **Actuator**                  | Health, metrics y endpoints administrativos                |
| **JUnit + Mockito + AssertJ** | Testing unitario y de integración                          |
| **Lombok**                    | Reducción de boilerplate                                   |

---

## 🧾 Endpoints disponibles

### 📘 CRUD y consultas
| Método   | Endpoint             | Descripción                                     |
|----------|----------------------|-------------------------------------------------|
| `GET`    | `/api/accounts`      | Listado paginado con filtros por titular y tipo |
| `GET`    | `/api/accounts/all`  | Listado completo de todas las cuentas           |
| `GET`    | `/api/accounts/{id}` | Consulta una cuenta por ID                      |
| `POST`   | `/api/accounts`      | Crea una nueva cuenta bancaria                  |
| `PUT`    | `/api/accounts/{id}` | Actualiza una cuenta existente                  |
| `DELETE` | `/api/accounts/{id}` | Elimina una cuenta (solo si tiene saldo 0)      |

### 💰 Operaciones financieras
| Método | Endpoint                                                        | Descripción                                      |
|--------|-----------------------------------------------------------------|--------------------------------------------------|
| `POST` | `/api/accounts/{id}/deposit?amount={monto}`                     | Deposita dinero en una cuenta                    |
| `POST` | `/api/accounts/{id}/withdraw?amount={monto}`                    | Retira dinero (con límite diario y validaciones) |
| `POST` | `/api/accounts/transfer?fromId={id1}&toId={id2}&amount={monto}` | Transfiere dinero entre dos cuentas              |

### 🔄 Proxy interno (demostración resiliencia)
| Método   | Endpoint                   | Descripción                                                                                      |
|----------|----------------------------|--------------------------------------------------------------------------------------------------|
| `GET`    | `/api/accounts/proxy/{id}` | Llama internamente al mismo servicio (`/api/accounts/{id}`) aplicando `CircuitBreaker` y `Retry` |

---

## 🧰 Decisiones técnicas

### 🗄️ Por qué JPA + H2
- El dominio bancario requiere **consistencia fuerte (ACID)**.
- Necesitamos **transacciones** y **bloqueo optimista** (`@Version`).
- H2 es una **base relacional embebida**, ideal para desarrollo y tests.
- Migrar a **PostgreSQL** o **MySQL** es inmediato, ya que se mantiene la abstracción por puerto (`BankAccountRepositoryPort`).

### 💡 Por qué Arquitectura Hexagonal
- Aísla el **núcleo del negocio** de frameworks o bases de datos.
- Facilita **tests unitarios** del dominio sin dependencias externas.
- Permite agregar fácilmente nuevos adapters (por ejemplo, Mongo o Kafka) sin tocar la lógica.

### 🧱 Validaciones y reglas
- Validaciones de entrada (`@Valid`, Bean Validation).
- Reglas de negocio centralizadas en el servicio:
- `SAVINGS` requiere saldo mínimo inicial de `100.00`.
- No se permite cerrar ni eliminar cuentas con saldo distinto de `0.00`.
- Límite diario de extracción: `200,000.00`.
- Límite máximo por transferencia: `500,000.00`.
- Cuentas bloqueadas o cerradas no pueden operar.

### 🧩 Resilience4j
El endpoint `/proxy/{id}` simula una llamada HTTP al mismo servicio, usando:
- `@CircuitBreaker` para tolerancia a fallos.
- `@Retry` para reintentos automáticos.

Esto sirve para **demostrar resiliencia** y cómo manejar fallos en integraciones internas o externas.

---

## 🧪 Testing

El proyecto incluye pruebas con **JUnit 5** y **Mockito** para cubrir casos:
- Creación de cuentas inválidas.
- Límite diario de retiro.
- Transferencias que exceden el máximo permitido.
- Operaciones sobre cuentas bloqueadas o cerradas.


mvn clean spring-boot:run