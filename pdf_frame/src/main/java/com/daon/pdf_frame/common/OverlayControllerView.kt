package com.daon.pdf_frame.common

import android.app.AlertDialog
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import android.os.Build
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.AttributeSet
import android.util.Base64
import android.util.DisplayMetrics
import android.util.Log
import android.util.Size
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import androidx.core.view.children
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import com.daon.pdf_frame.R
import com.daon.pdf_frame.data.ATTACHMENT_EVENT_TYPE
import com.daon.pdf_frame.data.Attachment
import com.daon.pdf_frame.data.AttachmentPPCEventInfo
import com.daon.pdf_frame.data.Component
import com.daon.pdf_frame.data.ConstraintsInComponent
import com.daon.pdf_frame.data.ConstraintsInPage
import com.daon.pdf_frame.data.ConstraintsManager
import com.daon.pdf_frame.data.ControlInfo
import com.daon.pdf_frame.data.CtrlInfo
import com.daon.pdf_frame.data.CtrlLog
import com.daon.pdf_frame.data.DOAttachmentType
import com.daon.pdf_frame.data.DOControlType
import com.daon.pdf_frame.data.DocInfo
import com.daon.pdf_frame.data.MoveToPage
import com.daon.pdf_frame.data.OverlayControlPool
import com.daon.pdf_frame.data.OverlayInfo
import com.daon.pdf_frame.data.OverlayManager
import com.daon.pdf_frame.data.PageTpl
import com.daon.pdf_frame.data.PdfOverlayControl
import com.daon.pdf_frame.data.SearchLineInfo
import com.daon.pdf_frame.data.SectionInComponent
import com.daon.pdf_frame.data.SizePt
import com.daon.pdf_frame.data.TreeItem
import com.daon.pdf_frame.interface_class.ChangeTextSizeFromPageSize
import com.google.gson.Gson
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mariuszgromada.math.mxparser.*
import kotlin.collections.iterator
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class OverlayControllerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {
    private lateinit var lifecycleOwner: LifecycleOwner
    var overlayManager: OverlayManager? = null
    var constraintsManager: ConstraintsManager? = null
    private var ppcList:MutableMap<String, PdfOverlayControl> = mutableMapOf()
    var ppcEvent: MutableSharedFlow<CtrlLog>? = null
    var sizeContainer: Size = Size(0, 0)
    private val controlPool = OverlayControlPool()
    private var curPageTpl: PageTpl? = null
    private var constraintsCtrlInPage: ConstraintsInPage? = null
    private var curPageNum: Int = 0 //현재 페이지 번호
    var curPdfPageNum:Int = 0 //현재 페이지에 적용된 pdf페이지 번호
    private var userId:String = "dide"
    private val listSearchResult:MutableList<SearchLineInfo> = mutableListOf()
    private val listSearchResultCtrl:MutableList<DO_SearchResultBox> = mutableListOf()
    private val SNAP_RANGE = 20.dp

    private val listRadioGroup: MutableList<RadioGroup> = mutableListOf()

    var listenerRequestCameraOpen: ((DO_EditableCameraBox)-> Unit)? = null
    var listenerRequestGalleryOpen: ((DO_EditableCameraBox)-> Unit)? = null
    var listenerSetNACircleSlash: ((List<TreeItem>)-> Unit)? = null
    var listenerMovetoPage: ((Int)-> Unit)? = null


    fun bindViewModel(owner: ViewModelStoreOwner, lifecycleOwner: LifecycleOwner, userId:String) {
        this.lifecycleOwner = lifecycleOwner
        this.userId = userId
    }

    private fun findTypeFromView(view: View): DOControlType? {
        return when (val tag = view.tag) {
            is ControlInfo -> tag.type
            else -> null
        }
    }

    fun loadControlleresOnPage(pageNo: Int, listSearchResult:List<SearchLineInfo>){
        //removeAllViews()
        for (child in children) {
            val info = child.tag as? ControlInfo ?: continue
            val type = findTypeFromView(child) ?: continue
            controlPool.release(type, child)
        }
        removeAllViewsInLayout()

        remove(pageNo)

        curPageNum = pageNo + 1

        var overlayInfoTemp: OverlayInfo? = null
        if(overlayManager!=null && overlayManager!!.isInitialized) {
            overlayInfoTemp = overlayManager!!.require()
        }
        overlayInfoTemp?.let{ template ->
            for(tpt in template.pages) {
                if (tpt.page-1 == pageNo) {
                    curPageTpl = tpt
                    break
                }
            }
        }

        curPageTpl?.let { pageTpl ->
            constraintsCtrlInPage = constraintsManager?.getPageInfo(pageTpl.constraintPageNo)
        }

        setListSearchResult(listSearchResult)

        loadControls(width, height)
    }

    private fun setListSearchResult(listSearchResult:List<SearchLineInfo>){
        this.listSearchResult.clear()
        if(curPdfPageNum<=0) return
        for (search in listSearchResult){
            if (search.page == curPdfPageNum) {
                this.listSearchResult.add(search)
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        setSizeChangedControls(w, h)
    }

    private fun setSizeChangedControls(layoutWidth:Int, layoutHeight:Int){
        sizeContainer = Size(layoutWidth, layoutHeight)

        curPageTpl?.let { pageTpl ->
            val listCtrl = pageTpl.components
            val pagesize = SizePt(pageTpl.width, pageTpl.height)

            var isChangeSized = false
            for (ctrlInfo in listCtrl) {
                findControllerWithControlId(ctrlInfo.id)?.let { ctrl ->
                    setSizeChangedControl(ctrlInfo, pagesize, ctrl)
                    isChangeSized = true
                }
            }

            pageTpl.attachments?.let {
                for(attachment in it) {
                    findControllerWithControlId(attachment.id)?.let { ctrl ->
                        setSizeChangedControl(attachment, pagesize, ctrl)
                        isChangeSized = true
                    }
                }
            }
            if (isChangeSized) postInvalidateOnAnimation()
        }

        for (index in 0 until listSearchResult.size){
            val ctrl = listSearchResultCtrl[index]
            val searchLineInfo = listSearchResult[index]
            setSizeChangedControl(searchLineInfo, ctrl)
        }
    }

    private fun findControllerWithControlId(controlId: String) : View?{
        for(ctrl in children){
            val curCI = ctrl.tag as ControlInfo
            if(curCI.id == controlId) return ctrl
        }
        return null
    }

    private fun setSizeChangedControl(component: Component,
                                      pageSize: SizePt,
                                      controller: View): RectF {
        controller.apply {
            val containerWidth = sizeContainer.width.toDouble()
            val containerHeight = sizeContainer.width.toDouble()*pageSize.h/pageSize.w

            val xpos = pdfToScreen(pageSize.w, containerWidth, component.x)
            val ypos = pdfToScreen(pageSize.h, containerHeight, component.y)
            val width = pdfToScreen(pageSize.w, containerWidth, component.width)
            val height = pdfToScreen(pageSize.h, containerHeight, component.height)

            val params = LayoutParams(
                width.toInt(), // width(px)
                height.toInt()  // height(px)
            )

            params.leftMargin = xpos.toInt()
            params.topMargin = ypos.toInt()

            layoutParams = params

            if (controller is ChangeTextSizeFromPageSize) {
                val tv = controller as ChangeTextSizeFromPageSize
                var containerWidth = sizeContainer.width.toDouble()
                val metrics = resources.displayMetrics
                val orientation = resources.configuration.orientation
                if (orientation == Configuration.ORIENTATION_PORTRAIT)
                    containerWidth = min(metrics.widthPixels.toDouble(), metrics.heightPixels.toDouble())
                else
                    containerWidth = max(metrics.widthPixels.toDouble(), metrics.heightPixels.toDouble())
                val containerHeight = containerWidth * (pageSize.h / pageSize.w)

                tv.changeTextSize(containerHeight)
            }
            return RectF(xpos, ypos, xpos+width, ypos+height)
        }
    }

    private fun setSizeChangedControl(searchLineInfo: SearchLineInfo, controller: View):RectF{
        controller.apply {
            val containerWidth = sizeContainer.width.toDouble()
            val containerHeight = sizeContainer.width.toDouble()*searchLineInfo.pageHeight/searchLineInfo.pageWidth

            val xpos = pdfToScreen(searchLineInfo.pageWidth.toDouble(), containerWidth, searchLineInfo.x.toDouble())
            val ypos = pdfToScreen(searchLineInfo.pageHeight.toDouble(), containerHeight, searchLineInfo.y.toDouble())
            val width = pdfToScreen(searchLineInfo.pageWidth.toDouble(), containerWidth, searchLineInfo.width.toDouble())
            val height = pdfToScreen(searchLineInfo.pageHeight.toDouble(), containerHeight, searchLineInfo.height.toDouble())

            val params = LayoutParams(
                width.toInt(), // width(px)
                height.toInt()  // height(px)
            )

            params.leftMargin = xpos.toInt()
            params.topMargin = ypos.toInt()

            layoutParams = params

            return RectF(xpos, ypos, xpos+width, ypos+height)
        }
    }

    private fun setSizeChangedControl(mtf: MoveToPage, pageSize: SizePt, controller: View):RectF{
        controller.apply {
            val containerWidth = sizeContainer.width.toDouble()
            val containerHeight = sizeContainer.width.toDouble()*pageSize.h/pageSize.w

            val xpos = pdfToScreen(pageSize.w, containerWidth, mtf.x.toDouble())
            val ypos = pdfToScreen(pageSize.h, containerHeight, mtf.y.toDouble())
            val width = pdfToScreen(pageSize.w, containerWidth, mtf.width.toDouble())
            val height = pdfToScreen(pageSize.h, containerHeight, mtf.height.toDouble())

            val params = LayoutParams(
                width.toInt(), // width(px)
                height.toInt()  // height(px)
            )

            params.leftMargin = xpos.toInt()
            params.topMargin = ypos.toInt()

            layoutParams = params

            return RectF(xpos, ypos, xpos+width, ypos+height)
        }
    }

    private fun setSizeChangedControl(attachment: Attachment,
                                      pageSize: SizePt,
                                      controller: View):RectF{
        controller.apply {
            val containerWidth = sizeContainer.width.toDouble()
            val containerHeight = sizeContainer.width.toDouble()*pageSize.h/pageSize.w

            val xpos = pdfToScreen(pageSize.w, containerWidth, attachment.x.toDouble())
            val ypos = pdfToScreen(pageSize.h, containerHeight, attachment.y.toDouble())
            val width = pdfToScreen(pageSize.w, containerWidth, attachment.width.toDouble())
            val height = pdfToScreen(pageSize.h, containerHeight, attachment.height.toDouble())

            val params = LayoutParams(
                width.toInt(), // width(px)
                height.toInt()  // height(px)
            )

            params.leftMargin = xpos.toInt()
            params.topMargin = ypos.toInt()

            layoutParams = params

            if (controller is ChangeTextSizeFromPageSize) {
                val tv = controller as ChangeTextSizeFromPageSize
                var containerWidth = sizeContainer.width.toDouble()
                val metrics = resources.displayMetrics
                val orientation = resources.configuration.orientation
                if (orientation == Configuration.ORIENTATION_PORTRAIT)
                    containerWidth = min(metrics.widthPixels.toDouble(), metrics.heightPixels.toDouble())
                else
                    containerWidth = max(metrics.widthPixels.toDouble(), metrics.heightPixels.toDouble())
                val containerHeight = containerWidth * (pageSize.h / pageSize.w)
                tv.changeTextSize(containerHeight)
            }

            return RectF(xpos, ypos, xpos+width, ypos+height)
        }
    }

    private fun changePosAndSizeAttachmentCtrlInPage(pageSize: SizePt, ctrl:View, pageNo: Int, ctrlId:String):Attachment?{
        val containerWidth = sizeContainer.width.toDouble()
        val containerHeight = sizeContainer.width.toDouble()*pageSize.h/pageSize.w

        var cx = ctrl.x.toDouble()
        if (cx<0) cx = 0.0
        var cy = ctrl.y.toDouble()
        if (cy<0) cy = 0.0

        val xpos = screenToPdf(pageSize.w, containerWidth, cx)
        val ypos = screenToPdf(pageSize.h, containerHeight, cy)
        val width = screenToPdf(pageSize.w, containerWidth, ctrl.width.toDouble())
        val height = screenToPdf(pageSize.h, containerHeight, ctrl.height.toDouble())

        Log.d("test", "listenerChangeLayout(pageNum=${pageNo}, ctrlId=${ctrlId}, x=${xpos}, y=${ypos}, w=${width}, h=${height}) containerWidth=${containerWidth}")

        return overlayManager?.changePosAndSizeAttachmentCtrlInPage(
            pageNo,
            ctrlId,
            xpos,
            ypos,
            width,
            height)
    }

    private fun loadControls(layoutWidth:Int, layoutHeight:Int){
        sizeContainer = Size(layoutWidth, layoutHeight)
        curPageTpl?.let { pageTpl ->
            val listCtrl = pageTpl.components
            val pagesize = SizePt(pageTpl.width, pageTpl.height)

            suppressLayout(true)
            for (ctrlInfo in listCtrl) {
                var constraints : ConstraintsInComponent?=null
                constraintsCtrlInPage?.let { constraintsCtrl ->
                    constraints = constraintsCtrl.components.find { it.id == ctrlInfo.id }
                }

                try {

                    when (DOControlType.from(ctrlInfo.type)) {
                        DOControlType.TEXTBOX -> addTextboxOnOverlay(
                            context,
                            ctrlInfo,
                            curPageNum,
                            pagesize,
                            constraints
                        )

                        DOControlType.TEXTBOX_NUM -> addTextboxOnOverlay(
                            context, ctrlInfo, curPageNum, pagesize, constraints,
                            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
                        )

                        DOControlType.TEXTBOX_ML,
                        DOControlType.TEXTBOX_MULTILINE -> addTextboxOnOverlay(
                            context, ctrlInfo, curPageNum, pagesize, constraints,
                            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                        )

                        DOControlType.TEXTBOX_UNUSING -> addTextboxOnOverlay(
                            context, ctrlInfo, curPageNum, pagesize, constraints,
                            InputType.TYPE_CLASS_TEXT, DO_TEXTBOX_TYPE.unusing
                        )

                        DOControlType.TEXTBOX_NAME -> addTextboxOnOverlay(
                            context, ctrlInfo, curPageNum, pagesize, constraints,
                            InputType.TYPE_CLASS_TEXT, DO_TEXTBOX_TYPE.username
                        )

                        DOControlType.TEXTBOX_VERIFIER -> addTextboxOnOverlay(
                            context, ctrlInfo, curPageNum, pagesize, constraints,
                            InputType.TYPE_CLASS_TEXT, DO_TEXTBOX_TYPE.verifier
                        )

                        DOControlType.CHECKBOX -> addCheckboxOnOverlay(
                            context,
                            ctrlInfo,
                            curPageNum,
                            pagesize,
                            constraints
                        )

                        DOControlType.CIRCLESLASH -> addCircleSlashOnOverlay(
                            context,
                            ctrlInfo,
                            curPageNum,
                            pagesize,
                            constraintsManager?.getTreeItem(ctrlInfo.id),
                            constraints
                        )

                        DOControlType.CALENDAR_DATE, DOControlType.CALENDAR_DATETIME, DOControlType.CALENDAR_TIME,
                        DOControlType.CALENDAR -> addCalendarOnOverlay(
                            context,
                            ctrlInfo,
                            curPageNum,
                            pagesize,
                            constraints
                        )

                        DOControlType.SIGNATURE_WORKER,
                        DOControlType.SIGNATURE -> addSignatureboxOnOverlay(
                            context,
                            ctrlInfo,
                            curPageNum,
                            pagesize,
                            constraints
                        )

                        DOControlType.SIGNATURE_VERIFIER -> addSignatureboxOnOverlay(
                            context,
                            ctrlInfo,
                            curPageNum,
                            pagesize,
                            constraints
                        )

                        DOControlType.SATISFACTIONBOX -> addSatisfactionBoxOnOverlay(
                            context,
                            ctrlInfo,
                            curPageNum,
                            pagesize,
                            constraints
                        )

                        DOControlType.BUTTON_OX -> addButtonOXTNOnOverlay(
                            context,
                            ctrlInfo,
                            curPageNum,
                            pagesize,
                            constraints,
                            OXButtonType.OX
                        )

                        DOControlType.BUTTON_OXN -> addButtonOXTNOnOverlay(
                            context,
                            ctrlInfo,
                            curPageNum,
                            pagesize,
                            constraints,
                            OXButtonType.OXN
                        )

                        DOControlType.BUTTON_OXT -> addButtonOXTNOnOverlay(
                            context,
                            ctrlInfo,
                            curPageNum,
                            pagesize,
                            constraints,
                            OXButtonType.OXT
                        )

                        DOControlType.BUTTON_OXTN -> addButtonOXTNOnOverlay(
                            context,
                            ctrlInfo,
                            curPageNum,
                            pagesize,
                            constraints,
                            OXButtonType.OXTN
                        )

                        else -> continue
                    }
                }catch (e: Exception){
                    Log.e("error", "loadControls()->DOControlType, ${e.message}")
                }
            }
            suppressLayout(false)

            pageTpl.attachments?.let {
                for(attachment in it) {
                    when (DOAttachmentType.from(attachment.type)) {
                        DOAttachmentType.TEXT -> addTextboxOnAttachment(context, attachment, curPageNum, pagesize)
                        DOAttachmentType.CAMERA -> addCameraboxOnAttachment(context, attachment, curPageNum, pagesize)
                        DOAttachmentType.AUDITORBOX -> addAuditorBoxOnAttachment(context, attachment, curPageNum, pagesize)
                    }
                }
            }

            constraintsCtrlInPage?.let { constraintsCtrl ->
                constraintsCtrl.movetopage?.let { moveToPages ->
                    addMovetoPageBoxOnOverlay(context, moveToPages, curPageNum, pagesize)
                }

                constraintsCtrl.sections?.let{ sections ->
                    setSectionsInOverlay(context, sections, curPageNum)
                }
            }
        }

        listSearchResultCtrl.clear()
        for (searchResult in listSearchResult) {
            addSearchResultBoxOnOverlay(context, searchResult, curPageNum)
        }
        if (listSearchResult.isNotEmpty()) postInvalidateOnAnimation()

        loadRadioGroupList()
    }

    private fun setSectionsInOverlay(context: Context, sections:List<SectionInComponent>, pageNo: Int){
        sections.forEach { section ->
            if (section.used==false || section.enable==false) {
                section.controls.forEach { ctrl ->
                    for (child in children){
                        val childInfo = child.tag as ControlInfo
                        if (ctrl.id == childInfo.id) {
                            child.isEnabled = false
                            child.refreshDrawableState()
                            child.invalidate()
                            break
                        }
                    }
                }
            }
        }
    }

    private fun loadRadioGroupList() {
        constraintsCtrlInPage?.components?.forEach { component ->
            if(component.groupby?.isNotEmpty() == true)
            {
                val radioGroup = RadioGroup(component.id!!, false, curPageNum, overlayManager!!)

                for (rb in component.groupby) {
                    val ppc = findController(rb.id)
                    if (ppc?.controller is DO_Checkbox) {
                        radioGroup.addCheckbox(ppc.controller)
                    }
                }

                listRadioGroup.add(radioGroup)
            }
        }
    }

    private fun addMovetoPageBoxOnOverlay(context: Context,
                                          moveToPages: List<MoveToPage>,
                                          pageNo: Int,
                                          pageSize: SizePt){
        moveToPages.forEach { mtp->
            val ctrl = controlPool.acquire(
                DOControlType.MOVE_TO_PAGEBOX,
                context
            ) {
                DO_MoveToPageBox(context, mtp.targetPdfPageNo)
            } as DO_MoveToPageBox
            setSizeChangedControl(mtp, pageSize, ctrl)
            addView(ctrl)
            ctrl.setOnClickListener {
                listenerMovetoPage?.invoke(mtp.targetPdfPageNo)
            }
        }
    }

    private fun addCheckboxOnOverlay(context: Context,
                                     component: Component,
                                     pageNo: Int,
                                     pageSize: SizePt,
                                     constraintsInfo : ConstraintsInComponent?=null){
        val ctrl = controlPool.acquire(
            DOControlType.CHECKBOX,
            context
        ) {
            DO_Checkbox(context)
        } as DO_Checkbox
        ctrl.apply {
            bind(component.id)

            isChecked = (component.value == "y")
        }
        addCmponent(component, pageNo, pageSize, DOControlType.CHECKBOX, ctrl)
        ctrl.listenerChecked = { newChecked ->
            val ctrlInfo = ctrl.tag as ControlInfo
            if (ctrl.isRadioButton){
                val radioGroup = listRadioGroup.find { it.controlId == ctrl.radioButtonId }
                radioGroup?.setValue(ctrl)
                val pageTpl = overlayManager?.getPageTpl(pageNo)
                val ctrlLog = CtrlLog(
                    DocInfo(
                        overlayManager?.getOrNull()?.doc?.id ?: "",
                        overlayManager?.getOrNull()?.doc?.publishId ?: "",
                        ctrlInfo.pageNo,
                        pageTpl?.addPageSeq ?:0,
                        pageTpl?.pdfPageNo ?: 0,
                        overlayManager?.getOrNull()?.pwplId ?: ""
                    ),
                    CtrlInfo(
                        ctrlInfo.id,
                        DOControlType.RADIO.value
                    ),
                    userId,
                    null,
                    null,
                    radioGroup?.getValue() ?: ""
                )
                ppcEvent?.tryEmit(ctrlLog)
            }else {
                val value = if (ctrl.isChecked) "y" else "n"
                val pageTpl = overlayManager?.getPageTpl(pageNo)
                val ctrlLog = CtrlLog(
                    DocInfo(
                        overlayManager?.getOrNull()?.doc?.id ?: "",
                        overlayManager?.getOrNull()?.doc?.publishId ?: "",
                        ctrlInfo.pageNo,
                        pageTpl?.addPageSeq?:0,
                        pageTpl?.pdfPageNo ?: 0,
                        overlayManager?.getOrNull()?.pwplId ?: ""
                    ),
                    CtrlInfo(
                        ctrlInfo.id,
                        DOControlType.CHECKBOX.value
                    ),
                    userId,
                    null,
                    null,
                    value
                )
                ppcEvent?.tryEmit(ctrlLog)
                overlayManager?.setValue(ctrlLog.ctrl.id, ctrlLog.doc.pageNo, ctrlLog.value)
            }
        }
    }
    private fun setCheckButton(ctrlId:String, value:String){
        for (ctrl in children) {
            val info = ctrl.tag as ControlInfo
            if (info.id == ctrlId) {
                val ctrl = ctrl as DO_Checkbox
                if (value == "y") {
                    ctrl.isChecked = true
                }else{
                    ctrl.isChecked = false
                }
                break
            }
        }
    }

    private fun addTextboxOnOverlay(context: Context,
                                    component: Component,
                                    pageNo: Int,
                                    pageSize: SizePt,
                                    constraintsInfo : ConstraintsInComponent?=null,
                                    _inputType: Int = InputType.TYPE_CLASS_TEXT,
                                    _textBoxType:DO_TEXTBOX_TYPE = DO_TEXTBOX_TYPE.nomal
    ){
        val ctrl = controlPool.acquire(
            DOControlType.TEXTBOX,
            context
        ) {
            DO_Textbox(context)
        } as DO_Textbox
        ctrl.apply {
            bind(component.id)
            gravity = Gravity.CENTER
            text = component.value
            inputType = _inputType
            textBoxType = _textBoxType

            component.option?.let{ option ->
                when(option){
                    "number" -> {
                        inputType = InputType.TYPE_CLASS_NUMBER or
                                InputType.TYPE_NUMBER_FLAG_DECIMAL or
                                InputType.TYPE_NUMBER_FLAG_SIGNED
                    }
                }
            }

            var containerWidth = sizeContainer.width.toDouble()
            val metrics = resources.displayMetrics
            val orientation = resources.configuration.orientation
            if (orientation == Configuration.ORIENTATION_PORTRAIT)
                containerWidth = min(metrics.widthPixels.toDouble(), metrics.heightPixels.toDouble())
            else
                containerWidth = max(metrics.widthPixels.toDouble(), metrics.heightPixels.toDouble())
            val containerHeight = containerWidth * (pageSize.h / pageSize.w)
            changeTextSize(containerHeight)
        }
        addCmponent(component, pageNo, pageSize, DOControlType.TEXTBOX, ctrl)

        ctrl.lisenerChangeText = { enteredText ->

            val ctrlInfo = ctrl.tag as ControlInfo
            val pageTpl = overlayManager?.getPageTpl(pageNo)
            val ctrlLog = CtrlLog(
                DocInfo(
                    overlayManager?.getOrNull()?.doc?.id ?: "",
                    overlayManager?.getOrNull()?.doc?.publishId ?: "",
                    ctrlInfo.pageNo,
                    pageTpl?.addPageSeq?:0,
                    pageTpl?.pdfPageNo ?: 0,
                    overlayManager?.getOrNull()?.pwplId ?: ""
                ),
                CtrlInfo(
                    ctrlInfo.id,
                    DOControlType.TEXTBOX.value
                ),
                userId,
                null,
                null,
                enteredText
            )
            ppcEvent?.tryEmit(ctrlLog)
            overlayManager?.setValue(ctrlLog.ctrl.id, ctrlLog.doc.pageNo, ctrlLog.value)

            var status:String? = null
            var resultValue: Double = 0.0
            var defaultStatus: String? = null
            try {
                constraintsInfo?.let { constraintsInfo ->
                    constraintsInfo.constraints?.let { constraints ->
                        for (constraint in constraints) {
                            if (constraint.expression == "default") {
                                defaultStatus = constraint.status
                            } else {
                                val valuemap: MutableMap<String, Double> = mutableMapOf()
                                valuemap["value"] = enteredText.toDouble()
                                valuemap.putAll(makeValuemap(constraint.expression))
                                val result = evalExpression(constraint.expression, valuemap)
                                Log.d(
                                    "ConstraintsForTemplate",
                                    "expression:${constraint.expression}, value:${enteredText}, result:${result}"
                                )
                                if (constraint.status == "calculated") {
                                    status = constraint.status
                                    resultValue = result
                                    break
                                } else if (result > 0) {
                                    status = constraint.status
                                    break
                                }
                            }
                        }

                        if (status == null) status = defaultStatus
                    }

                    Log.d("ConstraintsForTemplate", "status = ${status}")
                    constraintsInfo.events?.let { events ->
                        for (event in events) {
                            if (event.onStatus == status) {
                                if (status == "calculated") {
                                    setLinkCtrlFromTextBox(
                                        event.targetId,
                                        resultValue.toString()
                                    )
                                } else {
                                    setLinkCtrlFromTextBox(
                                        event.targetId,
                                        event.targetValue.toString()
                                    )
                                }
                            }
                        }
                    }

                    when (status) {
                        "warning" -> {
                            ctrl.resultStatusType = DO_TEXTBOX_RESULT_STATUS_TYPE.warning
                        }

                        "error" -> {
                            ctrl.resultStatusType = DO_TEXTBOX_RESULT_STATUS_TYPE.error
                        }

                        else -> {
                            ctrl.resultStatusType = DO_TEXTBOX_RESULT_STATUS_TYPE.nomal
                        }
                    }
                }
            }catch (e: Exception){
                Log.e(
                    "ConstraintsForTemplate",
                    "Constraint 처리 실패",
                    e
                )
            }
        }

//        ctrl.setOnClickListener {
//            if (ctrl.isReadOnly) return@setOnClickListener
//            if(ctrlType == DO_TEXTBOX_TYPE.number) {
//                component.option = "number"
//            }
//
//            showInputDialog(context, ctrl.text.toString(), component.option) { enteredText ->
//                ctrl.text = enteredText
//
//                val ctrlInfo = ctrl.tag as ControlInfo
//                val pageTpl = overlayManager?.getPageTpl(pageNo)
//                val ctrlLog = CtrlLog(
//                    DocInfo(
//                        overlayManager?.getOrNull()?.doc?.id ?: "",
//                        overlayManager?.getOrNull()?.doc?.publishId ?: "",
//                        ctrlInfo.pageNo,
//                        pageTpl?.addPageSeq?:0,
//                        pageTpl?.pdfPageNo ?: 0,
//                        overlayManager?.getOrNull()?.pwplId ?: ""
//                    ),
//                    CtrlInfo(
//                        ctrlInfo.id,
//                        DOControlType.TEXTBOX.value
//                    ),
//                    userId,
//                    null,
//                    null,
//                    enteredText
//                )
//                ppcEvent?.tryEmit(ctrlLog)
//                overlayManager?.setValue(ctrlLog.ctrl.id, ctrlLog.doc.pageNo, ctrlLog.value)
//
//                var status:String? = null
//                var resultValue: Double = 0.0
//                var defaultStatus: String? = null
//                try {
//                    constraintsInfo?.let { constraintsInfo ->
//                        constraintsInfo.constraints?.let { constraints ->
//                            for (constraint in constraints) {
//                                if (constraint.expression == "default") {
//                                    defaultStatus = constraint.status
//                                } else {
//                                    val valuemap: MutableMap<String, Double> = mutableMapOf()
//                                    valuemap["value"] = enteredText.toDouble()
//                                    valuemap.putAll(makeValuemap(constraint.expression))
//                                    val result = evalExpression(constraint.expression, valuemap)
//                                    Log.d(
//                                        "ConstraintsForTemplate",
//                                        "expression:${constraint.expression}, value:${enteredText}, result:${result}"
//                                    )
//                                    if (constraint.status == "calculated") {
//                                        status = constraint.status
//                                        resultValue = result
//                                        break
//                                    } else if (result > 0) {
//                                        status = constraint.status
//                                        break
//                                    }
//                                }
//                            }
//
//                            if (status == null) status = defaultStatus
//                        }
//
//                        Log.d("ConstraintsForTemplate", "status = ${status}")
//                        constraintsInfo.events?.let { events ->
//                            for (event in events) {
//                                if (event.onStatus == status) {
//                                    if (status == "calculated") {
//                                        setLinkCtrlFromTextBox(
//                                            event.targetId,
//                                            resultValue.toString()
//                                        )
//                                    } else {
//                                        setLinkCtrlFromTextBox(
//                                            event.targetId,
//                                            event.targetValue.toString()
//                                        )
//                                    }
//                                }
//                            }
//                        }
//
//                        when (status) {
//                            "warning" -> {
//                                ctrl.resultStatusType = DO_TEXTBOX_RESULT_STATUS_TYPE.warning
//                            }
//
//                            "error" -> {
//                                ctrl.resultStatusType = DO_TEXTBOX_RESULT_STATUS_TYPE.error
//                            }
//
//                            else -> {
//                                ctrl.resultStatusType = DO_TEXTBOX_RESULT_STATUS_TYPE.nomal
//                            }
//                        }
//                    }
//                }catch (e: Exception){
//                    Log.e(
//                        "ConstraintsForTemplate",
//                        "Constraint 처리 실패",
//                        e
//                    )
//                }
//            }
//        }

//        ctrl.viewTreeObserver.addOnGlobalLayoutListener {
//            val height = sizeContainer.height
//            if (height > 0) {
//                // 높이에 비례해서 글자 크기 지정 (예: 높이의 40%)
//                val textSize = height * 0.4f
//                ctrl.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize)
//            }
//        }
    }

    private fun makeValuemap(expression: String): MutableMap<String, Double> {

        return runCatching {

            val valuemap: MutableMap<String, Double> = mutableMapOf()

            val regex = Regex("_(.*?)_value")

            val ids = regex.findAll(expression)
                .map { it.groupValues[1] }
                .distinct()
                .toList()

            ids.forEach { id ->

                for (ctrl in children) {

                    val ctrlInfo = ctrl.tag as? ControlInfo ?: continue

                    if (ctrlInfo.id != id) continue

                    if (ctrl is DO_Textbox) {

                        valuemap["_${id}_value"] =
                            ctrl.text.toString().toDoubleOrNull() ?: 0.0
                    }

                    break
                }
            }

            valuemap

        }.onFailure {

            it.printStackTrace()

        }.getOrDefault(mutableMapOf())
    }

    private fun addTextboxOnAttachment(context: Context,
                                       attachment: Attachment,
                                       pageNo: Int,
                                       pageSize: SizePt
    ){
        val ctrl = controlPool.acquire(
            DOControlType.ATTACHMENT_TEXT,
            context
        ) {
            DO_EditableTextBox(context)
        } as DO_EditableTextBox
        ctrl.apply {
            bind(attachment.id)
            setBackgroundResource(R.drawable.border_textview)

            text = attachment.text?:""

            val rc = setSizeChangedControl(attachment, pageSize, ctrl)
            tag = ControlInfo(attachment.id, rc.left, rc.top, rc.width(), rc.height(), pageNo, DOControlType.ATTACHMENT_TEXT,true)

            var containerWidth = sizeContainer.width.toDouble()
            val metrics = resources.displayMetrics
            val orientation = resources.configuration.orientation
            if (orientation == Configuration.ORIENTATION_PORTRAIT)
                containerWidth = min(metrics.widthPixels.toDouble(), metrics.heightPixels.toDouble())
            else
                containerWidth = max(metrics.widthPixels.toDouble(), metrics.heightPixels.toDouble())
            val containerHeight = containerWidth * (pageSize.h / pageSize.w)
            changeTextSize(containerHeight)

            Log.d("test", "attachmentInfo id=${attachment.id} type=${attachment.type} xpos=${attachment.x}, ypos=${attachment.y}, width=${attachment.width}, heigh=${attachment.height}")
            Log.d("test", "addTextboxOnAttachment id=${attachment.id} xpos=${rc.left}, ypos=${rc.top}, width=${rc.width()}, heigh=${rc.height()}")
        }

        ctrl.setOnClickListener {
            showMultiLineInputDialog(context, ctrl.text.toString(), null) { enteredText ->
                ctrl.text = enteredText
                overlayManager?.changeTextAttachmentCtrlInPage(
                    pageNo,
                    attachment.id,
                    enteredText
                )
                val pageTpl = overlayManager?.getPageTpl(pageNo)
                val ctrlLog = CtrlLog(
                    DocInfo(
                        overlayManager?.getOrNull()?.doc?.id ?: "",
                        overlayManager?.getOrNull()?.doc?.publishId ?: "",
                        pageNo,
                        pageTpl?.addPageSeq?:0,
                        pageTpl?.pdfPageNo ?: 0,
                        overlayManager?.getOrNull()?.pwplId ?: ""
                    ),
                    CtrlInfo(
                        attachment.id,
                        attachment.type
                    ),
                    userId,
                    null,
                    null,
                    enteredText
                )
                ppcEvent?.tryEmit(ctrlLog)
            }
        }

        addAttachment(ctrl, pageNo, attachment, pageSize)
    }

    private fun addCameraboxOnAttachment(context: Context,
                                       attachment: Attachment,
                                       pageNo: Int,
                                       pageSize: SizePt
    ){
        val ctrl = controlPool.acquire(
            DOControlType.ATTACHMENT_CAMERA,
            context
        ) {
            DO_EditableCameraBox(context)
        } as DO_EditableCameraBox

        ctrl.apply {
            bind(attachment.id)
            this.listenerRequestCameraOpen = this@OverlayControllerView.listenerRequestCameraOpen
            if (listenerRequestCameraOpen == null) {
                Log.d("event", "OverlayControllerView addCameraboxOnAttachment listenerRequestCameraOpen is null")
            }

            this.listenerRequestGalleryOpen = this@OverlayControllerView.listenerRequestGalleryOpen
            if(listenerRequestGalleryOpen == null){
                Log.d("event", "OverlayControllerView addCameraboxOnAttachment listenerRequestGalleryOpen is null")
            }

            val rc = setSizeChangedControl(attachment, pageSize, ctrl)
            tag = ControlInfo(attachment.id, rc.left, rc.top, rc.width(), rc.height(), pageNo, DOControlType.ATTACHMENT_CAMERA,true)

            Log.d("test", "attachmentInfo id=${attachment.id} type=${attachment.type} xpos=${attachment.x}, ypos=${attachment.y}, width=${attachment.width}, heigh=${attachment.height}")
            Log.d("test", "addCameraboxOnAttachment id=${attachment.id} xpos=${rc.left}, ypos=${rc.top}, width=${rc.width()}, heigh=${rc.height()}")

            if (!attachment.imagePath.isNullOrEmpty()) setFilePath(attachment.imagePath!!)
            //if (!attachment.url.isNullOrEmpty()) setImage(Uri(attachment.url!!))
        }

        ctrl.listenerRequestCameraOpen = listenerRequestCameraOpen
        ctrl.listenerRequestGalleryOpen = listenerRequestGalleryOpen

        addAttachment(ctrl, pageNo, attachment, pageSize)
    }

    private fun addAuditorBoxOnAttachment(context: Context,
                                          attachment: Attachment,
                                          pageNo: Int,
                                          pageSize: SizePt
    ){
        val ctrl = controlPool.acquire(
            DOControlType.ATTACHMENT_AUDITOR,
            context
        ) {
            DO_EditableAuditorBox(context)
        } as DO_EditableAuditorBox
        ctrl.apply {
            bind(attachment.id)

            val rc = setSizeChangedControl(attachment, pageSize, ctrl)
            tag = ControlInfo(attachment.id, rc.left, rc.top, rc.width(), rc.height(), pageNo, DOControlType.ATTACHMENT_AUDITOR,true)

            Log.d("test", "attachmentInfo id=${attachment.id} type=${attachment.type} xpos=${attachment.x}, ypos=${attachment.y}, width=${attachment.width}, heigh=${attachment.height}")
            Log.d("test", "addAuditorBoxOnAttachment id=${attachment.id} xpos=${rc.left}, ypos=${rc.top}, width=${rc.width()}, heigh=${rc.height()}")

            attachment.text?.let {
                if (it.isNotEmpty()) setValue(it)
            }

            var containerWidth = sizeContainer.width.toDouble()
            val metrics = resources.displayMetrics
            val orientation = resources.configuration.orientation
            if (orientation == Configuration.ORIENTATION_PORTRAIT)
                containerWidth = min(metrics.widthPixels.toDouble(), metrics.heightPixels.toDouble())
            else
                containerWidth = max(metrics.widthPixels.toDouble(), metrics.heightPixels.toDouble())
            val containerHeight = containerWidth * (pageSize.h / pageSize.w)
            changeTextSize(containerHeight)
        }

        ctrl.listenerChangeValues = { values ->
            overlayManager?.changeTextAttachmentCtrlInPage(
                pageNo,
                attachment.id,
                ctrl.getValue()
            )
            val pageTpl = overlayManager?.getPageTpl(pageNo)

            val ctrlLog = CtrlLog(
                DocInfo(
                    overlayManager?.getOrNull()?.doc?.id ?: "",
                    overlayManager?.getOrNull()?.doc?.publishId ?: "",
                    pageNo,
                    pageTpl?.addPageSeq?:0,
                    pageTpl?.pdfPageNo ?: 0,
                    overlayManager?.getOrNull()?.pwplId ?: ""
                ),
                CtrlInfo(
                    attachment.id,
                    attachment.type
                ),
                userId,
                null,
                null,
                ctrl.getValue()
            )
            ppcEvent?.tryEmit(ctrlLog)
        }

        addAttachment(ctrl, pageNo, attachment, pageSize)
    }

    private fun addAttachment(ctrl: EditableContainerView, pageNo: Int, attachment: Attachment, pageSize: SizePt){
        ctrl.listenerRemove = {
            val valueJson = AttachmentPPCEventInfo(
                ATTACHMENT_EVENT_TYPE.REMOVE.value,
                attachment
            )
            val value = Gson().toJson(valueJson)
            overlayManager?.removeAttachmentCtrlInPage(pageNo, attachment.id)

            ctrl.post {
                this.removeView(ctrl)
                this.requestLayout()
                this.postInvalidateOnAnimation()
            }

            val attachmentStr = Gson().toJson(attachment)
            val pageTpl = overlayManager?.getPageTpl(pageNo)
            val ctrlLog = CtrlLog(
                DocInfo(
                    overlayManager?.getOrNull()?.doc?.id ?: "",
                    overlayManager?.getOrNull()?.doc?.publishId ?: "",
                    pageNo,
                    pageTpl?.addPageSeq?:0,
                    pageTpl?.pdfPageNo ?: 0,
                    overlayManager?.getOrNull()?.pwplId ?: ""
                ),
                CtrlInfo(
                    attachment.id,
                    attachment.type
                ),
                userId,
                null,
                null,
                value
            )
            ppcEvent?.tryEmit(ctrlLog)
        }

        ctrl.listenerChangeLayout = {
            val newAttachment = changePosAndSizeAttachmentCtrlInPage(pageSize, ctrl, pageNo, attachment.id)
            newAttachment?.let {
                val valueJson = AttachmentPPCEventInfo(
                    ATTACHMENT_EVENT_TYPE.CHANGE_LAYOUT.value,
                    newAttachment
                )
                val pageTpl = overlayManager?.getPageTpl(pageNo)
                val value = Gson().toJson(valueJson)
                val ctrlLog = CtrlLog(
                    DocInfo(
                        overlayManager?.getOrNull()?.doc?.id ?: "",
                        overlayManager?.getOrNull()?.doc?.publishId ?: "",
                        pageNo,
                        pageTpl?.addPageSeq ?: 0,
                        pageTpl?.pdfPageNo ?: 0,
                        overlayManager?.getOrNull()?.pwplId ?: ""
                    ),
                    CtrlInfo(
                        newAttachment.id,
                        newAttachment.type
                    ),
                    userId,
                    null,
                    null,
                    value
                )
                ppcEvent?.tryEmit(ctrlLog)
            }
        }

        addView(ctrl)
    }

    private fun setLinkCtrlFromTextBox(targetId:String, value:String){
        for (ctrl in children) {
            val info = ctrl.tag as ControlInfo
            if (targetId != info.id)  continue

            when(ctrl){
                is DO_Checkbox -> setRadioGroup(targetId, value)
            }

            break
        }
    }

    private fun setRadioGroup(ctrlId:String, value:String) {
        constraintsCtrlInPage?.components?.let { components ->
            var isRadio = false
            var tartgetId:String? = null
            var groups:MutableList<String> = mutableListOf()
            //라디오버튼 그룹인지 확인
            for (component in components) {
                tartgetId=component.id
                groups.clear()
                if(component.groupby == null) continue
                groups.add(tartgetId!!)
                if (component.id == ctrlId) isRadio = true
                for (item in component.groupby) {
                    groups.add(item.id)
                    if (item.id == ctrlId) isRadio = true
                }
                if (isRadio) break
            }
            //라디오버튼이면 값을 각각 컨트롤러에 배분하고 이벤트를 보냄
            if (isRadio && tartgetId!=null) {
                for ((index, itemId) in groups.withIndex()) {
                    if (index == value.toInt()) setCheckButton(itemId, "y")
                    else setCheckButton(itemId, "n")
                }
            }
        }
    }


    private fun addCircleSlashOnOverlay(context: Context,
                                        component: Component,
                                        pageNo: Int,
                                        pageSize: SizePt,
                                        treeItem: TreeItem?=null,
                                        constraintsInfo : ConstraintsInComponent?=null){
        val ctrl = controlPool.acquire(
            DOControlType.CIRCLESLASH,
            context
        ) {
            DO_CircleSlash(context)
        } as DO_CircleSlash
        ctrl.apply {
            bind(component.id)
            when(component.value) {
                "c" -> state = DO_CircleSlash.State.Cirecle
                "cs" -> state = DO_CircleSlash.State.CircleSliash
                "na" -> state = DO_CircleSlash.State.NA
                else -> state = DO_CircleSlash.State.None
            }
        }
        addCmponent(component, pageNo, pageSize, DOControlType.CIRCLESLASH, ctrl)
        ctrl.stateChangeListener = { state ->
            val ctrlInfo = ctrl.tag as ControlInfo
            var value = "none"

            when(state) {
                DO_CircleSlash.State.Cirecle -> value = "c"
                DO_CircleSlash.State.CircleSliash -> value = "cs"
                DO_CircleSlash.State.NA -> value = "na";
                else -> value = "none"
            }

            if (state == DO_CircleSlash.State.NA) setNACircleSlashChildren(treeItem)

            val pageTpl = overlayManager?.getPageTpl(pageNo)
            val ctrlLog = CtrlLog(
                DocInfo(
                    overlayManager?.getOrNull()?.doc?.id ?: "",
                    overlayManager?.getOrNull()?.doc?.publishId ?: "",
                    ctrlInfo.pageNo,
                    pageTpl?.addPageSeq?:0,
                    pageTpl?.pdfPageNo ?: 0,
                    overlayManager?.getOrNull()?.pwplId ?: ""
                ),
                CtrlInfo(
                    ctrlInfo.id,
                    DOControlType.CIRCLESLASH.value
                ),
                userId,
                null,
                null,
                value
            )

            ppcEvent?.tryEmit(ctrlLog)
            overlayManager?.setValue(ctrlLog.ctrl.id, ctrlLog.doc.pageNo, ctrlLog.value)
        }

        listenerSetNACircleSlash = { list ->
            setNACircleSlash(list, component.id, ctrl)
        }
    }

    private fun setNACircleSlash(list:List<TreeItem>, id:String, ctrl:DO_CircleSlash){
        Log.d("test", "setNACircleSlash")
        list.forEach { treeItem ->
            if (treeItem.id == id) {
                ctrl.state = DO_CircleSlash.State.NA
                return
            }
            treeItem.children?.let { childItems ->
                setNACircleSlash(childItems, id, ctrl)
            }
        }
    }

    private fun setNACircleSlashChildren(treeItem: TreeItem?=null){
        treeItem?.let { item ->
            item.children?.let { list ->
                listenerSetNACircleSlash?.invoke(list)
            }
        }
    }

    private fun addCalendarOnOverlay(context: Context,
                                     component: Component,
                                     pageNo: Int,
                                     pageSize: SizePt,
                                     constraintsInfo : ConstraintsInComponent?=null){
        val ctrl = controlPool.acquire(
            DOControlType.CALENDAR,
            context
        ) {
            DO_Calendar(context)
        } as DO_Calendar
        ctrl.apply {
            bind(component.id)
            setValue(component.value)
            if (!component.option.isNullOrEmpty()){
                format = component.option!!
            }else if(component.type == DOControlType.CALENDAR_DATE.value){
                format = "yyyy.MM.dd"
            }else if(component.type == DOControlType.CALENDAR_TIME.value){
                format = "HH:mm"
            }

            var containerWidth = sizeContainer.width.toDouble()
            val metrics = resources.displayMetrics
            val orientation = resources.configuration.orientation
            if (orientation == Configuration.ORIENTATION_PORTRAIT)
                containerWidth = min(metrics.widthPixels.toDouble(), metrics.heightPixels.toDouble())
            else
                containerWidth = max(metrics.widthPixels.toDouble(), metrics.heightPixels.toDouble())
            val containerHeight = containerWidth * (pageSize.h / pageSize.w)
            changeTextSize(containerHeight)
        }

        addCmponent(component, pageNo, pageSize, DOControlType.CALENDAR, ctrl)
        val pageTpl = overlayManager?.getPageTpl(pageNo)
        ctrl.listenerChangeCalendarValue = { value ->
            val ctrlInfo = ctrl.tag as ControlInfo

            val ctrlLog = CtrlLog(
                DocInfo(
                    overlayManager?.getOrNull()?.doc?.id ?: "",
                    overlayManager?.getOrNull()?.doc?.publishId ?: "",
                    ctrlInfo.pageNo,
                    pageTpl?.addPageSeq?:0,
                    pageTpl?.pdfPageNo ?: 0,
                    overlayManager?.getOrNull()?.pwplId ?: ""
                ),
                CtrlInfo(
                    ctrlInfo.id,
                    DOControlType.CALENDAR.value
                ),
                userId,
                null,
                null,
                value
            )

            ppcEvent?.tryEmit(ctrlLog)
            overlayManager?.setValue(ctrlLog.ctrl.id, ctrlLog.doc.pageNo, ctrlLog.value)
        }
    }

    private fun addSignatureboxOnOverlay(context: Context,
                                         component: Component,
                                         pageNo: Int,
                                         pageSize: SizePt,
                                         constraintsInfo : ConstraintsInComponent?=null){
        val ctrl = controlPool.acquire(
            DOControlType.SIGNATURE,
            context
        ) {
            DO_SignatureBox(context)
        } as DO_SignatureBox
        ctrl.apply {
            bind(component.id)
            if (component.value.contains("data:image/png;base64,")) {
                val bitmap: Bitmap? = decodeBase64ToBitmap(component.value)
                if (bitmap != null) {
                    setImage(bitmap)
                }
            }
        }
        addCmponent(component, pageNo, pageSize, DOControlType.SIGNATURE, ctrl)
        val pageTpl = overlayManager?.getPageTpl(pageNo)
        ctrl.onSignatureSaved = { bitmap ->
            lifecycleOwner.lifecycleScope.launch {
            val value = encodeBitmapToBase64(bitmap)
            val ctrlInfo = ctrl.tag as ControlInfo
            val ctrlLog = CtrlLog(
                DocInfo(
                    overlayManager?.getOrNull()?.doc?.id ?: "",
                    overlayManager?.getOrNull()?.doc?.publishId ?: "",
                    ctrlInfo.pageNo,
                    pageTpl?.addPageSeq?:0,
                    pageTpl?.pdfPageNo ?: 0,
                    overlayManager?.getOrNull()?.pwplId ?: ""
                ),
                CtrlInfo(
                    ctrlInfo.id,
                    DOControlType.SIGNATURE.value
                ),
                userId,
                null,
                null,
                value
            )
            ppcEvent?.tryEmit(ctrlLog)
            overlayManager?.setValue(ctrlLog.ctrl.id, ctrlLog.doc.pageNo, ctrlLog.value)
                }
        }
    }

    private fun addSatisfactionBoxOnOverlay(context: Context,
                                            component: Component,
                                            pageNo: Int,
                                            pageSize: SizePt,
                                            constraintsInfo : ConstraintsInComponent?=null){
        val ctrl = controlPool.acquire(
            DOControlType.SATISFACTIONBOX,
            context
        ) {
            DO_SatisfactionBox(context)
        } as DO_SatisfactionBox
        ctrl.apply {
            bind(component.id)
            when(component.value){
                "good" -> state = DO_SatisfactionBox.State.SATISFIED
                "bad" -> state = DO_SatisfactionBox.State.DISSATISFIED
                else -> state = DO_SatisfactionBox.State.NONE
            }

            listenerState = { newState ->
                state = newState
            }
        }

        addCmponent(component, pageNo, pageSize, DOControlType.SATISFACTIONBOX, ctrl)

        ctrl.stateChangeListener = { state ->
            val ctrlInfo = ctrl.tag as ControlInfo
            var value = ""

            when(state) {
                DO_SatisfactionBox.State.SATISFIED -> value = "good"
                DO_SatisfactionBox.State.DISSATISFIED -> value = "bad"
                else -> value = "na"
            }
            val pageTpl = overlayManager?.getPageTpl(pageNo)

            val ctrlLog = CtrlLog(
                DocInfo(
                    overlayManager?.getOrNull()?.doc?.id ?: "",
                    overlayManager?.getOrNull()?.doc?.publishId ?: "",
                    ctrlInfo.pageNo,
                    pageTpl?.addPageSeq?:0,
                    pageTpl?.pdfPageNo ?: 0,
                    overlayManager?.getOrNull()?.pwplId ?: ""
                ),
                CtrlInfo(
                    ctrlInfo.id,
                    DOControlType.SATISFACTIONBOX.value
                ),
                userId,
                null,
                null,
                value
            )
            ppcEvent?.tryEmit(ctrlLog)
            overlayManager?.setValue(ctrlLog.ctrl.id, ctrlLog.doc.pageNo, ctrlLog.value)
        }
    }

    fun addButtonOXTNOnOverlay(context: Context,
                               component: Component,
                               pageNo: Int,
                               pageSize: SizePt,
                               constraintsInfo : ConstraintsInComponent?=null,
                               oxtnType: OXButtonType){
        val ctrl = controlPool.acquire(
            DOControlType.BUTTON_OXTN,
            context
        ) {
            DO_OXUnifiedControl(context)
        } as DO_OXUnifiedControl
        ctrl.apply {
            bind(component.id, oxtnType, OXUIType.TEXT_CYCLE)
            when(component.value){
                "o" -> setValue("O")
                "x" -> setValue("X")
                "t" -> setValue("T")
                "na" ->setValue("N")
                else -> setValue("")
            }
        }

        addCmponent(component, pageNo, pageSize, DOControlType.BUTTON_OXTN, ctrl)

        ctrl.setOnValueChangeListener { ctrlId, state ->
            val ctrlInfo = ctrl.tag as ControlInfo
            var value = ""

            when(state) {
                "O" -> value = "o"
                "X" -> value = "x"
                "T" -> value = "t"
                "N" -> value = "n"
                else -> value = ""
            }

            val ctrltype = when(oxtnType){
                OXButtonType.OX-> "buttonox"
                OXButtonType.OXN -> "buttonoxn"
                OXButtonType.OXT -> "buttonoxt"
                OXButtonType.OXTN -> "buttonoxtn"
            }
            val pageTpl = overlayManager?.getPageTpl(pageNo)
            val ctrlLog = CtrlLog(
                DocInfo(
                    overlayManager?.getOrNull()?.doc?.id ?: "",
                    overlayManager?.getOrNull()?.doc?.publishId ?: "",
                    ctrlInfo.pageNo,
                    pageTpl?.addPageSeq?:0,
                    pageTpl?.pdfPageNo ?: 0,
                    overlayManager?.getOrNull()?.pwplId ?: ""
                ),
                CtrlInfo(
                    ctrlInfo.id,
                    ctrltype
                ),
                userId,
                null,
                null,
                value
            )
            ppcEvent?.tryEmit(ctrlLog)
            overlayManager?.setValue(ctrlLog.ctrl.id, ctrlLog.doc.pageNo, ctrlLog.value)
        }

    }

    private fun addSearchResultBoxOnOverlay(context: Context,
                                            searchLineInfo: SearchLineInfo,
                                            pageNo: Int){
        val ctrl = controlPool.acquire(
            DOControlType.SEARCH_RESULTBOX,
            context
        ) {
            DO_SearchResultBox(context)
        } as DO_SearchResultBox
        ctrl.apply {
            val rc = setSizeChangedControl(searchLineInfo, ctrl)

            tag = ControlInfo("00000000000000", rc.left, rc.top, rc.width(), rc.height(),
                pageNo, DOControlType.SEARCH_RESULTBOX)
        }
        addView(ctrl)
        listSearchResultCtrl.add(ctrl)
    }

    private fun addCmponent(component: Component,
                            pageNo: Int,
                            pageSize: SizePt,
                            type: DOControlType,
                            controller: View
    ):PdfOverlayControl {
        controller.apply {
            val rc = setSizeChangedControl(component, pageSize, controller)
            tag = ControlInfo(component.id, rc.left, rc.top, rc.width(), rc.height(), pageNo, type)
        }
        addView(controller)

        val ppc = PdfOverlayControl(pageNo, component.id, type, controller);
        ppcList[ppc.id] = ppc
        return ppc
    }

    private fun findController(id:String):PdfOverlayControl?{
        return ppcList[id]
    }

    private fun pdfToScreen(pageSize:Double, screenSize:Double, ctrlSize:Double):Float{
        val result = ctrlSize*screenSize/pageSize
        return result.toFloat()
    }

    private fun screenToPdf(pageSize:Double, screenSize:Double, ctrlSize:Double):Float{
        val result = ctrlSize*pageSize/screenSize
        return result.toFloat()
    }

    fun getScreenSize(context: Context): Pair<Int, Int> {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display
        } else {
            windowManager.defaultDisplay
        }

        val metrics = DisplayMetrics()
        display?.getMetrics(metrics)

        return Pair(metrics.widthPixels, metrics.heightPixels)
    }

    private fun isExist(pageNo:Int):Boolean{
        for ((id, ppc) in ppcList){
            if(ppc.pageNo == pageNo) return true
        }
        return false
    }

    private fun remove(pageNo:Int){
        val removelist = ArrayList<PdfOverlayControl>()
        for ((id, ppc) in ppcList){
            if(ppc.pageNo == pageNo) {
                removelist.add(ppc)
            }
        }

        for (delppc in removelist){
            ppcList.remove(delppc.id)
        }
    }

    fun showMultiLineInputDialog(
        context: Context,
        initialText: String = "",
        option: String? = null,
        onTextEntered: (String) -> Unit
    ) {
        val editText = EditText(context).apply {
            setText(initialText)
            isSingleLine = false
            gravity = Gravity.TOP
            imeOptions = EditorInfo.IME_FLAG_NO_ENTER_ACTION
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            includeFontPadding = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
            setLineSpacing(0f, 1.0f)

            if(option != null) {
                when(option) {
                    "number" -> inputType = InputType.TYPE_CLASS_NUMBER or
                            InputType.TYPE_NUMBER_FLAG_DECIMAL or
                            InputType.TYPE_NUMBER_FLAG_SIGNED
                }
            }

            setSelection(initialText.length)

            // 동적 높이 조절
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) {
                    val lineCount = lineCount
                    val lineHeight = lineHeight
                    val padding = compoundPaddingTop + compoundPaddingBottom
                    val newHeight = lineCount * lineHeight + padding
                    layoutParams?.height = newHeight
                    requestLayout()
                }
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            })
        }

        val dialog = AlertDialog.Builder(context)
            .setTitle("텍스트 입력")
            .setView(editText)
            .setPositiveButton("확인") { _, _ ->
                onTextEntered(editText.text.toString())
            }
            .setNegativeButton("취소", null)
            .create()

        dialog.setOnShowListener {
            editText.requestFocus()
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT)
        }

        dialog.show()
    }

