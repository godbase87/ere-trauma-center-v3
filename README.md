# 에레 중층외상센터 Android 앱

이 프로젝트는 Kotlin 컴파일 오류를 피하기 위해 앱 코드를 Java 17로 구성한 Android 기본 프로젝트입니다.

## 포함 기능
- 닉네임 + 공용 가입 코드 회원가입
- 관리자 닉네임/인증 코드 로그인
- 요일별 레이드 일정 조회
- 시간별 어비스 보스 일정 조회
- 관리자 일정 등록
- GitHub Actions APK 자동 빌드

## 필수 설정
빌드 전에 `app/build.gradle.kts`의 다음 두 값을 실제 Supabase 프로젝트 값으로 바꿔야 앱이 서버에 연결됩니다.
- `SUPABASE_URL`
- `SUPABASE_ANON_KEY`

현재는 예시 문자열이 들어 있으므로, 이 두 값을 설정하지 않으면 앱은 빌드되더라도 서버 기능을 사용할 수 없습니다.

## 데이터베이스
Supabase SQL Editor에서 `supabase/ere_app_setup.sql` 전체를 실행합니다. 앱 전용 테이블과 함수만 만들며 기존 홈페이지 테이블을 삭제하거나 변경하지 않습니다.

## GitHub 업로드
ZIP을 풀고 **안에 있는 파일과 폴더 전체**를 저장소 루트에 업로드합니다. `.github` 폴더도 포함합니다.

## APK 다운로드
GitHub 저장소 Actions에서 `Build Android APK` 실행이 성공하면 Artifacts에서 `ere-trauma-center-debug-apk`를 다운로드합니다.


## v3 installation notes
- This build uses a new Android application ID (`com.ere.traumacenter.mobile`) so it installs as a clean app rather than attempting to update the earlier test package.
- Target SDK is 34 for Android 13 compatibility.
- Set the Supabase Project URL and public anon/publishable key in `app/build.gradle.kts` before building. Never put a service-role/secret key in the app.
- The GitHub Actions workflow creates a debug APK. Debug builds from separate GitHub runners may have different debug certificates; uninstall this test build before installing a later build if Android reports a signature conflict.
