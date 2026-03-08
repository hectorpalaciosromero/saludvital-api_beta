# SaludVital - Backend Microservicios (Guia Clase Cibertec)

Guia corta y practica para levantar el backend en clase.  
**MySQL corre dentro de Docker — no necesitas instalarlo localmente.**

## 1. Requisitos

- Docker Desktop activo (y corriendo).
- Git para clonar el repositorio.
- **Sin necesidad de MySQL local.**

## 2. Ir al proyecto backend

```powershell
cd C:\Users\USUARIO\Documents\GitHub\webFullstack\Backend-MicroservSaludvital
```

## 3. Archivo `.env` (ya incluido en el repo)

El archivo `.env` en la raíz del backend contiene todas las variables necesarias.  
Para desarrollo, los valores por defecto son:

```env
# --- MySQL (corre DENTRO de Docker) ---
MYSQL_HOST=mysql
MYSQL_PORT=3306
MYSQL_DB=salud
MYSQL_USER=root
MYSQL_PASSWORD=hectorpalacios
MYSQL_ROOT_PASSWORD=hectorpalacios

# --- JWT ---
JWT_SECRET=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970

# --- Infraestructura Docker interna ---
EUREKA_URI=http://eureka-server:8761/eureka
CONFIG_SERVER_URI=http://config-server:8888
RABBITMQ_HOST=rabbitmq
```

> ⚠️ Para producción, cambia `MYSQL_PASSWORD` y `MYSQL_ROOT_PASSWORD` por valores seguros y no los subas al repo.

## 4. Levantar todo el stack (primera vez)

```powershell
docker compose up --build -d
```

Siguientes veces (ya buildeado):

```powershell
docker compose up -d
```

El stack levanta en este orden automáticamente:
1. `rabbitmq` + `mysql` (infraestructura)
2. `eureka-server` → `config-server` → `zipkin`
3. Microservicios de negocio (esperan a que `mysql` esté healthy)
4. `api-gateway` → `prometheus` → `grafana`

## 5. Verificar que MySQL está funcionando

```powershell
# Ver estado del contenedor
docker compose ps mysql

# Ver el healthcheck
docker inspect --format="{{json .State.Health}}" mysql

# Ver logs de MySQL
docker compose logs mysql --tail=50
```

El contenedor `mysql` debe aparecer como `healthy` antes de que los microservicios intenten conectarse.

## 6. Conectarse a MySQL desde fuera del contenedor

Desde tu máquina host (requiere tener el cliente MySQL o DBeaver/TablePlus):

```
Host:     localhost
Puerto:   3306
Usuario:  root
Password: hectorpalacios
Base de datos: salud
```

Con el cliente MySQL CLI:

```powershell
mysql -h 127.0.0.1 -P 3306 -u root -phectorpalacios salud
```

También puedes ejecutar comandos directamente en el contenedor:

```powershell
docker exec -it mysql mysql -u root -phectorpalacios salud
```

## 7. Verificar contenedores

```powershell
docker compose ps
```

Debes ver `Up (healthy)` al menos en:
- `mysql`
- `rabbitmq`
- `eureka-server`
- `config-server`
- `api-gateway`
- `auth-service-ws`

## 8. URLs para demo en clase

| Servicio       | URL                                  | Credenciales   |
|----------------|--------------------------------------|----------------|
| Eureka         | http://localhost:8761                | -              |
| Config Server  | http://localhost:8888/actuator/health| -              |
| API Gateway    | http://localhost:8001                | -              |
| RabbitMQ UI    | http://localhost:15672               | guest / guest  |
| Prometheus     | http://localhost:9090                | -              |
| Grafana        | http://localhost:3000                | admin / admin  |

## 9. ELK con profile (opcional para observabilidad)

Solo si te lo piden en clase, levanta ELK:

```powershell
docker compose --profile observability up -d elasticsearch logstash kibana
```

Validar:
- Elasticsearch: `http://localhost:9200`
- Kibana: `http://localhost:5601`

Apagar solo ELK:

```powershell
docker compose --profile observability stop elasticsearch logstash kibana
```

## 10. Logs y diagnóstico rápido

Ver logs generales:

```powershell
docker compose logs --tail=150
```

Ver logs de un servicio:

```powershell
docker compose logs api-gateway --tail=200
docker compose logs auth-service-ws --tail=200
docker compose logs mysql --tail=100
```

Seguir logs en vivo:

```powershell
docker compose logs -f api-gateway
```

## 11. Errores comunes

### 11.1 `mysql` no pasa a `healthy`

Espera ~30 segundos (start_period). Si persiste:

```powershell
docker compose logs mysql --tail=50
```

### 11.2 `rabbitmq` ya existe

```powershell
docker stop rabbitmq && docker rm rabbitmq
docker compose up -d
```

### 11.3 `eureka-server exited (1)`

```powershell
docker compose build eureka-server config-server auth-service-ws
docker compose up -d eureka-server
docker compose logs eureka-server --tail=200
```

Luego:

```powershell
docker compose up -d
```

## 12. Probar login del backend

```powershell
Invoke-RestMethod -Method POST -Uri "http://localhost:8001/api/auth/login" -ContentType "application/json" -Body '{"username":"admin","password":"Admin1234!"}'
```

## 13. Persistencia de datos MySQL

Los datos de MySQL se almacenan en el volumen Docker `mysql-data`.  
Al hacer `docker compose down`, los datos **se conservan**.  
Para eliminar los datos y empezar desde cero:

```powershell
docker compose down -v
```

> ⚠️ Este comando elimina **todos** los volúmenes, incluido `mysql-data`.

## 14. Apagar entorno

Pausar sin borrar:

```powershell
docker compose stop
```

Apagar y limpiar contenedores/red (datos se conservan):

```powershell
docker compose down
```

Apagar y eliminar TODOS los datos (volúmenes incluidos):

```powershell
docker compose down -v
```

---

Pruebas por endpoints: `POSTMAN_TESTING.md`  
Ejecución del frontend: `README-FRONTEND.md`

