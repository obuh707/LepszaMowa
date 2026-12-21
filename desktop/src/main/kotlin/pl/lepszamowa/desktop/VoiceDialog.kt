package pl.lepszamowa.desktop

import pl.treningwymowy.app.PiperVoices
import java.awt.BorderLayout
import java.awt.Component
import java.awt.Dialog
import java.awt.Dimension
import javax.swing.BorderFactory
import javax.swing.BoxLayout
import javax.swing.ButtonGroup
import javax.swing.JDialog
import javax.swing.JLabel
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JProgressBar
import javax.swing.JRadioButton
import javax.swing.SwingUtilities

/**
 * Wybór głosu lektora: głos Windows (Paulina) albo naturalne głosy Piper – pobierane raz (ok. 20 MB),
 * potem działają bez internetu. Wybranie głosu od razu czyta próbkę.
 */
object VoiceDialog {

    fun show(owner: Component, onChange: () -> Unit) {
        val dlg = JDialog(SwingUtilities.getWindowAncestor(owner), "Głos lektora", Dialog.ModalityType.APPLICATION_MODAL)
        val closedFlag = java.util.concurrent.atomic.AtomicBoolean(false)
        val downloading = HashSet<String>()
        val col = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = BorderFactory.createEmptyBorder(18, 22, 18, 22)
            background = Palette.bg
        }

        fun rebuild() {
            col.removeAll()
            col.add(wrapLabel("Naturalne głosy Piper brzmią dużo lepiej niż głos Windows. Każdy pobiera się raz " +
                "(ok. 20 MB) i potem działa bez internetu. Wybranie głosu od razu czyta próbkę.", 15, width = 560))
            col.add(gap(12))
            val group = ButtonGroup()
            val sel = PiperVoices.selectedId(App).takeIf { id -> PiperVoices.byId(id)?.let { PiperVoices.installed(App, it) } == true } ?: ""

            fun choose(id: String) {
                PiperVoices.select(App, id)
                onChange()
                Tts.speak(PiperVoices.SAMPLE)
            }

            // głos Windows
            val win = Tts.polishVoice
            col.add(row(JRadioButton(if (win != null) "Windows – ${win.removePrefix("Microsoft ")}" else "Windows – brak polskiego głosu").apply {
                font = Fonts.plain(16); isOpaque = false
                isEnabled = win != null; isSelected = sel.isEmpty() && win != null
                group.add(this)
                addActionListener { choose("") }
            }))
            col.add(gap(6))

            for (v in PiperVoices.ALL) {
                val inst = PiperVoices.installed(App, v)
                val radio = JRadioButton("${v.name} – głos ${v.about}").apply {
                    font = Fonts.plain(16); isOpaque = false
                    isEnabled = inst; isSelected = sel == v.id
                    group.add(this)
                    addActionListener { choose(v.id) }
                }
                val bar = JProgressBar(0, 100).apply { isVisible = v.id in downloading; preferredSize = Dimension(160, 14); isStringPainted = true }
                val items = ArrayList<Component>()
                items += radio
                if (inst) {
                    items += RoundButton("Posłuchaj", size = 13).apply { addActionListener {
                        // próba bez zastępczego głosu Windows – żeby było słychać, czy działa sam Piper
                        Tts.stop()
                        Thread {
                            val t0 = System.currentTimeMillis()
                            val r = runCatching { Piper.speakParts(v, listOf(Piper.Part(PiperVoices.SAMPLE))) }
                            r.onFailure { e ->
                                PiperVoices.log(App, "Próba głosu ${v.id} nieudana: ${PiperVoices.describe(e)}")
                                App.ui {
                                    JOptionPane.showMessageDialog(dlg, "Głos ${v.name} nie zadziałał:\n${PiperVoices.describe(e)}\n\n" +
                                        "Dziennik lektora:\n" + PiperVoices.logTail(App), "Głos lektora", JOptionPane.WARNING_MESSAGE)
                                }
                            }.onSuccess { PiperVoices.log(App, "Próba głosu ${v.id}: ${System.currentTimeMillis() - t0} ms") }
                        }.apply { isDaemon = true }.start()
                    } }
                    items += RoundButton("Usuń", size = 13).apply { addActionListener {
                        if (JOptionPane.showConfirmDialog(dlg, "Usunąć głos ${v.name}? Można go później pobrać ponownie.",
                                "Usuń głos", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                            Tts.stop(); PiperVoices.delete(App, v); onChange(); rebuild()
                        }
                    } }
                } else if (v.id !in downloading) {
                    items += RoundButton("Pobierz (${v.sizeMb} MB)", primary = true, size = 13).apply { addActionListener {
                        downloading += v.id
                        rebuild()
                        Thread {
                            val r = runCatching {
                                PiperVoices.download(App, v, { done, total ->
                                    App.ui { if (total > 0) { bar.value = (done * 100 / total).toInt(); bar.string = "${done / 1_048_576} / ${total / 1_048_576} MB" } }
                                }, { closedFlag.get() })
                            }
                            App.ui {
                                downloading -= v.id
                                if (closedFlag.get()) return@ui
                                r.onSuccess { choose(v.id) }
                                    .onFailure { JOptionPane.showMessageDialog(dlg, "Nie udało się pobrać głosu ${v.name}: ${it.message}") }
                                rebuild()
                            }
                        }.apply { isDaemon = true }.start()
                    } }
                } else items += JLabel("pobieram…").apply { font = Fonts.plain(13); foreground = Palette.textSecondary }
                items += bar
                col.add(row(*items.toTypedArray()))
            }
            col.add(gap(12))
            col.add(wrapLabel("Głosy Piper: projekt Piper i sherpa-onnx (licencje otwarte). W ćwiczeniu akcentu Piper czyta " +
                "podkreślone słowo wolniej, wyżej i głośniej.", 13, Palette.textSecondary, width = 560))
            col.add(gap(10))
            col.add(row(RoundButton("Zamknij").apply { addActionListener { dlg.dispose() } }))
            col.revalidate(); col.repaint()
            dlg.pack()
        }

        rebuild()
        dlg.contentPane.add(col, BorderLayout.CENTER)
        dlg.addWindowListener(object : java.awt.event.WindowAdapter() {
            override fun windowClosed(e: java.awt.event.WindowEvent) { closedFlag.set(true) }
        })
        dlg.pack()
        dlg.setLocationRelativeTo(owner)
        dlg.isVisible = true
        closedFlag.set(true)
    }
}
