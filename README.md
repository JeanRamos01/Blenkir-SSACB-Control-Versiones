# SSACB Blenkir — Plataforma escolar ampliada con nuevos modulos.

Version nueva de blenkir actualizada con ramas y commits.

## Tecnología solicitada

- Frontend: HTML, CSS, JavaScript/TypeScript, Angular y Bootstrap 5.
- Backend: Java 17 LTS + Spring Boot + Spring Security + API REST.
- Base de datos: PostgreSQL.
- Autenticación: JWT y control de acceso por roles.

## Arquitectura física por dominios

Backend Java: las clases se organizaron bajo `backend/src/main/java/pe/edu/blenkir/ssacb/<dominio>`.

- `config`, `security`, `common`, `identity`
- `student`, `guardian`, `staff`
- `academic`, `year`, `period`, `course`, `enrollment`
- `evaluation`, `grade`, `competency`, `attendance`
- `schedule`, `calendar`, `finance`, `communication`, `reporting`

Frontend Angular: las pantallas se organizaron bajo `frontend/src/app/features/<dominio>`.

- `auth`, `dashboard`, `identity`, `students`, `teachers`, `guardians`
- `courses`, `enrollment`, `evaluation`, `attendance`
- `academic`, `schedule`, `calendar`, `finance`
- `communication`, `reports`, `staff`

Los servicios HTTP se separaron bajo `frontend/src/app/core/services/`, por ejemplo:
`StudentApiService`, `CourseApiService`, `AcademicApiService`, `FinanceApiService`,
`GuardianApiService`, `ReportingApiService`, `CalendarApiService` e `IdentityApiService`.

## Roles incluidos

1. **Administrador**: estudiantes, docentes, cursos, apoderados, evaluación, calificaciones, asistencia y reportes.
2. **Secretaría**: padrón/matrículas, consulta de cursos y horarios, tesorería, caja y exportaciones preparatorias; no administra usuarios ni personal.
3. **Docente**: sus cursos, horarios, competencias, evaluaciones, calificaciones, asistencia y reportes.
4. **Estudiante**: consulta únicamente su propia información académica y horario.
5. **Apoderado**: consulta únicamente a estudiantes previamente vinculados y autorizados por la institución.

Las cuentas de usuario inactivas no pueden iniciar sesión. Desactivar a un estudiante también invalida sus tokens de sesión ya emitidos.

## Módulos incorporados desde la referencia SIGA UC

| Módulo | Funcionalidad en Blenkir |
| --- | --- |
| Matrícula y padrón | Alta/reactivación de matrícula por curso, listado de alumnos y estado |
| Carga curricular | Asignación de docente a cursos, grados y secciones |
| Horarios | Sesiones por día, aula y horas; consulta filtrada para docente/estudiante |
| Personal | Alta/edición de personal y administración de cuentas de Secretaría |
| Competencias | Escala AD/A/B/C y conclusión descriptiva por estudiante y periodo |
| Tesorería | Conceptos, cuentas pendientes, pagos parciales, vencimientos y medios de pago |
| Caja | Ingresos automáticos por pagos, egresos/ingresos manuales y saldo acumulado |
| Comunicados | Publicación por rol o a toda la comunidad educativa |
| Auditoría | Bitácora de nuevas operaciones, visible al administrador |
| Preparación SIAGIE | Descarga de CSV de padrón, matrículas y competencias (sin envío oficial) |

**Exclusión expresa:** no hay generación, lectura, credenciales ni control de asistencia por códigos QR. Se mantiene la asistencia manual existente.

### Regla de seguridad para DNI

El DNI **no es una contraseña**. En el portal del apoderado se puede escribir el DNI del estudiante para buscarlo, pero el backend solo devuelve la información cuando ese estudiante ya está vinculado a la cuenta autenticada del apoderado. Conocer el DNI de un alumno no permite acceder a sus notas.

## Inicio rápido con PostgreSQL usando Docker

1. Instalar Docker Desktop, Java 17+, Maven 3.9+, Node.js 20+ y npm.
2. Copiar `.env.example` a `.env`, asignar contraseñas y un JWT_SECRET en Base64 de al menos 32 bytes. El servidor necesita `DB_PASSWORD` y `JWT_SECRET` exportadas como variables de entorno o configuradas en el IDE; Spring Boot no lee `.env` automáticamente.
3. En esta carpeta ejecutar:

```bash
docker compose up -d postgres pgadmin
```

PostgreSQL quedará disponible en `localhost:5432`:

