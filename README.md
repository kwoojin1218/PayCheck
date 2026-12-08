# PayCheck – 급여 계산기 앱 (Android Studio 소스)

Kotlin + XML 레이아웃 + SQLite 로 만든 알바생 급여·주휴수당 계산기입니다.
기획서의 6개 화면과 DB 4개 테이블(workplace, work_record, salary_result, setting)을 모두 구현했습니다.

## 📱 스크린샷

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/home.png" width="220" alt="홈 화면"></td>
    <td align="center"><img src="docs/screenshots/result.png" width="220" alt="급여 결과 화면"></td>
    <td align="center"><img src="docs/screenshots/stats.png" width="220" alt="월별 통계 화면"></td>
  </tr>
  <tr>
    <td align="center"><b>홈</b><br>이번 달 예상 실수령액과 다음 급여일</td>
    <td align="center"><b>급여 결과</b><br>근무처별 기본급·주휴수당·공제 내역</td>
    <td align="center"><b>월별 통계</b><br>최근 6개월 실수령액 막대그래프</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/record.png" width="220" alt="근무 기록 입력 화면"></td>
    <td align="center"><img src="docs/screenshots/workplace.png" width="220" alt="근무처 관리 화면"></td>
    <td></td>
  </tr>
  <tr>
    <td align="center"><b>근무 기록 입력</b><br>날짜·출퇴근·휴게시간 기록</td>
    <td align="center"><b>근무처 관리</b><br>시급·급여일·공제 방식 설정</td>
    <td></td>
  </tr>
</table>

> 스크린샷은 예시 데이터(카페·편의점 2곳, 2026년 7~12월 근무 기록)를 넣어 에뮬레이터에서 촬영했어요.

## 1. 프로젝트 열기 (Android Studio)

이 폴더는 Gradle 설정, 테마, 아이콘까지 들어 있는 **완성 프로젝트**예요.

1. Android Studio → **File → Open** → 이 `PayCheck` 폴더 선택
2. Gradle 동기화가 끝날 때까지 기다리기 (처음엔 Gradle 9.6.1 등을 내려받아 몇 분 걸려요)
3. 버전 문제로 동기화가 실패하면 Android Studio 가 띄우는 **Upgrade / Sync** 안내를 따르면 돼요

- 패키지: `com.example.paycheck` / 언어: Kotlin / minSdk 26 / targetSdk 35 / compileSdk 37
- AGP 9.5.3 (Kotlin 내장), Gradle 9.6.1, compileSdk 37 — Android Studio 2026.2 에서 빌드·실행 확인

## 2. 제출용 zip 만들기

Android Studio 메뉴 **File → Export → Export to Zip File...** 을 누르면 빌드 폴더를 뺀 소스 zip 이 만들어져요.

## 3. 실행

위쪽 ▶ (Run) 버튼 → 에뮬레이터 또는 USB로 연결한 폰.

## 4. 화면 구성 (기획서와 동일)

| 화면 | 파일 |
|---|---|
| ① 홈 | `MainActivity.kt` / `activity_main.xml` |
| ② 근무 기록 입력 | `RecordActivity.kt` / `activity_record.xml` |
| ③ 급여 결과 | `ResultActivity.kt` / `activity_result.xml` |
| ④ 월별 통계 | `StatsActivity.kt`, `BarChartView.kt` / `activity_stats.xml` |
| ⑤ 근무처 관리 | `WorkplaceActivity.kt` / `activity_workplace.xml` |
| ⑥ 설정 | `SettingsActivity.kt` / `activity_settings.xml` |

공통: `DbHelper.kt`(SQLite), `SalaryCalculator.kt`(급여 계산), `Models.kt`, `Util.kt`, `BaseActivity.kt`

## 5. 사용 순서 (테스트)

1. 홈 → **근무처 관리** → 이름/시급/급여일 입력 후 저장
2. 홈 → **+ 근무 기록 추가** → 날짜, 출퇴근 시간 입력 후 저장 (여러 날 입력)
3. 홈의 **이번 달 예상 실수령액** 확인, **급여 결과** 에서 상세 확인
4. **월별 통계** 에서 막대그래프 확인

## 6. 계산 방식

- 기본급 = 시급 × 실근무시간 (휴게시간 제외)
- 주휴수당 = (주 근로시간(최대 40) ÷ 40) × 8 × 시급 — 주 15시간 이상인 주만, 개근 가정
- 가산수당 = 시급 × 0.5 × (하루 8시간 초과 + 야간 22~06시 근무시간) — 5인 이상 사업장만
- 공제 = 3.3% / 4대보험 / 없음 중 선택
- 4대보험 기본 요율(2026): 국민연금 4.75%, 건강보험 3.595%, 장기요양 = 건강보험료의 13.14%, 고용보험 0.9% (설정에서 수정 가능)
- 최저시급 기본값 10,320원 (설정에서 수정 가능)

## 7. 입력 검사

- 같은 근무처·같은 날짜에 시간이 겹치는 근무 기록은 저장되지 않아요.
- 설정의 급여일 알림 스위치는 누르는 즉시 저장돼요.

## 8. 알려진 단순화

- 휴일근로 가산은 계산하지 않아요 (공휴일 정보가 없어서). 연장·야간 가산만 반영해요.
- 주휴수당은 한 달 안의 기록만으로 주 단위를 계산해서, 월초·월말에 걸친 주는 실제와 조금 다를 수 있어요.
- 소득세/지방세 정확한 계산은 하지 않고, 선택한 공제율만 적용해요.
- 급여일 알림은 알림 예약이 아니라 **앱을 열 때** 급여일 하루 전/당일이면 알림을 띄우는 방식이에요.
