package com.procedure.mobile

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.widget.Button
import android.widget.NumberPicker
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.procedure.mobile.network.baseUrl
import com.procedure.mobile.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import java.util.Calendar

fun grantExternalStoragePermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= 23) {
        val need = arrayOf(
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.READ_PHONE_STATE
        )
        for (i in need.indices) {
            if (context.checkSelfPermission(need[i]) != PackageManager.PERMISSION_GRANTED) {
                if (context is Activity) {
                    context.requestPermissions(need, 1)
                }
                return false
            }
        }
    }
    return true
}

fun onRequestPermissionsResultCustom(
    requestCode: Int,
    permissions: Array<String>?,
    grantResults: IntArray
) {
    if (requestCode == 1 && Build.VERSION.SDK_INT >= 23) {
        var isallgranted = true
        for (i in grantResults.indices) {
            if (grantResults[i] != PackageManager.PERMISSION_GRANTED) {
                isallgranted = false
            }
        }
        if (isallgranted) {
        }
    }
}


fun updateMemoDataUrl(memo: String): String {
    val decodedBytes = Base64.getDecoder().decode(memo)
    val decodedXMLString = String(decodedBytes, Charsets.UTF_8)
    val urlReplace = decodedXMLString.replace("http://mpps.khnp.se.hn/", baseUrl)
    return Base64.getEncoder().encodeToString(urlReplace.toByteArray());
}

fun updateMemoDataUrlReverse(memo: String): String {
    val decodedBytes = Base64.getDecoder().decode(memo)
    val decodedXMLString = String(decodedBytes, Charsets.UTF_8)
    val urlReplace = decodedXMLString.replace(baseUrl, "http://mpps.khnp.se.hn/")
    return Base64.getEncoder().encodeToString(urlReplace.toByteArray());
}

val saveComplete = "저장이 완료되었습니다."
val saveFailed = "저장에 실패했습니다."

fun showMessageDialog(context: Context, title: String?, errorMessage: String) {
    val builder = AlertDialog.Builder(context)

    if (title != null)
        builder.setTitle(title)

    builder.setMessage(errorMessage)
    builder.setPositiveButton("확인") { dialog, _ ->
        dialog.dismiss()
    }
    val dialog = builder.create()
    dialog.show()
}

enum class PickerMode {
    TIME_MINUTE,  // 시간:분 선택 모드
    HOUR_ONLY,    // 시간 선택 모드
    HOUR_ONLY_NO_AMPM, // 시간 선택 모드 (AM/PM 없음)
    MINUTE_ONLY   // 분 선택 모드
}

