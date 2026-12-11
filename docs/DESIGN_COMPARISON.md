# STOCKY UI 디자인 버전별 비교 (`main` · `v2.0` · `v3` · `v4`)

각 브랜치별로 구현하고 Android 에뮬레이터에서 직접 캡처한 실기기 스크린샷 비교 문서입니다.  
`v3`와 `v4`는 레퍼런스 장식 요소를 덧씌우지 않고, **디자인 언어(색채·대기감·타이포그래피·기하학·질감)를 실제 트레이딩 UI(트리맵·도넛·조건식·에이전트 규칙·백테스트)에 자연스럽게 녹여낸 버전**입니다.

| 브랜치 | 디자인 언어 | 실제 UI에 녹여낸 심미적 요소 | APK |
| :--- | :--- | :--- | :--- |
| **`main`** | Orderflow Execution Desk | 피치블랙 매트 캔버스, 오더 틸(`#00E5B8`), 1dp 구조선 | `STOCKY-latest.apk` |
| **`v2.0`** | Treemap + Single Gemini Hub | 단일 중앙 제미나이 독(`✦`), Squarified 트리맵, 도넛, 그룹 관리, 30초 갱신 쿨타임, AND 조건 리스트, 조합 백테스트 | `STOCKY-v2.0.apk` |
| **`v3`** | **Expressive Luminous 2026** | 3종 OLED 루미너스 팔레트(트리맵·도넛·허브 동시 연동), 메시 오로라, 극단적 대비 타이포그래피(실제 포트폴리오 등락률·충족 종목수), 3D 베벨 틸트 글래스 도넛, 시머 글래스 에이전트 카드, 플로팅 글래스 독 | `STOCKY-v3.apk` |
| **`v4`** | **Glacial Nordic** | 아이슬란드 안개→현무암 캔버스, 상단 안개층에 스며든 극세사 삼각 측량선·각도 호·`△` 기호, 원색 빨강을 완전 제거한 빙하 아이스 블루(`#A5F3FC`)·화이트·현무암 차콜/슬레이트 트리맵과 차트, 점선 궤도·`△` 정점 틱이 결합된 얇은 노르딕 도넛, 넓은 자간 라이트 타이포그래피 | `STOCKY-v4.apk` |

---

## 1. 시세 홈 비교 (`v2.0` vs `v3` vs `v4`)

| `v2.0` Orderflow Treemap | `v3` Acid Lime & Cobalt | `v3` Cyber Cyan & Magenta | `v4` Glacial Nordic |
| :---: | :---: | :---: | :---: |
| ![v2 Home](screenshots/v2/01_home_treemap_donut.png) | ![v3 Acid](screenshots/v3/01_home_acid_lime.png) | ![v3 Cyan](screenshots/v3/03_home_cyan_magenta.png) | ![v4 Glacial Home](screenshots/v4/01_glacial_home_treemap_donut.png) |

---

## 2. `v3` 3종 루미너스 팔레트 실시간 연동 (트리맵 · 도넛 · 독 동시 변화)

| Acid Lime & Cobalt | Neon Coral & Violet | Cyber Cyan & Magenta |
| :---: | :---: | :---: |
| ![v3 Acid](screenshots/v3/01_home_acid_lime.png) | ![v3 Coral](screenshots/v3/02_home_coral_violet.png) | ![v3 Cyan](screenshots/v3/03_home_cyan_magenta.png) |

---

## 3. `v4` 레퍼런스 분위기 vs 실제 트레이딩 UI 융합 비교

| 레퍼런스 무드 (`GLACIAL NORDIC`) | `v4` 시세 홈 (안개·삼각선·궤도 도넛) | `v4` 조건식 스캐너 | `v4` 규칙 & 조합 검증 |
| :---: | :---: | :---: | :---: |
| ![v4 Ref](screenshots/v4/00_reference_glacial_nordic.jpg) | ![v4 Home](screenshots/v4/01_glacial_home_treemap_donut.png) | ![v4 Cond](screenshots/v4/02_glacial_conditions.png) | ![v4 Rules](screenshots/v4/03_glacial_rules_agent.png) |

---

## 4. 하단 독 & 제미나이 Drawing Hub 비교

| `v2.0` 단일 제미나이 허브 | `v2.0` 30초 갱신 쿨타임 | `v3` 루미너스 플로팅 허브 | `v4` 글래시얼 서리 허브 |
| :---: | :---: | :---: | :---: |
| ![v2 Hub](screenshots/v2/04_gemini_hub_open.png) | ![v2 Cooldown](screenshots/v2/05_gemini_hub_30s_cooldown.png) | ![v3 Hub](screenshots/v3/06_luminous_hub_dock.png) | ![v4 Hub](screenshots/v4/04_glacial_frost_hub.png) |

