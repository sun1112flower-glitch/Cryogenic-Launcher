package com.russoviller.cryogenic.turbo

import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.russoviller.cryogenic.game.cpu.CpuAffinityMode
import com.russoviller.cryogenic.setting.AllSettings
import rikka.shizuku.Shizuku

object ShadowTurbo {
    private const val CODE = 7301

    fun isOn(): Boolean = AllSettings.cpuAffinityMode.state == CpuAffinityMode.MAX

    fun toggle(context: Context) {
        val on = !isOn()
        AllSettings.cpuAffinityMode.save(if (on) CpuAffinityMode.MAX else CpuAffinityMode.OFF)
        AllSettings.resolutionRatio.save(if (on) 70 else 100)
        val app = context.applicationContext
        val title = if (on) "TURBO аслаа" else "TURBO унтарлаа"
        runCatching {
            if (!Shizuku.pingBinder()) {
                toast(app, "$title. Shizuku ажиллаагүй байна")
            } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                gameMode(app, on, title)
            } else {
                val listener = object : Shizuku.OnRequestPermissionResultListener {
                    override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
                        if (requestCode != CODE) return
                        Shizuku.removeRequestPermissionResultListener(this)
                        if (grantResult == PackageManager.PERMISSION_GRANTED) gameMode(app, on, title)
                        else toast(app, "$title. Shizuku зөвшөөрөл өгөөгүй")
                    }
                }
                Shizuku.addRequestPermissionResultListener(listener)
                Shizuku.requestPermission(CODE)
            }
        }.onFailure { toast(app, "$title. Shizuku алдаа: ${it.message}") }
    }

    private fun gameMode(context: Context, on: Boolean, title: String) {
        Thread {
            val message = runCatching {
                val method = Shizuku::class.java.getDeclaredMethod(
                    "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
                )
                method.isAccessible = true
                val mode = if (on) "performance" else "standard"
                val command = arrayOf("cmd", "game", "mode", mode, context.packageName)
                val process = method.invoke(null, command, null, null) as Process
                val error = process.errorStream.bufferedReader().readText().trim()
                if (process.waitFor() == 0 && error.isEmpty()) "$title (Game Mode: $mode)"
                else "$title. Game Mode: $error"
            }.getOrElse { "$title. Shizuku алдаа: ${it.message}" }
            toast(context, message)
        }.start()
    }

    private fun toast(context: Context, text: String) {
        Handler(Looper.getMainLooper()).post { Toast.makeText(context, text, Toast.LENGTH_LONG).show() }
    }
}
