# rule-engine 詳細導覽（Kafka / APPRule / CUSRES 視角）

> 這份文件的目標是讓你在不必先逐檔閱讀程式碼的前提下，快速理解 `rule-engine` 的用途、執行路徑、資料流、重要設定與除錯方式。  
> 內容以「目前實作」為準，特別對齊你正在使用的 `screening -> rule-engine -> AppCUSRES` 主流程。

---

## 目錄

1. [先講結論：`rule-engine` 在做什麼？](#先講結論rule-engine-在做什麼)
2. [模組地圖與主要責任](#模組地圖與主要責任)
3. [兩條入口路線：HTTP 規則 API vs Kafka 主線](#兩條入口路線http-規則-api-vs-kafka-主線)
4. [Kafka 主線完整流程（從 topic 到 AppCUSRES）](#kafka-主線完整流程從-topic-到-appcusres)
5. [ReplyMessage 組成規則（Oneway 對齊）](#replymessage-組成規則oneway-對齊)
6. [時間與欄位映射重點（DTM/LOC/RFF）](#時間與欄位映射重點dtmlocrff)
7. [Kafka 測試網頁與模擬 API](#kafka-測試網頁與模擬-api)
8. [設定檔重點](#設定檔重點)
9. [Log 與觀測性](#log-與觀測性)
10. [測試覆蓋現況](#測試覆蓋現況)
11. [常見問題與排查順序](#常見問題與排查順序)
12. [建議閱讀順序](#建議閱讀順序)

---

## 先講結論：`rule-engine` 在做什麼？

`rule-engine` 是接收 `screening` 完成事件後，做以下三件事的服務：

1. 依入境/出境規則做 ERC 決策（APPRule 遷移）
2. 產生 CUSRES `ReplyMessage`
3. 寫入 `AppCUSRES`（`CusresId`, `PaxlstId`, `ReplyMessage`, `CreateDate`）

一句話：

> `rule-engine` 是 **APPRule + CUSRES 組包 + AppCUSRES 落地** 的收斂點。

---

## 模組地圖與主要責任

`src/main/java/com/mitac/rule_engine` 主要可分成四層：

- `interfaces`
  - HTTP controllers（入境/出境規則 API）
  - Kafka listener（消費 `apnr.screening.complete.iapi`）
  - Kafka 測試 API（模擬發送者送 JSON）
- `application`
  - UseCase（協調決策、組包、寫庫）
- `domain`
  - 純規則與模型（`InServiceDecisionDomainService`, `OutServiceDecisionDomainService`, `ReplyMessageComposer`）
- `infrastructure`
  - Kafka consumer config
  - JDBC repository（`AppCusresJdbcRepository`）

---

## 兩條入口路線：HTTP 規則 API vs Kafka 主線

### A. HTTP 規則 API（只做決策，不寫 AppCUSRES）

- 入境：`POST /api/v1/apprules/in-service/decision`
  - class: `interfaces/InServiceDecisionController.java`
- 出境：`POST /api/v1/apprules/out-service/decision`
  - class: `interfaces/OutServiceDecisionController.java`

用途：
- 快速驗證 APPRule 規則（ERC / msgCode / exception）
- 適合手動測規則，不走 Kafka 事件主線

### B. Kafka 主線（真正業務路徑）

- topic：`apnr.screening.complete.iapi`
- listener：`interfaces/kafka/ScreeningCompletedKafkaListener.java`
- use case：`application/ScreeningCompletedUseCase.java`
- DB 寫入：`infrastructure/persistence/AppCusresJdbcRepository.java`

用途：
- 正式接 `screening` 完成事件
- 產生並落地 `ReplyMessage` 到 `AppCUSRES`

---

## Kafka 主線完整流程（從 topic 到 AppCUSRES）

### Step 1: 收到 Kafka 訊息

`ScreeningCompletedKafkaListener.onScreeningCompleted(...)`

- 以 raw JSON (`String`) 方式消費
- 反序列化為 `ScreeningCompletedEventDto`
- 呼叫 `ScreeningCompletedUseCase.handle(event)`

### Step 2: 決策分流

`ScreeningCompletedUseCase.evaluate(...)`

- `immigrationType = "1"` -> 入境規則（`InServiceDecisionDomainService`）
- `immigrationType = "5"` -> 出境規則（`OutServiceDecisionDomainService`）
- `immigrationType = "3"` -> 過境（走 outbound 規則 + transit=true）

### Step 3: 組 CUSRES ReplyMessage

`ScreeningCompletedUseCase.buildReplyMessage(...)` -> `ReplyMessageComposer.compose(...)`

- 組 `ReplyEnvelope`、`FlightLeg`、`PassengerIdentifiers`、`ScreeningEventSnapshot`
- 產生 Oneway 對齊字串
- `sanitizeForDatabase=true`：單引號 `'` 轉逗號 `,`

### Step 4: 產生 AppCUSRES payload

`ScreeningCompletedUseCase.buildAppCusresPreview(...)`

- `cusresId = UUID without dashes`
- `paxlstId = txn`
- `replyMessage = compose(...) 結果`
- `createDate = yyyyMMddHHmmss`

### Step 5: 寫入資料庫

`AppCusresJdbcRepository.insert(...)`

SQL：

```sql
insert into AppCUSRES (CusresId, PaxlstId, ReplyMessage, CreateDate)
values (?, ?, ?, ?)
```

---

## ReplyMessage 組成規則（Oneway 對齊）

核心 class：`domain/service/ReplyMessageComposer.java`

輸出主體順序：

```text
TID + UNA + UNB + UNG + UNH + BGM
+ RFF(TN) + RFF(AF)
+ DTM(189) + DTM(232)
+ LOC(125) + LOC(87)
+ ERP + RFF(AVF) + RFF(ABO)
+ ERC + FTX + UNT + UNE + UNZ
```

重要行為：

- `TID` 目前在 Kafka 主線預設不加
- `UNA` 預設 `UNA:+.? '`
- 若欄位空白，對應段落會被略過（`addIfPresent`）
- DB 寫入前會做 `result.replace("'", ",")`

---

## 時間與欄位映射重點（DTM/LOC/RFF）

### 1) `DTM+189` / `DTM+232`

來源：`ScreeningCompletedEventDto.departTime/arriveTime`

在 `ScreeningCompletedUseCase` 內會做轉換：

- 若時間是 `yyyyMMddHHmm`（12 碼） -> 轉成 `yyMMddHHmm`（10 碼）
- 若本來就是 10 碼 -> 原樣使用

也就是：

- `202605260802` -> `2605260802`
- `202605261135` -> `2605261135`

### 2) `LOC+125` / `LOC+87`

- `LOC+125` <- `departAirport`
- `LOC+87`  <- `arriveAirport`

### 3) `RFF+ABO`

- 直接使用 `ScreeningCompletedEventDto.abo`

### 4) `UNE` / `UNZ`

優先使用：

- `paxlstGroupRef` -> `UNE`
- `paxlstInterchangeRef` -> `UNZ`

若為空，fallback 使用 `txn`。

---

## Kafka 測試網頁與模擬 API

為了方便驗證 `ReplyMessage` 與 SQL，本模組已提供測試工具。

### 1) 測試網頁

- 路徑：`/kafka-test.html`
- 檔案：`src/main/resources/static/kafka-test.html`

可做：

- 貼上 `ScreeningCompletedEventDto` JSON
- 模擬送到 `apnr.screening.complete.iapi`
- 直接顯示：
  - `ReplyMessage`
  - `insert AppCUSRES` SQL（參數版）
  - 展開後 SQL preview（含值）
  - 完整 API 回應

### 2) 測試 API

- `POST /api/kafka-test/screening-completed/simulate`
- class: `interfaces/kafka/KafkaTestController.java`

注意：

- 這是「模擬 sender」的入口
- 走同一套 use case 與組包邏輯
- **預覽 SQL，不真正寫 DB**

---

## 設定檔重點

檔案：`src/main/resources/application.properties`

### Kafka

- `spring.kafka.bootstrap-servers`
- `spring.kafka.consumer.group-id`
- `spring.kafka.consumer.auto-offset-reset`
- `spring.kafka.listener.concurrency`
- `kafka.topic.screening-completed-event=apnr.screening.complete.iapi`

### DataSource

- `spring.datasource.url`
- `spring.datasource.username`
- `spring.datasource.password`
- `spring.datasource.driver-class-name`

### Feature flag

- `rule.engine.enable2z=true`

---

## Log 與觀測性

檔案：`src/main/resources/logback-spring.xml`

已配置：

- console appender
- file appender（`logs/rule-engine.log`）
- rolling policy（按日 + 檔案大小）
- package level log 等級

主要觀測點：

- Kafka 收訊與處理完成：`ScreeningCompletedKafkaListener`
- 決策與 reply 生成摘要：`ScreeningCompletedUseCase`
- SQL 寫入結果：`AppCusresJdbcRepository`
- Kafka 測試頁 API：`KafkaTestController`
- 規則 API request/response：`InServiceDecisionController`, `OutServiceDecisionController`

---

## 測試覆蓋現況

`src/test/java/com/mitac/rule_engine` 目前有：

- `domain/service/InServiceDecisionDomainServiceTest.java`
- `domain/service/OutServiceDecisionDomainServiceTest.java`
- `domain/service/ReplyMessageComposerTest.java`
- `application/ScreeningCompletedUseCaseTest.java`
- `interfaces/kafka/KafkaTestControllerTest.java`
- `RuleEngineApplicationTests.java`

快速執行：

```powershell
cd C:\wei_eclipse202309_workspace2\re-kafka\rule-engine
.\mvnw.cmd test
```

---

## 常見問題與排查順序

### Q1: 為什麼 `DTM+189/232` 不是我要的格式？

先看輸入時間：

- 若輸入 12 碼（`yyyyMMddHHmm`），會轉 10 碼（`yyMMddHHmm`）
- 若輸入非 12 碼，會原樣保留

檢查點：`ScreeningCompletedUseCase.toDtm201Value(...)`

### Q2: 為什麼 `UNE/UNZ` 不是原 PAXLST 值？

若 `paxlstGroupRef/paxlstInterchangeRef` 沒帶入，會 fallback 使用 `txn`。

### Q3: 為什麼 DB 沒有新增 AppCUSRES？

檢查順序：

1. Kafka listener 有無收到訊息
2. `ScreeningCompletedUseCase.handle(...)` 是否成功
3. datasource 是否可連線
4. `AppCusresJdbcRepository` 是否有 SQL 錯誤 log

### Q4: Kafka 測試頁顯示 SQL，但 DB 沒資料？

這是預期行為：`/api/kafka-test/screening-completed/simulate` 只做 preview，不做實際 insert。

---

## 建議閱讀順序

1. `README.md`
2. `application.properties`
3. `RULE_ENGINE_DETAILED_GUIDE_ZH.md`（本文件）
4. Kafka 主線
   - `interfaces/kafka/ScreeningCompletedKafkaListener.java`
   - `application/ScreeningCompletedUseCase.java`
   - `domain/service/ReplyMessageComposer.java`
   - `infrastructure/persistence/AppCusresJdbcRepository.java`
5. 規則 API
   - `interfaces/InServiceDecisionController.java`
   - `interfaces/OutServiceDecisionController.java`
6. 測試工具
   - `static/kafka-test.html`
   - `interfaces/kafka/KafkaTestController.java`
7. 測試案例
   - `src/test/java/com/mitac/rule_engine/...`

---

## 最後總結

`rule-engine` 可以用三句話理解：

1. 它是 `screening` 完成事件的下游規則與回覆引擎。
2. 它把 APPRule 決策結果轉成 Oneway 對齊的 `ReplyMessage`。
3. 它把結果落地到 `AppCUSRES`，並提供 Kafka 測試頁快速驗證 SQL 與 ReplyMessage。
