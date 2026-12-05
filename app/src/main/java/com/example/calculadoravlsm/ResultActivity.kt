package com.example.calculadoravlsm

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.calculadoravlsm.adapter.ResultAdapterIPv4
import com.example.calculadoravlsm.adapter.ResultAdapterIPv6
import com.example.calculadoravlsm.databinding.ActivityResultBinding
import com.example.calculadoravlsm.logic.SubnetResultIPv4
import com.example.calculadoravlsm.logic.SubnetResultIPv6

class ResultActivity : AppCompatActivity() {

    private lateinit var binding: ActivityResultBinding
    private var resumenCompartir: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityResultBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val tipo = intent.getStringExtra("tipo") ?: "IPv4"
        val redBase = intent.getStringExtra("redBase") ?: ""

        binding.textRedBaseResultado.text = "$redBase ($tipo)"
        binding.recyclerResultados.layoutManager = LinearLayoutManager(this)

        binding.btnVolver.setOnClickListener { finish() }
        binding.btnCompartir.setOnClickListener { compartirResultados(redBase, tipo) }

        if (tipo == "IPv4") {
            binding.headerRowIPv4.visibility = View.VISIBLE
            binding.headerRowIPv6.visibility = View.GONE
            binding.headerResult.setBackgroundColor(getColor(R.color.ipv4_primary))
            @Suppress("DEPRECATION")
            window.statusBarColor = getColor(R.color.ipv4_primary)

            val resultados = getSerializableList<SubnetResultIPv4>("resultadosIPv4")
            binding.textResumenSubredes.text = "${resultados.size} subredes calculadas · Desliza horizontalmente"
            binding.recyclerResultados.adapter = ResultAdapterIPv4(resultados)
            resumenCompartir = construirTextoIPv4(redBase, resultados)
        } else {
            binding.headerRowIPv4.visibility = View.GONE
            binding.headerRowIPv6.visibility = View.VISIBLE
            binding.headerResult.setBackgroundColor(getColor(R.color.ipv6_primary))
            @Suppress("DEPRECATION")
            window.statusBarColor = getColor(R.color.ipv6_primary)

            val resultados = getSerializableList<SubnetResultIPv6>("resultadosIPv6")
            binding.textResumenSubredes.text = "${resultados.size} subredes calculadas · Desliza horizontalmente"
            binding.recyclerResultados.adapter = ResultAdapterIPv6(resultados)
            resumenCompartir = construirTextoIPv6(redBase, resultados)
        }
    }

    @Suppress("UNCHECKED_CAST", "DEPRECATION")
    private fun <T> getSerializableList(key: String): ArrayList<T> {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(key, ArrayList::class.java)
        } else {
            intent.getSerializableExtra(key)
        }
        return (raw as? ArrayList<T>) ?: arrayListOf()
    }

    private fun construirTextoIPv4(redBase: String, list: List<SubnetResultIPv4>): String {
        val sb = StringBuilder("Calculadora VLSM — IPv4\nRed base: $redBase\n\n")
        list.forEach { s ->
            sb.append("${s.name} (/${s.prefix}) | Req: ${s.hostsRequired} | Disp: ${s.hostsAvailable}\n")
            sb.append("  Red: ${s.networkAddress} | Rango: ${s.firstUsable} - ${s.lastUsable} | BC: ${s.broadcastAddress}\n")
        }
        return sb.toString()
    }

    private fun construirTextoIPv6(redBase: String, list: List<SubnetResultIPv6>): String {
        val sb = StringBuilder("Calculadora VLSM — IPv6\nRed base: $redBase\n\n")
        list.forEach { s ->
            sb.append("${s.name} (/${s.prefix}) [${s.assignmentType}]\n")
            sb.append("  Red: ${s.networkAddress}\n  Rango ref: ${s.firstUsableReference} .. ${s.lastAddressReference}\n")
        }
        return sb.toString()
    }

    private fun compartirResultados(redBase: String, tipo: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            this.type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Tabla VLSM $tipo - $redBase")
            putExtra(Intent.EXTRA_TEXT, resumenCompartir)
        }
        startActivity(Intent.createChooser(shareIntent, "Compartir tabla VLSM"))
    }
}
