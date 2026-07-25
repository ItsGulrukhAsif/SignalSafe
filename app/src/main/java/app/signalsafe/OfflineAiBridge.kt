package app.signalsafe

import android.content.Context
import com.arm.aichat.AiChat
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import java.io.File

object OfflineAiBridge {
    @JvmStatic
    fun answer(context: Context, prompt: String): String = runBlocking {
        val model = File(context.filesDir, "SmolLM2-135M-Instruct-Q3_K_M.gguf")
        if (!model.exists()) context.assets.open("models/SmolLM2-135M-Instruct-Q3_K_M.gguf").use { input ->
            model.outputStream().use { output -> input.copyTo(output) }
        }
        val engine = AiChat.getInferenceEngine(context.applicationContext)
        engine.loadModel(model.absolutePath)
        engine.setSystemPrompt("You are SignalSafe, an offline emergency-preparedness assistant. Be concise and practical.")
        val tokens = engine.sendUserPrompt(prompt, 160).toList()
        engine.cleanUp()
        tokens.joinToString("")
    }
}
