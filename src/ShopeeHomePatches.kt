package app.zen.patches.shopee

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.returnEarly
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val NATIVE_HOME = "Lcom/shopee/app/biz/home/ui/home/native_home/NativeHomeView;"
private val shopeeVietnam = Compatibility(
    name = "Shopee Vietnam",
    packageName = "com.shopee.vn",
    apkFileType = ApkFileType.APKM,
    targets = listOf(AppTarget(version = "3.86.40")),
)

@Suppress("unused")
val hideNativeHomeCampaignPopup = bytecodePatch(
    name = "Hide native home promotion popup",
    description = "Skips the HOME_POPUP renderer after its existing cleanup.",
    default = true,
) {
    compatibleWith(shopeeVietnam)
    execute {
        val method = mutableClassDefBy(NATIVE_HOME).methods.single {
            it.name == "J1" && it.parameterTypes.isEmpty() && it.returnType == "V"
        }
        val code = method.implementation!!.instructions.toList()
        check((code.first() as? ReferenceInstruction)?.reference?.toString() == "$NATIVE_HOME->N1()V")
        check(code.any {
            ((it as? ReferenceInstruction)?.reference as? StringReference)?.string == "HOME_POPUP"
        })
        method.addInstructions(1, "return-void")
    }
}

@Suppress("unused")
val disableFeedAutoplay = bytecodePatch(
    name = "Disable feed video autoplay",
    description = "Disables automatic playback by the Leego feed controller.",
    default = true,
) {
    compatibleWith(shopeeVietnam)
    execute {
        val controller = mutableClassDefBy("Lcom/shopee/leego/vaf/virtualview/view/video/PlayingController;")
        val method = controller.methods.single {
            it.name == "refreshPlaying" && it.parameterTypes.isEmpty() && it.returnType == "V"
        }
        check((method.implementation!!.instructions.first() as? ReferenceInstruction)?.reference?.toString() ==
            "Lcom/shopee/leego/vaf/virtualview/view/video/PlayingControllerConfig;->isAutoPlayPaused()Z")
        method.returnEarly()
    }
}

@Suppress("unused")
val hideHomeLiveAndVideo = bytecodePatch(
    name = "Hide home Live and Video recommendations",
    description = "Hides the combined Live and Video recommendation card on the native home screen.",
    default = true,
) {
    compatibleWith(shopeeVietnam)
    execute {
        val cell = mutableClassDefBy("Lcom/shopee/app/biz/home/ui/home/native_home/cell/virtualview/ShopeeLiveAndVideoCell;")
        val method = cell.methods.single {
            it.name == "isValid" &&
                it.parameterTypes == listOf("Lcom/shopee/leego/structure/BaseCell;") &&
                it.returnType == "Z"
        }
        method.returnEarly(false)
    }
}
