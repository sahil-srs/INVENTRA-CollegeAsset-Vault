# Inventra CollegeAsset-Vault
Smart IT Infrastructure & Maintenance Dispatch Engine - integrated project (COA + CG + DS + Java).

## How the four subjects fit together

```
                +----------------------------------------------+
                |  JAVA  (main app)  - Swing dashboard         |
                |  Lab map, fault report, tickets, assets,     |
                |  repair history, undo, printable report      |
                |  Engine uses the DS ideas: linked list,      |
                |  circular queue, stack, QuickSort, search    |
                +--------+------------------+-----------+------+
                         |                  |           |
          writes lab_status.csv       launches      launches
                         |                  |           |
                +--------v------+   +-------v----+  +---v-----------+
                | CG  OpenGL    |   | COA  asm   |  | DS  C++       |
                | 3D lab, live  |   | CPU, fault |  | console       |
                | reload of CSV |   | codes,     |  | version of    |
                |               |   | pipeline   |  | the engine    |
                +---------------+   +------------+  +---------------+

  PostgreSQL (tables vault_assets, vault_tickets) = the single source of truth for the Java app.
```

One shared data model in every module:

| Item | Value everywhere |
|---|---|
| PC names | PC-01 ... PC-12 (3 rows x 4 benches) |
| Status codes | 0 = Working, 1 = Faulty, 2 = Inspection |
| Fault codes | 1 Mouse, 2 Keyboard, 3 Display, 4 Network (5 Other) |
| Priority | 1 High, 2 Medium, 3 Low |
| Sample state | PC-03 and PC-09 faulty, PC-08 under inspection (same as the PPT) |

## Folder layout

```
java/src/vault/   Java source (package vault)       cg/lab3d.cpp          OpenGL 3D lab
database/schema.sql   PostgreSQL tables + sample data   coa/coa_module.asm    NASM assembly module
config.properties     database login (edit this)         ds/ds_module.cpp      C++ data-structure console
lib/                  PostgreSQL JDBC driver             data/lab_status.csv   written by Java, read by 3D lab
build.sh / build.bat  build everything               run.sh / run.bat      start the Java app
```

## 1. Database (PostgreSQL 10+)

```
psql -U postgres -c "CREATE DATABASE inventra_db"
psql -U postgres -d inventra_db -f database/schema.sql
```
Then put your password in `config.properties` (or set the environment variable `VAULT_DB_PASSWORD`).
The new tables are called `vault_*`, so older tables in `inventra_db` are not touched.

No PostgreSQL yet? Start with `run.bat --demo` / `./run.sh --demo`. Everything works, but nothing is saved.

## 2. Build and run

Needs JDK 11 or newer. Then:

* Linux / WSL: `./build.sh` then `./run.sh`
* Windows:     `build.bat` then `run.bat`

Each module is built separately, so the Java app runs even if the others are not built yet:

| Module | Linux | Windows |
|---|---|---|
| Java | `javac -d out java/src/vault/*.java` | same |
| DS | `g++ -std=c++11 ds/ds_module.cpp -o ds/ds_module` | `... -o ds/ds_module.exe` |
| CG | `g++ cg/lab3d.cpp -o cg/lab3d -lglut -lGLU -lGL` (install `freeglut3-dev`) | `g++ cg/lab3d.cpp -o cg/lab3d.exe -lfreeglut -lopengl32 -lglu32` (MinGW + freeglut) |
| COA | `nasm -f elf64 coa/coa_module.asm -o coa/coa_module.o && ld coa/coa_module.o -o coa/coa_module` | same, inside WSL |

In the app, the toolbar buttons **Open 3D Lab**, **COA Module** and **DS Console** start the built modules.
Change a status in Java and the 3D lab updates itself within one second.

## 3. Using the dashboard

* **Lab Map & Report Fault** - click a bench, choose Mouse / Keyboard / Display / Network. A ticket is created and the bench turns red. Critical assets (faculty PC, server) get High priority automatically.
* **Tickets & Dispatch** - *Dispatch Next* takes the highest-priority pending ticket (bench turns amber). *Resolve* records technician and parts (bench turns green). *Undo* reverses the last change of any kind.
* **Assets** - add, update, delete, filter faulty, and look up by Asset ID or barcode (shows RAM, processor, OS, warranty).
* **Print Report** - printable audit report with pending complaints and repair history.

## What was fixed in the integration

| Problem found | Fix |
|---|---|
| DS and CG used different data (PC6 / PC8) | One data set everywhere, matching the PPT |
| Different names (PC1 / PC 1 / PC-01, INVENTRA / COLLEGEASSET-VAULT) | PC-01 style IDs, one product name |
| `schema.sql` missing, password inside the code | `database/schema.sql`, `config.properties`, demo mode if no database |
| Laptop / Furniture classes unused | Assets are loaded as the right subclass and `describe()` is polymorphic |
| DS undo only covered manual changes | Undo covers reports, dispatches, resolves and manual changes (Java and C++) |
| QuickSort not stable for equal priority | Sort by priority, then by ticket number |
| Dispatch queue mixed FIFO and priority | Queue is always rebuilt in priority order |
| DS output columns misaligned, priority shown as a number | Aligned columns, High / Medium / Low everywhere |
| CG single-PC view off-centre | Drawn at the origin with a closer camera |
| CG stretched when the window is resized | Real window aspect ratio is used |
| CG clipping line drawn over the PC boxes, window invisible | Own panel with visible clip window, original line and clipped line |
| CG: could not select a PC in 3D | `N` / `B` keys and an on-screen HUD |
| CG: screen quad had no normal, monitor and legs floated, ceiling could hide the lab | Normal added, parts rest on the desk and floor, ceiling hidden when the camera is above it |
| COA accepted "12" as fault code 1; long lines leaked into the next prompt | Exactly one character required; rest of a long line is discarded |
| PPT features with no code (barcode lookup, repair log with technician and parts, printable report) | Added to the Java app |

## Known limits

* Several PCs can use the app at once, but the screen does not refresh by itself: press **Reload Data**. (Reloading clears the undo history.)
* New assets added in the Assets tab are not placed on the 12-bench map.
* Status keys `1/2/3` in the 3D lab are a local preview only. The database is changed from the Java app.
