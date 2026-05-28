# rule-engine

`rule-engine` is a Spring Boot 4 / Java 25 service that hosts the APPRule decision logic in a DDD-style layout.

## Detailed guide

- Chinese architecture guide: [`RULE_ENGINE_DETAILED_GUIDE_ZH.md`](./RULE_ENGINE_DETAILED_GUIDE_ZH.md)

## ReplyMessage builder

The ReplyMessage pipeline is now represented in `domain/service/ReplyMessageComposer.java`:

- optional `TID=` prefix (`getNotDefaultTID()` equivalent)
- `UNA` header (`getUNA()` equivalent)
- CUSRES body (`CusRes.getCUSRES()` equivalent)
- optional new-character translation (`ServiceChars.replyWithNewChars(...)` equivalent)
- optional database sanitizing (`replace("'", ",")` like `AppDaoImpl.insertAppCusres(...)`)

## Quick test

```powershell
cd C:\wei_eclipse202309_workspace2\re-kafka\rule-engine
.\mvnw.cmd test
```

## Relevant classes

- `domain/service/ReplyMessageComposer.java`
- `domain/model/ReplyMessageMetadata.java`
- `domain/model/ReplyMessageBuildOptions.java`
- `domain/model/EdiCharacterMapping.java`
- `application/ReplyMessageUseCase.java`
