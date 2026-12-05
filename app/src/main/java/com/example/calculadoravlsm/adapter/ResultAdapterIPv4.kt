package com.example.calculadoravlsm.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.calculadoravlsm.databinding.ItemResultRowIpv4Binding
import com.example.calculadoravlsm.logic.SubnetResultIPv4

/**
 * Adapter para la tabla de resultados IPv4, ahora como filas reales con columnas fijas.
 */
class ResultAdapterIPv4(
    private val results: List<SubnetResultIPv4>
) : RecyclerView.Adapter<ResultAdapterIPv4.ResultViewHolder>() {

    class ResultViewHolder(val binding: ItemResultRowIpv4Binding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ResultViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = ItemResultRowIpv4Binding.inflate(inflater, parent, false)
        return ResultViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ResultViewHolder, position: Int) {
        val item = results[position]
        with(holder.binding) {
            cellNombre.text = item.name
            cellHostsReq.text = item.hostsRequired.toString()
            cellHostsDisp.text = item.hostsAvailable.toString()
            cellPrefijo.text = "/${item.prefix}"
            cellRed.text = item.networkAddress
            cellPrimeraIp.text = item.firstUsable
            cellUltimaIp.text = item.lastUsable
            cellBroadcast.text = item.broadcastAddress
        }
    }

    override fun getItemCount(): Int = results.size
}