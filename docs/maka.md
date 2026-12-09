# Maka (Mika 확장 빌드)

Maka는 오픈소스 Mika(Apache-2.0, wangzan101/Mika)를 바탕으로 만든 개인용 확장 빌드입니다.
원본 Mika와 별도 앱으로 함께 설치됩니다.

| 항목 | 값 |
| --- | --- |
| 앱 이름 | Maka |
| 패키지 | com.maka.agent |
| 아이콘 | 청록 바탕의 M |
| 서명 | 고정 릴리스 키스토어(아래 절차) |
| 버전 | 원본과 같은 versionCode/versionName 규칙 유지 |

## 원본과 다른 점

- 기본 화면이 한국어입니다(기본 문자열이 한국어, 영어는 별도 언어 파일). 중국어 화면은 없앴습니다.
- 호출어 상시 대기: 기본 호출어는 "마카야", "웬디야"이고 설정에서 바꿀 수 있습니다.
- 홈 화면 위젯: 빠른 질문 막대와 오늘 브리핑 카드.
- 알림창 빠른 설정 타일.
- AI를 부르지 않는 원탭 최근 인증번호 카드(문자에서 기기 안에서만 추출).
- 클립보드 읽기/쓰기 툴.
- 스크린샷 좌표 격자(설정에서 켜기).
- 결제·송금·비밀번호 입력도 멈추지 않는 자율 모드가 기본.

## 빌드

```bash
./gradlew :app:assembleRelease
```

## 서명(고정 키)

서명 키는 저장소에 올리지 않습니다. 빌드한 뒤 로컬에서 서명합니다.

```bash
keytool -genkeypair -keystore maka-release.jks -alias maka -keyalg RSA -keysize 2048 -validity 10000
zipalign -p -f 4 app-release-unsigned.apk Maka-unsigned-aligned.apk
apksigner sign --ks maka-release.jks --ks-key-alias maka --out Maka-enhanced.apk Maka-unsigned-aligned.apk
```

versionCode를 올려 빌드하면 같은 키로 서명된 새 APK가 기존 Maka를 덮어쓰기 업데이트합니다.

## 라이선스

원본과 같은 Apache-2.0이며, 원본 저작권 고지(LICENSE, NOTICE)를 그대로 둡니다.