//    fun showLogSubControllersStateInCurrentPage(){
//        Log.d("TAG","============================== controller list stats =================================================")
//        for(ppc in ppcList){
//            Log.d("TAG", "pageNo:${ppc.pageNo} id:${ppc.id} type:${ppc.type}")
//            when(ppc.type) {
//                DOControlType.checkbox -> {
//                    val ctrl: DO_Checkbox = ppc.controller as DO_Checkbox
//                    Log.d("TAG", "CheckBox -> checked:${ctrl.isChecked}")
//                }
//                DOControlType.textbox -> {
//                    val ctrl: TextView = ppc.controller as TextView
//                    Log.d("TAG", "TextBox -> text:${ctrl.text}")
//                }
//
//                DOControlType.circleSlash -> {
//                    val ctrl: DO_CircleSlash = ppc.controller as DO_CircleSlash
//                    var result = "none"
//                    when(ctrl.state) {
//                        DO_CircleSlash.State.Cirecle -> result = "c"
//                        DO_CircleSlash.State.CircleSliash -> result = "cs"
//                        DO_CircleSlash.State.NA -> result = "na"
//                        DO_CircleSlash.State.None -> result = "none"
//                    }
//
//                    Log.d("TAG", "CircleSlash -> state:${result}")
//                }
//                DOControlType.calendar -> {
//                    val ctrl: TextView = ppc.controller as TextView
//                    Log.d("TAG", "Calendar -> text:${ctrl.text}")
//                }
//                DOControlType.signaturebox -> {
//
//                }
//                DOControlType.satisfactionbox -> {
//                    val ctrl: SatisfactionBox = ppc.controller as SatisfactionBox
//                    var result = "none"
//                    when(ctrl.state) {
//                        SatisfactionBox.State.SATISFIED -> result = "만족"
//                        SatisfactionBox.State.DISSATISFIED -> result = "불만"
//                        SatisfactionBox.State.NONE -> result = "none"
//                    }
//                    Log.d("TAG", "SatisfactionBox -> state:${result}")
//                }
//                DOControlType.searchResultBox -> {}
//            }
//        }
//        Log.d("TAG","======================================================================================================")
//    }

    fun decodeBase64ToBitmap(base64DataUri: String): Bitmap? {
        return try {
            // data:image/png;base64, 제거
            val base64Data = base64DataUri.substringAfter("base64,", base64DataUri)
            if (base64Data.isBlank()) return null

            val imageBytes = Base64.decode(base64Data, Base64.DEFAULT)

            val options = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, options)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun encodeBitmapToBase64(
        bitmap: Bitmap,
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG,
        quality: Int = 100,
        withDataUri: Boolean = true
    ): String = withContext(Dispatchers.IO) {

        val outputStream = ByteArrayOutputStream()
        bitmap.compress(format, quality, outputStream)

        val base64 = Base64.encodeToString(
            outputStream.toByteArray(),
            Base64.NO_WRAP
        )

        if (withDataUri) {
            val mimeType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                when (format) {
                    Bitmap.CompressFormat.PNG -> "image/png"
                    Bitmap.CompressFormat.JPEG -> "image/jpeg"
                    Bitmap.CompressFormat.WEBP,
                    Bitmap.CompressFormat.WEBP_LOSSY,
                    Bitmap.CompressFormat.WEBP_LOSSLESS -> "image/webp"
                }
            } else {
                when (format) {
                    Bitmap.CompressFormat.PNG -> "image/png"
                    Bitmap.CompressFormat.JPEG -> "image/jpeg"
                    Bitmap.CompressFormat.WEBP -> "image/webp"
                    else -> {}
                }
            }
            "data:$mimeType;base64,$base64"
        } else {
            base64
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent?): Boolean {
        // isEnabled == false면 하위 뷰로 터치 이벤트 전달 안 함
        return !isEnabled
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean {
        return isEnabled && super.onTouchEvent(event)
    }

    fun evalExpression(expr: String, vars: Map<String, Double>): Double {
        // Argument 리스트 생성
        val arguments = vars.map { (name, value) -> Argument(name, value) }.toTypedArray()

        // Expression 생성 시 Argument 포함
        val expression = Expression(expr, *arguments)

        // 계산
        return expression.calculate()
    }

    /*
    * Attachment 관련 함수
    */

    /** 여러 컨트롤 스냅 맞춤 */
    fun checkSnap(view: EditableContainerView) {
        for (child in children) {
            if (child == view) continue
            if (child !is EditableContainerView) continue

            // X축 스냅 시각 가이드만, 좌표 변경 X
            val diffX = child.x - view.x
            if (abs(diffX) < SNAP_RANGE) {
                // guide line 표시 (예: draw line)만
            }

            // 중앙 정렬 스냅 시각 가이드만
            val centerDiff = (child.x + child.width/2) - (view.x + view.width/2)
            if (abs(centerDiff) < SNAP_RANGE) {
                // guide line 표시만
            }
        }
    }

    fun updateComponentsValue() {
        curPageTpl?.components?.forEach { component ->
            for (ctrl in children) {
                val ctrlInfo = ctrl.tag as ControlInfo

                val radioGroup = listRadioGroup.find { it.controlId == component.id }
                if (radioGroup != null){
                    radioGroup.setValue(component.value)
                }else if (component.id == ctrlInfo.id) {
                    when(DOControlType.from(component.type)) {
                        DOControlType.TEXTBOX -> { val textbox = ctrl as DO_Textbox; textbox.setValue(component.value)}
                        DOControlType.TEXTBOX_NUM -> { val textbox = ctrl as DO_Textbox; textbox.setValue(component.value)}
                        DOControlType.TEXTBOX_ML,
                        DOControlType.TEXTBOX_MULTILINE -> { val textbox = ctrl as DO_Textbox; textbox.setValue(component.value)}
                        DOControlType.TEXTBOX_UNUSING -> { val textbox = ctrl as DO_Textbox; textbox.setValue(component.value)}
                        DOControlType.TEXTBOX_NAME -> { val textbox = ctrl as DO_Textbox; textbox.setValue(component.value)}
                        DOControlType.TEXTBOX_VERIFIER -> { val textbox = ctrl as DO_Textbox; textbox.setValue(component.value)}
                        DOControlType.CHECKBOX -> { val checkbox = ctrl as DO_Checkbox; checkbox.isChecked = (component.value=="y")}
                        DOControlType.CIRCLESLASH -> {
                            val circleslash = ctrl as DO_CircleSlash
                            when(component.value) {
                                "c" -> circleslash.state = DO_CircleSlash.State.Cirecle
                                "cs" -> circleslash.state = DO_CircleSlash.State.CircleSliash
                                "na" -> circleslash.state = DO_CircleSlash.State.NA
                                else -> circleslash.state = DO_CircleSlash.State.None
                            }
                        }
                        DOControlType.CALENDAR_DATE,
                        DOControlType.CALENDAR_TIME,
                        DOControlType.CALENDAR_DATETIME,
                        DOControlType.CALENDAR -> { val calendar = ctrl as DO_Calendar; calendar.setValue(component.value) }
                        DOControlType.SIGNATURE,
                        DOControlType.SIGNATURE_WORKER,
                        DOControlType.SIGNATURE_VERIFIER -> {
                            val sign = ctrl as DO_SignatureBox;
                            if (component.value.contains("data:image/png;base64,")) {
                                val bitmap: Bitmap? = decodeBase64ToBitmap(component.value)
                                if (bitmap != null) {
                                    sign.setImage(bitmap)
                                }
                            }
                        }
                        DOControlType.SATISFACTIONBOX -> { val btn = ctrl as DO_SatisfactionBox; btn.setValue(component.value)}
                        DOControlType.BUTTON_OX -> { val btn = ctrl as DO_OXUnifiedControl; btn.setValue(component.value)}
                        DOControlType.BUTTON_OXN -> {val btn = ctrl as DO_OXUnifiedControl; btn.setValue(component.value)}
                        DOControlType.BUTTON_OXT -> {val btn = ctrl as DO_OXUnifiedControl; btn.setValue(component.value)}
                        DOControlType.BUTTON_OXTN -> {val btn = ctrl as DO_OXUnifiedControl; btn.setValue(component.value)}
                        else -> {}
                    }
                    break
                }
            }
        }
    }

    fun changeEditPageMode(editMode: Boolean){
        for (ctrl in children) {
            if (ctrl is EditableContainerView) {
                ctrl.editMode = editMode
            }
        }
    }

    fun reloadControlers(){
        saveCurrentPositions()

        listRadioGroup.clear()

        for (child in children) {
            val type = findTypeFromView(child) ?: continue
            controlPool.release(type, child)
        }
        removeAllViewsInLayout()

        remove(curPageNum-1)

        curPageTpl?.let { pageTpl ->
            constraintsCtrlInPage = constraintsManager?.getPageInfo(pageTpl.constraintPageNo)
        }

        setListSearchResult(listSearchResult)

        loadControls(width, height)
    }

    private fun saveCurrentPositions() {
        val pageTpl = curPageTpl ?: return
        val pageSize = SizePt(pageTpl.width, pageTpl.height)
        val containerWidth = sizeContainer.width.toDouble()
        val containerHeight = containerWidth * (pageSize.h / pageSize.w)

        for (child in children) {
            if (child is EditableContainerView) {
                val info = child.tag as? ControlInfo ?: continue

                // 1. Attachments 업데이트
                pageTpl.attachments?.find { it.id == info.id }?.apply {
                    x = pdfToScreen(containerWidth, pageSize.w, child.x.toDouble())
                    y = pdfToScreen(containerHeight, pageSize.h, child.y.toDouble())
                    width = pdfToScreen(containerWidth, pageSize.w, child.width.toDouble())
                    height = pdfToScreen(containerHeight, pageSize.h, child.height.toDouble())
                }

                // 2. Components 업데이트 (만약 EditableContainerView를 사용하는 일반 컴포넌트가 있을 경우 대비)
                pageTpl.components.find { it.id == info.id }?.apply {
                    x = pdfToScreen(containerWidth, pageSize.w, child.x.toDouble()).toDouble()
                    y = pdfToScreen(containerHeight, pageSize.h, child.y.toDouble()).toDouble()
                    width = pdfToScreen(containerWidth, pageSize.w, child.width.toDouble()).toDouble()
                    height = pdfToScreen(containerHeight, pageSize.h, child.height.toDouble()).toDouble()
                }
            }
        }
    }

    private val Int.dp get() = this * resources.displayMetrics.density
    private val Float.dp get() = this * resources.displayMetrics.density
}

