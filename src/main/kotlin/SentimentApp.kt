import java.io.File

// =====================================================================
// 0. 상수 / 타입 정의
// =====================================================================

const val NEGATIVE_LABEL = 0
const val POSITIVE_LABEL = 4

typealias Label = Int

// =====================================================================
// 1. 데이터 모델
// =====================================================================

/**
 * Sentiment140 데이터셋의 한 줄을 표현하는 클래스.
 *
 * CSV 컬럼 구조 (6개):
 *  0: target (0 = negative, 4 = positive)
 *  1: id
 *  2: date
 *  3: flag
 *  4: user
 *  5: text
 */
data class TweetRecord(
    val label: Label,
    val id: Long,
    val date: String,
    val flag: String,
    val user: String,
    val text: String
)

// =====================================================================
// 2. CSV 파싱
// =====================================================================

/**
 * CSV 한 줄을 "따옴표 안의 콤마"까지 고려해서 분리한다.
 *
 * - 큰따옴표(") 밖의 콤마(,)만 컬럼 구분자로 사용
 * - 큰따옴표(") 안에서는 콤마도 텍스트로 취급
 */
fun splitCsvLine(line: String): List<String> {
    val columns = mutableListOf<String>()
    val current = StringBuilder()

    var inQuotes = false

    for (ch in line) {
        when {
            ch == '"' -> {
                // 따옴표 상태 토글
                inQuotes = !inQuotes
            }

            ch == ',' && !inQuotes -> {
                // 따옴표 밖에서의 콤마: 컬럼 구분
                columns.add(current.toString())
                current.setLength(0)
            }

            else -> {
                current.append(ch)
            }
        }
    }

    // 마지막 컬럼 추가
    columns.add(current.toString())

    return columns
}

/**
 * CSV 한 줄을 TweetRecord로 변환.
 * - 컬럼 개수가 6개가 아니면 null
 * - label 또는 id 파싱이 실패하면 null
 */
fun parseTweet(line: String): TweetRecord? {
    val columns = splitCsvLine(line)

    if (columns.size < 6) {
        return null
    }

    val label = columns[0].trim().toIntOrNull() ?: return null
    val id = columns[1].trim().toLongOrNull() ?: return null

    return TweetRecord(
        label = label,
        id = id,
        date = columns[2].trim(),
        flag = columns[3].trim(),
        user = columns[4].trim(),
        text = columns[5].trim()
    )
}

/**
 * CSV 파일에서 최대 maxRows개까지 읽어 TweetRecord 리스트로 반환.
 *
 * - maxRows가 null이면 파일 끝까지 읽음
 * - maxRows가 있으면, 해당 개수까지만 읽고 종료
 */
fun loadTweetsFromFile(
    path: String,
    maxRows: Int? = null
): List<TweetRecord> {
    val result = mutableListOf<TweetRecord>()

    File(path).useLines { lines ->
        for (line in lines) {
            if (maxRows != null && result.size >= maxRows) {
                break
            }

            val tweet = parseTweet(line) ?: continue
            result.add(tweet)
        }
    }

    return result
}

// =====================================================================
// 3. 텍스트 전처리
// =====================================================================

// 자주 사용할 정규식은 상수로 분리
private val URL_REGEX = "(https?://\\S+|www\\.\\S+)".toRegex()
private val MENTION_REGEX = "@\\w+".toRegex()
private val HASHTAG_REGEX = "#(\\w+)".toRegex()
private val NON_LETTER_REGEX = "[^a-zA-Z']".toRegex()
private val MULTI_SPACE_REGEX = "\\s+".toRegex()

/**
 * 트윗 텍스트를 분석하기 좋게 간단히 정규화한다.
 *
 * 규칙:
 *  - 모두 소문자로 변환
 *  - URL 제거
 *  - @username 멘션 제거
 *  - #happy → happy (해시태그 기호 제거, 단어는 살림)
 *  - 영문자/작은따옴표 외 문자는 공백으로 치환
 *  - 연속 공백은 하나로 압축
 */
fun normalizeText(raw: String): String {
    // 1) 소문자
    val lower = raw.lowercase()

    // 2) URL 제거
    val noUrl = URL_REGEX.replace(lower, " ")

    // 3) @멘션 제거
    val noMention = MENTION_REGEX.replace(noUrl, " ")

    // 4) 해시태그: #을 떼고 단어만 남김
    val hashtagWordOnly = HASHTAG_REGEX.replace(noMention) { matchResult ->
        " ${matchResult.groupValues[1]} "
    }

    // 5) 영문자/작은따옴표 외에는 공백으로
    val lettersOnly = NON_LETTER_REGEX.replace(hashtagWordOnly, " ")

    // 6) 여러 공백을 하나로 줄이기
    val singleSpaced = MULTI_SPACE_REGEX.replace(lettersOnly, " ")

    return singleSpaced.trim()
}

