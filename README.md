# BioR Lab

Веб-приложение для решения задач биоинформатики с помощью R-кода на сервере. Тема: «Разработка программных приложений, интегрирующих R-коды, для решения задач биоинформатики».

Пользователь регистрируется, выбирает лабораторную работу (ЛР 2–6 из методички «Введение в биоинформатику»), задаёт параметры или вариант из методички и получает результат с визуализацией. Все запуски, эксперименты и загруженные файлы хранятся в личном кабинете.

## Архитектура

### Компоненты

```mermaid
flowchart TB
    user(["Пользователь в браузере"])
    fe["<b>frontend</b><br/>nginx + TypeScript"]
    gw["<b>api-gateway</b><br/>Spring Cloud Gateway · JWT → X-User-Id"]

    subgraph services ["Spring Boot сервисы"]
        direction LR
        us["<b>user-service</b><br/>регистрация, вход, профиль"]
        fs["<b>file-service</b><br/>датасеты, индекс FASTA"]
        js["<b>job-service</b><br/>каталог задач, запуски,<br/>эксперименты, SSE"]
    end

    subgraph storage ["Хранилища"]
        direction LR
        pgu[("PostgreSQL<br/>users")]
        pgf[("PostgreSQL<br/>files")]
        s3[("RustFS S3<br/>файлы датасетов")]
        pgj[("PostgreSQL<br/>jobs")]
    end

    subgraph execution ["Выполнение R"]
        direction LR
        mq[("RabbitMQ<br/>bioinfo.jobs")]
        ex["<b>r-executor × N</b><br/>Java + Rscript, кэш датасетов"]
        rs[["r-scripts<br/>manifest.json + algorithm.R"]]
    end

    user --> fe
    fe -->|"/api/*"| gw
    gw --> us & fs & js
    js -.->|"SSE: статусы"| gw
    js -->|"/internal/datasets"| fs
    us --> pgu
    fs --> pgf & s3
    js --> pgj
    js -->|"job.requested"| mq
    mq -->|"job.status"| js
    mq <-->|"запрос / статус"| ex
    ex -->|"Rscript"| rs
    ex -->|"скачивание"| s3

    classDef infra fill:#eef4f3,stroke:#155e63,color:#10292b
    classDef svc fill:#ffffff,stroke:#155e63,stroke-width:1.5px,color:#10292b
    classDef r fill:#fff6e5,stroke:#c7841b,color:#5a3a06
    class pgu,pgf,pgj,s3,mq infra
    class fe,gw,us,fs,js svc
    class ex,rs r
```

### Жизненный цикл запуска

```mermaid
sequenceDiagram
    autonumber
    participant B as Браузер
    participant G as api-gateway
    participant J as job-service
    participant F as file-service
    participant Q as RabbitMQ
    participant E as r-executor
    participant S as S3

    B->>G: POST /api/jobs {taskId, params}
    G->>J: запрос + X-User-Id
    J->>F: GET /internal/datasets/{id}
    F-->>J: DatasetRef (objectKey, sha256)
    J->>J: валидация по manifest.json, запись QUEUED
    J-->>B: 202 Accepted {jobId}
    J-)Q: JobRequest (после коммита транзакции)
    Q-)E: JobRequest
    E-)Q: RUNNING
    E->>S: скачать датасет, если его нет в кэше
    E->>E: Rscript entrypoint.R lab-dir params.json out-dir
    E-)Q: SUCCEEDED + result.json или FAILED + текст ошибки
    Q-)J: JobStatusEvent
    J-)B: SSE event job
    B->>G: GET /api/jobs/{jobId}
    G->>J: запрос результата
    J-->>B: params + result, визуализация
```

| Модуль | Назначение |
|---|---|
| `api-gateway` | Spring Cloud Gateway: маршрутизация, проверка JWT, передача `X-User-Id` в сервисы |
| `user-service` | Регистрация, вход, профиль, смена пароля |
| `file-service` | Наборы данных: загрузка в S3, системные датасеты, индекс FASTA для поиска ID |
| `job-service` | Каталог задач из `manifest.json`, валидация параметров, запуски, эксперименты, SSE-уведомления |
| `r-executor` | Забирает задачи из очереди, скачивает датасеты (с кэшем), запускает `Rscript` с таймаутом |
| `contracts` | Общие сообщения RabbitMQ |
| `r-scripts` | R-код лабораторных и их манифесты |
| `frontend` | HTML/CSS/TypeScript (Vite), без фреймворков |

Стек: Java 21, Spring Boot 4.2, Spring Cloud 2026.0, PostgreSQL 17, RabbitMQ 4, RustFS (S3), R 4.4 + Biostrings, TypeScript 7 + Vite 8.

## Лабораторные работы

| ЛР | Задача | Что показывает интерфейс |
|---|---|---|
| 2 | `pollutantmean` и `complete` по данным specdata | Среднее, график по источникам, таблица `id / nobs` |
| 3 | Сборка генома графом де Брюйна | Геном, тип (циклический/линейный), граф с порядком обхода эйлерова пути |
| 4 | Нидлман–Вунш | Выравнивание, матрица F с путём обратного прохода, матрица замен |
| 5 | Смит–Уотерман | Выравнивание, длина, покрытие, % совпадений и пропусков, координаты, матрица F |
| 6 | Векторизация (Θ-факторы и энтропии) | Таблица признаков (частичные суммы / локальные частоты), графики, CSV |

