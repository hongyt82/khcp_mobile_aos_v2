package com.daon.pdf_frame.data

data class ConstraintsForTemplate (
    val pages: List<ConstraintsInPage>,
    val treelist: List<TreeItem>?
)

data class ConstraintsInPage (
    val constraintPageNo: Int,
    val components: List<ConstraintsInComponent>,
    val dialoges: List<DialogInComponent>?=null,
    val sections: List<SectionInComponent>?=null,
    val qr_dialoges: List<QRDialogInComponent>?=null,
    val movetopage: List<MoveToPage>?=null
)

data class MoveToPage(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val targetPdfPageNo: Int
)

data class ConstraintsInComponent (
    val id: String?,
    val constraints: List<ConstraintInfo>?,
    val events: List<EventInfo>?,
    val groupby: List<ControllInfo>?,
    val groupName: String?
)

data class ConstraintInfo(
    val expression: String,
    val status: String
)

data class EventInfo(
    val onStatus:String,
    val targetId: String,
    val targetValue: String?
)

data class ControllInfo(
    val id: String,
    val type: String,
    var value: String="",
    val title: String?=null,
    val options: List<DialogControlOption>?=null,
    val unit: String?=null
)

data class DialogInComponent(
    val sectionId:String?, //컬럼 Id
    val title: String?,
    val tabs: List<DialogTab>
)

data class  DialogTab(
    val sectionId:String?,
    val title: String?,
    val columnes: List<DialogColumn>
)

data class DialogColumn(
    val sectionId:String?,
    val title: String?,
    val controls: List<ControllInfo>
)

data class DialogControlOption(
    val value: String,
    val label: String
)

data class SectionInComponent(
    val sectionId:String,
    val enable: Boolean,
    val used: Boolean = true,
    val controls: List<ControlInfoInSection>
)

data class ControlInfoInSection(
    val id:String
)

data class QRDialogInComponent(
    val sectionId:String?,
    val title:String,
    val qr:String,
    val targetPdfPageNo:Int,
    val tabs: List<DialogTab>
){
    fun toDialogInComponent(): DialogInComponent {
        return DialogInComponent(
            sectionId = sectionId,
            title = title,
            tabs = tabs
        )
    }
}

data class TreeItem(
    val id:String,
    val title:String?,
    val children:List<TreeItem>?
)


