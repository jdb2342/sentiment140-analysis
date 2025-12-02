# sentiment140-analysis

Kaggle의 **Sentiment140 Twitter 감정 분석 데이터셋**을 가지고  
Kotlin 함수형 프로그래밍으로 **전처리 + 기초 탐색**을 수행한 프로젝트입니다.

> 과제 목표가 “정확한 모델 성능”이 아니라  
> **데이터를 어떻게 이해하고 전처리 과정을 설계했는지**라서  
> 코드 구조와 과정 설명에 신경 썼습니다.

---

## 1. 사용한 데이터셋

- 데이터셋: [Sentiment140](https://www.kaggle.com/datasets/kazanova/sentiment140)
- 파일 이름: `training.1600000.processed.noemoticon.csv`
- 레이블 규칙
    - `0` : 부정(negative)
    - `4` : 긍정(positive)
- 컬럼 구조 (총 6개)
    1. `target` (0 또는 4)
    2. `id`
    3. `date`
    4. `flag`
    5. `user`
    6. `text` (트윗 본문)

### 데이터 파일 위치

1. Kaggle에서 zip 다운로드
2. 압축 해제 후 `training.1600000.processed.noemoticon.csv` 파일만 사용
3. 이 프로젝트 루트에 두고 실행

```text
sentiment140-analysis/
├── build.gradle.kts
├── settings.gradle.kts
├── README.md
├── src/
│   └── main/
│       └── kotlin/
│           └── SentimentApp.kt
└── training.1600000.processed.noemoticon.csv   ← 여기
