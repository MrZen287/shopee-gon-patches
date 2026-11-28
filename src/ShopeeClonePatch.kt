package app.zen.patches.shopee

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.resourcePatch
import org.w3c.dom.Element

private const val STOCK = "com.shopee.vn"
private const val CLONE = "com.shopee.vn.zengon"
private const val ANDROID = "http://schemas.android.com/apk/res/android"

@Suppress("unused")
val cloneShopee = resourcePatch(
    name = "Clone Shopee",
    description = "Uses a separate Android application ID and provider authorities for installation alongside Shopee.",
    default = false,
) {
    compatibleWith(Compatibility(
        name = "Shopee Vietnam",
        packageName = STOCK,
        apkFileType = ApkFileType.APKM,
        targets = listOf(AppTarget(version = "3.86.40")),
    ))

    execute {
        document("AndroidManifest.xml").use { doc ->
            val manifest = doc.documentElement
            check(manifest.getAttribute("package") == STOCK)
            val components = setOf("application", "activity", "activity-alias", "service", "receiver", "provider")
            val nodes = doc.getElementsByTagName("*")
            for (index in 0 until nodes.length) {
                val element = nodes.item(index) as Element
                if (element.tagName in components) {
                    for (name in listOf("name", "targetActivity", "parentActivityName", "backupAgent")) {
                        val value = element.getAttributeNS(ANDROID, name)
                        if (value.startsWith(".")) element.setAttributeNS(ANDROID, "android:$name", STOCK + value)
                    }
                }
                for (name in listOf("permission", "readPermission", "writePermission", "taskAffinity")) {
                    val value = element.getAttributeNS(ANDROID, name)
                    if (value.startsWith("$STOCK.")) element.setAttributeNS(ANDROID, "android:$name", CLONE + value.removePrefix(STOCK))
                }
                if (element.tagName == "permission" || element.tagName.startsWith("uses-permission")) {
                    val value = element.getAttributeNS(ANDROID, "name")
                    if (value.startsWith("$STOCK.")) element.setAttributeNS(ANDROID, "android:name", CLONE + value.removePrefix(STOCK))
                }
                if (element.tagName == "provider") {
                    val authorities = element.getAttributeNS(ANDROID, "authorities")
                    check(authorities.isNotEmpty())
                    val values = authorities.split(';').map { authority ->
                        when {
                            authority.startsWith("$STOCK.") -> CLONE + authority.removePrefix(STOCK)
                            authority == "@string/fb_content_provider_id" -> "$CLONE.facebookcontentprovider"
                            else -> error("Unrecognized provider authority: $authority")
                        }
                    }
                    element.setAttributeNS(ANDROID, "android:authorities", values.joinToString(";"))
                }
                if (element.tagName == "application") {
                    element.setAttributeNS(ANDROID, "android:label", "Shopee Gọn")
                }
            }
            manifest.setAttribute("package", CLONE)
        }
    }
}
