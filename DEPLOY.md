# Despliegue de Rieti desde cero (AWS Academy Learner Lab)

Guía paso a paso para levantar el backend (RietiAPI) y el dashboard (RietiDashboard) en una cuenta de **AWS Academy Learner Lab**.

**Reglas de una cuenta de AWS Academy:**
- Todo se paga con los **créditos del lab**. Aquí no aplica la capa gratuita de AWS. Si se acaban los créditos, la cuenta se desactiva y **se borra todo**.
- No puedes crear usuarios ni roles IAM. La Lambda usa el rol que ya existe, **`LabRole`**.
- No tienes acceso a Billing. El gasto se ve en el panel del lab (*Used $X of $50*).
- Las credenciales de la CLI son temporales: caducan cada vez que termina la sesión del lab (unas 4 horas).
- Solo se pueden usar las regiones `us-east-1` y `us-west-2`.

**Cómo queda todo:**

| Pieza | Dónde vive |
|---|---|
| Base de datos (PostgreSQL + PostGIS) | AWS RDS |
| Imágenes de los reportes | AWS S3 |
| API (FastAPI en Docker) | AWS ECR (imagen) + AWS Lambda (con Function URL) |
| Dashboard (React) | Vercel |

**Orden:** herramientas y acceso al lab, base de datos, S3, API, dashboard y app Android.

> **Región:** usa siempre **US East (N. Virginia) `us-east-1`**. Revisa el selector arriba a la derecha de la consola de AWS cada vez que entres a un servicio. Si creas algo en otra región, la API no lo encuentra.

Ve anotando estos datos en un archivo aparte (que **no** subas a git), porque los vas a necesitar más adelante:

```
ACCOUNT_ID       =
DB_HOST          =
DB_USER          = postgres
DB_PASSWORD      =
DB_NAME          = rieti
S3_BUCKET        =
FUNCTION_URL     =
VERCEL_URL       =
SECRET_KEY       =
GMAIL            =
GMAIL_APP_PASS   =
```

---

## Paso 0. Herramientas en tu Mac

