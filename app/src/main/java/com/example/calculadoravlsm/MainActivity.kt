package com.example.calculadoravlsm

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.calculadoravlsm.adapter.SubnetInputAdapter
import com.example.calculadoravlsm.databinding.ActivityMainBinding
import com.example.calculadoravlsm.logic.SubnetRequest
import com.example.calculadoravlsm.logic.VLSMCalculatorIPv4
import com.example.calculadoravlsm.logic.VLSMCalculatorIPv6
import com.example.calculadoravlsm.logic.VLSMInsufficientSpaceException
import com.example.calculadoravlsm.logic.VLSMInvalidSubnetException
import com.example.calculadoravlsm.util.IPValidator
import com.example.calculadoravlsm.util.ValidationResult

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val subnetList = mutableListOf<SubnetRequest>()
    private lateinit var subnetAdapter: SubnetInputAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupRecyclerView()
        setupListeners()
        actualizarEstadoLista()
    }

    private fun setupRecyclerView() {
        subnetAdapter = SubnetInputAdapter(subnetList) { position ->
            if (position in subnetList.indices) {
                subnetList.removeAt(position)
                subnetAdapter.notifyItemRemoved(position)
                subnetAdapter.notifyItemRangeChanged(position, subnetList.size - position)
                actualizarEstadoLista()
            }
        }
        binding.recyclerSubredes.layoutManager = LinearLayoutManager(this)
        binding.recyclerSubredes.adapter = subnetAdapter
    }

    private fun setupListeners() {
        binding.btnAgregarSubred.setOnClickListener {
            intentarAgregarSubred()
        }

        binding.btnCalcular.setOnClickListener {
            intentarCalcular()
        }

        binding.btnCargarEjemplo.setOnClickListener {
            cargarEjemploRapido()
        }

        binding.btnLimpiarTodo.setOnClickListener {
            val count = subnetList.size
            subnetList.clear()
            subnetAdapter.notifyItemRangeRemoved(0, count)
            actualizarEstadoLista()
        }

        binding.radioGroupTipo.setOnCheckedChangeListener { _, checkedId ->
            val esIPv4 = checkedId == binding.radioIPv4.id
            actualizarInterfazProtocolo(esIPv4)
        }

        actualizarInterfazProtocolo(true)
    }

    private fun actualizarInterfazProtocolo(esIPv4: Boolean) {
        binding.checkboxP2P31.isEnabled = esIPv4
        binding.checkboxP2P31.visibility = if (esIPv4) View.VISIBLE else View.GONE
        if (!esIPv4) {
            binding.checkboxP2P31.isChecked = false
        }

        if (esIPv4) {
            binding.editRedBase.hint = "Red base (ej. 192.168.1.0/24)"
            binding.badgeProtocolo.text = "IPv4"
            binding.headerBanner.setBackgroundColor(getColor(R.color.ipv4_primary))
            binding.btnCalcular.setBackgroundColor(getColor(R.color.ipv4_primary))
            binding.btnAgregarSubred.setBackgroundColor(getColor(R.color.ipv4_accent))
            binding.btnCargarEjemplo.setTextColor(getColor(R.color.ipv4_primary))
            @Suppress("DEPRECATION")
            window.statusBarColor = getColor(R.color.ipv4_primary)
        } else {
            binding.editRedBase.hint = "Red base (ej. 2001:db8:acad::/48)"
            binding.badgeProtocolo.text = "IPv6"
            binding.headerBanner.setBackgroundColor(getColor(R.color.ipv6_primary))
            binding.btnCalcular.setBackgroundColor(getColor(R.color.ipv6_primary))
            binding.btnAgregarSubred.setBackgroundColor(getColor(R.color.ipv6_accent))
            binding.btnCargarEjemplo.setTextColor(getColor(R.color.ipv6_primary))
            @Suppress("DEPRECATION")
            window.statusBarColor = getColor(R.color.ipv6_primary)
        }
    }

    private fun cargarEjemploRapido() {
        val esIPv4 = binding.radioIPv4.isChecked
        subnetList.clear()
        if (esIPv4) {
            binding.editRedBase.setText("192.168.1.0/24")
            subnetList.addAll(
                listOf(
                    SubnetRequest("LAN Administración", 100),
                    SubnetRequest("LAN Laboratorio", 50),
                    SubnetRequest("Servidores DMZ", 20),
                    SubnetRequest("Enlace WAN P2P", 2, forceP2P31 = true)
                )
            )
        } else {
            binding.editRedBase.setText("2001:db8:acad::/48")
            subnetList.addAll(
                listOf(
                    SubnetRequest("Campus Central", 500),
                    SubnetRequest("Facultad Tecnología", 200),
                    SubnetRequest("Red Docentes", 60)
                )
            )
        }
        binding.editRedBase.error = null
        subnetAdapter.notifyDataSetChanged()
        actualizarEstadoLista()
        Toast.makeText(this, "Ejemplo cargado", Toast.LENGTH_SHORT).show()
    }

    private fun intentarAgregarSubred() {
        val nombre = binding.editNombreSubred.text?.toString()?.trim().orEmpty()
        val hostsTexto = binding.editHostsSubred.text?.toString()?.trim().orEmpty()

        if (nombre.isEmpty()) {
            binding.editNombreSubred.error = "El nombre no puede estar vacío"
            return
        }

        val hosts = hostsTexto.toIntOrNull()
        if (hosts == null || hosts <= 0) {
            binding.editHostsSubred.error = "Ingresa una cantidad válida de hosts (mayor a 0)"
            return
        }

        val nuevaSubred = SubnetRequest(
            name = nombre,
            hostsRequired = hosts,
            forceP2P31 = binding.checkboxP2P31.isChecked
        )

        subnetList.add(nuevaSubred)
        subnetAdapter.notifyItemInserted(subnetList.size - 1)

        binding.editNombreSubred.text?.clear()
        binding.editHostsSubred.text?.clear()
        binding.checkboxP2P31.isChecked = false

        actualizarEstadoLista()
    }

    private fun actualizarEstadoLista() {
        val listaVacia = subnetList.isEmpty()
        binding.textContadorSubredes.text = "3. Subredes agregadas (${subnetList.size})"
        binding.textSinSubredes.visibility = if (listaVacia) View.VISIBLE else View.GONE
        binding.recyclerSubredes.visibility = if (listaVacia) View.GONE else View.VISIBLE
        binding.btnLimpiarTodo.visibility = if (listaVacia) View.GONE else View.VISIBLE
        binding.btnCalcular.isEnabled = !listaVacia
    }

    private fun intentarCalcular() {
        val redBaseTexto = binding.editRedBase.text?.toString()?.trim().orEmpty()
        val esIPv4 = binding.radioIPv4.isChecked

        val validacion = if (esIPv4) {
            IPValidator.validateIPv4WithPrefix(redBaseTexto)
        } else {
            IPValidator.validateIPv6WithPrefix(redBaseTexto)
        }

        if (validacion is ValidationResult.Invalid) {
            binding.editRedBase.error = validacion.reason
            Toast.makeText(this, validacion.reason, Toast.LENGTH_LONG).show()
            return
        }

        val lastSlashIndex = redBaseTexto.lastIndexOf("/")
        val direccion = redBaseTexto.substring(0, lastSlashIndex)
        val prefijo = redBaseTexto.substring(lastSlashIndex + 1).toInt()

        try {
            if (esIPv4) {
                val resultados = VLSMCalculatorIPv4.calculate(direccion, prefijo, subnetList)
                lanzarResultadosIPv4(direccion, prefijo, resultados)
            } else {
                val resultados = VLSMCalculatorIPv6.calculate(direccion, prefijo, subnetList)
                lanzarResultadosIPv6(direccion, prefijo, resultados)
            }
        } catch (e: VLSMInsufficientSpaceException) {
            Toast.makeText(this, e.message, Toast.LENGTH_LONG).show()
        } catch (e: VLSMInvalidSubnetException) {
            Toast.makeText(this, e.message, Toast.LENGTH_LONG).show()
        }
    }

    private fun lanzarResultadosIPv4(
        redBase: String,
        prefijo: Int,
        resultados: List<com.example.calculadoravlsm.logic.SubnetResultIPv4>
    ) {
        val intent = Intent(this, ResultActivity::class.java)
        intent.putExtra("tipo", "IPv4")
        intent.putExtra("redBase", "$redBase/$prefijo")
        intent.putExtra("resultadosIPv4", ArrayList(resultados))
        startActivity(intent)
    }

    private fun lanzarResultadosIPv6(
        redBase: String,
        prefijo: Int,
        resultados: List<com.example.calculadoravlsm.logic.SubnetResultIPv6>
    ) {
        val intent = Intent(this, ResultActivity::class.java)
        intent.putExtra("tipo", "IPv6")
        intent.putExtra("redBase", "$redBase/$prefijo")
        intent.putExtra("resultadosIPv6", ArrayList(resultados))
        startActivity(intent)
    }
}
