---
name: cerebro-aura
description: Alimenta y consulta el cerebro holográfico de AURA POS/ERP, una base SQLite en git (repo cerebro-aura) que se ve como un cerebro 3D donde cada módulo (ventas, inventario, contabilidad, nómina...) es un territorio que se enciende a medida que se conoce. Úsala cuando alguien escriba '@cerebro', pida "enséñale al cerebro", "¿qué sabe el cerebro de cartera?", "abre el cerebro", "qué le falta al cerebro", o cuando un trabajo sobre AURA (HU, bug, desarrollo, revisión) descubra algo durable de un módulo.
---

# Cerebro AURA

Repo: `D:\DOCUMENTOS CLOUD TECNOLOGY\REPOSITORIOS\cerebro-aura` (carpeta con `cerebro.py` y `aportes/`).

- `aportes/*.json`: fuente de verdad. Cada aprendizaje es un archivo nuevo; nunca se edita.
- `cerebro.db`: SQLite reconstruida desde los aportes.
- `cerebro.py`: CLI (solo librería estándar). En Windows `python`; si falla, `py`.
- `visor/index.html`: el cerebro 3D (sql.js + three.js).

Toda escritura pasa por `python cerebro.py guardar`. Nunca SQL directo sobre la base.

## 0. Antes de escribir
Si el repo tiene remoto (`git remote -v`), `git pull --rebase --autostash`. Conflicto en `cerebro.db` → `git checkout --theirs cerebro.db` y `python cerebro.py rebuild`.

## 1. Enseñar
Fuentes: backend `D:\DOCUMENTOS CLOUD TECNOLOGY\REPOSITORIOS\aura-back-old` (paquete `com.cloud_technological.aura_pos`: `controllers/`, `entity/`, `repositories/`, `contabilidad/web`), frontend `D:\Proyectos Camilo\aura-post\aura-frontend`, migraciones, docs del repo, y lo que diga la persona.

1. `python cerebro.py ficha <modulo>` o `python cerebro.py huecos` para no repetir lo que ya se sabe. `buscar` antes de crear un módulo nuevo.
2. Extrae del código:
   - Endpoints: `@RequestMapping` de la clase + `@GetMapping/@PostMapping/...` (máx. ~15 por módulo, los de negocio).
   - Entidades: `@Entity` + `@Table(name=...)` en `entity/`.
   - Dependencias (origen usa a destino): eventos Spring (`ApplicationEventPublisher`/`@EventListener` → `mensaje`), servicio que escribe tablas de otro módulo (`bd`), Factus/DIAN/Resend/R2 (`http`). Si no es claro, no la inventes.
3. Escribe el aporte JSON en el scratchpad (fuera de `aportes/`) con el formato del `README.md` del repo:
   - un aporte por sesión, `resumen` corto, `fuente` exacta ("código aura-back/controllers/CompraController", "HU #12", "conversación con Camilo");
   - `dominio` obligatorio al crear módulo: `comercial`, `operaciones`, `financiero`, `talento`, `plataforma` (guía en el README);
   - `id` de módulo en slug sin tildes (`tesoreria-caja`).
4. `python cerebro.py guardar <archivo>`; si lo rechaza, corrige y reintenta (no guarda a medias).
5. `git add aportes cerebro.db` y `git commit -m "cerebro: <resumen>"` (con la línea Co-Authored-By); `git push` solo si hay remoto.
6. Una línea a la persona: qué aprendió y cómo cambió el nivel (`stats`).

**Durante otro trabajo:** si al hacer una HU/bug/revisión en AURA descubres algo durable de un módulo (propósito, endpoint, entidad, dependencia, regla de negocio confirmada), guárdalo al final de la tarea con este flujo y menciónalo en una línea. Reglas que solo se hablaron se guardan como nota citando quién las dijo.

**Nunca guardes** datos de clientes/empleados reales, contraseñas, tokens, llaves JWT, credenciales de Factus/Resend/R2, cadenas de conexión ni contenido de `.env`. No inventes descripciones.

## 2. Preguntar
1. `python cerebro.py buscar "<términos sin tildes>"` y `python cerebro.py ficha <modulo>`.
2. Responde con lo que dicen los datos (qué hace, endpoints, entidades, dependencias, quién lo usa, notas con su fuente).
3. Si no lo sabe, dilo y ofrece enseñárselo desde el código.

## 3. Ver el cerebro
En segundo plano: `Start-Process python -ArgumentList 'cerebro.py','ver' -WorkingDirectory 'D:\DOCUMENTOS CLOUD TECNOLOGY\REPOSITORIOS\cerebro-aura'` y da el enlace `http://127.0.0.1:8765/visor/index.html?db=/cerebro.db#<modulo>`. Se recarga cada 6 s y destella lo que aprende.

`stats` = nivel por módulo · `huecos` = qué falta.

## Deshacer un aporte
`git rm aportes/<archivo>`, `python cerebro.py rebuild`, commit. Nunca reescribas aportes de otros.