Instala Homebrew si no lo tienes (https://brew.sh) y luego instala lo siguiente:

```bash
brew install awscli libpq
```

```bash
brew link --force libpq
```

`libpq` instala `psql`, `pg_dump` y `pg_restore`.

Instala también **Docker Desktop** (https://www.docker.com/products/docker-desktop), ábrelo y espera a que diga *Engine running*.

Comprueba que todo quedó instalado:

```bash
aws --version && psql --version && docker --version
```

---

## Paso 1. Entrar al Learner Lab

### 1.1 Abrir la consola
1. Entra a AWS Academy (https://awsacademy.instructure.com), abre tu curso y luego **Modules** → **Launch AWS Academy Learner Lab**.
2. Haz clic en **Start Lab** y espera a que el círculo junto a "AWS" se ponga **verde**.
3. Haz clic en **AWS** (el texto con el círculo verde). Se abre la consola de AWS.

> **Nunca hagas clic en Reset.** Borra todo lo que hayas creado.

### 1.2 Conectar la CLI (repetir en cada sesión)
1. En el panel del lab, haz clic en **AWS Details** y luego en **AWS CLI: Show**.
2. Copia todo el bloque. Empieza con `[default]` y trae `aws_access_key_id`, `aws_secret_access_key` y `aws_session_token`.
3. Pégalo en el archivo de credenciales, reemplazando lo que tenga:
   ```bash
   mkdir -p ~/.aws && open -e ~/.aws/credentials
   ```
   Si el archivo no existe, créalo primero con `touch ~/.aws/credentials` y repite.
4. Configura la región (solo la primera vez):
   ```bash
   aws configure set region us-east-1
   ```
5. Comprueba la conexión y anota el número de `Account` como `ACCOUNT_ID`:
   ```bash
   aws sts get-caller-identity
   ```

Si después un comando dice `ExpiredToken`, la sesión terminó. Vuelve a hacer **Start Lab** y repite este paso 1.2.

---

## Paso 2. Base de datos (RDS PostgreSQL)

### 2.1 Crear la instancia
1. Busca **RDS** y haz clic en **Create database**.
2. Método de creación: **Standard create** (puede aparecer como *Full configuration*).
3. Engine: **PostgreSQL**. Deja la versión más reciente que aparezca.
4. Templates: **Free tier** si aparece; si no, **Dev/Test**. Si eliges Dev/Test, revisa que **Availability and durability** quede en **Single-AZ DB instance** (Multi-AZ cuesta el doble).
5. **Settings:**
   - DB instance identifier: `rieti-db`
   - Master username: `postgres`
   - Credentials management: **Self managed**
   - Master password: inventa una fuerte, de 20 caracteres o más. Anótala como `DB_PASSWORD`.
6. **Instance configuration:** `db.t4g.micro` (o `db.t3.micro`).
7. **Storage:** `20` GB, **gp3**. Desmarca *Enable storage autoscaling*.
8. **Connectivity:**
   - Compute resource: **Don't connect to an EC2 compute resource**
   - Public access: **Yes**
   - VPC security group: **Create new**, con nombre `rieti-db-sg`
9. **Monitoring:** desmarca **Enhanced Monitoring** y deja *Database Insights* en **Standard** (sin Performance Insights). En Learner Lab, Enhanced Monitoring necesita crear un rol IAM y la creación de la base falla.
10. **Additional configuration** (abajo del todo, hay que desplegarlo):
    - Initial database name: `rieti`
    - Backup retention: `1` día
11. Haz clic en **Create database** y espera de 5 a 10 minutos a que el *Status* diga **Available**.
12. Entra a `rieti-db`. En **Connectivity & security** copia el **Endpoint** y anótalo como `DB_HOST`.

### 2.2 Abrir el puerto para la Lambda
La Lambda no tiene una IP fija, así que la base debe aceptar conexiones de internet. La protegen la contraseña y el SSL.

1. En `rieti-db`, dentro de **Connectivity & security**, haz clic en el security group `rieti-db-sg`.
2. Abre la pestaña **Inbound rules**, luego **Edit inbound rules** y **Add rule**:
   - Type: **PostgreSQL**
   - Source: **Anywhere-IPv4** (`0.0.0.0/0`)
3. Haz clic en **Save rules**.

### 2.3 Cargar el esquema

**Opción A: base nueva y vacía**

Desde la raíz del repo, crea primero el esquema y después la tabla de recuperación de contraseña (no viene en `crear_base_rieti.sql`):

```bash
psql "host=<DB_HOST> port=5432 dbname=rieti user=postgres sslmode=require" -v ON_ERROR_STOP=1 -f crear_base_rieti.sql
```

```bash
psql "host=<DB_HOST> port=5432 dbname=rieti user=postgres sslmode=require" -v ON_ERROR_STOP=1 -f RietiAPI/query/crear_password_reset.sql
```

**Opción B: tienes un respaldo `.dump` de la base anterior**

Restáuralo en lugar de la opción A. Ya incluye las tablas, los datos y los usuarios:

```bash
pg_restore --no-owner --no-acl -h <DB_HOST> -U postgres -d rieti rieti_backup.dump
```

### 2.4 Crear el primer administrador (solo con la opción A)

1. Genera el hash de la contraseña que usarás para entrar al dashboard. Cambia `TuContrasena`:
   ```bash
   python3 -m venv /tmp/hash && /tmp/hash/bin/pip install -q bcrypt && /tmp/hash/bin/python -c "import bcrypt; print(bcrypt.hashpw(b'TuContrasena', bcrypt.gensalt()).decode())"
   ```
2. Copia el resultado (empieza con `$2b$`).
3. Entra a la base:
   ```bash
   psql "host=<DB_HOST> port=5432 dbname=rieti user=postgres sslmode=require"
   ```
4. Pega esto con tus datos y el hash. Después sal con `\q`.
   ```sql
   INSERT INTO usuario (nombre, apellido, correo, contrasena_hash, rol)
   VALUES ('Admin', 'Rieti', 'tu-correo@ejemplo.com', '<HASH>', 'Administrador');
   ```

---

## Paso 3. Bucket de imágenes (S3)

1. Busca **S3** y haz clic en **Create bucket**.
2. Bucket name: un nombre único en todo AWS, por ejemplo `rieti-reportes-<tus-iniciales>-2026`. Anótalo como `S3_BUCKET`.
3. Deja **Block all public access** marcado. El bucket es privado y la API genera enlaces temporales para cada imagen.
4. Deja lo demás como viene y haz clic en **Create bucket**.

Si tienes respaldo de las imágenes anteriores, súbelas:
```bash
aws s3 sync ./respaldo-imagenes s3://<S3_BUCKET>
```

---

## Paso 4. API (ECR + Lambda)

La Lambda usa **`LabRole`**, el rol que ya trae el Learner Lab. Ya tiene permisos de logs y de S3, así que no hay que crear ningún rol.

### 4.1 Repositorio de imágenes
```bash
aws ecr create-repository --repository-name rieti-api --region us-east-1
```

### 4.2 Subir la primera imagen
La Lambda necesita una imagen para poder crearse. `deploy.sh` solo actualiza una Lambda que ya existe, así que esta primera vez se sube a mano. Con Docker Desktop abierto y desde la carpeta `RietiAPI`:

```bash
cd RietiAPI
```

```bash
aws ecr get-login-password --region us-east-1 | docker login --username AWS --password-stdin <ACCOUNT_ID>.dkr.ecr.us-east-1.amazonaws.com
```

```bash
docker buildx build --platform linux/amd64 --provenance=false --load -t <ACCOUNT_ID>.dkr.ecr.us-east-1.amazonaws.com/rieti-api:init .
```

```bash
docker push <ACCOUNT_ID>.dkr.ecr.us-east-1.amazonaws.com/rieti-api:init
```

La construcción tarda varios minutos en Mac con chip M, porque compila para Intel (`amd64`). Es normal.

### 4.3 Crear la función
1. Busca **Lambda** y haz clic en **Create function**.
2. Elige **Container image**.
3. Configúrala así:
   - Function name: `rieti-api` (debe llamarse exactamente así para que funcione `deploy.sh`)
   - Container image URI: **Browse images**, repositorio `rieti-api`, tag `init`
   - Architecture: **x86_64**
4. Abre **Change default execution role**, elige **Use an existing role** y selecciona **`LabRole`**.
5. Haz clic en **Create function**.

### 4.4 Memoria y tiempo límite
En la pestaña **Configuration** entra a **General configuration** y haz clic en **Edit**:
- Memory: `512` MB
- Timeout: `0` min `30` sec

Luego **Save**.

### 4.5 Variables de entorno
Primero genera una `SECRET_KEY`:
```bash
openssl rand -hex 32
```

Para la contraseña de Gmail:
1. Activa la verificación en 2 pasos en tu cuenta de Google.
2. Entra a https://myaccount.google.com/apppasswords, crea una contraseña de aplicación llamada `Rieti` y copia los 16 caracteres sin espacios.

En **Configuration**, abre **Environment variables**, haz clic en **Edit** y agrega cada una con **Add environment variable**:

| Key | Value |
|---|---|
| `DB_HOST` | el endpoint de RDS |
| `DB_PORT` | `5432` |
| `DB_USER` | `postgres` |
| `DB_PASSWORD` | la contraseña de RDS |
| `DB_NAME` | `rieti` |
| `SECRET_KEY` | la que generaste con openssl |
| `PRODUCTION` | `True` |
| `S3_REPORTES_BUCKET` | el nombre del bucket |
| `SMTP_HOST` | `smtp.gmail.com` |
| `SMTP_PORT` | `587` |
| `SMTP_USER` | tu Gmail |
| `SMTP_PASSWORD` | la contraseña de aplicación de Gmail |
| `SMTP_FROM` | tu Gmail |
| `RECOVERY_SEND_IN_BACKGROUND` | `false` |
| `DASHBOARD_ORIGIN` | `https://pendiente.com` (se corrige en el Paso 5) |
| `DASHBOARD_URL` | `https://pendiente.com` (se corrige en el Paso 5) |

Haz clic en **Save**.

> **No agregues `AWS_REGION`.** Lambda ya la define sola y no deja que la pongas a mano.

### 4.6 URL pública
1. En **Configuration** entra a **Function URL** y haz clic en **Create function URL**.
2. Auth type: **NONE**.
3. **No marques** *Configure cross-origin resource sharing (CORS)*. FastAPI ya maneja CORS, y si también lo activas aquí el navegador rechaza las respuestas.
4. Haz clic en **Save** y copia la **Function URL**. Anótala como `FUNCTION_URL`.

### 4.7 Probar
```bash
curl <FUNCTION_URL>health
```
Debe responder `{"status":"ok"}`.

Para probar también la base de datos:
```bash
curl <FUNCTION_URL>municipios
```

Si algo falla, ve a la pestaña **Monitor**, haz clic en **View CloudWatch logs** y abre el log más reciente.

---

## Paso 5. Dashboard (Vercel)

### 5.1 Apuntar el dashboard a la nueva API
En `RietiDashboard/vercel.json` cambia el `destination` de `/api/:path*` por tu Function URL. Quítale la `/` final y deja `/:path*`:

```json
"destination": "https://xxxxxxxx.lambda-url.us-east-1.on.aws/:path*"
```

Haz commit y push a `main`.

### 5.2 Crear el proyecto en Vercel
1. Entra a https://vercel.com con tu cuenta de GitHub. Haz clic en **Add New…**, luego en **Project** e importa el repo `Rieti`.
2. **Root Directory:** haz clic en **Edit** y elige `RietiDashboard`.
3. Framework Preset: **Vite**. Suele detectarse solo.
4. No agregues variables de entorno. El `vercel.json` ya compila con `VITE_API_URL=/api`.
5. Haz clic en **Deploy**. Al terminar, copia el dominio (por ejemplo `https://rieti-xxxx.vercel.app`) y anótalo como `VERCEL_URL`.

Si el proyecto de Vercel todavía existe de antes, basta con el push del 5.1. Se redespliega solo.

### 5.3 Avisarle a la API cuál es el dashboard
En Lambda abre `rieti-api`, entra a **Configuration**, luego a **Environment variables** y haz clic en **Edit**:
- `DASHBOARD_ORIGIN` = `https://rieti-xxxx.vercel.app` (sin `/` al final)
- `DASHBOARD_URL` = `https://rieti-xxxx.vercel.app`

Haz clic en **Save**.

### 5.4 Probar
Abre tu dominio de Vercel y entra con el administrador del Paso 2.4.

> **GitHub Pages:** si ya no lo usas, desactiva el workflow en GitHub (pestaña **Actions**, **Deploy to GitHub Pages**, menú `…` y luego **Disable workflow**). Así no se publica una versión con la URL vieja.

---

## Paso 6. App Android

1. En `RietiApp/app/src/main/java/mx/itesm/myapplication/data/network/ApiClient.kt` cambia `DEFAULT_BASE_URL` por tu Function URL. Debe terminar en `/`.
2. Recompila e instala la app desde Android Studio.

---

## Actualizaciones del día a día

- **API:** con el lab iniciado, las credenciales del Paso 1.2 al día y Docker Desktop abierto, desde la raíz del repo:
  ```bash
  ./RietiAPI/deploy.sh
  ```
- **Dashboard:** push a `main`. Vercel se redespliega solo.

## Cuidar los créditos del lab

Con $50 de créditos, si los gastas se pierde la cuenta y todo lo que hay en ella. Lo que más gasta es **RDS**, porque cobra por cada hora que está encendido, aunque nadie lo use. Lambda, S3, ECR y Vercel cuestan casi nada con poco tráfico.

- **Apaga la base cuando no la uses.** En RDS selecciona `rieti-db` y elige **Actions** → **Stop temporarily**. Para volver a usarla: **Actions** → **Start**. Mientras está apagada, la API no funciona.
  - AWS vuelve a encender la base sola después de 7 días. Si no la vas a usar en más tiempo, apágala otra vez.
- Revisa el gasto en el panel del lab (*Used $X of $50*) al menos una vez por semana.
- No crees nada que no esté en esta guía (instancias EC2, NAT Gateway, Multi-AZ, instancias de base más grandes).
- Borra imágenes viejas de ECR que ya no uses: entra al repositorio `rieti-api`, selecciona las imágenes antiguas y elige **Delete**.
- Cuando el gasto se acerque al límite, **haz un respaldo** (sección siguiente) antes de que se desactive la cuenta.

Al terminar la sesión del lab (4 horas), la Lambda, la Function URL y S3 siguen funcionando. Revisa al iniciar cada sesión que `rieti-db` siga en **Available**, y si aparece como *Stopped*, enciéndela con **Actions** → **Start**.

## Respaldo de la base (hazlo de vez en cuando)

```bash
pg_dump "host=<DB_HOST> port=5432 dbname=rieti user=postgres sslmode=require" -Fc -f rieti_backup_$(date +%Y%m%d).dump
```

Guárdalo fuera de AWS, por ejemplo en Google Drive. Así, si vuelves a perder la cuenta, no pierdes los datos.

## Problemas comunes

| Síntoma | Causa probable |
|---|---|
| `curl …/health` tarda mucho y da timeout | La Lambda se está iniciando por primera vez (*cold start*). Espera y repite. |
| `/health` responde pero `/municipios` falla | Datos de la base mal escritos en las variables, o falta la regla de entrada del Paso 2.2. |
| En el dashboard no puedes iniciar sesión o la sesión se pierde | `DASHBOARD_ORIGIN` no coincide exactamente con el dominio de Vercel, o falta `PRODUCTION=True`. |
| Error de CORS en el navegador | CORS activado en la Function URL. Desactívalo. |
| Las imágenes no suben o no se ven | Nombre del bucket mal escrito, o la Lambda no usa `LabRole`. |
| No llega el correo de recuperación | La contraseña de Gmail debe ser de aplicación, no la normal. Revisa `RECOVERY_SEND_IN_BACKGROUND=false`. |
| `ExpiredToken` o `InvalidClientTokenId` en la terminal | Caducaron las credenciales del lab. Repite el Paso 1.2. |
| La API responde con error de conexión a la base | `rieti-db` está apagada. Enciéndela en RDS → **Actions** → **Start**. |
| `deploy.sh` dice que la función no existe | La Lambda no se llama `rieti-api` o está en otra región. |
