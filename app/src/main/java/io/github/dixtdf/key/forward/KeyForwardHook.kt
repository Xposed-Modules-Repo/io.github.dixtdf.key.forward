package io.github.dixtdf.key.forward

import android.app.AndroidAppHelper
import android.content.Intent
import android.util.Log
import android.view.KeyEvent
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.callbacks.XC_LoadPackage
import org.json.JSONObject

class KeyForwardHook : IXposedHookLoadPackage {
    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        val isSystemServerPackage = (lpparam.packageName == "android") ||
                (lpparam.processName == "system_server") ||
                (lpparam.packageName == "system")

        if (!isSystemServerPackage) return

        val targetClasses = listOf(
            "com.android.server.policy.PhoneWindowManager"
        )

        for (clsName in targetClasses) {
            try {
                val clazz = lpparam.classLoader.loadClass(clsName)
                XposedBridge.hookAllMethods(clazz, "interceptKeyBeforeQueueing", object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val event = param.args[0] as KeyEvent
                        val keyCode = event.keyCode
                        val action = when (event.action) {
                            KeyEvent.ACTION_DOWN -> "ACTION_DOWN"
                            KeyEvent.ACTION_UP -> "ACTION_UP"
                            KeyEvent.ACTION_MULTIPLE -> "ACTION_MULTIPLE"
                            else -> event.action.toString()
                        }
                        val repeatCount = event.repeatCount
                        val isLongPress = event.isLongPress
                        val downTime = event.downTime
                        val eventTime = event.eventTime
                        val metaState = event.metaState
                        val deviceId = event.deviceId
                        val source = event.source

                        Log.i(
                            "LSPosedHook", "keyCode=$keyCode,action=$action,repeatCount=$repeatCount,isLongPress=$isLongPress," +
                                    "downTime=$downTime,eventTime=$eventTime,metaState=$metaState,deviceId=$deviceId,source=$source"
                        )
                        try {
                            AndroidAppHelper.currentApplication()?.let { app ->
                                Log.i(
                                    "LSPosedHook", "send ACTION_KEY_FORWARD"
                                )
                                val intent = Intent("ACTION_KEY_FORWARD")
                                val json = JSONObject().apply {
                                    put("keyCode", event.keyCode)
                                    put("action", event.action)
                                    put("downTime", event.downTime)
                                    put("eventTime", event.eventTime)
                                }
                                intent.putExtra("key-forward", json.toString())
                                app.sendBroadcast(intent)
                                Log.i(
                                    "LSPosedHook", "send ACTION_KEY_FORWARD done"
                                )
                            }
                        } catch (t: Throwable) {
                            Log.i("LSPosedHook", "error $t")
                        }
                    }
                })
                Log.i("LSPosedHook", "成功Hook $clsName")
            } catch (t: Throwable) {
                Log.w("LSPosedHook", "找不到类: $clsName")
            }
        }
    }
}
