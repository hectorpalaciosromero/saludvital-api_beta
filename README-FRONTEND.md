# SaludVital - Frontend Angular (Guia Cibertec)

Esta guia cubre solo el frontend Angular y su conexion con el backend Docker.

## 1. Verificar backend antes de iniciar frontend

En backend:

```powershell
cd C:\Users\USUARIO\Documents\GitHub\webFullstack\Backend-MicroservSaludvital
docker compose ps
```

Debes tener `api-gateway` en `Up` y puerto `8001` publicado.

## 2. Ir al frontend

```powershell
cd C:\Users\USUARIO\Documents\GitHub\webFullstack\Fronet-Salud-Micro
```

## 3. Validar URL base del API

Archivo:
- `src/environments/environment.ts`

Debe contener:

```ts
export const environment = {
  production: false,
  apiBaseUrl: 'http://localhost:8001'
};
```

## 4. Instalar dependencias y levantar Angular

```powershell
npm install
npm start
```

Abre:
- Frontend: `http://localhost:4200`

## 5. Login de prueba

- Usuario: `admin`
- Password: `Admin1234!`

## 6. Si falla el frontend

### 6.1 Error "Servicio no disponible" (toast rojo)

Revisar backend:

```powershell
cd C:\Users\USUARIO\Documents\GitHub\webFullstack\Backend-MicroservSaludvital
docker compose logs api-gateway --tail=200
docker compose logs auth-service-ws --tail=200
```

### 6.2 CORS o 401/403

- Verifica que el token JWT se guarde en login.
- Confirma que la ruta pase por `http://localhost:8001`.
- Reintenta con logout/login.

## 7. Flujo recomendado de arranque diario

1. Levantar backend:

```powershell
cd C:\Users\USUARIO\Documents\GitHub\webFullstack\Backend-MicroservSaludvital
docker compose up -d
```

2. Levantar frontend:

```powershell
cd C:\Users\USUARIO\Documents\GitHub\webFullstack\Fronet-Salud-Micro
npm start
```

---

Notas:
- Si cambias endpoints, actualiza `environment.ts`.
- Si cambias modelos/contratos backend, recompila frontend.