fun showTimePickerDialog(
    context: Context,
    pickerMode: PickerMode,
    is24HourView: Boolean = true,
    onTimeSelected: (hour: Int, minute: Int) -> Unit
) {
    val dialog = Dialog(context)
    dialog.setContentView(R.layout.dialog_time_picker)

    val hourPicker: NumberPicker = dialog.findViewById(R.id.hourPicker)
    val minutePicker: NumberPicker = dialog.findViewById(R.id.minutePicker)
    val amPmPicker: NumberPicker = dialog.findViewById(R.id.amPmPicker)

    val spacer1: View = dialog.findViewById(R.id.spacer1)
    val spacer2: View = dialog.findViewById(R.id.spacer2)

    val hourPickerDecrease: MaterialButton = dialog.findViewById(R.id.hourPickerDecrease)
    val hourPickerIncrease: MaterialButton = dialog.findViewById(R.id.hourPickerIncrease)
    val minutePickerDecrease: MaterialButton = dialog.findViewById(R.id.minutePickerDecrease)
    val minutePickerIncrease: MaterialButton = dialog.findViewById(R.id.minutePickerIncrease)

    // 기본 시간 및 분 설정
    val calendar = Calendar.getInstance()
    val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
    val currentMinute = calendar.get(Calendar.MINUTE)

    // AM/PM picker 설정 (12시간 모드에서만 활성화)
    amPmPicker.minValue = 0
    amPmPicker.maxValue = 1
    amPmPicker.displayedValues = arrayOf("AM", "PM")
    amPmPicker.visibility =
        if (!is24HourView && pickerMode != PickerMode.MINUTE_ONLY && pickerMode != PickerMode.HOUR_ONLY_NO_AMPM) View.VISIBLE else View.GONE

    spacer1.visibility =
        if (!is24HourView && pickerMode != PickerMode.MINUTE_ONLY) View.VISIBLE else View.GONE
    spacer2.visibility = if (pickerMode == PickerMode.TIME_MINUTE) View.VISIBLE else View.GONE

    // 시간 Picker 설정
    if (pickerMode != PickerMode.MINUTE_ONLY) {
        hourPicker.minValue = if (is24HourView) 0 else 1
        hourPicker.maxValue = if (is24HourView) 23 else 12
        hourPicker.value =
            if (is24HourView) currentHour else if (currentHour > 12) currentHour - 12 else currentHour
        hourPicker.visibility = View.VISIBLE
    } else {
        hourPicker.visibility = View.GONE
        hourPickerDecrease.visibility = View.GONE
        hourPickerIncrease.visibility = View.GONE
    }

    // 분 Picker 설정
    if (pickerMode != PickerMode.HOUR_ONLY && pickerMode != PickerMode.HOUR_ONLY_NO_AMPM) {
        minutePicker.minValue = 0
        minutePicker.maxValue = 59
        minutePicker.value = currentMinute
        minutePicker.visibility = View.VISIBLE
    } else {
        minutePicker.visibility = View.GONE
        minutePickerDecrease.visibility = View.GONE
        minutePickerIncrease.visibility = View.GONE
    }

    hourPickerDecrease.setOnClickListener {
        if (hourPicker.value - 5 >= hourPicker.minValue) {
            hourPicker.value -= 5
        } else {
            hourPicker.value = hourPicker.maxValue
        }
        syncTime(hourPicker, minutePicker, is24HourView)
    }

    hourPickerIncrease.setOnClickListener {
        if (hourPicker.value + 5 <= hourPicker.maxValue) {
            hourPicker.value += 5
        } else {
            hourPicker.value = hourPicker.minValue
        }
        syncTime(hourPicker, minutePicker, is24HourView)
    }

    minutePickerDecrease.setOnClickListener {
        if (minutePicker.value - 10 >= 0) {
            minutePicker.value -= 10
        } else {
            minutePicker.value = 50
            // 분이 0보다 작아지면 시간 감소
            if (hourPicker.value - 1 >= hourPicker.minValue) {
                hourPicker.value -= 1
            } else {
                hourPicker.value = hourPicker.maxValue
            }
        }
        syncTime(hourPicker, minutePicker, is24HourView)
    }

    minutePickerIncrease.setOnClickListener {
        if (minutePicker.value + 10 <= 59) {
            minutePicker.value += 10
        } else {
            minutePicker.value = 0
            // 분이 60을 넘으면 시간 증가
            if (hourPicker.value + 1 <= hourPicker.maxValue) {
                hourPicker.value += 1
            } else {
                hourPicker.value = hourPicker.minValue
            }
        }
        syncTime(hourPicker, minutePicker, is24HourView)
    }

    // 다이얼로그의 "Set" 버튼 클릭 리스너
    dialog.findViewById<Button>(R.id.buttonSet).setOnClickListener {
        var selectedHour = hourPicker.value
        val selectedMinute = minutePicker.value

        // 12시간 체계의 경우 AM/PM 고려
        if (!is24HourView && pickerMode != PickerMode.MINUTE_ONLY) {
            if (amPmPicker.value == 1 && selectedHour < 12) {
                selectedHour += 12  // PM일 때는 12를 더해줌
            } else if (amPmPicker.value == 0 && (pickerMode != PickerMode.HOUR_ONLY_NO_AMPM && selectedHour == 12)) {
                selectedHour = 0  // AM일 때는 0시로
            }
        }

        onTimeSelected(selectedHour, selectedMinute)
        dialog.dismiss()
    }

    dialog.show()
}

