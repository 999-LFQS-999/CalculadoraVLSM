package com.example.calculadoravlsm

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.calculadoravlsm.adapter.ResultAdapterIPv4
import com.example.calculadoravlsm.adapter.ResultAdapterIPv6
import com.example.calculadoravlsm.databinding.ActivityResultBinding
import com.example.calculadoravlsm.logic.NetPlanExporter
import com.example.calculadoravlsm.logic.SubnetResultIPv4
import com.example.calculadoravlsm.logic.SubnetResultIPv6

class ResultActivity : AppCompatActivity() {

    private lateinit var binding: ActivityResultBinding
    private var resumenCompartir: String = ""
    private var ciscoIosExport: String = ""
    private var markdownExport: String = ""
    private var csvExport: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityResultBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val tipo = intent.getStringExtra("tipo") ?: "IPv4"
        val redBase = intent.getStringExtra("redBase") ?: ""

        binding.textRedBaseResultado.text = "$redBase ($tipo)"
        binding.recyclerResultados.layoutManager = LinearLayoutManager(this)

        binding.btnVolver.setOnClickListener { finish() }
        binding.btnCompartir.setOnClickListener { mostrarMenuExportacion(redBase, tipo) }

        if (tipo == "IPv4") {
            binding.headerRowIPv4.visibility = View.VISIBLE
            binding.headerRowIPv6.visibility = View.GONE
            binding.headerResult.setBackgroundColor(getColor(R.color.ipv4_primary))
            @Suppress("DEPRECATION")
            window.statusBarColor = getColor(R.color.ipv4_primary)

            val resultados = getSerializableList<SubnetResultIPv4>("resultadosIPv4")
            val summaryText = construirResumenUtilizacion(redBase, resultados)
            binding.textResumenSubredes.text = summaryText
            binding.recyclerResultados.adapter = ResultAdapterIPv4(resultados)

            resumenCompartir = construirTextoIPv4(redBase, resultados)
            ciscoIosExport = NetPlanExporter.exportCiscoIosIPv4(redBase, resultados)
            markdownExport = NetPlanExporter.exportMarkdownIPv4(redBase, resultados)
            csvExport = NetPlanExporter.exportCsvIPv4(resultados)
        } else {
            binding.headerRowIPv4.visibility = View.GONE
            binding.headerRowIPv6.visibility = View.VISIBLE
            binding.headerResult.setBackgroundColor(getColor(R.color.ipv6_primary))
            @Suppress("DEPRECATION")
            window.statusBarColor = getColor(R.color.ipv6_primary)

            val resultados = getSerializableList<SubnetResultIPv6>("resultadosIPv6")
            binding.textResumenSubredes.text = "${resultados.size} subredes IPv6 · Desliza horizontalmente"
            binding.recyclerResultados.adapter = ResultAdapterIPv6(resultados)

            resumenCompartir = construirTextoIPv6(redBase, resultados)
            ciscoIosExport = NetPlanExporter.exportCiscoIosIPv6(redBase, resultados)
            markdownExport = NetPlanExporter.exportMarkdownIPv6(redBase, resultados)
            csvExport = ""
        }
    }

    private fun construirResumenUtilizacion(redBase: String, resultados: List<SubnetResultIPv4>): String {
        val parts = redBase.split("/")
        val baseIp = parts.getOrNull(0)?.trim().orEmpty()
        val basePrefix = parts.getOrNull(1)?.trim()?.toIntOrNull()
        if (baseIp.isNotEmpty() && basePrefix != null && basePrefix in 0..32) {
            val stats = runCatching {
                NetPlanExporter.analyzeIPv4Utilization(baseIp, basePrefix, resultados)
            }.getOrNull()
            if (stats != null) {
                return "${resultados.size} subredes · ${stats.utilizationPercent}% usado · ${stats.freeAddresses} IPs libres"
            }
        }
        return "${resultados.size} subredes calculadas · Desliza horizontalmente"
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

    private fun mostrarMenuExportacion(redBase: String, tipo: String) {
        val labels = mutableListOf("Texto Plano", "Script Cisco IOS CLI", "Tabla Markdown")
        val payloads = mutableListOf(resumenCompartir, ciscoIosExport, markdownExport)
        if (csvExport.isNotEmpty()) {
            labels.add("Tabla CSV")
            payloads.add(csvExport)
        }

        AlertDialog.Builder(this)
            .setTitle("Exportar / Compartir ($tipo)")
            .setItems(labels.toTypedArray()) { _, which ->
                compartirTexto(redBase, "${labels[which]} ($tipo)", payloads[which])
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun compartirTexto(redBase: String, label: String, content: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            this.type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "VLSM $label - $redBase")
            putExtra(Intent.EXTRA_TEXT, content)
        }
        startActivity(Intent.createChooser(shareIntent, "Compartir $label"))
    }
}
