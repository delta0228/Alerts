# STOCKY (Alerts) — Architectural Execution Desk & Strategy Backtesting (Android)

> **"No excess, no confusion — just a system that holds up when decisions matter."**  
> 한국(KOSPI · KOSDAQ), 미국(US), 가상자산(CRYPTO)의 실시간 시세·캔들스틱·엘리엇 파동을 온디바이스에서 감시하고, **Vanilla(티커 단독) / 선택형 지표 기반 롱·숏 전략 추천**과 **1~20년 LONG/SHORT 백테스트**를 제공하는 프로 트레이더용 Android 네이티브 트레이딩 앱입니다.

### 📱 모바일에서 바로 설치하기 (Android APK)

[![Download Latest APK](https://img.shields.io/badge/Android_APK-STOCKY--latest.apk-00E5B8?style=for-the-badge&logo=android&logoColor=041210)](https://github.com/delta0228/Alerts/releases/latest/download/STOCKY-latest.apk)
[![GitHub Releases](https://img.shields.io/badge/GitHub-Releases-0E1313?style=for-the-badge&logo=github)](https://github.com/delta0228/Alerts/releases/latest)

1. 모바일 브라우저에서 위 **`Download Latest APK`** 버튼(또는 [Releases 페이지](https://github.com/delta0228/Alerts/releases/latest))을 누르면 `STOCKY-latest.apk`가 바로 다운로드됩니다.
2. 다운로드 완료 알림을 터치하고 **`출처를 알 수 없는 앱 설치 허용`** 후 설치하세요.
3. *(자동 배포)* `main` 브랜치에 커밋이 푸시될 때마다 GitHub Actions([android-release.yml](.github/workflows/android-release.yml))가 최신 APK를 자동 빌드해 Release를 갱신합니다.

---

## 주요 화면 UX (Screenshots)

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/01_stocky_home_desk.png" width="240" alt="STOCKY 홈 실행 데스크" /><br />
      <b>1. STOCKY 홈 실행 데스크</b><br />
      <sub>62:38 비대칭 KPI 헤어라인 그리드, 슬림 티커 테이프, 9종목 동시 표시, -10% 타이포그래피</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/02_stocky_drawing_hub.png" width="240" alt="하단 DESK Drawing 허브" /><br />
      <b>2. 하단 + DESK Drawing 허브</b><br />
      <sub>베지어 연결선·테두리 스트로크·지수 스파크라인 Drawing Animation 전개</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/03_stocky_chart_desk.png" width="240" alt="차트 중심 종목 실행 데스크" /><br />
      <b>3. 차트 중심 실행 데스크</b><br />
      <sub>65:35 비대칭 헤더, 3열 컨디션 스트립(BIAS·S1·REGIME), Order Teal/Crimson 차트</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/04_stocky_technical_desk.png" width="240" alt="TECHNICAL DESK 시트" /><br />
      <b>4. TECHNICAL DESK Drawing 시트</b><br />
      <sub>좌→우 드로잉 25분할 게이지, 3열 지표 테이블, 피벗 지지·저항선, 최근 5봉 거래량</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/05_stocky_long_short_sheet.png" width="240" alt="롱/숏 전략 추천 시트" /><br />
      <b>5. 롱/숏 전략 추천 시트</b><br />
      <sub>Vanilla(티커만) 기본 + 선택형 지표 토글, 인라인 진입/목표/손절 결과 및 원탭 백테스트</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/06_stocky_elliott_wave.png" width="240" alt="엘리엇 파동 및 피보나치 진단" /><br />
      <b>6. 엘리엇 파동 · 피보나치 도해</b><br />
      <sub>1-5 충격파 / ABC 조정파 자동 판별, 3대 절대 법칙 검증, 목표가·지지선·저항선</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/07_technicals_indicators_sr.png" width="240" alt="지표 테이블 및 지지선/저항선" /><br />
      <b>7. 지표 테이블 &amp; Classic Pivot</b><br />
      <sub>RSI·MACD·MA·Bollinger·Volume Ratio 판정 테이블 및 R3~S3 피벗 레벨</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/08_backtest_short.png" width="240" alt="롱/숏 전략 백테스트" /><br />
      <b>8. 1~20년 LONG/SHORT 백테스트</b><br />
      <sub>롱·숏 양방향 시뮬레이션, 추천 전략 원탭 부착, AND/OR 모듈형 조건 결합</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/09_alert_history.png" width="240" alt="발동 알림 내역 및 성과 추적" /><br />
      <b>9. 발동 알림 내역 &amp; 성과 추적</b><br />
      <sub>발동가 대비 현재가 변화율 추적, 상승/하락 요약 통계, 미확인·종목별 필터</sub>
    </td>
  </tr>
</table>

---

## 디자인 철학 & 토큰 (STOCKY × Orderflow)

Anthropic `frontend-design` 원칙과 **Orderflow** 아트 디렉션에 따라, AI스러운 장식(과도한 그라데이션·글로우·획일적 둥근 카드·장식 이모지)을 배제하고 **실제 트레이더의 의사결정 흐름과 차트 중심의 정보 밀도**에 집중했습니다.

| 토큰 | 값 | 용도 |
|---|---|---|
| Canvas (`ClayCanvas`) | `#080A0A` | 매트 피치블랙 메인 캔버스 |
| Structural Desk (`ClaySurface`) | `#0E1313` | 카본 틸 데스크 셀 서피스 |
| Chart Trench (`ClaySurfaceRecessed`) | `#0A0E0E` | 직교 그리드 캔들스틱 차트 웰 · 입력창 |
| Razor Hairline (`ClayBorder`) | `#1B2423` | `1dp` 직선적 구획 헤어라인 |
| Order Teal (`BrandPrimary`, `NeonGreen`) | `#00E5B8` | 상승 캔들 · 핵심 시그널 · 실행 버튼 |
| Precision Crimson (`NeonRed`) | `#FF4D5A` | 하락 캔들 · 숏 시그널 · 손절/경고 |
| Restrained Amber (`NeonAmber`) | `#EAB308` | 모멘텀 지표 · 코인 배지 · 주의 |
| Optical White / Cool Ash (`TextPrimary` / `TextSecondary`) | `#FFFFFF` / `#93A19F` | 고대비 가격 및 보조 데이터 |

- **비대칭 정보 배치**: 홈 `62:38` KPI 헤어라인 데스크(`LEAD FLOW` vs `MOMENTUM` / `ACTIVE RULES`), 상세 `65:35` 가격·고저 헤더 및 `BIAS | SUPPORT S1 | REGIME` 3열 인라인 컨디션 스트립
- **직선적 기하학 & -10% 타이포그래피**: `4~8dp` 건축 모서리, 전역 `fontScale * 0.90f`, 좁은 자간(`-1.1sp`) 고정폭 숫자(`tnum`) + 넓은 자간(`+1.1sp`) 대문자 마이크로 라벨
- **Drawing Animation 기반 기능 통합**: 하단 `시세 | + DESK | 알림` 통합 도크 및 종목 상세 4액션 도크(`알림 | 지표 | 롱/숏 전략 | 백테스트`) 클릭 시 `Canvas` + `PathMeasure` 베지어 연결선·스트로크 테두리·드로잉 게이지로 숨겨진 도구가 전개

---

## 핵심 기능

1. **한국·미국 주식 & 가상자산(코인) 통합 데스크**: KOSPI, KOSDAQ, US, CRYPTO(`BTC-USD`, `ETH-USD`, `SOL-USD`, `XRP-USD`, `DOGE-USD` 기본 탑재 및 한글·티커 실시간 검색) 시세·차트·알림 통합
2. **차트 중심 기술분석 & 엘리엇 파동**: 다중 타임프레임(1분~연봉·N일) 캔들스틱, 직교 그리드, MA/볼린저/거래량/RSI/MACD, 엘리엇 1-5/ABC 파동 3대 법칙 검증, 25분할 세그먼트 게이지, Classic Pivot 지지·저항선
3. **Vanilla + 선택형 지표 롱/숏 전략 추천**: 기본 티커 단독(`Vanilla`) 또는 선택 지표(`가격/이평`, `RSI/MACD`, `볼린저/거래량`, `엘리엇`) 토글 + `입력보기` 미리보기 + 인라인 진입/목표/손절·근거 카드 및 원탭 백테스트 실행
4. **1~20년 LONG/SHORT 모듈형 백테스트**: 과거 일/주/월봉 기반 롱·숏 양방향 시뮬레이션, AND/OR 조건 파이프라인, 수익률·승률·MDD·PF·자산 곡선 분석
5. **온디바이스 조건 알림 & 사후 성과 추적**: 개별 종목·시장 전체·코인 전체·관심종목 단위 실시간 조건 감시 및 알림 발동 이후 주가 변화율 추적

---

## 기술 스택 & 아키텍처

- **Language / UI**: Kotlin `2.2.10`, Jetpack Compose (Material 3, Custom Canvas Charts & PathMeasure Drawing Animations)
- **Build**: Android Gradle Plugin `9.1.1`, Gradle `9.3.1`, `compileSdk 36.1`, `minSdk 24`
- **Local Persistence**: Room (`StockDatabase`, `StockDao`, `AlertRuleDao`, `AlertHistoryDao`) + SharedPreferences (`ModularStrategyStore`)
- **Networking**: Retrofit 2, OkHttp 4, Moshi (`YahooFinanceApi`, `MarketDataRemoteSource`)
- **AI / Security**: Firebase AI, Firebase App Check (Debug / reCAPTCHA), 온디바이스 전략 폴백 엔진

```text
app/src/main/java/com/example/
├── MainActivity.kt                     # 앱 진입점, 다크 Edge-to-Edge, 하단 통합 DESK 도크
├── ai/
│   ├── AppCheckInit.kt                 # Firebase App Check 초기화
│   ├── ConditionModuleAgent.kt         # 자연어 → 모듈형 조건 스펙 생성 에이전트
│   └── LongShortStrategyAgent.kt       # 롱/숏 전략 추천 에이전트 (Vanilla + 옵션 지표 컨텍스트)
├── data/
│   ├── StockDataManager.kt             # 시세 동기화(주식·코인), 1~20년 캔들 캐싱, 감시 루프
│   ├── StockRepository.kt              # Room 저장소 래퍼
│   ├── ModularStrategyStore.kt         # 커스텀/AI 조건 모듈 로컬 저장소
│   ├── local/                          # Room DB, DAO, Entity
│   └── remote/                         # Yahoo Finance API & Failover 원격 소스 (주식·ETF·코인)
├── engine/
│   ├── TechnicalAnalysisEngine.kt      # SMA, EMA, RSI(14), Bollinger, MACD 계산
│   ├── ElliottWaveEngine.kt            # 엘리엇 파동 패턴 검증/분류
│   ├── RuleEvaluationEngine.kt         # 실시간 알림 조건 평가기 (주식·코인 범위 지원)
│   ├── BacktestEngine.kt               # LONG/SHORT 과거 시뮬레이션 및 성과 지표 계산
│   └── BacktestModuleContract.kt       # 고정 입력 계약 및 AND/OR 복합 파이프라인
├── factcheck/                          # 신뢰 출처 기반 4단계 팩트체크·근거 수집 파이프라인
│   ├── FactCheckModels.kt              # 주장·근거 모델 및 엄격한 JSON 출력 스키마(Moshi)
│   ├── SourceWhitelistRegistry.kt      # sources.json 기반 Tier 1/Tier 2 화이트리스트·제외 정책
│   ├── ClaimExtractor.kt               # 1단계: 원자 단위 주장 추출(온디바이스 + 선택형 Gemini 폴백)
│   ├── EvidenceRetriever.kt            # 2단계: Tier 1→Tier 2 근거 수집·수치/시점/주체 매칭
│   ├── ClaimVerificationEngine.kt      # 3단계: 3단계 판정(VERIFIED/DISCREPANCY/UNVERIFIED) + 4대 가드레일
│   ├── FilteredAlertFormatter.kt       # 4단계: VERIFIED 전용 메인 알림·DISCREPANCY 접기·제외 로그 저장
│   └── FactCheckPipeline.kt            # 파이프라인 오케스트레이터 및 환경변수 설정 로더
├── model/                              # Stock(MarketType.CRYPTO 포함), Candle, AlertRule, AlertHistory, ElliottWave
├── notification/                       # 로컬 푸시 알림 헬퍼 (기존 주식 알림 + 팩트체크 전용 채널 분리)
└── ui/
    ├── StockAlertViewModel.kt          # 단방향 상태 관리 (StateFlow)
    ├── theme/                          # Color, Type, Theme (STOCKY x Orderflow Execution Desk)
    ├── components/                     # MinimalDrawingDock, GrowwTechnicalsComponents, StockListItem, CandlestickChart
    └── screens/                        # MarketWatch, StockDetail, Backtest, ConditionScanner, RuleBuilder, RulesList, AlertHistory
```

---

## 로컬 빌드 & 실행 방법

### 요구 사항
- **JDK 21** (`JAVA_HOME` 설정)
- **Android SDK 36.1** (`platforms/android-36.1`, `build-tools/36.1.0`, `platform-tools`)

### 1. 환경 설정
1. 루트에 `local.properties`를 생성해 Android SDK 경로를 지정합니다.
   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```
2. 디버그 서명용 `debug.keystore`가 없다면 생성합니다.
   ```bash
   keytool -genkeypair -v -keystore debug.keystore \
     -storepass android -alias androiddebugkey -keypass android \
     -keyalg RSA -keysize 2048 -validity 10000 \
     -dname "CN=Android Debug,O=Android,C=US"
   ```
3. *(선택)* Firebase AI를 사용하려면 `app/google-services.json`과 `.env`(`.env.example` 참고)를 구성합니다. 미구성 환경에서도 모든 시세·차트·알림·백테스트 및 온디바이스 롱/숏 전략 추천이 정상 동작합니다.

### 2. 빌드 & 설치
```bash
# macOS / Linux
./gradlew :app:assembleDebug

# Windows (gradlew.bat 미포함 시 Gradle Wrapper JAR 직접 실행)
java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain :app:assembleDebug

# 연결된 기기 또는 에뮬레이터에 설치 및 실행
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.aistudio.stockalert.kdqx/com.example.MainActivity
```

---

## 신뢰 출처 기반 팩트체크·근거 수집 파이프라인

기존 주식 조건 알림(`stock_alerts_channel`, `BackgroundAlertWorker`, `NotificationHelper.sendStockAlertNotification`) 흐름을 변경하지 않고, 별도 모듈(`com.example.factcheck`)과 전용 알림 채널(`fact_check_alerts_channel`)로 **4단계 검증 파이프라인**을 제공하며, 앱 하단 우측 **`✦` 제미나이 허브 → `신뢰 출처 팩트체크 · 근거 검증`**([FactCheckScreen.kt](app/src/main/java/com/example/ui/screens/FactCheckScreen.kt))에서 바로 실행·확인할 수 있습니다.

### 1. 출처 화이트리스트 설정 (`app/src/main/resources/factcheck/sources.json`)
- **Tier 1 (공식 1차 기관)**: 연준(`federalreserve.gov`), 뉴욕 연은(`newyorkfed.org`), 미 재무부(`home.treasury.gov`), 백악관/국무부(`whitehouse.gov`, `state.gov`), SEC EDGAR(`sec.gov`), Cboe(`cboe.com`, `cdn.cboe.com`), 일본은행(`boj.or.jp`), FRED(`fred.stlouisfed.org`), CFTC(`cftc.gov`), 의회/통계청(`congress.gov`, `bls.gov`, `bea.gov`) 등
- **Tier 2 (주요 1차 통신사)**: Reuters(`reuters.com`), AP News(`apnews.com`), Bloomberg(`bloomberg.com`) 등 (**2개 이상 독립 매체 교차 확인 시에만 `VERIFIED` 인정**)
- **제외/주의 (단독 근거 불가)**: 개인 블로그·뉴스레터(`substack.com`, `medium.com`, `tistory.com` 등), 유튜브 해설(`youtube.com`), 익명 커뮤니티(`reddit.com`, `dcinside.com` 등), 당사자 공식 확인 없는 상대국 관영매체(`news.cn`, `xinhuanet.com`, `globaltimes.cn`, `tass.com` 등)

### 2. 4단계 처리 및 필수 가드레일 (`v1.0.8-alpha`)
1. **Claim Extraction (`ClaimExtractor`)**: 뉴스·자막·리포트에서 원자 단위 주장(복합 문장 절 단위 분리 포함)과 `entity`, `metric_or_value`, `date_or_period`, `claim_type`(`fact | policy | market_data | forecast`) 추출
2. **Evidence Retrieval & Matching (`WhitelistedEvidenceRetriever`, `LiveOfficialEvidenceProvider`)**: `데모 샘플 DB(DEMO)`와 `실시간 공식 전용(LIVE)` 모드를 완전 분리하며, 실시간 모드에서는 Fed/NY Fed/BOJ/Treasury/White House/State RSS, Cboe VIX CSV, FRED(`VIXCLS`/`DFEDTARU`/`DFEDTARL`/`CPIAUCSL`/`DGS10`), SEC EDGAR Atom(`13F-HR`/`8-K`), Tier 2 통신사(Reuters/AP/Bloomberg) 피드를 화이트리스트 검증 후 매칭
3. **Status Classification (`ClaimVerificationEngine`)**:
   - `VERIFIED`: Tier 1 또는 복수 Tier 2(2개 이상) 원문 일치 (`[LIVE 공식]` / `[DEMO 샘플]` 배지 구분)
   - `DISCREPANCY`: 화이트리스트 출처는 있으나 수치·시점·종가/장중 기준·포지션 범위 등 차이 존재
   - `UNVERIFIED_OR_OPINION`: 공식 확인 없음, 관영매체 단독 보도, 입법 전 원칙·결의안의 확정 법률 과잉 해석, 시장 전망·주관적 해석
   - **4대 가드레일**: 법률/정책 원칙 구분, 당사자 공식 확인 vs 관영매체 구분, 시장 데이터 기준(종가/장중/선물·타임존) 명시, 일부 포지션 청산으로 전체 전략 단정 금지
4. **Filtered Alert Output & 종목 뉴스 연동 (`FilteredAlertFormatter`, `UnverifiedAuditLogger`, `StockNewsSummaryCard`)**:
   - **메인 알림**: `VERIFIED` 항목만 핵심 요약 + 원문 URL + 기준일(+ 시장 데이터 기준/타임존) 포함
   - **참고/접기 영역**: `DISCREPANCY` 항목과 원문 대비 차이점 1줄 병기
   - **제외 로그**: `UNVERIFIED_OR_OPINION` 항목은 메인 알림에서 제외하고 `FACT_CHECK_LOG_DIR`에 별도 JSON 아티팩트로 저장(최근 50건 자동 로테이션 + 앱 내 JSON 복사/공유 지원)
   - **종목 상세 뉴스 카드 연동**: 뉴스 헤드라인별 `TIER 1`/`TIER 2`/`관영매체`/`주의·비공식` 배지 표시 및 원탭 `팩트체크` 실행 버튼 제공

### 3. 단위 테스트 및 검증 실행 방법
```bash
# macOS / Linux — 팩트체크 파이프라인 단위 테스트 실행
./gradlew :app:testDebugUnitTest --tests "com.example.FactCheckPipelineTest"

# Windows (PowerShell / CMD) — 팩트체크 파이프라인 단위 테스트 실행
java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain :app:testDebugUnitTest --tests "com.example.FactCheckPipelineTest" --no-daemon

# 전체 단위 테스트 실행
java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain :app:testDebugUnitTest --no-daemon
```
환경변수 설정 항목은 [.env.example](.env.example)을 참고하세요(`FACT_CHECK_ENABLED`, `FACT_CHECK_SOURCES_PATH`, `FACT_CHECK_LIVE_FETCH`, `FACT_CHECK_LOG_DIR`, `GEMINI_API_KEY`).

---

## 💻 PC 웹 대시보드 실행 방법 (Glacial Nordic)

별도 패키지 설치 없이 Python 3 표준 라이브러리만으로 Windows · macOS · Linux 브라우저에서 바로 사용할 수 있습니다. Android 앱과 동일한 `sources.json` 화이트리스트와 **Glacial Nordic(무적색 현무암 · 빙하 아이스 블루)** 디자인을 공유합니다.

```bash
# Windows — 탐색기에서 더블클릭 또는 터미널 실행
start_pc.bat

# macOS / Linux / PowerShell 직접 실행 (기본 http://127.0.0.1:8765)
python pc/server.py

# PC 백엔드 단위 테스트 실행
python -m unittest pc/test_server.py -v
```

### PC 대시보드 포함 기능
1. **시세 · 캔들 차트 & 뉴스 (`△ 시세 · 차트`)**: 한국(KOSPI) · 미국(US) · 크립토 실시간 Yahoo Finance 시세, 한글/티커 검색, 캔들스틱·SMA5/20·거래량·RSI(14) 차트, `sources.json` 출처 등급 배지가 붙은 종목 뉴스 및 원탭 팩트체크 전환.
2. **스마트머니 실시간 (`◇ 스마트머니 COT · 13F`)**: CFTC 나스닥 100 선물(`NQ=F`) 롱/숏 포지션 + 12주 추이 차트, **SEC EDGAR `13F-HR` 실시간 자동 갱신**(그렉 아벨 CEO 버크셔 해서웨이 · ARK · Scion · Pershing Square · Bridgewater · Duquesne 분기별 `신규/확대/축소/유지` 자동 비교).
3. **4단계 팩트체크 (`✦ 팩트체크`)**: `데모 샘플 DB` / `실시간 공식 전용` 모드 분리, 복합 문장 절 단위 분리, 4대 가드레일, `VERIFIED` 전용 PC 데스크톱 알림, 제외 로그(`pc/logs/`) 50건 자동 정리, Section 5 JSON 복사·저장.