---

## 5. 조건식 리스트 & 에이전트 규칙·백테스트 비교

| `v2.0` 조건식 AND 리스트 | `v3` 키네틱 조건 리스트 | `v3` 시머 글래스 규칙 생성 | `v2.0` 다중 조합 백테스트 |
| :---: | :---: | :---: | :---: |
| ![v2 Cond](screenshots/v2/06_condition_and_list.png) | ![v3 Cond](screenshots/v3/04_kinetic_conditions.png) | ![v3 Rules](screenshots/v3/05_luminous_rules_agent.png) | ![v2 BT](screenshots/v2/08_combo_backtest.png) |

---

## 6. 전역 토큰(`AppDesignTokens`) 상속 — 차트 & 공유 바텀시트 비교 (`v3` vs `v4`)

동일한 차트·검색·관심 폴더 바텀시트 컴포넌트가 `LocalAppTokens`를 통해 **`v3`(루미너스 글래스모피즘)**와 **`v4`(빨강 제거 · 빙하 아이스 `#A5F3FC` + 현무암 차콜)** 스타일을 자동 상속합니다.

| `v3` 글래스 캔들차트 | `v3` 글래스 관심 폴더 시트 | `v4` 빙하 모노크롬 캔들차트 | `v4` 서리 현무암 관심 폴더 시트 |
| :---: | :---: | :---: | :---: |
| ![v3 Chart](screenshots/v3/07_v3_glass_chart.png) | ![v3 Fav Sheet](screenshots/v3/08_v3_glass_favorite_sheet.png) | ![v4 Chart](screenshots/v4/05_glacial_chart_candlesticks.png) | ![v4 Fav Sheet](screenshots/v4/06_glacial_favorite_sheet.png) |

---

## 7. 살아있는 배경 애니메이션 & 키네틱 아트 화면 전환 (`v3` vs `v4`)

페이지 이동 시 비대칭 슬라이드·Z-스케일 반동과 함께 대각선 라이트 블레이드·회전 `△` 기하학 조각·동심 호가 스쳐 지나가는 키네틱 아트 전환 프레임 실기기 캡처입니다.

| `v3` 루미너스 키네틱 아트 전환 | `v4` 글래시얼 키네틱 아트 전환 |
| :---: | :---: |
| ![v3 Kinetic Transition](screenshots/v3/09_v3_kinetic_transition.png) | ![v4 Kinetic Transition](screenshots/v4/07_glacial_kinetic_transition.png) |

---

## 8. 테마 일관성 커스텀 Adaptive 앱 아이콘 (`v3` vs `v4`)

Android Adaptive Icon(`foreground` · `background` · Android 13+ `monochrome`) 벡터 리소스로 각 브랜치의 테마 정체성을 런처 아이콘까지 확장했습니다.

| `v3` Expressive Luminous 아이콘 (`STOCKY`) | `v4` Glacial Nordic 아이콘 (`STOCKY`) |
| :---: | :---: |
| ![v3 App Icon](screenshots/v3/10_v3_app_icon.png) | ![v4 App Icon](screenshots/v4/08_glacial_app_icon.png) |

- **`v3` (`Expressive Luminous`)**: 딥 OLED 보이드(`#07080C`) 위에 애시드 라임(`#C8FF4D`)·코발트(`#3B66FF`) 방사형 메시 오로라, 반투명 글래스 다이아몬드 프리즘, 상승 펄스 벡터 및 4-포인트 제미나이 스파클(`✦`).
- **`v4` (`Glacial Nordic`)**: 아이슬란드 안개(`#4C5C65`)→현무암(`#07090B`) 수직 그라데이션과 극세사 삼각 측량선, 궤도 링과 서리 낀 `△` 델타 엠블럼, 빙하 아이스 블루(`#A5F3FC`) 상승 펄스 (빨강 0%).

---

## 9. 공통 핵심 인터랙션 (`v2.0` 기준 레퍼런스)

| 관심 그룹 Drawing 선택기 | 추가정보 `%` 히스토리 | 차트 상단 종목 검색 | 차트 `★` 관심 그룹 폴더 |
| :---: | :---: | :---: | :---: |
| ![Groups](screenshots/v2/02_group_selector_drawer.png) | ![History](screenshots/v2/03_return_history_drawing.png) | ![Search](screenshots/v2/09_chart_top_search.png) | ![Folders](screenshots/v2/10_chart_favorite_folders.png) |
