package com.hzunlockpro

import android.app.Activity
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import android.view.View
import android.widget.*
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var dm: DisplayManager
    private lateinit var status: TextView
    private lateinit var details: TextView
    private lateinit var rateBox: LinearLayout
    private var externalId: Int? = null
    private var externalWidth = 0
    private var externalHeight = 0
    private var externalModes: List<Display.Mode> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dm = getSystemService(DISPLAY_SERVICE) as DisplayManager
        buildUi()
        refreshDisplays()
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 28)
            setBackgroundColor(0xFF101216.toInt())
        }
        fun label(text: String, size: Float, color: Int): TextView =
            TextView(this).apply {
                this.text = text; textSize = size; setTextColor(color)
            }
        page.addView(label("HzUnlock Pro", 28f, 0xFFFFFFFF.toInt()))
        page.addView(label("BETA 2 • Espelhamento externo", 14f, 0xFFB8C0CC.toInt()))
        status = label("Verificando telas…", 16f, 0xFF80D8A0.toInt())
        status.setPadding(0, 20, 0, 12); page.addView(status)

        val refresh = Button(this).apply {
            text = "ATUALIZAR DETECÇÃO"
            setOnClickListener { refreshDisplays() }
        }
        page.addView(refresh)
        details = label("", 14f, 0xFFE7EAF0.toInt()).apply { setPadding(0, 16, 0, 16) }
        page.addView(details)
        page.addView(label("FREQUÊNCIAS DETECTADAS", 16f, 0xFFFFFFFF.toInt()))
        rateBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        page.addView(rateBox)
        val restore = Button(this).apply {
            text = "RESTAURAR PADRÃO DO ANDROID"
            setOnClickListener { runRoot("cmd display clear-user-preferred-display-mode ${externalId ?: ""}".trim()) }
        }
        page.addView(restore)
        val rootTest = Button(this).apply {
            text = "VERIFICAR ACESSO ROOT"
            setOnClickListener { checkRoot() }
        }
        page.addView(rootTest)
        page.addView(label(
            "Como funciona: o app lista os modos anunciados pelo Android. " +
            "A aplicação de um modo usa o comando oficial do serviço Display, via su. " +
            "A Samsung pode negar, ignorar ou limitar a alteração; o modo ativo será relido após a tentativa. " +
            "A taxa reportada pelo Android não comprova sozinha a taxa física recebida pelo monitor.",
            13f, 0xFFFFD18A.toInt()
        ).apply { setPadding(0, 20, 0, 0) })
        scroll.addView(page)
        setContentView(scroll)
    }

    private fun refreshDisplays() {
        val displays = dm.displays
        val out = StringBuilder("Telas detectadas: ${displays.size}\n\n")
        val external = displays.filter { it.displayId != Display.DEFAULT_DISPLAY }
        val selected = external.firstOrNull()
        externalId = selected?.displayId
        externalModes = selected?.supportedModes?.toList() ?: emptyList()
        externalWidth = selected?.mode?.physicalWidth ?: 0
        externalHeight = selected?.mode?.physicalHeight ?: 0

        displays.forEach { d ->
            out.append("${if (d.displayId == 0) "TELA PRINCIPAL" else "TELA EXTERNA"}\n")
            out.append("Nome: ${d.name}\nID: ${d.displayId}\n")
            out.append("Atual: ${d.mode.physicalWidth} × ${d.mode.physicalHeight} @ " +
                "${fmt(d.mode.refreshRate)} Hz\n")
            out.append("Modos reportados:\n")
            d.supportedModes.sortedBy { it.refreshRate }.forEach { m ->
                out.append(" • ${m.physicalWidth} × ${m.physicalHeight} @ ${fmt(m.refreshRate)} Hz")
                if (m.modeId == d.mode.modeId) out.append(" (ATUAL)")
                out.append("\n")
            }
            out.append("\n")
        }
        details.text = out.toString()
        status.text = if (selected == null) "Nenhuma tela externa detectada" else
            "Monitor detectado • ID ${selected.displayId}"
        renderRateButtons()
    }

    private fun renderRateButtons() {
        rateBox.removeAllViews()
        val displayId = externalId
        if (displayId == null) {
            rateBox.addView(TextView(this).apply {
                text = "Conecte o monitor para listar as opções."
                setTextColor(0xFFE7EAF0.toInt())
            })
            return
        }
        val rates = externalModes.map { it.refreshRate }.distinct().sorted()
        rates.forEach { rate ->
            val button = Button(this).apply {
                text = "TENTAR ${fmt(rate)} HZ"
                setOnClickListener {
                    val mode = externalModes.firstOrNull { kotlin.math.abs(it.refreshRate - rate) < 0.6f }
                    if (mode == null) {
                        status.text = "Modo não encontrado."
                    } else {
                        val command = "cmd display set-user-preferred-display-mode " +
                            "${mode.physicalWidth} ${mode.physicalHeight} ${fmt(rate)} $displayId"
                        runRoot(command)
                    }
                }
            }
            rateBox.addView(button)
        }
    }

    private fun checkRoot() {
        Thread {
            val result = execute("su -c id")
            runOnUiThread {
                status.text = if (result.contains("uid=0")) "Root disponível" else
                    "Root não confirmado: ${result.take(140)}"
            }
        }.start()
    }

    private fun runRoot(command: String) {
        if (externalId == null && !command.contains("clear-user-preferred")) {
            status.text = "Conecte um monitor externo primeiro."
            return
        }
        status.text = "Solicitando permissão Root…"
        Thread {
            val result = execute("su -c '${command.replace("'", "'\\''")}'")
            runOnUiThread {
                status.text = if (result.isBlank()) "Comando enviado. Conferindo modo…" else
                    "Resposta: ${result.take(220)}"
                refreshDisplays()
            }
        }.start()
    }

    private fun execute(command: String): String {
        return try {
            val p = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            val stdout = BufferedReader(InputStreamReader(p.inputStream)).readText()
            val stderr = BufferedReader(InputStreamReader(p.errorStream)).readText()
            p.waitFor()
            (stdout + if (stderr.isNotBlank()) "\n$stderr" else "").trim()
        } catch (e: Exception) { "Falha: ${e.message}" }
    }

    private fun fmt(value: Float) = String.format(Locale.US, "%.2f", value)
}
