# STOCKY UI 디자인 버전별 비교 (`main` · `v2.0` · `v3` · `v4`)

각 브랜치별로 구현하고 Android 에뮬레이터에서 직접 캡처한 실기기 스크린샷 비교 문서입니다.

| 브랜치 | 디자인 컨셉 | 핵심 시각 특징 | APK 다운로드 |
| :--- | :--- | :--- | :--- |
| **`main`** | Orderflow Execution Desk | 피치블랙 매트 캔버스, 오더 틸(`#00E5B8`) 포인트, 1dp 구조선 | `STOCKY-latest.apk` |
| **`v2.0`** | Treemap + Single Gemini Hub | 단일 중앙 제미나이 독(`✦`), Squarified 트리맵, 도넛 포트폴리오, 그룹 관리, 30초 갱신 쿨타임, AND 조건 리스트, 조합 백테스트 | `STOCKY-v2.0.apk` |
| **`v3`** | 2026 Expressive 3D & Luminous | 3종 OLED 루미너스 팔레트 전환, 메시 오로라, 60fps 3D PBR(유리/클레이/크롬) 엠블럼, 키네틱 타이포그래피, 3D 틸트 홀로그램 패스, 플로팅 글래스 독 | `STOCKY-v3.apk` |
| **`v4`** | **GLACIAL NORDIC // 04** | 아이슬란드 안개·해식주·흑모래 해변 포스터 클론, 기하학 삼각 측량 와이어프레임(`△`), 넓은 자간 라이트 타이포그래피, 절제된 빙하 아이스/현무암 팔레트 | `STOCKY-v4.apk` |

---

## 1. 홈 화면 한눈에 비교 (`v2.0` vs `v3` vs `v4`)

| `v2.0` Orderflow Treemap | `v3` Expressive 3D (Acid Lime) | `v3` Expressive 3D (Cyan Chrome) | `v4` Glacial Nordic (Poster Clone) |
| :---: | :---: | :---: | :---: |
| ![v2 Home](screenshots/v2/01_home_treemap_donut.png) | ![v3 Acid Glass](screenshots/v3/01_spatial_home_acid_glass.png) | ![v3 Cyan Chrome](screenshots/v3/03_spatial_home_cyan_chrome.png) | ![v4 Glacial Home](screenshots/v4/01_glacial_poster_home.png) |

---

## 2. 하단 내비게이션 & 제미나이 Drawing Hub 비교

| `v2.0` 단일 제미나이 허브 | `v2.0` 30초 갱신 쿨타임 | `v3` 루미너스 플로팅 허브 | `v4` 글래시얼 서리 허브 |
| :---: | :---: | :---: | :---: |
| ![v2 Hub](screenshots/v2/04_gemini_hub_open.png) | ![v2 Cooldown](screenshots/v2/05_gemini_hub_30s_cooldown.png) | ![v3 Hub](screenshots/v3/06_luminous_hub_dock.png) | ![v4 Hub](screenshots/v4/05_glacial_frost_hub.png) |

---

## 3. 조건식 리스트 (`AND` 체크리스트) 비교

| `v2.0` 조건식 AND 리스트 | `v3` 키네틱 조건 피드 | `v4` 글래시얼 스캐너 |
| :---: | :---: | :---: |
| ![v2 Conditions](screenshots/v2/06_condition_and_list.png) | ![v3 Conditions](screenshots/v3/04_kinetic_condition_feed.png) | ![v4 Conditions](screenshots/v4/03_glacial_conditions.png) |

---

## 4. 알림 · 에이전트 규칙 생성 & 조합 백테스트 비교

| `v2.0` 에이전트 규칙 생성 | `v2.0` 다중 조합 백테스트 | `v3` 홀로그램 3D 틸트 패스 | `v4` 글래시얼 삼각 측량 패스 |
| :---: | :---: | :---: | :---: |
| ![v2 Agent](screenshots/v2/07_rules_agent_generated.png) | ![v2 Backtest](screenshots/v2/08_combo_backtest.png) | ![v3 Strategy](screenshots/v3/05_holographic_strategy_pass.png) | ![v4 Strategy](screenshots/v4/04_glacial_strategy_pass.png) |

---

## 5. `v4` 레퍼런스 포스터 원본 vs 실제 앱 클론 비교

| 레퍼런스 원본 (`GLACIAL NORDIC // 01`) | `v4` 실제 구현 홈 | `v4` 트리맵 & 도넛 포트폴리오 |
| :---: | :---: | :---: |
| ![v4 Reference](screenshots/v4/00_reference_glacial_nordic.jpg) | ![v4 Home](screenshots/v4/01_glacial_poster_home.png) | ![v4 Donut](screenshots/v4/02_glacial_treemap_donut.png) |

---

## 6. 상세 기능 캡처 (`v2.0` ~ `v4` 공통 기능)

| 관심 그룹 Drawing 선택기 | 추가정보 `%` 히스토리 | 차트 상단 종목 검색 | 차트 `★` 관심 그룹 폴더 |
| :---: | :---: | :---: | :---: |
| ![Groups](screenshots/v2/02_group_selector_drawer.png) | ![Return History](screenshots/v2/03_return_history_drawing.png) | ![Chart Search](screenshots/v2/09_chart_top_search.png) | ![Favorite Folders](screenshots/v2/10_chart_favorite_folders.png) |
