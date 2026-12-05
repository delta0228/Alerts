# Alerts — Smart Market Monitoring, Crypto, AI Long/Short & Backtesting (Android)

> **"내가 정한 조건을, 내가 원하는 순간에."**  
> 한국(KOSPI · KOSDAQ), 미국(US), 그리고 **가상자산(코인: BTC·ETH·SOL·XRP·DOGE 등)**의 실시간 시세·기술적 지표·엘리엇 파동을 온디바이스에서 감시하고, **AI 롱/숏 전략 추천(Vanilla 티커 단독 / 선택형 지표 컨텍스트 + 인라인 추천 결과 카드)**과 **1~20년 LONG/SHORT 백테스트**, 알림 발동 이후 주가 성과 추적까지 제공하는 Android 네이티브 앱입니다.

---

## 주요 화면 UX (Screenshots)

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/01_market_watch.png" width="240" alt="시세 홈 화면" /><br />
      <b>1. 시세 홈 &amp; 6대 마켓 탭</b><br />
      <sub>한 줄 마켓 탭(전체·코스피·코스닥·해외·코인·관심), 생략 없는 2단 종목 카드</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/02_crypto_watchlist.png" width="240" alt="코인 마켓 실시간 시세" /><br />
      <b>2. 코인 마켓 실시간 시세</b><br />
      <sub>BTC·ETH·SOL·XRP·DOGE 실시간 시세, 한글·티커 검색 및 코인 전용 배지</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/03_crypto_candlestick_chart.png" width="240" alt="코인 캔들스틱 및 엘리엇 파동 차트" /><br />
      <b>3. 코인 캔들스틱 &amp; 엘리엇 파동</b><br />
      <sub>다중 타임프레임 실시간 코인·주식 차트, 거래량·RSI·MACD, 1-5/ABC 파동</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/04_technicals_summary_ai.png" width="240" alt="기술분석 요약 게이지 및 AI 컨트롤" /><br />
      <b>4. 기술분석 요약 &amp; AI 입력 컨텍스트</b><br />
      <sub>25분할 세그먼트 게이지, Vanilla(티커만)/선택 지표 토글, 진행 스피너 피드백</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/05_ai_inline_result.png" width="240" alt="AI 롱/숏 인라인 추천 전략 카드" /><br />
      <b>5. AI 롱/숏 인라인 추천 결과 카드</b><br />
      <sub>포지션·전략 요약·진입/목표/손절·근거·무효화 기준 및 원탭 백테스트 버튼</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/06_technicals_indicators_sr.png" width="240" alt="지표 테이블 및 지지선/저항선" /><br />
      <b>6. 지표 테이블 &amp; 피벗 지지·저항선</b><br />
      <sub>3열 지표 판정 테이블, Classic Pivot(R3~S3) &amp; 라벤더 현재가 배지</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/07_technicals_volume_insights.png" width="240" alt="최근 5봉 거래량 차트 및 인사이트" /><br />
      <b>7. 최근 5봉 거래량 &amp; 인사이트</b><br />
      <sub>최근 5봉 vs 20봉 평균 듀얼 막대 차트, 번호 매김된 분석 인사이트</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/08_backtest_short.png" width="240" alt="롱/숏 전략 백테스트" /><br />
      <b>8. 1~20년 LONG/SHORT 백테스트</b><br />
      <sub>롱·숏 양방향 시뮬레이션, AI 추천 전략 원탭 부착, AND/OR 모듈 결합</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/09_alert_history.png" width="240" alt="발동 알림 내역 및 성과 추적" /><br />
      <b>9. 발동 알림 내역 &amp; 성과 추적</b><br />
      <sub>발동가 대비 현재가 변화율 추적, 상승/하락 요약 통계, 미확인·종목별 필터</sub>
    </td>
  </tr>
</table>

---

## 핵심 기능

