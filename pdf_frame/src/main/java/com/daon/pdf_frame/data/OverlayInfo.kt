package com.daon.pdf_frame.data

import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PointF
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.round

/**
 * assets/template.json 의 사항을 기반으로 모델 형성함
 */
//data class Template(
//    val version: String,
//    val useBox: UseBox,                // CropBox 권장
//    val fitPolicy: FitPolicy,          // contain 권장
//    val pages: List<PageTpl>,          // 최소 3장 이상
//    val meta: Map<String, Any>? = null // 선택
//)

val DOT_NUMBER = 100f //델타바이너리 변환 시 소수점 몇자리까지 기록 할 때 사용 100이면 2자리, 1000이면 3자리...

data class OverlayInfo(
    var createDate: String?, // 원장 가져와서 시작한 날짜
    var updateDate: String?, // 최종 서식화된 사항 저장된 시간
    var startDate: String?, // 템플레이트 검수 시작 (임의)
    var endDate: String?,// 템플레이트 검수 완료 (임의)
    var logVersion: Int, ////수정 버전-문서를 열고 수정할때마다 버전업 (사용처는 안드로이드 <TimeStamp 로그 기록 위한 값>)
    var doc: Document?,
    val department: String,
    val pdfInfo:PdfInfo?,
    var addPageSeq: Int=0, //페이지 추가 삭제를 위한 페이지 시퀀스
    var attachmentsSeq: Int=0, //attachment 컨포넌트 추가를 위한 시퀀스 (id생성에 사용)
    var pages: MutableList<PageTpl>, // 최소 3장 이상
    var removePages: MutableList<PageTpl>?=null, // pages에서 삭제된 페이지 정보
    var pwplId:String? = null //발전소코드
)

data class Document(
    val id: String?, // 문서 id
    val publishId: String?, // 문서 사용 id
    val name: String?, //"주기-2345A || 정기-2345A (default '')" // 예측범위 (실데이터로 대략 이렇게 들어온다고 가정)
    val doc_type: String? //"주기 || 정기", // 문서 유형 W / P)
)


data class PageTpl(
    var page:Int,
    var pdfPageNo:Int=-1,
    var constraintPageNo:Int=-1,
    var addPageSeq: Int=0, //페이지 추가 시 OverlayInfo.addPagSeq++ 하고 이값을 넣는다.
    val width: Double,
    val height: Double,
    val isChange: String,
    val components: List<Component>,
    var pageDataSeq: Long = 0, //path.id 를 만들기 위한 시퀀스 넘버
    var pathData: MutableList<PathDeltaData>? = null,
    var attachments: MutableList<Attachment>? = null,
    var removeDate: String? = null //페이지 삭제된 날짜
)

/**
 * rectPt: [x, y, w, h] (pt, 좌하원점, 회전0 기준)
 * type: "text" | "number" | "checkbox"
 * 각 오버레이 컴포넌트를 그리는 좌표 체계
 */

data class Component(
    val id: String,
    val id_key: String?=null,
    var input_time: String?=null,
    val type: String,
    var x: Double,
    var y: Double,
    var width: Double,
    var height: Double,
    var value: String,
    var option: String? = null
)


data class Attachment(
    var id:String,
    var type:String,
    var url:String?,
    var imagePath:String?,
    var text:String?,
    var x:Float,
    var y:Float,
    var width:Float,
    var height:Float
)

/** 간단 액션: set(field, value) */
//data class Action(
//    val action: String,                // "set"
//    val field: String,
//    val value: Any?
//)

/** 규칙: trigger 값 변경 시 expr 평가 → then/else 액션 적용 */
//data class Rule(
//    val trigger: List<String>,
//    val expr: Expr,
//    val then: List<Action>? = null,
//    val else_: List<Action>? = null
//) {
//    // JSON 키 "else"를 그대로 쓰고 싶다면 @SerializedName("else") val else_: ...
//}

/**
 * DSL 표현식(단일 클래스, Nullable 필드로 표현)
 *  - 논리: op="and"/"or" (args), op="not" (arg)
 *  - 비교: op="<" "<=" ">" ">=" "==" (left,right)
 *  - 범위: op="between" (field,min,max,inclusive)
 */
//data class Expr(
//    val op: String,
//    val args: List<Expr>? = null,      // and/or
//    val arg: Expr? = null,             // not
//    val left: Term? = null,            // 비교 연산 좌변
//    val right: Term? = null,           // 비교 연산 우변
//    val field: String? = null,         // between 전용
//    val min: Double? = null,
//    val max: Double? = null,
//    val inclusive: Boolean? = null
//)

/** 비교 항(term): 필드 참조 또는 상수 */
//data class Term(
//    val field: String? = null,
//    val const: Double? = null
//)

data class PdfInfo(
    val totalPages: Int,
    val canvasWidth: Double,
    val canvasHeight: Double
)

/**
 * PathData, PathDeltaData
 * id -> 각 페이지 별로 따로 카운트
 * points -> 좌표 리스트 (PathData:x,y좌표 -> PathDeltaData:델타 좌표)
 * 지우개 id값이 있고 points.size, color, strokeWidth 값이 0인 경우 지우개로 간주
**/

data class PathData(
    val id:UInt,
    val points: List<PointF>, // Path를 구성하는 점 목록
    val color: Int,
    val strokeWidth: Float
)