/**
 * 정규화된 텍스트를 "토큰 리스트"로 변환.
 *
 * - 공백 기준 split
 * - 너무 짧은 토큰(1자)은 제거
 */
fun tokenize(text: String): List<String> {
    return normalizeText(text)
        .split(" ")
        .filter { token ->
            token.isNotBlank() && token.length > 1
        }
}

// =====================================================================
// 4. 공통 유틸
// =====================================================================

/**
 * 감정 라벨(0/4)을 사람이 읽기 좋은 한글 이름으로 변환.
 */
fun Label.toKoreanName(): String {
    return when (this) {
        NEGATIVE_LABEL -> "부정(0)"
        POSITIVE_LABEL -> "긍정(4)"
        else -> "알 수 없음($this)"
    }
}

// =====================================================================
// 5. 분석 1 – 감정별 데이터 분포
// =====================================================================

/**
 * 라벨별 개수 집계.
 */
fun countByLabel(tweets: List<TweetRecord>): Map<Label, Int> {
    return tweets
        .groupingBy { tweet -> tweet.label }
        .eachCount()
}

/**
 * 감정별 데이터 분포를 출력.
 */
fun printLabelDistribution(tweets: List<TweetRecord>) {
    println("==========================================")
    println("[1] 감정별 데이터 분포")
    println("==========================================")

    val counts = countByLabel(tweets)
    val total = tweets.size.toDouble().coerceAtLeast(1.0)

    counts.entries
        .sortedBy { (label, _) -> label }
        .forEach { (label, count) ->
            val ratio = count / total * 100.0
            println("- ${label.toKoreanName()}: $count (%.2f%%)".format(ratio))
        }

    println()
}

// =====================================================================
// 6. 분석 2 – 사용자 활동 패턴
// =====================================================================

/**
 * 사용자별 트윗 개수를 세고, 많이 쓴 순으로 topN 추출.
 */
fun findTopUsers(
    tweets: List<TweetRecord>,
    topN: Int
): List<Pair<String, Int>> {
    return tweets
        .groupingBy { tweet -> tweet.user }
        .eachCount()
        .entries
        .sortedByDescending { entry -> entry.value }
        .take(topN)
        .map { entry -> entry.key to entry.value }
}

/**
 * 특정 사용자에 대해 라벨별 개수 집계.
 */
fun countLabelByUser(
    tweets: List<TweetRecord>,
    user: String
): Map<Label, Int> {
    return tweets
        .asSequence()
        .filter { tweet -> tweet.user == user }
        .groupingBy { tweet -> tweet.label }
        .eachCount()
}

/**
 * 사용자 활동 패턴을 출력.
 */
fun printUserStats(tweets: List<TweetRecord>, topN: Int = 10) {
    println("==========================================")
    println("[2] 사용자 활동 패턴")
    println("==========================================")

    val topUsers = findTopUsers(tweets, topN)

    if (topUsers.isEmpty()) {
        println("- 데이터가 없어서 사용자 통계를 계산할 수 없습니다.")
        println()
        return
    }

    println("- 트윗 수 기준 상위 ${topN}명 사용자:")


    for ((user, tweetCount) in topUsers) {
        val labelCounts = countLabelByUser(tweets, user)

        val negativeCount = labelCounts[NEGATIVE_LABEL] ?: 0
        val positiveCount = labelCounts[POSITIVE_LABEL] ?: 0
        val userTotal = (negativeCount + positiveCount).coerceAtLeast(1)

        val negativeRatio = negativeCount / userTotal.toDouble() * 100.0
        val positiveRatio = positiveCount / userTotal.toDouble() * 100.0

        println(
            "  • @$user : $tweetCount tweets " +
                    "(부정 %.1f%% / 긍정 %.1f%%)".format(negativeRatio, positiveRatio)
        )
    }

    println()
    println("→ 상위 사용자 몇 명이 전체 데이터에서 차지하는 비중과 감정 편향을 확인할 수 있다.")
    println()
}

// =====================================================================
// 7. 분석 3 – 텍스트 특성
// =====================================================================

/**
 * 라벨별 텍스트 길이 통계.
 */
data class LengthStats(
    val avgChars: Double,
    val avgTokens: Double
)

/**
 * 라벨별 평균 문자 길이와 평균 토큰 개수를 계산.
 */
