package com.tomstechsolutions.jukebox.playback

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.compose.runtime.mutableStateOf
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.t
import org.json.JSONObject

/**
 * "Chỉnh Âm Theo Thiết Bị": each output (phone speaker, wired headphones, USB DAC, every Bluetooth device, the car)
 * keeps its own EQ. Whatever Tom sets while listening on a device is remembered for that device, and it comes back by itself
 * when that device connects again.
 */
object EqRoutes {
    data class Route(val key: String, val name: String, val kind: String)   // kind: speaker / wired / usb / bt / car
    val current = mutableStateOf(Route("speaker", "", "speaker"))
    private val carWords = listOf("car", "auto", "toyota", "mazda", "honda", "kia", "hyundai", "ford", "sync", "uconnect", "bmw", "audi", "vw", "volkswagen",
        "nissan", "subaru", "tesla", "mitsubishi", "lexus", "holden", "isuzu", "suzuki", "volvo", "mercedes", "byd", "mg ", "jeep", "pioneer", "kenwood", "alpine", "sony xav")

    private fun am(ctx: Context) = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun detect(ctx: Context): Route {
        val outs = try { am(ctx).getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList() } catch (_: Exception) { emptyList() }
        fun nm(d: AudioDeviceInfo) = d.productName?.toString()?.trim().orEmpty()
        outs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP }?.let { d ->
            val n = nm(d).ifBlank { "Bluetooth" }; val k = "bt:$n"
            val car = marked(k)?.optBoolean("car") ?: carWords.any { n.lowercase().contains(it) }
            return Route(k, n, if (car) "car" else "bt")
        }
        outs.firstOrNull { it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE }?.let { return Route("usb", nm(it).ifBlank { "USB" }, "usb") }
        if (outs.any { it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET }) return Route("wired", t("Wired Headphones", "Tai Nghe Dây"), "wired")
        return Route("speaker", t("Phone Speaker", "Loa Điện Thoại"), "speaker")
    }

    private fun all(): JSONObject = try { JSONObject(Prefs.eqRoutes.value.ifBlank { "{}" }) } catch (_: Exception) { JSONObject() }
    private fun marked(key: String): JSONObject? = all().optJSONObject(key)
    fun known(): List<Pair<String, JSONObject>> = all().let { o -> o.keys().asSequence().map { it to o.getJSONObject(it) }.toList() }

    /** Called when Tom changes the EQ: remember it for the device that is playing now. */
    fun remember(ctx: Context) {
        if (!Prefs.eqPerDevice.value) return
        val r = detect(ctx); val o = all()
        val e = o.optJSONObject(r.key) ?: JSONObject()
        e.put("name", r.name).put("kind", r.kind).put("preset", Prefs.eqPreset.value).put("bands", Prefs.eqBands.value)
            .put("bass", Prefs.bass.value).put("treble", Prefs.treble.value).put("on", Prefs.eqOn.value)
        if (!e.has("car")) e.put("car", r.kind == "car")
        o.put(r.key, e); Prefs.eqRoutes.value = o.toString(); current.value = r
    }

    /** Called when an output connects or goes away. */
    fun onDevicesChanged(ctx: Context, engine: EqEngine?) {
        val r = detect(ctx); val was = current.value
        current.value = r
        if (!Prefs.eqPerDevice.value || r.key == was.key) return
        val e = marked(r.key)
        if (e != null && e.has("bands")) {
            Prefs.eqPreset.value = e.optString("preset", "manual"); Prefs.eqBands.value = e.optString("bands", Prefs.eqBands.value)
            Prefs.bass.value = e.optInt("bass", 0); Prefs.treble.value = e.optInt("treble", 0); Prefs.eqOn.value = e.optBoolean("on", true)
            engine?.apply()
            try { com.tomstechsolutions.jukebox.ui.Toasts.show(t("EQ for ", "Chỉnh âm cho ") + r.name) } catch (_: Exception) { }
        } else remember(ctx)
    }

    fun setCar(key: String, car: Boolean) { val o = all(); o.optJSONObject(key)?.let { it.put("car", car); it.put("kind", if (car) "car" else "bt"); Prefs.eqRoutes.value = o.toString() } }
    fun forget(key: String) { val o = all(); o.remove(key); Prefs.eqRoutes.value = o.toString() }
    fun kindName(k: String) = when (k) { "car" -> t("Car", "Xe Hơi"); "bt" -> "Bluetooth"; "usb" -> "USB DAC"; "wired" -> t("Wired", "Tai Nghe Dây"); else -> t("Speaker", "Loa") }
}