### 1. 한국·미국 주식 & 가상자산(코인) 통합 시세·차트
- **통합 6대 마켓 탭**: `전체 | 코스피 | 코스닥 | 해외(US) | 코인 | 관심종목`을 한 줄에 배치해 스크롤 없이 전환 가능
- **코인 차트·검색 연동**: `BTC-USD`, `ETH-USD`, `SOL-USD`, `XRP-USD`, `DOGE-USD` 기본 탑재 및 한글·티커 별칭 검색(`비트코인`, `BTC`, `이더리움`, `SOL` 등 Yahoo Finance `CRYPTOCURRENCY` 연동)
- **생략 없는 2단 종목 카드 UX**: 종목명·티커·마켓 배지를 1행에 넓게 배치하고 스파크라인·활성 조건·퀵 액션 버튼을 2행으로 분리해 긴 종목명(`SK하이닉스`, `LG에너지솔루션`, `비트코인 (BTC)`)도 잘리지 않게 표시
- **소수점 가격 스마트 포맷**: 원화(`188,800원`), 고가 달러/코인(`$44,795.01`), 중·저가 알트코인(`$2.451`, `$0.1842`) 자동 자릿수 포맷팅

### 2. Groww 스타일 기술분석 & AI 롱/숏 전략 추천 에이전트
- **기술분석 오버뷰**: 접기/펼치기 가능한 **요약(25분할 세그먼트 게이지)**, **3열 지표 판정 테이블(RSI·MACD·MA·Bollinger·Volume Ratio)**, **Classic Pivot 지지·저항선(R3~S3 + 라벤더 현재가 배지)**, **최근 5봉 vs 20봉 평균 듀얼 거래량 차트**, **번호 매김된 인사이트** 제공
- **Vanilla 기본 입력 + 선택형 지표 컨텍스트**: 기본적으로 지표 없이 **티커만 전달하는 Vanilla 모드**로 전략을 생성하며, 원할 때 `+ 가격/이평`, `+ RSI/MACD`, `+ 볼린저/거래량`, `+ 엘리엇` 옵션을 켜고 `입력보기`로 실제 전달 컨텍스트를 투명하게 확인
- **즉시 펼쳐지는 인라인 추천 결과 카드**: 실행 버튼 클릭 시 진행 단계 스피너 후 바로 아래에 포지션 배지(`LONG`/`SHORT`/`NEUTRAL`), 전략 제목·요약, 진입/목표/손절가, 핵심 근거 1~3, 무효화 조건, **원탭 백테스트 실행 버튼**이 즉시 표시 (Firebase AI 미구성 시 온디바이스 전략 엔진 자동 폴백)

### 3. 1~20년 LONG/SHORT 전략 백테스트 & 모듈형 조건 파이프라인
- **LONG / SHORT 양방향 시뮬레이션**: 주식·코인 전 종목 대상 롱·숏 포지션 전환 및 수익률·승률·MDD·수익 팩터(PF)·자산 곡선 계산
- **1~20년 기간 직접 설정**: 슬라이더 및 빠른 칩(`1/3/5/10/15/20년`)으로 과거 구간 선택 (`period1`/`period2` 기반 실제 일봉·주봉·월봉 데이터 조회 및 지표 워밍업)
- **모듈형 조건 결합 & AI 생성기**: 고정 입력 계약(`BacktestEvaluationInput -> Boolean`) 기반 내장/커스텀/AI 생성 모듈을 AND/OR 파이프라인으로 결합

### 4. 온디바이스 조건 알림 엔진 & 발동 후 주가 추적
- **다양한 조건 유형 & 범위**: 목표가, 등락률, 이평선 골든/데드크로스, RSI, 볼린저 밴드, 거래량 급증, 엘리엇 파동(3파·4파·5파)을 지정 종목·코스피·코스닥·미국·**코인 전체**·관심종목 단위로 감시
- **발동 후 성과 추적**: 알림 발동 시점 가격(`triggeredPrice`)과 현재가를 실시간 비교해 **`발동 후 +X.XX%`** 변화율 및 요약 통계 제공

---

## 디자인 시스템

**Obsidian Charcoal Technical Trading UI** (Groww Technical Overview 다크 테마 영감) 컨셉을 적용했습니다.

