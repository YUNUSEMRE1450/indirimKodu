package com.example.indirimkodu.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.indirimkodu.data.model.Coupon
import com.example.indirimkodu.data.model.categoryEnum
import com.example.indirimkodu.data.model.isExpired
import com.example.indirimkodu.databinding.ItemCouponBinding

/** Ana sayfa, Kaydedilenler ve Profil ekranlarında ortak kullanılan kupon listesi adaptörü. */
class CouponAdapter(
    private val onCouponClick: (Coupon) -> Unit
) : ListAdapter<Coupon, CouponAdapter.CouponViewHolder>(DIFF) {

    inner class CouponViewHolder(
        private val binding: ItemCouponBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) onCouponClick(getItem(position))
            }
        }

        fun bind(coupon: Coupon) {
            binding.tvBrand.text = coupon.brand
            binding.tvCategory.text = coupon.categoryEnum.label
            binding.tvDescription.text = coupon.description
            binding.tvDescription.isVisible = coupon.description.isNotBlank()
            binding.tvMinBasket.text = CouponFormat.minBasketText(coupon)
            binding.tvExpiry.text = CouponFormat.expiryText(coupon)
            binding.tvVotes.text = CouponFormat.votesShort(coupon)
            binding.root.alpha = if (coupon.isExpired) 0.5f else 1f
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CouponViewHolder {
        val binding = ItemCouponBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CouponViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CouponViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<Coupon>() {
            override fun areItemsTheSame(oldItem: Coupon, newItem: Coupon) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Coupon, newItem: Coupon) = oldItem == newItem
        }
    }
}