- Base: `blenkir_ssacb`
- Usuario: `blenkir_app`
- Clave: la indicada en `POSTGRES_PASSWORD` de tu archivo `.env` (debe coincidir con `DB_PASSWORD`).

PgAdmin quedará en `http://localhost:5050`.

## Backend

Requisitos: Java 17 LTS (o superior compatible) y Maven 3.9+.

```bash
cd backend
mvn spring-boot:run
```

El backend se conecta mediante `backend/src/main/resources/application.yml`.
Es obligatorio configurar las credenciales en el entorno; el código ya no trae una clave JWT o una contraseña de PostgreSQL funcional por defecto:

```text
DB_URL=jdbc:postgresql://localhost:5432/blenkir_ssacb
DB_USERNAME=blenkir_app
DB_PASSWORD=...
JWT_SECRET=...
BOOTSTRAP_ADMIN_USERNAME=admin
BOOTSTRAP_ADMIN_PASSWORD=<clave_segura_de_al_menos_12_caracteres>
DEMO_DATA_ENABLED=false
FLYWAY_ENABLED=false
FLYWAY_BASELINE_ON_MIGRATE=true
```

Hibernate valida el esquema (`ddl-auto: validate`); no ejecuta migraciones automáticamente. La ampliación administrativa existente se describe en `database/03-modulos-administrativos-blenkir.sql`. Las alertas académicas requieren la migración aditiva `database/04-alertas-academicas.sql`, que crea solo una tabla e índices nuevos. Antes de desplegar esta versión, debe aplicarse una vez a cada base conectada a esta versión (incluida la producción existente), porque JPA valida la nueva tabla al arrancar. Para producción, requiere revisión, respaldo y autorización; nunca se ejecuta automáticamente.

### Migraciones académicas de Flyway

Las migraciones académicas nuevas están en `backend/src/main/resources/db/migration/`:

- `V1__initial_schema.sql`: esquema completo para una instalación PostgreSQL nueva.
- `V2__academic_years_and_periods.sql`: crea años y periodos académicos, añade relaciones aditivas y conserva las columnas históricas.
- `V3__academic_correction_and_history.sql`: crea solicitudes de corrección e historial académico.
- `V4__school_calendar_and_payment_reversal.sql`: crea eventos escolares y trazabilidad de reversión de pagos.
- `V5__search_and_filter_indexes.sql`: agrega índices de búsqueda y filtrado a registros frecuentes.
- `V6__competency_active_and_audit_reason.sql`: agrega estado activo a competencias, motivo de auditoría y tabla de revisión histórica.
- `V7__audit_concurrency_and_payment_idempotency.sql`: agrega datos de cambios de auditoría, versiones optimistas e idempotencia de pagos sin borrar registros.
- `V8__academic_year_calendar_and_pedagogy.sql`: añade configuración por año, calendario, capacidades, planificación pedagógica y snapshots para cierres académicos, preservando los registros existentes.
- `V9__institutional_management.sql`: añade referencias de sustento y salidas anticipadas en asistencia, destinatarios/lecturas de comunicados, carga semanal, trámites de traslado/retiro, emisión documental verificable, seguimiento confidencial de convivencia y configuración institucional. No almacena los archivos sustentatorios ni genera certificados oficiales.
- `V10__academic_ranking_method.sql`: añade a cada año escolar el método institucional de ranking (`WEIGHTED` por defecto o `ARITHMETIC`), sin modificar calificaciones existentes.
- `V11__academic_report_indexes.sql`: agrega índices para consultas filtradas de ranking, informes y exportaciones; no elimina ni actualiza datos.

En una base existente:

1. Realizar un respaldo de PostgreSQL y verificar el esquema actual.
2. Aprobar el contenido de las migraciones sin ejecutar `DROP`, `TRUNCATE` ni borrados físicos.
3. Configurar `FLYWAY_ENABLED=true` y `FLYWAY_BASELINE_ON_MIGRATE=true` solo durante el despliegue autorizado.
4. Arrancar el backend una vez y verificar `flyway_schema_history`.
5. Luego desactivar la escritura del proceso de migración en el despliegue normal si el operador lo requiere.