fun syncTime(hourPicker: NumberPicker, minutePicker: NumberPicker, is24HourView: Boolean) {
    // 시간이 24시간 모드일 경우, 시간과 분을 동기화
    if (is24HourView) {
        if (minutePicker.value == 60) {
            minutePicker.value = 0
            if (hourPicker.value + 1 <= hourPicker.maxValue) {
                hourPicker.value += 1
            } else {
                hourPicker.value = hourPicker.minValue
            }
        } else if (minutePicker.value == -1) {
            minutePicker.value = 59
            if (hourPicker.value - 1 >= hourPicker.minValue) {
                hourPicker.value -= 1
            } else {
                hourPicker.value = hourPicker.maxValue
            }
        }
    }
}

private suspend fun downloadFile(
    fileUrl: String,
    outputFilePath: String
) {
    withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(fileUrl)
            connection = url.openConnection() as HttpURLConnection
            connection.connect()

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw Exception("파일을 찾을 수 없습니다.")
            }

            val inputStream = BufferedInputStream(connection.inputStream)
            val outputStream = FileOutputStream(outputFilePath)

            val data = ByteArray(1024)
            var count: Int

            while (inputStream.read(data).also { count = it } != -1) {
                outputStream.write(data, 0, count)
            }

            outputStream.flush()
            outputStream.close()
            inputStream.close()

        } catch (e: Exception) {
            throw e // 예외를 다시 던짐
        } finally {
            connection?.disconnect() // connection을 안전하게 닫음
        }
    }
}

//fun downloadFiles2(
//    fileUrls: List<String>,
//    outputFilePaths: List<String>,
//    activity: Activity? = null,
//    onDownloadComplete: () -> Unit
//) {
//    CoroutineScope(Dispatchers.IO).launch {
//        withContext(Dispatchers.Main) {
//            if (activity is MasterActivity) {
//                activity.showLoading()
//            } else if (activity is ListFormNoteNewActivity) {
//                activity.showLoading()
//            }
//        }
//
//        try {
//            // async로 비동기 다운로드 작업을 처리
//            fileUrls.forEachIndexed { index, fileUrl ->
//                // 하나라도 실패하면 전체 다운로드 중단
//                downloadFile(fileUrl, outputFilePaths[index])
//            }
//
//            // 모든 다운로드가 완료된 경우
//            withContext(Dispatchers.Main) {
//                if (activity is MasterActivity) {
//                    activity.hideLoading()
//                } else if (activity is ListFormNoteNewActivity) {
//                    activity.hideLoading()
//                }
//
//                onDownloadComplete() // 다운로드 완료 후 콜백 호출
//            }
//        } catch (e: Exception) {
//            withContext(Dispatchers.Main) {
//                if (activity is MasterActivity) {
//                    activity.hideLoading()
//                } else if (activity is ListFormNoteNewActivity) {
//                    activity.hideLoading()
//                }
//
//                if (activity != null) {
//                    showMessageDialog(
//                        activity,
//                        "오류",
//                        "파일을 다운로드하는데 실패했습니다."
//                    )
//                }
//            }
//        }
//    }
//}

var wsUrl = "10.53.0.21:8300"

var isPhone = false
var disconnectMode = false

// 점검지 전용 모드
var onlyCheckMode = false

var syncActivate = true

const val _fontNames =
    "font.fontnames=font1,font2,font3,font4,font5,font6,font7,font8,font9,font10,font11,font12,font13\n";
const val _font1 =
    "font.font1.name=NanumMyeongjo\nfont.font1.url=res://NanumMyeongjo-Regular.ttf\n"
const val _font2 =
    "font.font2.name=NanumMyeongjoBold\nfont.font2.url=res://NanumMyeongjo-Bold.ttf\n"
const val _font3 =
    "font.font3.name=NanumMyeongjoExtraBold\nfont.font3.url=res://NanumMyeongjo-ExtraBold.ttf\n"
