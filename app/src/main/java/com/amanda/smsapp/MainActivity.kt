package com.amanda.smsapp
import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.telephony.SmsManager
import android.telephony.SmsMessage
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    // ---------------- UI ----------------
    private lateinit var edtNovoContato: EditText
    private lateinit var btnAdicionarContato: Button
    private lateinit var rvConversas: RecyclerView
    private lateinit var rvMensagens: RecyclerView
    private lateinit var edtMensagem: EditText
    private lateinit var btnEnviar: Button

    // ---------------- DADOS ----------------
    private val conversas = mutableMapOf<String, Conversa>()
    private var conversaAtual: Conversa? = null

    // ---------------- LIFECYCLE ----------------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        setupRecyclerViews()
        requestPermissions()
        registerSmsReceiver()

        btnAdicionarContato.setOnClickListener {
            val telefone = edtNovoContato.text.toString()
            if (telefone.isNotEmpty()) {
                abrirConversa(telefone)
                edtNovoContato.text.clear()
            }
        }

        btnEnviar.setOnClickListener {
            enviarMensagem()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(smsReceiver)
    }

    // ---------------- MÉTODOS AUXILIARES ----------------
    private fun bindViews() {
        edtNovoContato = findViewById(R.id.edtNovoContato)
        btnAdicionarContato = findViewById(R.id.btnAdicionarContato)
        rvConversas = findViewById(R.id.rvConversas)
        rvMensagens = findViewById(R.id.rvMensagens)
        edtMensagem = findViewById(R.id.edtMensagem)
        btnEnviar = findViewById(R.id.btnEnviar)
    }

    private fun setupRecyclerViews() {
        rvConversas.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        rvMensagens.layoutManager =
            LinearLayoutManager(this)
    }

    private fun requestPermissions() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED ||
            ActivityCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.SEND_SMS,
                    Manifest.permission.RECEIVE_SMS
                ),
                1
            )
        }
    }

    // ---------------- CONVERSAS ----------------
    private fun abrirConversa(telefone: String) {
        val conversa = conversas.getOrPut(telefone) {
            Conversa(telefone)
        }
        conversaAtual = conversa
        atualizarChat()
    }

    // ---------------- ENVIO ----------------
    private fun enviarMensagem() {
        val conversa = conversaAtual
        val texto = edtMensagem.text.toString()

        if (conversa == null) {
            Toast.makeText(this, "Selecione um contato", Toast.LENGTH_SHORT).show()
            return
        }

        if (texto.isEmpty()) return

        try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(SmsManager::class.java)
            } else {
                SmsManager.getDefault()
            }

            smsManager.sendTextMessage(conversa.telefone, null, texto, null, null)

            conversa.mensagens.add(
                Mensagem(texto, enviadaPorMim = true)
            )

            atualizarChat()
            edtMensagem.text.clear()

        } catch (e: Exception) {
            Toast.makeText(this, "Erro ao enviar SMS", Toast.LENGTH_SHORT).show()
        }
    }

    // ---------------- RECEBIMENTO ----------------
    private fun registerSmsReceiver() {
        val filter = IntentFilter("android.provider.Telephony.SMS_RECEIVED")
        filter.priority = IntentFilter.SYSTEM_HIGH_PRIORITY
        registerReceiver(smsReceiver, filter)
    }

    private val smsReceiver = object : BroadcastReceiver() {

        @Suppress("DEPRECATION")
        override fun onReceive(context: Context, intent: Intent) {

            if (intent.action == "android.provider.Telephony.SMS_RECEIVED") {

                val bundle = intent.extras ?: return
                val pdus = bundle["pdus"] as Array<*>

                for (pdu in pdus) {

                    val sms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        SmsMessage.createFromPdu(
                            pdu as ByteArray,
                            bundle.getString("format")
                        )
                    } else {
                        SmsMessage.createFromPdu(pdu as ByteArray)
                    }

                    val telefone = sms.originatingAddress ?: continue
                    val texto = sms.messageBody

                    val conversa = conversas.getOrPut(telefone) {
                        Conversa(telefone)
                    }

                    conversa.mensagens.add(
                        Mensagem(texto, enviadaPorMim = false)
                    )

                    if (conversaAtual?.telefone == telefone) {
                        atualizarChat()
                    }

                    Toast.makeText(
                        context,
                        "SMS recebido de $telefone",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // ---------------- UI UPDATE ----------------
    private fun atualizarChat() {
        // Aqui entra o adapter do RecyclerView de mensagens
    }
}
