package com.example.calculadoravlsm.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.calculadoravlsm.databinding.ItemResultRowIpv6Binding
import com.example.calculadoravlsm.logic.SubnetResultIPv6

/**
 * Adapter para la tabla de resultados IPv6, ahora como filas reales con columnas fijas.
 */
class ResultAdapterIPv6(
    private val results: List<SubnetResultIPv6>
) : RecyclerView.Adapter<ResultAdapterIPv6.ResultViewHolder>() {

    class ResultViewHolder(val binding: ItemResultRowIpv6Binding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ResultViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = ItemResultRowIpv6Binding.inflate(inflater, parent, false)
        return ResultViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ResultViewHolder, position: Int) {
        val item = results[position]
        with(holder.binding) {
            cellNombre.text = item.name
            cellPrefijo.text = "/${item.prefix}"
            cellRed.text = item.networkAddress
            cellPrimeraRef.text = item.firstUsableReference
            cellUltimaRef.text = item.lastAddressReference
            cellTipo.text = item.assignmentType
        }
    }

    override fun getItemCount(): Int = results.size
}