| 토큰 | 값 | 용도 |
|---|---|---|
| Background (`ClayCanvas`) | `#121315` | 옵시디언 차콜 메인 배경 |
| Surface Card (`ClaySurface`) | `#181A1D` | 주요 금융 카드 및 테이블 서피스 |
| Recessed Well (`ClaySurfaceRecessed`) | `#141619` | 차트 캔버스·지표 박스·검색창 |
| Hairline Border (`ClayBorder`) | `#262A30` | `1dp` 구조적 경계선 (그림자 제거) |
| Bullish / Long (`NeonGreen`, `BrandPrimary`) | `#00B386` | 강세 · 롱 액션 · 상승 · 활성 감시 |
| Bearish / Short (`NeonRed`) | `#EB5B3C` | 약세 · 숏 액션 · 하락 · 경고 |
| Price Pill (`PriceBadgeBg` / `PriceBadgeInk`) | `#C7D2FE` / `#121315` | 피벗 현재가 라벤더 배지 |
| Volume Dual Bars (`ChartVolumeTotal` / `ChartVolumeAvg`) | `#818CF8` / `#38BDF8` | 최근 5봉 실제 거래량 vs 20봉 평균 |
| Text Primary / Secondary | `#F3F4F6` / `#9CA3AF` | 고대비 텍스트 위계 |

- **컴팩트 버튼 스케일**: 하단 주요 CTA `43dp`, AI 실행 버튼 `40dp`, 공통 필 버튼 `38dp`, FAB `52dp`, 아이콘 액션 `32~36dp`로 절제된 화면 밀도 유지
- **타이포그래피**: Noto Sans KR + `tnum`(고정폭 숫자) 및 상승(`▲`)/하락(`▼`) 기호 병기로 시세 변동 시 레이아웃 흔들림 방지

---

## 기술 스택 & 아키텍처

- **Language / UI**: Kotlin `2.2.10`, Jetpack Compose (Material 3, Custom Canvas Charts & Segmented Gauge)
- **Build**: Android Gradle Plugin `9.1.1`, Gradle `9.3.1`, `compileSdk 36.1`, `minSdk 24`
- **Local Persistence**: Room (`StockDatabase`, `StockDao`, `AlertRuleDao`, `AlertHistoryDao`) + SharedPreferences (`ModularStrategyStore`)
- **Networking**: Retrofit 2, OkHttp 4, Moshi (`YahooFinanceApi`, `MarketDataRemoteSource`)
- **AI / Security**: Firebase AI, Firebase App Check (Debug / reCAPTCHA), 온디바이스 전략 폴백 엔진

```text
app/src/main/java/com/example/
├── MainActivity.kt                     # 앱 진입점, 다크 Edge-to-Edge, 하단 5탭 내비게이션
├── ai/
│   ├── AppCheckInit.kt                 # Firebase App Check 초기화
│   ├── ConditionModuleAgent.kt         # 자연어 → 모듈형 조건 스펙 생성 에이전트
│   └── LongShortStrategyAgent.kt       # AI 롱/숏 전략 추천 에이전트 (Vanilla + 옵션 지표 컨텍스트)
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
├── model/                              # Stock(MarketType.CRYPTO 포함), Candle, AlertRule, AlertHistory, ElliottWave
├── notification/                       # 로컬 푸시 알림 헬퍼
└── ui/
    ├── StockAlertViewModel.kt          # 단방향 상태 관리 (StateFlow)
    ├── theme/                          # Color, Type, Theme (Obsidian Charcoal Dark UI)
    ├── components/                     # GrowwTechnicalsComponents, StockListItem, CandlestickChart, ModularBacktestComponents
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
3. *(선택)* Firebase AI 에이전트를 사용하려면 `app/google-services.json`과 `.env`(`.env.example` 참고)를 구성합니다. 미구성 환경에서도 주식·코인 시세 조회·차트·알림·백테스트 및 온디바이스 롱/숏 전략 추천이 정상 동작합니다.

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