Для ЛР 3–6 доступен режим «Эксперимент»: перебор значений параметров (`k`, штрафов, длины блока) с графиками сравнения.

## Контракт R-скриптов

```
r-scripts/
  common/entrypoint.R
  lab2-pollution/        manifest.json  algorithm.R
  lab3-debruijn/         manifest.json  algorithm.R
  lab4-needleman-wunsch/ manifest.json  algorithm.R
  lab5-smith-waterman/   manifest.json  algorithm.R
  lab6-vectorization/    manifest.json  algorithm.R
```

`algorithm.R` определяет функцию `run(params)` и возвращает `list`. Executor вызывает:

```bash
Rscript r-scripts/common/entrypoint.R <lab-dir> params.json <out-dir>
```

`entrypoint.R` пишет `result.json` или `error.txt` (код выхода 2). Пути к датасетам подставляются в `params.json` executor'ом. Новая задача добавляется новой папкой с `manifest.json` и `algorithm.R`, без изменений Java-кода.

Проверка скрипта без сервисов:

```bash
echo '{"seq1":"GAATTC","seq2":"GATTA","match":1,"mismatch":-1,"gap":-2}' > /tmp/p.json
mkdir -p /tmp/out
Rscript r-scripts/common/entrypoint.R r-scripts/lab4-needleman-wunsch /tmp/p.json /tmp/out
cat /tmp/out/result.json
```

## Запуск

1. Положите файлы данных в `datasets/` (см. [datasets/README.md](datasets/README.md)).
2. Запустите:

```bash
docker compose up -d --build
```

3. Откройте http://localhost:8080 и зарегистрируйтесь.

Первая сборка `r-executor` занимает 5–10 минут: Biostrings компилируется из исходников.

| Переменная | По умолчанию | Назначение |
|---|---|---|
| `APP_PORT` | `8080` | Порт веб-интерфейса |
| `JWT_SECRET` | dev-значение | Секрет подписи JWT, не короче 32 байт |
| `POSTGRES_PASSWORD` | `bioinfo` | Пароль PostgreSQL |
| `RABBITMQ_PASSWORD` | `bioinfo` | Пароль RabbitMQ |
| `S3_SECRET_KEY` | `bioinfo-secret` | Секрет S3-хранилища |
| `EXECUTOR_CONCURRENCY` | `2` | Параллельных R-процессов на один executor |

Масштабирование executor'ов: `docker compose up -d --scale r-executor=3`.

Консоли: RabbitMQ — http://localhost:15672, RustFS — http://localhost:9001.

## Разработка

```bash
docker compose up -d postgres rabbitmq object-storage
mvn clean install -DskipTests
java -jar user-service/target/app.jar
java -jar file-service/target/app.jar --app.seed-dir=datasets
java -jar job-service/target/app.jar
java -jar api-gateway/target/app.jar
java -jar r-executor/target/app.jar
cd frontend && npm install && npm run dev
```

Для локального `r-executor` нужен установленный R с пакетами `jsonlite` и `Biostrings`. Порты PostgreSQL, RabbitMQ и S3 в `docker-compose.yml` наружу не открыты: для локальной разработки добавьте `ports` в `docker-compose.override.yml`.

## API

| Метод | Путь | Описание |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | Регистрация и вход, возвращают JWT |
| GET/PUT | `/api/users/me` | Профиль |
| PUT | `/api/users/me/password` | Смена пароля |
| GET | `/api/tasks`, `/api/tasks/{id}` | Каталог задач и манифест |
| POST | `/api/jobs` | Запуск `{taskId, params}` |
| GET | `/api/jobs`, `/api/jobs/{id}` | История и результат |
| GET | `/api/jobs/stream` | SSE со статусами запусков |
| POST | `/api/experiments` | Эксперимент `{taskId, params, sweep: {param: [values]}}` |
| GET | `/api/experiments`, `/api/experiments/{id}` | Эксперименты |
| GET | `/api/stats` | Статистика для личного кабинета |
| GET/POST | `/api/datasets` | Список и загрузка наборов данных |
| GET | `/api/datasets/{id}/sequences?q=` | Поиск ID в FASTA |
| GET | `/api/datasets/{id}/download` | Скачивание |

## Замечания по реализации алгоритмов

- **ЛР 3.** Эйлеров путь ищется алгоритмом Хирхольцера на базовом R, без пакетов `graph`/`eulerian`/`Rgraphviz`: меньше зависимостей в образе, а граф рисуется на фронтенде. Рёбрами графа служат уникальные k-меры. Для циклического генома последние k−1 символов собранной строки отбрасываются.
- **ЛР 4.** При обратном проходе при равных значениях приоритет у диагонали, затем верх, затем лево. Результаты совпадают с примером GAATTC/GATTA из методички.
- **ЛР 5.** В файле данных первые две нуклеотидные последовательности; более короткая считается запросом. Пример из методички даёт координаты 1–9 / 10–17, совпадения 88.89%, пропуски 11.11%.
- **ЛР 6.** Θ считается как среднее модуля разности вероятностей по полным блокам длины `l`. Энтропия берётся по Шеннону со знаком минус, `h = −Σ p·log2 p`: в формуле (6.10) методички минус пропущен.
