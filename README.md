# UM Tesoreria Compras Service

![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2026.0.0-6DB33F?logo=spring&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security--6DB33F?logo=springsecurity&logoColor=white)
![OpenFeign](https://img.shields.io/badge/OpenFeign--6DB33F)
![Consul](https://img.shields.io/badge/Consul--F24C53?logo=consul&logoColor=white)
![Prometheus](https://img.shields.io/badge/Prometheus--E6522C?logo=prometheus&logoColor=white)
![Springdoc OpenAPI](https://img.shields.io/badge/Springdoc%20OpenAPI-3.3.0-85EA2D?logo=swagger&logoColor=black)
![Maven](https://img.shields.io/badge/Maven--C71A36?logo=apachemaven&logoColor=white)
![JUnit](https://img.shields.io/badge/JUnit--25A162?logo=junit5&logoColor=white)
![Docker](https://img.shields.io/badge/Docker--2496ED?logo=docker&logoColor=white)

Servicio responsable del circuito de compras de tesorería. La planificación y las reglas
del proyecto viven en [`specs/`](specs/).

## Requisitos locales

- Docker y Docker Compose.
- La red externa `tesoreria-shared`.
- El stack compartido con Consul y `tesoreria-core-service` levantado.

La imagen Docker es sólo de ejecución (JRE 25): el JAR se compila fuera de Docker con Java 25
(el wrapper baja Maven solo).

## Ejecutar

El repositorio ya no lleva un `docker-compose.yml` propio: el servicio se define en el
compose compartido del equipo. El `Dockerfile` copia el JAR ya compilado
(`target/um.tesoreria.compras-service.jar`), así que primero hay que generarlo:

```bash
./mvnw -DskipTests package
docker build -t tesoreria-compras-service .
docker run -d --name tesoreria-compras-service \
  --network tesoreria-shared \
  -p 8096:8096 \
  tesoreria-compras-service
```

El servicio queda disponible en `http://localhost:8096`.

## Verificar el esqueleto

```bash
curl http://localhost:8096/actuator/health
curl -H "Authorization: Bearer $TOKEN" http://localhost:8096/api/tesoreria/compras/ping/8
```

El segundo comando consulta `core-service` mediante Feign y Consul y devuelve el proveedor
8 con los datos reales de core. Todos los endpoints, salvo `/actuator/health`,
`/actuator/health/**` y `/error`, exigen un JWT emitido por `tesoreria-core` en el header
`Authorization: Bearer <token>` (issuer `tesoreria-core`, audiencia `tesoreria` o
`tesoreria-compras-service`). El filtro `JwtAuthenticationFilter` valida la firma contra el
JWKS del core y deriva la identidad (`X-User-Id`) del `sub` del token. Las llamadas Feign
reenvían el `Authorization` del usuario; fuera de una request HTTP se usa un JWT de servicio
obtenido con las credenciales `APP_SERVICE_CLIENT_ID` / `APP_SERVICE_CLIENT_SECRET`.

La seguridad se puede desactivar sólo en entornos de prueba con `APP_SECURITY_ENABLED=false`.
La documentación OpenAPI y Swagger UI están deshabilitadas por defecto y se habilitan con
`APP_SWAGGER_ENABLED=true`.

El acceso por gateway se implementa y valida como una integración separada cuando un
cliente externo lo necesite. La validación de este servicio se realiza por su puerto
directo.

## Build y pruebas

```bash
./mvnw verify
```

Corre las pruebas unitarias y la puerta de JaCoCo. El wrapper baja Maven solo; hace falta
un JDK 25.

La puerta de cobertura se evalúa en `package`, sólo con las pruebas unitarias: el 80 % no
depende de Docker. Las reglas son línea ≥ 80 %, rama ≥ 75 % y un piso por clase de línea
≥ 70 %, para que el promedio no tape una capa entera sin cubrir.
