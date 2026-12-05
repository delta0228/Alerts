# Alerts — Smart Market Monitoring & Backtesting (Android)

> **"내가 정한 조건을, 내가 원하는 순간에."**  
> 한국(KOSPI · KOSDAQ)과 미국(US) 주식의 실시간 시세·기술적 지표·엘리엇 파동을 온디바이스에서 감시하고, 1~20년 과거 데이터로 전략을 백테스트하며, 알림 발동 이후 주가 변화까지 추적하는 Android 네이티브 앱입니다.

---

## 주요 화면 (Screenshots)

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/01_market_watch.png" width="240" alt="시세 홈 화면" /><br />
      <b>1. 시세 홈 &amp; 감시 현황</b><br />
      <sub>주요 지수(KOSPI·KOSDAQ·NASDAQ·S&amp;P 500), 종목별 활성 조건 수 배지, 최근 알림 시각</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/02_stock_detail.png" width="240" alt="종목 상세 차트" /><br />
      <b>2. 종목 상세 &amp; 기술적 차트</b><br />
      <sub>다중 타임프레임 캔들스틱, 거래량·RSI·MACD, MA/볼린저밴드, 엘리엇 파동 진단</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/03_backtest.png" width="240" alt="전략 백테스트" /><br />
      <b>3. 모듈형 백테스트 &amp; AI 조건 생성</b><br />
      <sub>1~20년 기간 선택, AND/OR 조건 모듈 결합, 자연어 AI 전략 생성, 자산 곡선 분석</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/04_rule_builder.png" width="240" alt="알림 조건 생성" /><br />
      <b>4. 알림 조건 생성 (Rule Builder)</b><br />
      <sub>종목/시장/관심종목 범위, 분·일·주·월·연 주기, 가격·이평·RSI·볼린저·거래량·엘리엇 파동</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/05_rules_list.png" width="240" alt="감시 규칙 관리" /><br />
      <b>5. 온디바이스 규칙 관리</b><br />
      <sub>활성 규칙 일괄 토글, 쿨다운 설정, 최근 발동 시각 확인 및 규칙 삭제</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/06_alert_history.png" width="240" alt="알림 내역 및 성과 추적" /><br />
      <b>6. 발동 알림 내역 &amp; 성과 추적</b><br />
      <sub>발동가 대비 현재가 변화율 추적, 상승/하락 요약 통계, 미확인·종목별 필터</sub>
    </td>
  </tr>
</table>

---

## 핵심 기능

### 1. 실시간 시세 감시 & 종목 관리
- **한국·미국 통합 워치리스트**: KOSPI, KOSDAQ, US 주식 실시간 시세 조회 및 글로벌 티커 검색·추가 (Yahoo Finance API Failover)
- **종목별 감시 현황 시각화**: 종목 카드마다 적용 중인 **활성 감시 조건 수 배지**와 **최근 알림 경과 시각**을 즉시 표시
- **방향성 지표 병기**: 상승(`▲`)·하락(`▼`) 기호와 고정폭 숫자(`tnum`)를 함께 사용해 색상에만 의존하지 않는 가독성 확보

### 2. 온디바이스 조건 알림 엔진
- **다양한 조건 유형**: 목표가 돌파/이탈, 등락률 급등락, 이동평균선 골든/데드크로스, RSI 과매도/과매수, 볼린저 밴드 상/하단 터치, 20일 평균 대비 거래량 급증, 엘리엇 파동(3파·4파·5파)
- **유연한 감시 범위**: 지정 종목, 코스피 전체, 코스닥 전체, 미국 주식 전체, 내 관심종목 전체
- **중복 방지 쿨다운**: 규칙별 쿨다운 시간 관리 및 즉시 활성화/일시정지 토글

### 3. 알림 발동 후 주가 추적 & 이력 분석
- **발동 후 성과 추적**: 알림 발동 시점 가격(`triggeredPrice`)과 현재가를 실시간 비교해 **`발동 후 +X.XX%`** 변화율 표시
- **성과 요약 카드**: 추적 건수, 상승/보합/하락 비율, 평균 변화율을 상단에서 한눈에 확인
- **종목별·미확인 필터**: 전체 / 미확인 / 특정 종목별 원탭 필터링 및 차트 바로가기

### 4. 1~20년 전략 백테스트 & 모듈형 조건 파이프라인
- **1~20년 기간 직접 설정**: 슬라이더 및 빠른 칩(`1/3/5/10/15/20년`)으로 과거 구간 선택 (`period1`/`period2` 기반 실제 일봉·주봉·월봉 데이터 조회 및 지표 워밍업)
- **모듈형 조건 결합**: 고정 입력 계약(`BacktestEvaluationInput -> Boolean`) 기반 내장/커스텀/AI 생성 모듈을 AND/OR 파이프라인으로 결합
- **AI 조건 모듈 생성기**: 자연어 매매 전략 입력 시 구조화된 조건 모듈로 변환 (Firebase AI / App Check 연동)
- **성과 대시보드**: 누적 수익률, 단순보유(Buy & Hold) 대비 성과, 승률, MDD, 수익 팩터(PF), 누적 자산 곡선, 매매 내역

