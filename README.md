# Proyecto
Java 21 / Spring Boot 3 / Maven / MongoDB / Log4j2 / Pub/Sub emulator / React TypeScript Vite.

## Ejecutar localmente
Requiere Docker Compose, Java 21, Maven 3.9+, Node 22.
Para ejecutar el frontend:
```sh
cd frontend
npm install
npm run dev
```
Ejecuta la imagen de Docker de MongoDB y la imagen de Docker de Pub/Sub. Abre http://localhost:5173. El backend se ejecuta en el puerto 8080. MongoDB funciona como un conjunto de réplicas de un solo nodo, accesible en localhost:27017; el backend se ejecuta en el host, no dentro de Docker. El emulador REST de Pub/Sub se ejecuta en el puerto 8085. Los *Workers* crean automáticamente el *Topic* y la suscripción. Si es necesario, sobrescribe las variables MONGO_URI y PUBSUB_URL.
## Arquitectura
Paquete backend `com.example.orders`: `domain` contiene el agregado y la máquina de estados implementados en `application/Ports.java` contiene las interfaces para los casos de uso (entrada) y para los repositorios, *outbox* y publicadores (salida) `application/OrderService.java` orquesta los casos de uso. `infra/RestApi.java` y `Errors.java` actúan como adaptadores HTTP de entrada; `infra/MongoAdapter.java` es el adaptador de persistencia; `infra/TransactionalUseCases.java` define el límite transaccional; `infra/PubSubAdapter.java` funciona como publicador de salida; `infra/EventWorkers.java` se encarga de consultar y consumir mensajes. Los contratos se encuentran en `contracts/` (JSON de OpenAPI y esquema JSON para los cambios de estado). La implementación REST sigue el contrato, sin generación automática de código. El SKU se serializa como `sku`. El precio corresponde al precio unitario (un valor decimal con hasta dos dígitos fraccionarios), mientras que el total es calculado por el agregado. Los identificadores son asignados mediante un contador transaccional. El UUID es proporcionado por el cliente y es único. La creación siempre comienza en el estado `Created` con la versión 0. Cada cambio de estado incrementa la versión. Las operaciones PATCH requieren la versión obtenida previamente mediante GET; las versiones obsoletas o los conflictos de escritura en MongoDB resultan en un código 409, mientras que las transiciones de estado no permitidas devuelven un 422.
## Outbox y Consultas
Cada operación exitosa se ejecuta dentro de una transacción de Mongo. Las consultas utilizan un evento OrderQueried y tienen un recuento de resultados en la bandeja de salida. Las operaciones fallidas se revierten. Un job programado sondea los documentos confirmados no publicados, publica usando eventId como atributo idempotencyKey, luego se marca como publicado solo después de que el emulador reconoce la publicación. Los fallos dejan registros pendientes para reintentar. Un fallo entre la publicación y el marcado puede causar duplicados. Varias instancias de job también pueden publicar duplicados; esta implementación apunta a una única instancia local, sin un flujo distribuido ni garantía de ordenación. La bandeja de salida retiene los registros para auditoría.

## Idempotent consumidor
El consumidor inserta un recibo con un `_id` único de Mongo igual a la clave de idempotencia, almacenando la carga útil y la marca de tiempo, luego registra el contenido y hace commit. Los recibos duplicados omiten el procesamiento y se confirman. Un fallo después de la inserción puede omitir el registro. El componente Pub/Sub aplica el patron de entrega de al menos una vez, no exactamente una vez. No hay garantía del orden de los eventos.

## Pruebas
`cd backend && mvn test` ejecuta pruebas con JUnit/Mockito para el dominio y la aplicación. `cd frontend && npm install && npm test && npm run build` ejecuta pruebas de componentes y la compilación de TypeScript.
## Ejemplos de las APIs
```sh
curl -X POST http://localhost:8080/api/orders -H 'Content-Type: application/json' -d '{"sku":"SKU-1","quantity":2,"price":12.50,"uuid":"c8e57f1e-6311-4d24-9c68-34797e578c13","clientId":"C1","deliveryStore":"S1"}'
curl 'http://localhost:8080/api/orders?clientId=C1&status=Created'
curl -X PATCH http://localhost:8080/api/orders/1/status -H 'Content-Type: application/json' -d '{"status":"Paid","version":0}'
```
## Visualizar los contratos y las APIs

Acceder a: http://localhost:8080/swagger-ui/index.html