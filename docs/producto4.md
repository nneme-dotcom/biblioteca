# Producto 4 · API REST — guía rápida

## Cómo arrancar
- Docker: `docker compose up --build -d` → app en http://localhost:8082
- Swagger UI: http://localhost:8082/swagger-ui.html (la especificación OpenAPI en JSON está en `/v3/api-docs`)
- Postman: importá `docs/postman/biblioteca-p4.postman_collection.json` y ejecutá la colección entera (*Run collection*), en orden.

## Endpoints
| Método y ruta | Token | Qué hace | Respuestas |
|---|---|---|---|
| `GET /api/libros` (`?disponible=true`) | No | Catálogo, opcionalmente solo los disponibles | 200 |
| `GET /api/libros/{id}` | No | Un libro | 200 · 404 |
| `GET /api/autores` | No | Autores con sus títulos | 200 |
| `POST /api/auth/login` | No | Devuelve un token JWT | 200 · 400 · 401 |
| `GET /api/auth/yo` | Cualquier rol | Datos del dueño del token | 200 · 401 |
| `GET /api/prestamos/mis` | USER | Mis préstamos | 200 · 401 · 403 |
| `POST /api/prestamos` | USER | Pedir un libro: `{"libroId": 4}` | 201 · 400 · 401 · 403 · 404 · 409 |
| `GET /api/usuarios` | ADMIN | Usuarios con roles, sin contraseñas | 200 · 401 · 403 |

Cuentas: `admin@biblioteca.com` / `admin123` (ADMIN) y `lucia.fernandez@example.com` / `usuario123` (USER).

## Tests automáticos
`.\mvnw test` ejecuta `ApiRestTests` (11 pruebas con MockMvc: catálogo público, 404, login correcto e incorrecto, token alterado, 401 sin token, 403 con el rol equivocado, préstamo 201 y 409, Swagger con ≥5 rutas) y `contextLoads`. Usan una base H2 en memoria (perfil `test`, `src/test/resources/application-test.properties`), así que no hace falta MariaDB ni Docker.

## Cómo funciona el token
1. `POST /api/auth/login` con `{"email": "...", "password": "..."}`. Se comprueba con el mismo `UsuarioDetailsService` y BCrypt que el login web.
2. La respuesta trae `token` (JWT firmado con HS256), `expiraEnSegundos` (60 min por defecto) y los roles.
3. En las rutas protegidas se manda la cabecera `Authorization: Bearer <token>`. Spring valida firma, caducidad y emisor; los roles salen del claim `roles` del token.
4. Sin token o con uno alterado o caducado: **401**. Con un token válido pero de otro rol: **403**.

En Swagger UI: ejecutá el login, copiá el `token`, tocá **Authorize** y pegalo. Las rutas con candado ya mandan la cabecera.

Probar desde PowerShell:
```powershell
$r = Invoke-RestMethod -Method Post -Uri http://localhost:8082/api/auth/login -ContentType 'application/json' -Body '{"email":"admin@biblioteca.com","password":"admin123"}'
Invoke-RestMethod -Uri http://localhost:8082/api/usuarios -Headers @{ Authorization = "Bearer $($r.token)" }
```

## Piezas nuevas
- `api/CatalogoApiController.java`: endpoints públicos (`@RestController` → JSON).
- `api/AuthApiController.java`: login que devuelve el token y `/api/auth/yo`.
- `api/PrestamoApiController.java` (USER) y `api/UsuarioApiController.java` (ADMIN).
- `service/PrestamoService.java`: las reglas del préstamo (14 días, libro disponible, 404/409) en un solo lugar; las usan la web (`UserController`) y la API.
- `api/dto/`: lo que sale y entra por la API. No se devuelven las entidades para no exponer contraseñas ni entrar en bucles entre relaciones.
- `security/ApiSecurityConfig.java`: segunda `SecurityFilterChain` solo para `/api/**` (`@Order(1)`), sin sesión ni CSRF, con *resource server* JWT; también la clave, el codificador y el decodificador del token.
- `security/TokenService.java`: arma y firma el JWT.
- `config/OpenApiConfig.java`: portada de la documentación y esquema `bearerAuth` (botón Authorize).
- `security/SecurityConfig.java`: la web sigue igual; se abrieron Swagger UI y la página `/403`.
- `pom.xml`: `spring-boot-starter-security-oauth2-resource-server`, `springdoc-openapi-starter-webmvc-ui` 3.1.1 (la de Spring Boot 4.1) y `h2` solo para tests.
- `application.properties` y `docker-compose.yml`: `APP_JWT_SECRET` y `APP_JWT_MINUTOS`.