La migración es aditiva para los datos históricos: las asociaciones nuevas pueden quedar nulas para registros cuyo periodo no pueda determinarse. No se inventan asociaciones ni se eliminan las columnas antiguas. En Render, configura `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `FLYWAY_ENABLED=true` y el origen CORS antes del arranque.

Si una migración falla o hay una discrepancia de checksum, no intentes repararla al arrancar la aplicación: Spring Boot no ejecuta `flyway repair` mediante una propiedad de configuración. Inspecciona primero el estado de la base y `flyway_schema_history`, prepara un respaldo y sigue un procedimiento Flyway `repair` aprobado por el responsable de la base. No marques una migración como reparada hasta validar manualmente sus cambios y el estado de los datos.

La corrección de `V2__academic_years_and_periods.sql` elimina la extracción automática de año con texto libre y conserva esos registros históricos en `academic_migration_review` para revisión humana. No asigna relaciones académicas inventadas.

`V9` se entrega como migración aditiva; no se ha aplicado a una base real. Antes de desplegarla, pruébala en una copia PostgreSQL, revisa `ddl-auto: validate`, genera y verifica un respaldo restaurable y ejecuta la migración solo con autorización del responsable. El endpoint de verificación documental es público y responde únicamente con institución, tipo, fecha y validez, sin datos del estudiante.

`V10` y `V11` requieren respaldo, revisión del SQL y prueba en una copia PostgreSQL antes de su aplicación autorizada; no se han aplicado a una base real. El ranking institucional promedia primero las evaluaciones del curso conforme al método configurado para el año y luego promedia los cursos del estudiante con igual ponderación. Solo asigna posición cuando todos los cursos seleccionados tienen evaluaciones y calificaciones completas; periodos no cerrados se identifican como provisionales. Esta métrica no es una clasificación oficial del MINEDU.

La Fase 4 expone informes paginados y exportables en `/api/reports/consolidated`, ranking interno en `/api/reports/ranking` y prevalidación SIAGIE en `/api/exports/siagie/validation`. La validación revisa integridad local (identidad, matrícula, cursos y resultados de competencias); no certifica compatibilidad oficial con SIAGIE. Los informes limitan el acceso docente a sus cursos y no devuelven DNI a ese rol. La interfaz mantiene los archivos SIAGIE como exportaciones preparatorias.

### Prueba final local

```bash
cd backend
mvn test
mvn package

cd ../frontend
npm ci
npm test
npm run build
```

En la última verificación local: 28 pruebas backend, 1 prueba Angular Headless y ambos builds terminaron exitosamente.

### Dependencias y seguridad del frontend

`npm audit --omit=dev` reporta vulnerabilidades en Angular 18 que requieren evaluar una migración mayor del framework. `npm audit fix --force` propone Angular 22, lo que no se aplicó automáticamente porque rompería la versión Angular 18 conservada por el proyecto. La actualización debe realizarse como tarea separada de migración y verificarse contra todas las rutas y plantillas.

## Frontend Angular

Requisitos: Node.js 20+ y npm.

```bash
cd frontend
npm install
npm start
```

Abrir `http://localhost:4200`.

## Credenciales de acceso para pruebas

La inicialización DEMO está desactivada de forma predeterminada. Se recomienda ejecutarla en una base PostgreSQL separada. En producción, solo debe habilitarse con autorización explícita: agrega registros de prueba visibles junto con los datos reales y no los elimina automáticamente.

Configura las variables de entorno en el servicio de pruebas de Render:

```text
DEMO_DATA_ENABLED=true
DEMO_ALLOW_EXISTING_DATA=true
DEMO_ADMIN_PASSWORD=<secreto de al menos 12 caracteres>
DEMO_SECRETARIA_PASSWORD=<secreto de al menos 12 caracteres>
DEMO_DOCENTE_PASSWORD=<secreto de al menos 12 caracteres>
DEMO_ESTUDIANTE_PASSWORD=<secreto de al menos 12 caracteres>
DEMO_APODERADO_PASSWORD=<secreto de al menos 12 caracteres>
ACADEMIC_RISK_THRESHOLD=11
```

Guarda los valores de contraseña únicamente como variables secretas del servicio; no los incluyas en el repositorio ni en logs. Los usuarios DEMO estables son `demo-admin`, `demo-secretaria`, `demo-docente`, `demo-estudiante-riesgo` y `demo-apoderado`. Las contraseñas las define quien administra el entorno DEMO y no se escriben en este README. Al habilitar DEMO, no configures `BOOTSTRAP_ADMIN_PASSWORD`; el administrador DEMO se crea desde `DEMO_ADMIN_PASSWORD`.

