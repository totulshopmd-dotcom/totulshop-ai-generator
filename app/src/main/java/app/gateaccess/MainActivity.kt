package app.gateaccess

import android.app.Activity
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity(), NfcAdapter.ReaderCallback {
    private var nfcAdapter: NfcAdapter? = null
    private lateinit var status: TextView
    private lateinit var details: TextView
    private lateinit var scanButton: Button
    private var scanning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        buildScreen()
        updateNfcState()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 24)
            setBackgroundColor(Color.rgb(12, 17, 27))
        }

        val title = TextView(this).apply {
            text = "GATE ACCESS"
            textSize = 25f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        root.addView(title)

        val subtitle = TextView(this).apply {
            text = "Identificarea brelocului pentru poarta casei"
            textSize = 15f
            setTextColor(Color.LTGRAY)
            setPadding(0, 8, 0, 26)
        }
        root.addView(subtitle)

        status = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(18, 18, 18, 18)
            setBackgroundColor(Color.rgb(29, 39, 55))
        }
        root.addView(status)

        scanButton = Button(this).apply {
            text = "ÎNCEPE SCANAREA NFC"
            textSize = 15f
            setOnClickListener { toggleScan() }
        }
        val buttonParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        buttonParams.topMargin = 22
        root.addView(scanButton, buttonParams)

        val section = TextView(this).apply {
            text = "REZULTATUL SCANĂRII"
            textSize = 13f
            setTextColor(Color.rgb(255, 92, 92))
            setPadding(0, 30, 0, 10)
        }
        root.addView(section)

        details = TextView(this).apply {
            text = "Apropie brelocul de spatele telefonului după pornirea scanării.\n\nNotă: NFC-ul telefonului funcționează la 13,56 MHz. Brelocurile RFID de 125 kHz nu pot fi citite direct de telefon."
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(18, 18, 18, 18)
            setBackgroundColor(Color.rgb(29, 39, 55))
        }
        root.addView(details)

        val info = TextView(this).apply {
            text = "Aplicația identifică numai taguri NFC detectabile. Nu copiază automat brelocuri și nu transmite comenzi către poartă. Pentru accesul de pe telefon va fi necesară o metodă compatibilă și autorizată."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(2, 22, 2, 0)
        }
        root.addView(info)

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun updateNfcState() {
        val adapter = nfcAdapter
        status.text = when {
            adapter == null -> "NFC indisponibil: acest telefon nu raportează un adaptor NFC."
            !adapter.isEnabled -> "NFC este dezactivat. Activează-l din Setări și revino în aplicație."
            else -> "NFC disponibil și activ. Telefonul poate detecta taguri compatibile de 13,56 MHz."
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
            stopScan()
        } else {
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
                status.text = "Scanare activă. Apropie brelocul de spatele telefonului."
                details.text = "Aștept un tag NFC compatibil..."
            } catch (e: Exception) {
                status.text = "Nu s-a putut porni scanarea: ${e.message ?: "eroare necunoscută"}"
            }
        }
    }

    private fun stopScan() {
        nfcAdapter?.disableReaderMode(this)
        scanning = false
        scanButton.text = "ÎNCEPE SCANAREA NFC"
        status.text = "Scanarea a fost oprită."
    }

    override fun onTagDiscovered(tag: Tag) {
        val uid = tag.id.joinToString("") { "%02X".format(Locale.US, it) }
        val technologies = tag.techList.joinToString("\n") { "• ${it.substringAfterLast('.')}" }
        runOnUiThread {
            details.text = "TAG NFC DETECTAT\n\nUID: $uid\n\nTehnologii:\n$technologies\n\nAceste date identifică tagul detectat, dar nu confirmă că acesta poate fi emulat sau folosit pentru acces."
            status.text = "Tag NFC detectat. Analiza de bază este completă."
            stopScan()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) updateNfcState()
    }

    override fun onPause() {
        if (scanning) stopScan()
        super.onPause()
    }
}