const val _font4 =
    "font.font4.name=Noto Sans KR\nfont.font4.url=res://NotoSansKR-Regular.ttf\n"
const val _font5 =
    "font.font5.name=Noto Sans KR Black\nfont.font5.url=res://NotoSansKR-Black.ttf\n"
const val _font6 =
    "font.font6.name=Noto Sans KR ExtraBold\nfont.font6.url=res://NotoSansKR-ExtraBold.ttf\n"
const val _font7 =
    "font.font7.name=Noto Sans KR ExtraLight\nfont.font7.url=res://NotoSansKR-ExtraLight.ttf\n"
const val _font8 =
    "font.font8.name=Noto Sans KR Light\nfont.font8.url=res://NotoSansKR-Light.ttf\n"
const val _font9 =
    "font.font9.name=Noto Sans KR Medium\nfont.font9.url=res://NotoSansKR-Medium.ttf\n"
const val _font10 =
    "font.font10.name=Noto Sans KR SemiBold\nfont.font10.url=res://NotoSansKR-SemiBold.ttf\n"
const val _font11 =
    "font.font11.name=Noto Sans KR Bold\nfont.font11.url=res://NotoSansKR-Bold.ttf\n"
const val _font12 =
    "font.font12.name=Noto Sans KR Thin\nfont.font12.url=res://NotoSansKR-Thin.ttf\n"
const val _font13 =
    "font.font13.name=휴먼명조\nfont.font13.url=res://HMFMM.ttf\n"
const val paramFont =
    _fontNames + _font1 + _font2 + _font3 + _font4 + _font5 + _font6 + _font7 + _font8 + _font9 + _font10 + _font11 + _font12 + _font13

const val _param1 = "viewer.focus_doc_index=0\n"
const val _param2 = "viewer.showtree=true\n"
const val _param3 = "print.alldocument=true\n"
const val _param4 = "global.concatpage=true\n"
const val _param5 = "global.inheritparameter=true\n"
const val _param6 = "viewer.progresscommand=true\n"
const val _param7 = "viewer.exportcommand=true\n"
const val _param8 = "viewer.useractioncommand=true\n"
const val _param9 = "viewer.pagechangecommand=true\n"
const val _param10 = "viewer.reportchangecommand=true\n"
const val _param11 = "eform.inputeventcommand=true\n"
const val _param12 = "ozd.saveall=true\n"
const val _param13 = "comment.clear=false\n"
const val _param14 = "comment.all=true\n"
const val _param14_2 = "comment.all=false\n"
const val _param15 = "viewer.errorcommand=true\n"
const val _param16 = "dialogueflow.display_at_startup=false\n"
const val _param17 = "dialogueflow.speaker=on\n"
const val _param18 = "dialogueflow.microphone=on\n"
const val _param19 = "viewer.autohidethumbnail=false\n"
const val _param20 = "toolbar.addimage=false\n"

const val paramDefault =
    _param1 + _param2 + _param3 + _param4 + _param5 + _param6 + _param7 + _param8 + _param9 + _param10 + _param11 + _param12 + _param13 + _param14 + _param15 + _param16 + _param17 + _param18 + _param19 + _param20

const val paramDefaultWithNoComment =
    _param1 + _param2 + _param3 + _param4 + _param5 + _param6 + _param7 + _param8 + _param9 + _param10 + _param11 + _param12 + _param13 + _param14_2 + _param15 + _param16 + _param17 + _param18 + _param19 + _param20

fun AppCompatActivity.toast(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

fun AppCompatActivity.showMessage(title: String, message: String) {
    AlertDialog.Builder(this)
        .setTitle(title)
        .setMessage(message)
        .setPositiveButton("확인", null)
        .show()
}

fun Fragment.toast(message: String) {
    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
}

fun Fragment.showMessage(title: String, message: String) {
    AlertDialog.Builder(requireContext())
        .setTitle(title)
        .setMessage(message)
        .setPositiveButton("확인", null)
        .show()
}