`DEMO_ALLOW_EXISTING_DATA` tiene valor predeterminado `false`. Para agregar este conjunto a una base poblada, habilita explícitamente ambas variables `DEMO_DATA_ENABLED=true` y `DEMO_ALLOW_EXISTING_DATA=true`. Antes de hacerlo, confirma que la migración de alertas ya se aplicó. La inicialización verifica colisiones con usuarios, DNI y códigos reservados; si encuentra alguna, o detecta una inicialización DEMO parcial, omite la inserción y no altera registros. Nunca se restablecen contraseñas ni se sobrescriben registros existentes.

Al inicializarse se crean esas cinco cuentas, un docente, un estudiante DEMO matriculado en Matemática, dos evaluaciones y calificaciones, asistencia y el vínculo autorizado con su apoderado. El promedio DEMO (9/20) queda por debajo del umbral configurado y genera una alerta. La inicialización es transaccional e idempotente: en reinicios conserva los datos y contraseñas ya creados. Si agregas el escenario DEMO a producción, esos registros de prueba permanecerán allí hasta que un administrador los gestione; el inicializador no los elimina.

El umbral se aplica al promedio aritmético de las calificaciones registradas del estudiante por curso y periodo. Se genera una alerta al guardar calificaciones que lo hagan caer por debajo del umbral. Las alertas no se envían por correo; se consultan desde las sesiones autorizadas del administrador/docente, el estudiante afectado y su apoderado vinculado. El esquema actual no mantiene sesiones revocables: después de restablecer una contraseña, los JWT emitidos anteriormente pueden seguir vigentes hasta expirar.

La tabla de alertas debe estar creada antes de desplegar esta versión porque JPA continúa validando el esquema. La migración no se ejecuta al arrancar: aplícala manualmente una sola vez a cada base que usará esta versión; hazlo primero en la base DEMO separada y verifica ahí el arranque. No despliegues la aplicación contra una base sin esa tabla. **No se ha verificado el despliegue real en Render desde este entorno.**

## Respaldo y recuperación

Consulta [docs/backup-recovery.md](docs/backup-recovery.md) para el procedimiento de respaldo lógico, retención recomendada y restauración en una base aislada. El repositorio no confirma qué plan de PostgreSQL tiene producción ni si sus respaldos administrados están habilitados; el operador debe comprobarlo y probar una restauración antes de considerar cubierta la recuperación.

## Restablecimiento de contraseñas

El panel **Usuarios y claves** está disponible solo para ADMINISTRADOR. Permite buscar cuentas y establecer una contraseña nueva (mínimo 12 caracteres); se cifra con BCrypt y la auditoría registra quién hizo el cambio y a qué cuenta, nunca la contraseña. La contraseña nueva se muestra una sola vez en el navegador. Los JWT ya emitidos continúan vigentes hasta expirar; este cambio no modifica el flujo de autenticación ni revoca sesiones existentes.

## Cómo se conecta PostgreSQL

La conexión está centralizada en `application.yml`; no debe conectarse Angular directamente a PostgreSQL. La ruta correcta es:

**Angular → API REST Spring Boot → PostgreSQL**

Esto permite validar el rol del usuario antes de entregar datos académicos y evita exponer las credenciales de la base de datos en el navegador.

## Carpetas principales

- `frontend/`: nueva aplicación Angular.
- `backend/`: API REST Spring Boot.
- `database/`: scripts de creación y recomendaciones de PostgreSQL.
- `docs/`: decisiones de privacidad y uso por menores/apoderados.
- `legacy-prototype/`: avance HTML/CSS/JS original.
- `database/03-modulos-administrativos-blenkir.sql`: ampliación de PostgreSQL.
- `docs/ADAPTACION_SIGA_UC.md`: matriz de módulos, permisos y limitaciones conocidas.

## Comprobación de calidad

```bash
cd backend && mvn test
cd ../frontend && npm ci && npm run build
```

El nuevo `.gitignore` excluye dependencias, compilaciones, secretos, volcados de base de datos, exportaciones con datos personales y archivos temporales. Nunca incluyas datos reales de menores en el repositorio.

Rol	Usuario	Variable de Render	Clave temporal
Administrador	demo-admin	DEMO_ADMIN_PASSWORD	c680691d99d156fc0569774c
Secretaría	demo-secretaria	DEMO_SECRETARIA_PASSWORD	55926959078a9ca06269ccde
Docente	demo-docente	DEMO_DOCENTE_PASSWORD	bdfee9ae3f88ea0f7f5f333e
Estudiante	demo-estudiante-riesgo	DEMO_ESTUDIANTE_PASSWORD	03bdd6e47b7a1f92ed78b874
Apoderado	demo-apoderado	DEMO_APODERADO_PASSWORD	370195963856e288443c2c27