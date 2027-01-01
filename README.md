# Nationing

JDK 25 환경에서 `./gradlew clean build`를 실행하고 `build/libs/Nationing-0.1.0-SNAPSHOT.jar`를 Paper 26.3의 plugins 폴더에 넣은 후 서버를 재시작합니다. 첫 실행에는 Kotlin 표준 라이브러리 다운로드가 필요합니다.

## 국가 설립

명령은 `/nt` 또는 `/nation` 뒤에 입력합니다. 국가는 하나만 가입할 수 있습니다.

- `create 국가명`으로 설립하면 assembly:founder 직위에 모든 권한이 부여됩니다. `list`로 국가 목록, `info`로 본인 권한과 국고를 확인합니다.
- `invite 이름`으로 초대한 온라인 플레이어가 `join 국가명`을 실행하면 시민이 됩니다.
- `draft 재무부:장관 TAX,APPROVE_BUDGET`으로 직위 권한을 제안하고 `pending`으로 검토 후 `ratify`로 비준합니다. 한 번에 하나의 직위를 개정하며 국가별 초안 하나만 유지합니다.
- `appoint 이름 재무부:장관`으로 임명하고 `dismiss 이름`으로 해임합니다. `law`로 권한표, `audit`으로 최근 8개 기록을 봅니다.
- 권한 목록은 APPOINT, DISMISS, PROPOSE_AMENDMENT, RATIFY, APPROVE_BUDGET, CITIZENSHIP, TERRITORY, TAX입니다.

## 영토와 금고

- `claim 행정구역명`으로 현재 청크를 점유해 외국인의 설치·파괴를 제한합니다. `map`으로 소유국 확인, `release`로 해제합니다.
- `tax 3`은 납부액을 금괴 3개로 설정합니다. 시민이 `pay`를 실행할 때마다 국고로 납부합니다. 자동 징수는 없습니다.
- `budget 행정구역명 2`로 국고에서 지방 금고로 배정하고 `districts`로 확인합니다. 금고는 내부 회계 잔액이며 출금 기능은 없습니다.

국가·원장 관련 변경 이력은 config.yml에 저장합니다. INAZINA는 기업·금융시장 연동을 위해 UUID 매핑 인터페이스만 정의했습니다. 외부 거래와 동기화는 연결하지 않았습니다.