data class PathDeltaData(
    val id: UInt,
    val points: List<Short>, // [dx, dy, dx, dy, ...]
    val color: Int,
    val strokeWidth: Float
)


data class StrokeData(
    val id: UInt,
    val path: Path,
    val paint: Paint
)

fun StrokeData.toPathData(): PathData {
    val points = mutableListOf<PointF>()
    val pm = PathMeasure(path, false)

    val coords = FloatArray(2)

    if (pm.length > 0f) {
        // 첫 점
        pm.getPosTan(0f, coords, null)
        points.add(PointF(coords[0], coords[1]))

        val step = 1f
        var distance = step

        while (distance < pm.length) {
            pm.getPosTan(distance, coords, null)
            points.add(PointF(coords[0], coords[1]))
            distance += step
        }

        // 마지막 점
        pm.getPosTan(pm.length, coords, null)
        points.add(PointF(coords[0], coords[1]))
    }

    return PathData(
        id,
        points = points,
        color = paint.color,
        strokeWidth = paint.strokeWidth
    )
}

//fun List<StrokData>.toPathDataList(): List<PathData> =
//    this.map { it.toPathData() }

fun PathData.toStrokeData(): StrokeData {
    val path = Path().apply {
        if (points.isNotEmpty()) {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }
    }

    val paint = Paint().apply {
        color = this@toStrokeData.color
        strokeWidth = this@toStrokeData.strokeWidth
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }

    return StrokeData(id, path, paint)
}

//fun List<PathData>.toPathPaintList(): List<StrokData> =
//    this.map { it.toPair() }

fun PageTpl.copyDeep(): PageTpl {
    return PageTpl(
        page = page,
        pdfPageNo = pdfPageNo,
        width = width,
        height = height,
        isChange = isChange,
        components = components.map { it.copy() },
        pageDataSeq = pageDataSeq,
        pathData = pathData?.map { it.copy() }?.toMutableList(),
        attachments = attachments?.map { it.copy() }?.toMutableList()
    )
}

fun int32ToInt16x2(v: Int): ShortArray {
    val low = (v and 0xFFFF).toShort()
    val high = ((v ushr 16) and 0xFFFF).toShort()
    return shortArrayOf(low, high)
}

fun int16x2ToInt32(low: Short, high: Short): Int {
    return ((high.toInt() and 0xFFFF) shl 16) or
            (low.toInt() and 0xFFFF)
}

fun PathData.toDelta(): PathDeltaData {
    if (points.isEmpty()) {
        return PathDeltaData(id, emptyList(), color, strokeWidth)
    }

    val shorts = mutableListOf<Short>()

    // 첫 포인트 (absolute)
    var prevX = round(points[0].x * DOT_NUMBER).toInt()
    var prevY = round(points[0].y * DOT_NUMBER).toInt()

    int32ToInt16x2(prevX).forEach { shorts.add(it) }
    int32ToInt16x2(prevY).forEach { shorts.add(it) }

    // delta points
    for (i in 1 until points.size) {
        val x = round(points[i].x * DOT_NUMBER).toInt()
        val y = round(points[i].y * DOT_NUMBER).toInt()

        shorts.add((x - prevX).toShort())
        shorts.add((y - prevY).toShort())

        prevX = x
        prevY = y
    }

    return PathDeltaData(
        id,
        points = shorts,
        color = color,
        strokeWidth
    )
}



fun PathDeltaData.toPathData(): PathData {
    if (points.size < 4) {
        return PathData(id,emptyList(), color, strokeWidth)
    }

    val restored = mutableListOf<PointF>()

    // 첫 포인트 복원
    var idx = 0
    var x = int16x2ToInt32(points[idx], points[idx + 1]); idx += 2
    var y = int16x2ToInt32(points[idx], points[idx + 1]); idx += 2

    restored.add(PointF(x / DOT_NUMBER, y / DOT_NUMBER))

    // delta 누적
    while (idx + 1 < points.size) {
        x += points[idx].toInt()
        y += points[idx + 1].toInt()
        idx += 2

        restored.add(PointF(x / DOT_NUMBER, y / DOT_NUMBER))
    }

    return PathData(
        id,
        points = restored,
        color = color,
        strokeWidth = strokeWidth
    )
}

fun PathDeltaData.toStrokeData(): StrokeData {
    return this
        .toPathData()
        .toStrokeData()
}

fun List<PathDeltaData>.toStrokeDataList(): List<StrokeData> {
    return this.map { it.toStrokeData() }
}

fun StrokeData.toPathDelta(): PathDeltaData {
    return this
        .toPathData()
        .toDelta()
}

fun List<StrokeData>.toPathDeltaList(): List<PathDeltaData> {
    return this.map { it.toPathDelta() }
}

fun PathDeltaData.toString0(): String{
    return "{\"id\":$id,\"points\":$points,\"color\":$color,\"strokeWidth\":$strokeWidth}"
}

fun nowKorea(dataTimeFormat: String = "yyyy-MM-dd'T'HH:mm:ss.SSS"): String {
    val formatter = DateTimeFormatter.ofPattern(dataTimeFormat)
    return LocalDateTime.now(ZoneId.of("Asia/Seoul")).format(formatter)
}