---

## 디자인 시스템

**Premium Financial Dashboard + Minimalist Trading UI** 컨셉을 적용했습니다.

| 토큰 | 값 | 용도 |
|---|---|---|
| Background (`ClayCanvas`) | `#101722` | 딥 네이비 메인 배경 |
| Surface Card (`ClaySurface`) | `#1B2635` | 주요 금융 카드 표면 |
| Recessed Well (`ClaySurfaceRecessed`) | `#131C29` | 차트 캔버스·지표 박스·검색창 |
| Hairline Border (`ClayBorder`) | `#27364B` | 1dp 구조적 경계선 (그림자 최소화) |
| Primary (`BrandPrimary`) | `#4C8DFF` | 핵심 액션 및 선택 상태 |
| Positive (`NeonGreen`) | `#32C48D` | 상승 · 활성 감시 · 수익 |
| Negative (`NeonRed`) | `#F06464` | 하락 · 경고 · 미확인 배지 |
| Text Primary / Secondary | `#F1F5F9` / `#A6B2C3` | 고대비 텍스트 위계 |

- **절제된 기하학**: 과도한 그림자·그라데이션을 제거하고 `10~16dp` 모서리와 `1dp` 테두리로 경량화
- **타이포그래피**: Noto Sans KR + `tnum`(고정폭 숫자) 적용으로 시세 변동 시 레이아웃 흔들림 방지

---

## 기술 스택 & 아키텍처

- **Language / UI**: Kotlin `2.2.10`, Jetpack Compose (Material 3, Custom Canvas Charts)
- **Build**: Android Gradle Plugin `9.1.1`, Gradle `9.3.1`, `compileSdk 36.1`, `minSdk 24`
- **Local Persistence**: Room (`StockDatabase`, `StockDao`, `AlertRuleDao`, `AlertHistoryDao`) + SharedPreferences (`ModularStrategyStore`)
- **Networking**: Retrofit 2, OkHttp 4, Moshi (`YahooFinanceApi`, `MarketDataRemoteSource`)
- **AI / Security**: Firebase AI, Firebase App Check (Debug / reCAPTCHA)

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # 앱 진입점, 다크 Edge-to-Edge, 하단 5탭 내비게이션
├── ai/
│   ├── AppCheckInit.kt              # Firebase App Check 초기화
│   └── ConditionModuleAgent.kt      # 자연어 → 모듈형 조건 스펙 생성 에이전트
├── data/
│   ├── StockDataManager.kt          # 시세 동기화, 1~20년 캔들 캐싱/슬라이싱, 감시 루프
│   ├── StockRepository.kt           # Room 저장소 래퍼
│   ├── ModularStrategyStore.kt      # 커스텀/AI 조건 모듈 로컬 저장소
│   ├── local/                       # Room DB, DAO, Entity
│   └── remote/                      # Yahoo Finance API & Failover 원격 소스
├── engine/
│   ├── TechnicalAnalysisEngine.kt   # SMA, EMA, RSI(14), Bollinger, MACD 계산
│   ├── ElliottWaveEngine.kt         # 엘리엇 파동 패턴 검증/분류
│   ├── RuleEvaluationEngine.kt      # 실시간 알림 조건 평가기
│   ├── BacktestEngine.kt            # 과거 시뮬레이션 및 성과 지표 계산
│   └── BacktestModuleContract.kt    # 고정 입력 계약 및 AND/OR 복합 파이프라인
├── model/                           # Stock, Candle, AlertRule, AlertHistory, ElliottWave
├── notification/                    # 로컬 푸시 알림 헬퍼
└── ui/
    ├── StockAlertViewModel.kt       # 단방향 상태 관리 (StateFlow)
    ├── theme/                       # Color, Type, Theme (Minimalist Dark Fintech)
    ├── components/                  # CandlestickChart, StockListItem, ModularBacktestComponents 등
    └── screens/                     # MarketWatch, StockDetail, Backtest, ConditionScanner, RuleBuilder, RulesList, AlertHistory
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
3. *(선택)* Firebase AI 조건 생성기를 사용하려면 `app/google-services.json`과 `.env`(`.env.example` 참고)를 구성합니다. 설정하지 않아도 시세 조회·차트·알림·백테스트 기능은 정상 동작합니다.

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