fun calcLengthStatsByLabel(
    tweets: List<TweetRecord>
): Map<Label, LengthStats> {
    // 1) 라벨별로 트윗 그룹화
    val grouped = tweets.groupBy { tweet -> tweet.label }

    // 2) 그룹별로 길이 평균 계산
    return grouped.mapValues { (_, groupTweets) ->
        val lengthPairs: List<Pair<Int, Int>> = groupTweets.map { tweet ->
            val charLength = tweet.text.length
            val tokenCount = tokenize(tweet.text).size
            charLength to tokenCount
        }

        val avgChars = lengthPairs.map { it.first }.average()
        val avgTokens = lengthPairs.map { it.second }.average()

        LengthStats(
            avgChars = avgChars,
            avgTokens = avgTokens
        )
    }
}

/**
 * 특정 라벨에서 많이 등장하는 단어 상위 N개 계산.
 */
fun findTopWordsByLabel(
    tweets: List<TweetRecord>,
    label: Label,
    topN: Int
): List<Pair<String, Int>> {
    return tweets
        .asSequence()
        .filter { tweet -> tweet.label == label }
        .flatMap { tweet ->
            tokenize(tweet.text).asSequence()
        }
        .filter { token ->
            token.length > 2      // 너무 짧은 단어는 제외
        }
        .groupingBy { token -> token }
        .eachCount()
        .entries
        .sortedByDescending { entry -> entry.value }
        .take(topN)
        .map { entry -> entry.key to entry.value }
}

/**
 * 텍스트 관련 통계(길이, 단어 분포)를 출력.
 */
fun printTextStats(tweets: List<TweetRecord>) {
    println("==========================================")
    println("[3] 텍스트 특성")
    println("==========================================")

    // 1) 길이 통계
    val lengthStatsByLabel = calcLengthStatsByLabel(tweets)

    if (lengthStatsByLabel.isEmpty()) {
        println("- 데이터가 없어서 텍스트 통계를 계산할 수 없습니다.")
        println()
        return
    }

    println("- 라벨별 평균 길이:")

    lengthStatsByLabel.forEach { (label, stats) ->
        println(
            "  • ${label.toKoreanName()} : " +
                    "문자 길이 평균 = %.1f, 토큰 수 평균 = %.1f".format(
                        stats.avgChars,
                        stats.avgTokens
                    )
        )
    }

    println()

    // 2) 단어 분포
    val negativeTopWords = findTopWordsByLabel(
        tweets = tweets,
        label = NEGATIVE_LABEL,
        topN = 20
    )

    val positiveTopWords = findTopWordsByLabel(
        tweets = tweets,
        label = POSITIVE_LABEL,
        topN = 20
    )

    println("- 부정/긍정 라벨별 상위 단어 Top 20")

    println("  • 부정(0) 상위 단어:")
    negativeTopWords.forEach { (word, count) ->
        println("    - $word : $count")
    }

    println("  • 긍정(4) 상위 단어:")
    positiveTopWords.forEach { (word, count) ->
        println("    - $word : $count")
    }

    println()
    println("→ 두 감정에서 공통적으로 자주 등장하는 단어와, 한쪽에만 많이 등장하는 단어를 비교하며 모델 피처 아이디어를 얻을 수 있다.")
    println()
}

// =====================================================================
// 8. main – 전체 실행 흐름
// =====================================================================

/**
 * 프로그램 진입점.
 *
 * 사용법:
 *  - 첫 번째 인자: CSV 파일 경로 (필수)
 *  - 두 번째 인자: 최대 로우 수 (선택, 기본 200000)
 *
 * 예시:
 *  java -jar sentiment140-analysis.jar training.1600000.processed.noemoticon.csv 200000
 */
fun main(args: Array<String>) {
    if (args.isEmpty()) {
        println("사용법: java -jar sentiment140-analysis.jar <csv-파일-경로> [maxRows]")
        println("예시: java -jar sentiment140-analysis.jar training.1600000.processed.noemoticon.csv 200000")
        return
    }

    val csvPath = args[0]
    val maxRows: Int? = if (args.size >= 2) {
        args[1].toIntOrNull()
    } else {
        200_000  // 기본값: 20만 행만 사용 (메모리/시간 고려)
    }

    println("==========================================")
    println("Sentiment140 감정 분석 – 전처리 및 탐색")
    println("==========================================")
    println("- 파일 경로: $csvPath")
    println("- 최대 로우 수: ${maxRows ?: "전체"}")
    println()

    // 1) 데이터 로드
    val tweets: List<TweetRecord> = loadTweetsFromFile(
        path = csvPath,
        maxRows = maxRows
    )

    println("데이터 로드 완료: ${tweets.size}개 트윗")
    println()

    // 2) 감정 분포 분석
    printLabelDistribution(tweets)

    // 3) 사용자 활동 패턴 분석
    printUserStats(tweets, topN = 10)

    // 4) 텍스트 특성 분석
    printTextStats(tweets)

    println("분석 종료.")
}
