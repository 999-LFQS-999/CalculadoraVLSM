package com.example.calculadoravlsm.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.calculadoravlsm.databinding.ItemSubnetInputBinding
import com.example.calculadoravlsm.logic.SubnetRequest

/**
 * Adapter para la lista de subredes que el usuario va agregando ANTES de calcular.
 * subnets: la lista actual (se actualiza desde MainActivity y se refresca con notifyDataSetChanged)
 * onDeleteClick: callback que se dispara cuando el usuario toca el boton de eliminar en una fila,
 *                pasando la posicion dentro de la lista para que MainActivity la remueva.
 */
class SubnetInputAdapter(
    private val subnets: MutableList<SubnetRequest>,
    private val onDeleteClick: (position: Int) -> Unit
) : RecyclerView.Adapter<SubnetInputAdapter.SubnetViewHolder>() {

    /**
     * ViewHolder que guarda las referencias de vista de una fila,
     * usando ViewBinding para evitar findViewById manual.
     */
    class SubnetViewHolder(val binding: ItemSubnetInputBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SubnetViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = ItemSubnetInputBinding.inflate(inflater, parent, false)
        return SubnetViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SubnetViewHolder, position: Int) {
        val subnet = subnets[position]

        holder.binding.textNombreItem.text = subnet.name

        // Texto descriptivo distinto segun el caso especial, para que el usuario
        // vea de inmediato si una subred va a usar un prefijo especial (1 o 2 hosts)
        val hostsText = when (subnet.hostsRequired) {
            1 -> "1 host requerido (host único /32 o /128)"
            2 -> if (subnet.forceP2P31) {
                "2 hosts requeridos (enlace P2P /31)"
            } else {
                "2 hosts requeridos (enlace P2P /30 o /127)"
            }
            else -> "${subnet.hostsRequired} hosts requeridos"
        }
        holder.binding.textHostsItem.text = hostsText

        holder.binding.btnEliminarItem.setOnClickListener {
            onDeleteClick(holder.adapterPosition)
        }
    }

    override fun getItemCount(): Int = subnets.size
}