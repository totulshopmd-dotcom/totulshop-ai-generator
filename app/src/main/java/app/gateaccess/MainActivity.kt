package app.gateaccess

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.nfc.tech.MifareClassic
import android.nfc.tech.MifareUltralight
import android.nfc.tech.Ndef
import android.nfc.tech.NfcA
import android.nfc.tech.NfcB
import android.nfc.tech.NfcF
import android.nfc.tech.NfcV
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), NfcAdapter.ReaderCallback {
    private var nfcAdapter: NfcAdapter? = null
    private lateinit var status: TextView
    private lateinit var details: TextView
    private lateinit var scanButton: Button
    private lateinit var openGateButton: Button
    private lateinit var historyDetails: TextView
    private var scanning = false
    private var lastReport = "Nicio scanare efectuată."
    private val scanHistory = ArrayDeque<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        buildScreen()
        updateNfcState()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(26, 34, 26, 28)
            setBackgroundColor(Color.rgb(12, 17, 27))
        }

        root.addView(text("GATE ACCESS", 27f, Color.WHITE, true))
        root.addView(text("Acces personal pentru poarta casei", 15f, Color.LTGRAY).apply {
            setPadding(0, 7, 0, 24)
        })

        status = panel("Verificare NFC...")
        root.addView(status)

        scanButton = button("SCANEAZĂ BRELOCUL NFC") { toggleScan() }
        root.addView(scanButton, topParams(18))

        val settingsButton = button("DESCHIDE SETĂRILE NFC") {
            try {
                startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
            }
        }
        root.addView(settingsButton, topParams(8))

        root.addView(text("REZULTATUL IDENTIFICĂRII", 13f, Color.rgb(255, 92, 92), true).apply {
            setPadding(0, 28, 0, 10)
        })
        details = panel(
            "Apropie brelocul de spatele telefonului după pornirea scanării.\n\n" +
            "Telefonul detectează NFC la 13,56 MHz. RFID de 125 kHz necesită hardware separat."
        )
        root.addView(details)

        val copyButton = button("COPIAZĂ RAPORTUL") {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Raport Gate Access", lastReport))
            status.text = "Raportul scanării a fost copiat."
        }
        root.addView(copyButton, topParams(10))

        root.addView(text("DESCHIDERE POARTĂ", 13f, Color.rgb(255, 92, 92), true).apply {
            setPadding(0, 28, 0, 10)
        })
        openGateButton = button("DESCHIDE POARTA") {
            status.text = "Funcția nu este configurată. Mai întâi trebuie identificat controlerul porții și metoda autorizată de comandă."
        }
        openGateButton.isEnabled = false
        openGateButton.alpha = 0.45f
        root.addView(openGateButton)

        root.addView(text(
            "Comanda porții rămâne dezactivată până când configurăm o conexiune reală și autorizată. Scanarea unui UID nu înseamnă copierea brelocului.",
            13f, Color.LTGRAY
        ).apply { setPadding(2, 12, 2, 0) })

        root.addView(text("SCANĂRI RECENTE", 13f, Color.rgb(255, 92, 92), true).apply {
            setPadding(0, 28, 0, 10)
        })
        historyDetails = text("Nu există scanări în această sesiune.", 13f, Color.LTGRAY).apply { setPadding(0, 0, 0, 12) }
        root.addView(historyDetails)

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
        }

    private fun panel(value: String) = text(value, 15f, Color.WHITE).apply {
        setPadding(17, 17, 17, 17)
        setBackgroundColor(Color.rgb(29, 39, 55))
    }

    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 14f
        setOnClickListener { action() }
    }

    private fun topParams(top: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = top }

    private fun updateNfcState() {
        val adapter = nfcAdapter
        status.text = when {
            adapter == null -> "NFC indisponibil: telefonul nu raportează un adaptor NFC."
            !adapter.isEnabled -> "NFC este dezactivat. Activează-l din setări."
            else -> "NFC activ. Telefonul poate detecta taguri compatibile de 13,56 MHz."
        }
        scanButton.isEnabled = adapter != null && adapter.isEnabled
        scanButton.alpha = if (scanButton.isEnabled) 1f else 0.5f
    }

    private fun toggleScan() {
        val adapter = nfcAdapter ?: return
        if (!adapter.isEnabled) {
            updateNfcState()
            return
        }
        if (scanning) {
            stopScan("Scanarea a fost oprită.")
            return
        }
        try {
            adapter.enableReaderMode(
                this,
                this,
                NfcAdapter.FLAG_READER_NFC_A or
                    NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_NFC_F or
                    NfcAdapter.FLAG_READER_NFC_V or
                    NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS,
                null
            )
            scanning = true
            scanButton.text = "OPREȘTE SCANAREA"
            status.text = "Scanare activă. Apropie brelocul de partea din spate a telefonului."
            details.text = "În așteptarea unui tag NFC..."
        } catch (e: Exception) {
            status.text = "Scanarea nu a putut porni: ${e.message ?: "eroare necunoscută"}"
        }
    }

    private fun stopScan(message: String) {
        nfcAdapter?.disableReaderMode(this)
        scanning = false
        scanButton.text = "SCANEAZĂ BRELOCUL NFC"
        status.text = message
    }

    override fun onTagDiscovered(tag: Tag) {
        val uid = tag.id.joinToString(":") { "%02X".format(Locale.US, it) }
        val techNames = tag.techList.map { it.substringAfterLast('.') }
        val nfcA = NfcA.get(tag)
        val isoDep = IsoDep.get(tag)
        val mifareClassic = MifareClassic.get(tag)
        val mifareUltralight = MifareUltralight.get(tag)
        val ndef = Ndef.get(tag)

        val extra = buildString {
            if (nfcA != null) append("NFC-A: ATQA=${nfcA.atqa.joinToString("") { "%02X".format(Locale.US, it) }}, SAK=${"%02X".format(Locale.US, nfcA.sak)}\n")
            if (isoDep != null) append("ISO-DEP: suport detectat, max transceive=${isoDep.maxTransceiveLength} bytes\n")
            if (mifareClassic != null) append("MIFARE Classic: tip=${mifareClassic.type}, sectoare=${mifareClassic.sectorCount}\n")
            if (mifareUltralight != null) append("MIFARE Ultralight: tip=${mifareUltralight.type}\n")
            if (ndef != null) append("NDEF: tag compatibil NDEF, mesaj memorat=${ndef.cachedNdefMessage != null}\n")
            if (NfcB.get(tag) != null) append("NFC-B detectat\n")
            if (NfcF.get(tag) != null) append("NFC-F detectat\n")
            if (NfcV.get(tag) != null) append("NFC-V detectat\n")
        }

        val report = "TAG NFC DETECTAT\nUID: $uid\nTehnologii: ${techNames.joinToString(", ")}\n$extra\n" +
            "Limită: detectarea identificatorului și a tehnologiilor nu dovedește că tagul poate fi copiat sau emulat."
        runOnUiThread {
            lastReport = report
            scanHistory.addFirst(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()) + " — " + uid)
            while (scanHistory.size > 5) scanHistory.removeLast()
            historyDetails.text = scanHistory.joinToString("\\n")
            details.text = report
            status.text = "Tag NFC detectat. Raportul tehnic este disponibil."
            stopScan("Scanare finalizată.")
        }
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) updateNfcState()
    }

    override fun onPause() {
        if (scanning) stopScan("Scanarea s-a oprit deoarece aplicația a intrat în fundal.")
        super.onPause()
    }
}
